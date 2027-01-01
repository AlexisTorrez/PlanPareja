-- =============================================================================
-- Migración: Dibujos en pareja (1 dibujo actual por miembro + Storage upsert + Realtime + Webhook)
-- =============================================================================

CREATE TABLE IF NOT EXISTS public.dibujos_pareja (
    pareja_id uuid NOT NULL REFERENCES public.parejas(id) ON DELETE CASCADE,
    autor_id uuid NOT NULL REFERENCES public.usuarios(id) ON DELETE CASCADE,
    storage_path text NOT NULL,
    actualizado_en timestamptz NOT NULL DEFAULT now(),
    PRIMARY KEY (pareja_id, autor_id)
);

CREATE INDEX IF NOT EXISTS idx_dibujos_pareja_actualizado ON public.dibujos_pareja (pareja_id, actualizado_en DESC);

GRANT SELECT, INSERT, UPDATE ON public.dibujos_pareja TO authenticated;

ALTER TABLE public.dibujos_pareja ENABLE ROW LEVEL SECURITY;

DROP POLICY IF EXISTS "dibujos_pareja_select_miembros" ON public.dibujos_pareja;
CREATE POLICY "dibujos_pareja_select_miembros"
    ON public.dibujos_pareja FOR SELECT
    TO authenticated
    USING ((SELECT private.es_miembro_pareja(pareja_id)));

DROP POLICY IF EXISTS "dibujos_pareja_insert_propio" ON public.dibujos_pareja;
CREATE POLICY "dibujos_pareja_insert_propio"
    ON public.dibujos_pareja FOR INSERT
    TO authenticated
    WITH CHECK (
        autor_id = (SELECT auth.uid())
        AND (SELECT private.es_miembro_pareja(pareja_id))
    );

DROP POLICY IF EXISTS "dibujos_pareja_update_propio" ON public.dibujos_pareja;
CREATE POLICY "dibujos_pareja_update_propio"
    ON public.dibujos_pareja FOR UPDATE
    TO authenticated
    USING (
        autor_id = (SELECT auth.uid())
        AND (SELECT private.es_miembro_pareja(pareja_id))
    )
    WITH CHECK (
        autor_id = (SELECT auth.uid())
        AND (SELECT private.es_miembro_pareja(pareja_id))
    );

-- Política UPDATE en Storage acotada exclusivamente al archivo propio de dibujo ({pareja_id}/dibujos/{uid}.webp)
DROP POLICY IF EXISTS "eventos_media_update_dibujo_propio" ON storage.objects;
CREATE POLICY "eventos_media_update_dibujo_propio"
    ON storage.objects FOR UPDATE
    TO authenticated
    USING (
        bucket_id = 'eventos-media'
        AND (storage.foldername(name))[1] ~* '^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$'
        AND (storage.foldername(name))[2] = 'dibujos'
        AND name = ((storage.foldername(name))[1] || '/dibujos/' || (SELECT auth.uid())::text || '.webp')
        AND (SELECT private.es_miembro_pareja(((storage.foldername(name))[1])::uuid))
    )
    WITH CHECK (
        bucket_id = 'eventos-media'
        AND (storage.foldername(name))[1] ~* '^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$'
        AND (storage.foldername(name))[2] = 'dibujos'
        AND name = ((storage.foldername(name))[1] || '/dibujos/' || (SELECT auth.uid())::text || '.webp')
        AND (SELECT private.es_miembro_pareja(((storage.foldername(name))[1])::uuid))
    );

-- Realtime para actualización instantánea dentro de la app
DO $$
BEGIN
    IF NOT EXISTS (
        SELECT 1 FROM pg_publication_tables
        WHERE pubname = 'supabase_realtime' AND schemaname = 'public' AND tablename = 'dibujos_pareja'
    ) THEN
        ALTER PUBLICATION supabase_realtime ADD TABLE public.dibujos_pareja;
    END IF;
END $$;

-- Trigger webhook para enviar FCM data message en segundo plano al otro miembro
CREATE OR REPLACE FUNCTION public.disparar_webhook_notificar_dibujo()
RETURNS trigger
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path TO ''
AS $function$
DECLARE
    payload jsonb;
    v_secret text;
BEGIN
    SELECT decrypted_secret
    INTO v_secret
    FROM vault.decrypted_secrets
    WHERE name = 'notificar_latido_webhook_secret'
    LIMIT 1;

    payload := jsonb_build_object(
        'type', TG_OP,
        'table', TG_TABLE_NAME,
        'schema', TG_TABLE_SCHEMA,
        'record', row_to_json(NEW)
    );

    PERFORM net.http_post(
        url := 'https://dgdresberiyvncqxyyum.supabase.co/functions/v1/notificar-dibujo',
        headers := jsonb_build_object(
            'Content-Type', 'application/json',
            'x-webhook-secret', coalesce(v_secret, '')
        ),
        body := payload
    );

    RETURN NEW;
END;
$function$;

DROP TRIGGER IF EXISTS trigger_notificar_dibujo ON public.dibujos_pareja;
CREATE TRIGGER trigger_notificar_dibujo
    AFTER INSERT OR UPDATE ON public.dibujos_pareja
    FOR EACH ROW
    EXECUTE FUNCTION public.disparar_webhook_notificar_dibujo();
