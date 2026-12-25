-- =============================================================================
-- Migración: Endurecimiento de Storage, Invitaciones (CSPRNG + Rate Limit)
-- y Transferencia de Rol Creador en desvincular_miembro_pareja
-- =============================================================================

BEGIN;

CREATE EXTENSION IF NOT EXISTS pgcrypto WITH SCHEMA extensions;

-- -----------------------------------------------------------------------------
-- 1. STORAGE: Sincronizar bucket 'eventos-media' como privado y SELECT por pareja
-- -----------------------------------------------------------------------------
UPDATE storage.buckets
SET public = false
WHERE id = 'eventos-media';

DROP POLICY IF EXISTS "eventos_media_select_publico" ON storage.objects;
DROP POLICY IF EXISTS "eventos_media_select 1bk4dw5_0" ON storage.objects;
DROP POLICY IF EXISTS "eventos_media_select_miembros" ON storage.objects;

CREATE POLICY "eventos_media_select_miembros"
    ON storage.objects FOR SELECT
    TO authenticated
    USING (
        bucket_id = 'eventos-media'
        AND (storage.foldername(name))[1] ~* '^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$'
        AND (SELECT private.es_miembro_pareja(((storage.foldername(name))[1])::uuid))
    );

-- -----------------------------------------------------------------------------
-- 2. INVITACIONES: Generador CSPRNG (gen_random_bytes) + Rate Limiting
-- -----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS private.intentos_invitacion (
    id bigserial PRIMARY KEY,
    usuario_id uuid NOT NULL,
    accion text NOT NULL,
    creado_en timestamptz NOT NULL DEFAULT now()
);

CREATE INDEX IF NOT EXISTS idx_intentos_invitacion_usuario_fecha
    ON private.intentos_invitacion (usuario_id, creado_en DESC);

CREATE OR REPLACE FUNCTION private.generar_codigo_unico()
RETURNS varchar(8)
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = ''
AS $$
DECLARE
    v_chars CONSTANT text := 'ABCDEFGHJKLMNPQRSTUVWXYZ23456789'; -- 32 caracteres (256 % 32 = 0)
    v_bytes bytea;
    v_codigo text;
    i int;
BEGIN
    LOOP
        v_bytes := extensions.gen_random_bytes(8);
        v_codigo := '';
        FOR i IN 0..7 LOOP
            v_codigo := v_codigo || substr(v_chars, (get_byte(v_bytes, i) % 32) + 1, 1);
        END LOOP;

        EXIT WHEN NOT EXISTS (
            SELECT 1 FROM public.invitaciones_pareja WHERE codigo = v_codigo
        );
    END LOOP;

    RETURN v_codigo::varchar(8);
END;
$$;

CREATE OR REPLACE FUNCTION private.verificar_rate_limit_invitacion(p_uid uuid)
RETURNS boolean
LANGUAGE sql
STABLE
SECURITY DEFINER
SET search_path = ''
AS $$
    SELECT (
        SELECT COUNT(*)
        FROM private.intentos_invitacion
        WHERE usuario_id = p_uid
          AND creado_en > now() - interval '15 minutes'
    ) >= 5;
$$;

CREATE OR REPLACE FUNCTION private.registrar_intento_fallido_invitacion(p_uid uuid, p_accion text)
RETURNS void
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = ''
AS $$
BEGIN
    DELETE FROM private.intentos_invitacion
    WHERE usuario_id = p_uid
      AND creado_en < now() - interval '1 day';

    INSERT INTO private.intentos_invitacion (usuario_id, accion)
    VALUES (p_uid, p_accion);
END;
$$;

REVOKE ALL ON TABLE private.intentos_invitacion FROM PUBLIC, anon, authenticated;
REVOKE EXECUTE ON ALL FUNCTIONS IN SCHEMA private FROM PUBLIC, anon;
GRANT EXECUTE ON FUNCTION private.es_miembro_pareja(uuid) TO authenticated;
GRANT EXECUTE ON FUNCTION private.comparte_pareja_con(uuid) TO authenticated;

CREATE OR REPLACE FUNCTION public.previsualizar_invitacion(p_codigo text)
RETURNS jsonb
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = ''
AS $$
DECLARE
    v_uid uuid := (SELECT auth.uid());
    v_codigo_limpio text := UPPER(REGEXP_REPLACE(COALESCE(p_codigo, ''), '[^A-Za-z0-9]', '', 'g'));
    v_inv record;
BEGIN
    IF v_uid IS NULL THEN
        RAISE EXCEPTION 'Debés iniciar sesión para verificar un código.';
    END IF;

    IF private.verificar_rate_limit_invitacion(v_uid) THEN
        RAISE EXCEPTION 'Demasiados intentos fallidos. Esperá 15 minutos antes de volver a intentar.';
    END IF;

    SELECT
        i.id,
        i.codigo,
        i.creado_por,
        p.id AS pareja_id,
        p.nombre AS pareja_nombre,
        u.nombre AS creador_nombre,
        u.avatar_url AS creador_avatar_url
    INTO v_inv
    FROM public.invitaciones_pareja i
    JOIN public.parejas p ON p.id = i.pareja_id
    JOIN public.usuarios u ON u.id = i.creado_por
    WHERE i.codigo = v_codigo_limpio
      AND i.usado = false
      AND i.expira_en > now();

    IF NOT FOUND THEN
        PERFORM private.registrar_intento_fallido_invitacion(v_uid, 'previsualizar');
        RETURN jsonb_build_object('error', 'El código no existe, ya fue usado o expiró.');
    END IF;

    IF v_inv.creado_por = v_uid THEN
        RETURN jsonb_build_object('error', 'Este código fue generado por vos para tu pareja.');
    END IF;

    RETURN jsonb_build_object(
        'pareja_id', v_inv.pareja_id,
        'pareja_nombre', v_inv.pareja_nombre,
        'creador_nombre', v_inv.creador_nombre,
        'creador_avatar_url', v_inv.creador_avatar_url
    );
END;
$$;

CREATE OR REPLACE FUNCTION public.unirse_con_codigo(p_codigo text)
RETURNS jsonb
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = ''
AS $$
DECLARE
    v_uid uuid := (SELECT auth.uid());
    v_codigo_limpio text := UPPER(REGEXP_REPLACE(COALESCE(p_codigo, ''), '[^A-Za-z0-9]', '', 'g'));
    v_inv public.invitaciones_pareja%ROWTYPE;
BEGIN
    IF v_uid IS NULL THEN
        RAISE EXCEPTION 'Debés iniciar sesión para unirte a una pareja.';
    END IF;

    IF private.verificar_rate_limit_invitacion(v_uid) THEN
        RAISE EXCEPTION 'Demasiados intentos fallidos. Esperá 15 minutos antes de volver a intentar.';
    END IF;

    IF EXISTS (SELECT 1 FROM public.pareja_miembros WHERE usuario_id = v_uid) THEN
        RAISE EXCEPTION 'Ya pertenecés a una pareja activa.';
    END IF;

    SELECT *
    INTO v_inv
    FROM public.invitaciones_pareja
    WHERE codigo = v_codigo_limpio
      AND usado = false
      AND expira_en > now()
    FOR UPDATE;

    IF NOT FOUND THEN
        PERFORM private.registrar_intento_fallido_invitacion(v_uid, 'unirse');
        RETURN jsonb_build_object('error', 'El código es inválido, ya fue utilizado o expiró.');
    END IF;

    IF v_inv.creado_por = v_uid THEN
        RETURN jsonb_build_object('error', 'No podés canjear tu propio código de invitación.');
    END IF;

    UPDATE public.invitaciones_pareja
    SET usado = true,
        usado_por = v_uid
    WHERE id = v_inv.id;

    INSERT INTO public.pareja_miembros (pareja_id, usuario_id, rol)
    VALUES (v_inv.pareja_id, v_uid, 'miembro');

    RETURN jsonb_build_object(
        'pareja_id', v_inv.pareja_id
    );
END;
$$;

-- -----------------------------------------------------------------------------
-- 3. DESVINCULACIÓN: Promover miembro restante a 'creador' y asignar autoría
-- -----------------------------------------------------------------------------
CREATE OR REPLACE FUNCTION public.desvincular_miembro_pareja(p_pareja_id uuid, p_miembro_id uuid)
RETURNS jsonb
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = ''
AS $$
DECLARE
    v_uid uuid := (SELECT auth.uid());
    v_es_creador boolean;
    v_miembro_restante uuid;
    v_nuevo_codigo varchar(8);
    v_expira timestamptz := now() + interval '48 hours';
BEGIN
    IF v_uid IS NULL OR NOT private.es_miembro_pareja(p_pareja_id) THEN
        RAISE EXCEPTION 'No tenés permiso sobre esta pareja.';
    END IF;

    SELECT (rol = 'creador') INTO v_es_creador
    FROM public.pareja_miembros
    WHERE pareja_id = p_pareja_id AND usuario_id = v_uid;

    IF v_uid != p_miembro_id AND NOT COALESCE(v_es_creador, false) THEN
        RAISE EXCEPTION 'Solo quien creó la pareja puede expulsar integrantes.';
    END IF;

    DELETE FROM public.pareja_miembros
    WHERE pareja_id = p_pareja_id AND usuario_id = p_miembro_id;

    UPDATE public.invitaciones_pareja
    SET expira_en = now()
    WHERE pareja_id = p_pareja_id
      AND usado = false
      AND expira_en > now();

    -- Si quedó un integrante sin rol 'creador', promoverlo
    UPDATE public.pareja_miembros
    SET rol = 'creador'
    WHERE pareja_id = p_pareja_id
      AND NOT EXISTS (
          SELECT 1 FROM public.pareja_miembros
          WHERE pareja_id = p_pareja_id AND rol = 'creador'
      );

    SELECT usuario_id INTO v_miembro_restante
    FROM public.pareja_miembros
    WHERE pareja_id = p_pareja_id
    LIMIT 1;

    IF v_miembro_restante IS NOT NULL THEN
        v_nuevo_codigo := private.generar_codigo_unico();
        INSERT INTO public.invitaciones_pareja (pareja_id, creado_por, codigo, expira_en)
        VALUES (p_pareja_id, v_miembro_restante, v_nuevo_codigo, v_expira);

        RETURN jsonb_build_object(
            'desvinculado', true,
            'nuevo_codigo', v_nuevo_codigo,
            'expira_en', v_expira
        );
    END IF;

    RETURN jsonb_build_object('desvinculado', true);
END;
$$;

COMMIT;
