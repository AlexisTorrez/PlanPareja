-- =============================================================================
-- Migración: RPC SECURITY INVOKER para obtener el contexto completo de usuario y pareja en 1 viaje HTTP
-- =============================================================================

CREATE OR REPLACE FUNCTION public.obtener_contexto_pareja()
RETURNS jsonb
LANGUAGE plpgsql
STABLE
SECURITY INVOKER
SET search_path = ''
AS $$
DECLARE
    v_uid uuid := auth.uid();
    v_usuario jsonb;
    v_pareja_id uuid;
    v_pareja_row record;
    v_creador_id uuid;
    v_miembros jsonb;
    v_invitacion jsonb;
BEGIN
    IF v_uid IS NULL THEN
        RETURN NULL;
    END IF;

    SELECT jsonb_build_object(
        'id', u.id,
        'email', u.email,
        'nombre', u.nombre,
        'avatar_url', u.avatar_url
    )
    INTO v_usuario
    FROM public.usuarios u
    WHERE u.id = v_uid
    LIMIT 1;

    SELECT pm.pareja_id
    INTO v_pareja_id
    FROM public.pareja_miembros pm
    WHERE pm.usuario_id = v_uid
    LIMIT 1;

    IF v_pareja_id IS NULL THEN
        RETURN jsonb_build_object(
            'usuario', v_usuario,
            'pareja', NULL
        );
    END IF;

    SELECT p.id, p.nombre, p.fecha_aniversario
    INTO v_pareja_row
    FROM public.parejas p
    WHERE p.id = v_pareja_id
    LIMIT 1;

    IF v_pareja_row.id IS NULL THEN
        RETURN jsonb_build_object(
            'usuario', v_usuario,
            'pareja', NULL
        );
    END IF;

    SELECT pm.usuario_id
    INTO v_creador_id
    FROM public.pareja_miembros pm
    WHERE pm.pareja_id = v_pareja_id AND pm.rol = 'creador'
    LIMIT 1;

    SELECT coalesce(
        jsonb_agg(
            jsonb_build_object(
                'id', u.id,
                'email', u.email,
                'nombre', u.nombre,
                'avatar_url', u.avatar_url
            )
            ORDER BY pm.rol DESC, u.nombre ASC
        ),
        '[]'::jsonb
    )
    INTO v_miembros
    FROM public.pareja_miembros pm
    JOIN public.usuarios u ON u.id = pm.usuario_id
    WHERE pm.pareja_id = v_pareja_id;

    IF jsonb_array_length(v_miembros) < 2 THEN
        SELECT jsonb_build_object(
            'codigo', inv.codigo,
            'expira_en', inv.expira_en
        )
        INTO v_invitacion
        FROM public.invitaciones_pareja inv
        WHERE inv.pareja_id = v_pareja_id
          AND inv.usado = false
          AND inv.expira_en > now()
        ORDER BY inv.creado_en DESC
        LIMIT 1;
    ELSE
        v_invitacion := NULL;
    END IF;

    RETURN jsonb_build_object(
        'usuario', v_usuario,
        'pareja', jsonb_build_object(
            'id', v_pareja_row.id,
            'nombre', v_pareja_row.nombre,
            'fecha_aniversario', v_pareja_row.fecha_aniversario,
            'creador_id', v_creador_id,
            'miembros', v_miembros,
            'invitacion_activa', v_invitacion
        )
    );
END;
$$;

REVOKE ALL ON FUNCTION public.obtener_contexto_pareja() FROM PUBLIC;
GRANT EXECUTE ON FUNCTION public.obtener_contexto_pareja() TO authenticated;
