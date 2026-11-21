-- =============================================================================
-- Migración: Tabla de Toques de Amor (Latidos en tiempo real entre la pareja)
-- =============================================================================

CREATE TABLE IF NOT EXISTS public.toques_amor (
    id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    pareja_id uuid NOT NULL REFERENCES public.parejas(id) ON DELETE CASCADE,
    enviado_por uuid NOT NULL REFERENCES public.usuarios(id) ON DELETE CASCADE,
    nombre_remitente text NOT NULL,
    creado_en timestamptz NOT NULL DEFAULT now()
);

CREATE INDEX IF NOT EXISTS idx_toques_amor_pareja_fecha ON public.toques_amor (pareja_id, creado_en DESC);

GRANT SELECT, INSERT ON public.toques_amor TO authenticated;

ALTER TABLE public.toques_amor ENABLE ROW LEVEL SECURITY;

DROP POLICY IF EXISTS "toques_amor_select_miembros" ON public.toques_amor;
CREATE POLICY "toques_amor_select_miembros"
    ON public.toques_amor FOR SELECT
    TO authenticated
    USING ((SELECT private.es_miembro_pareja(pareja_id)));

DROP POLICY IF EXISTS "toques_amor_insert_miembros" ON public.toques_amor;
CREATE POLICY "toques_amor_insert_miembros"
    ON public.toques_amor FOR INSERT
    TO authenticated
    WITH CHECK (
        enviado_por = auth.uid()
        AND (SELECT private.es_miembro_pareja(pareja_id))
    );
