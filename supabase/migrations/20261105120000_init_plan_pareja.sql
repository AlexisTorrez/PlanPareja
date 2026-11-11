-- =============================================================================
-- PlanPareja - Migración Inicial (PostgreSQL / Supabase)
-- Diseño: 3FN, Triggers de integridad, RPCs transaccionales, RLS y Storage
-- =============================================================================

BEGIN;

-- 1. Esquema privado para helpers internos de seguridad (no expuesto a PostgREST)
CREATE SCHEMA IF NOT EXISTS private;
REVOKE ALL ON SCHEMA private FROM PUBLIC, anon;
GRANT USAGE ON SCHEMA private TO authenticated;

-- =============================================================================
-- 2. TABLAS PRINCIPALES (Esquema public)
-- =============================================================================

-- 2.1 Perfil de aplicación acoplado a auth.users
CREATE TABLE IF NOT EXISTS public.usuarios (
    id uuid PRIMARY KEY REFERENCES auth.users(id) ON DELETE CASCADE,
    email text UNIQUE NOT NULL,
    nombre text NOT NULL,
    avatar_url text,
    fcm_token text,
    creado_en timestamptz NOT NULL DEFAULT now()
);

-- 2.2 Entidad Pareja
CREATE TABLE IF NOT EXISTS public.parejas (
    id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    nombre text NOT NULL DEFAULT 'Nuestra Pareja',
    fecha_aniversario date,
    creado_en timestamptz NOT NULL DEFAULT now()
);

-- 2.3 Relación normalizada Pareja <-> Usuario (máximo 2 integrantes por trigger)
CREATE TABLE IF NOT EXISTS public.pareja_miembros (
    id bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    pareja_id uuid NOT NULL REFERENCES public.parejas(id) ON DELETE CASCADE,
    usuario_id uuid NOT NULL UNIQUE REFERENCES public.usuarios(id) ON DELETE CASCADE,
    rol text NOT NULL DEFAULT 'miembro',
    unido_en timestamptz NOT NULL DEFAULT now()
);

-- 2.4 Códigos efímeros de invitación de un solo uso
CREATE TABLE IF NOT EXISTS public.invitaciones_pareja (
    id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    pareja_id uuid NOT NULL REFERENCES public.parejas(id) ON DELETE CASCADE,
    creado_por uuid NOT NULL REFERENCES public.usuarios(id) ON DELETE CASCADE,
    codigo varchar(8) NOT NULL UNIQUE,
    expira_en timestamptz NOT NULL,
    usado boolean NOT NULL DEFAULT false,
    usado_por uuid REFERENCES public.usuarios(id) ON DELETE SET NULL,
    creado_en timestamptz NOT NULL DEFAULT now()
);

-- 2.5 Eventos / Salidas de la pareja
CREATE TABLE IF NOT EXISTS public.eventos (
    id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    pareja_id uuid NOT NULL REFERENCES public.parejas(id) ON DELETE CASCADE,
    creado_por uuid NOT NULL REFERENCES public.usuarios(id) ON DELETE CASCADE,
    titulo text NOT NULL,
    descripcion text,
    portada_url text,
    link_post text,
    fecha_inicio timestamptz NOT NULL,
    fecha_fin timestamptz NOT NULL,
    ubicacion_texto text,
    costo_por_persona numeric(10, 2) NOT NULL DEFAULT 0.00,
    estado varchar(20) NOT NULL DEFAULT 'propuesta',
    categoria varchar(30) NOT NULL DEFAULT 'Cita',
    puntuacion smallint,
    nota_recuerdo text,
    creado_en timestamptz NOT NULL DEFAULT now(),
    actualizado_en timestamptz NOT NULL DEFAULT now(),
    CONSTRAINT eventos_fechas_validas CHECK (fecha_fin >= fecha_inicio),
    CONSTRAINT eventos_costo_no_negativo CHECK (costo_por_persona >= 0),
    CONSTRAINT eventos_puntuacion_valida CHECK (
        puntuacion IS NULL OR (puntuacion BETWEEN 1 AND 5)
    ),
    CONSTRAINT eventos_estado_valido CHECK (
        estado IN ('propuesta', 'confirmado', 'completado', 'cancelado')
    )
);

-- 2.6 Álbum de recuerdos post-salida
CREATE TABLE IF NOT EXISTS public.evento_fotos (
    id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    evento_id uuid NOT NULL REFERENCES public.eventos(id) ON DELETE CASCADE,
    subido_por uuid NOT NULL REFERENCES public.usuarios(id) ON DELETE CASCADE,
    storage_path text NOT NULL,
    url_publica text NOT NULL,
    creado_en timestamptz NOT NULL DEFAULT now()
);

-- =============================================================================
-- 3. ÍNDICES DE RENDIMIENTO (Foreign Keys y Consultas del Almanaque)
-- =============================================================================

CREATE INDEX IF NOT EXISTS pareja_miembros_pareja_id_idx
    ON public.pareja_miembros(pareja_id);

CREATE INDEX IF NOT EXISTS invitaciones_pareja_pareja_id_idx
    ON public.invitaciones_pareja(pareja_id);

CREATE INDEX IF NOT EXISTS invitaciones_pareja_creado_por_idx
    ON public.invitaciones_pareja(creado_por);

CREATE INDEX IF NOT EXISTS invitaciones_codigo_activo_idx
    ON public.invitaciones_pareja(codigo)
    WHERE usado = false;

CREATE INDEX IF NOT EXISTS eventos_pareja_fechas_idx
    ON public.eventos(pareja_id, fecha_inicio, fecha_fin);

CREATE INDEX IF NOT EXISTS eventos_creado_por_idx
    ON public.eventos(creado_por);

CREATE INDEX IF NOT EXISTS evento_fotos_evento_id_idx
    ON public.evento_fotos(evento_id);

CREATE INDEX IF NOT EXISTS evento_fotos_subido_por_idx
    ON public.evento_fotos(subido_por);

-- =============================================================================
-- 4. TRIGGERS DE AUTOMATIZACIÓN E INTEGRIDAD
-- =============================================================================

-- 4.1 Sincronización automática de auth.users -> public.usuarios al loguearse con Google
CREATE OR REPLACE FUNCTION private.handle_new_auth_user()
RETURNS TRIGGER
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = ''
AS $$
BEGIN
    INSERT INTO public.usuarios (id, email, nombre, avatar_url)
    VALUES (
        NEW.id,
        COALESCE(NEW.email, ''),
        COALESCE(
            NULLIF(TRIM(NEW.raw_user_meta_data ->> 'full_name'), ''),
            NULLIF(TRIM(NEW.raw_user_meta_data ->> 'name'), ''),
            SPLIT_PART(COALESCE(NEW.email, 'Usuario'), '@', 1)
        ),
        COALESCE(
            NULLIF(TRIM(NEW.raw_user_meta_data ->> 'avatar_url'), ''),
            NULLIF(TRIM(NEW.raw_user_meta_data ->> 'picture'), '')
        )
    )
    ON CONFLICT (id) DO UPDATE
    SET
        email = EXCLUDED.email,
        nombre = COALESCE(NULLIF(EXCLUDED.nombre, ''), public.usuarios.nombre),
        avatar_url = COALESCE(EXCLUDED.avatar_url, public.usuarios.avatar_url);

    RETURN NEW;
END;
$$;

DROP TRIGGER IF EXISTS on_auth_user_created ON auth.users;
CREATE TRIGGER on_auth_user_created
    AFTER INSERT OR UPDATE OF email, raw_user_meta_data ON auth.users
    FOR EACH ROW
    EXECUTE FUNCTION private.handle_new_auth_user();

-- 4.2 Límite estricto de 2 miembros por pareja (con bloqueo pesimista anti-race condition)
CREATE OR REPLACE FUNCTION public.check_limite_pareja()
RETURNS TRIGGER
LANGUAGE plpgsql
SET search_path = ''
AS $$
BEGIN
    -- Bloquea la fila de la pareja durante la transacción para serializar altas simultáneas
    PERFORM 1 FROM public.parejas WHERE id = NEW.pareja_id FOR UPDATE;

    IF (SELECT COUNT(*) FROM public.pareja_miembros WHERE pareja_id = NEW.pareja_id) >= 2 THEN
        RAISE EXCEPTION 'La pareja ya tiene el cupo máximo de 2 integrantes.';
    END IF;

    RETURN NEW;
END;
$$;

DROP TRIGGER IF EXISTS tr_check_limite_pareja ON public.pareja_miembros;
CREATE TRIGGER tr_check_limite_pareja
    BEFORE INSERT ON public.pareja_miembros
    FOR EACH ROW
    EXECUTE FUNCTION public.check_limite_pareja();

-- 4.3 Autoactualización de actualizado_en en eventos
CREATE OR REPLACE FUNCTION public.set_actualizado_en()
RETURNS TRIGGER
LANGUAGE plpgsql
SET search_path = ''
AS $$
BEGIN
    NEW.actualizado_en = now();
    RETURN NEW;
END;
$$;

DROP TRIGGER IF EXISTS tr_eventos_actualizado_en ON public.eventos;
CREATE TRIGGER tr_eventos_actualizado_en
    BEFORE UPDATE ON public.eventos
    FOR EACH ROW
    EXECUTE FUNCTION public.set_actualizado_en();

-- =============================================================================
-- 5. FUNCIONES HELPER PRIVADAS PARA RLS (Sin recursión)
-- =============================================================================

CREATE OR REPLACE FUNCTION private.es_miembro_pareja(p_pareja_id uuid)
RETURNS boolean
LANGUAGE sql
STABLE
SECURITY DEFINER
SET search_path = ''
AS $$
    SELECT EXISTS (
        SELECT 1
        FROM public.pareja_miembros pm
        WHERE pm.pareja_id = p_pareja_id
          AND pm.usuario_id = (SELECT auth.uid())
    );
$$;

CREATE OR REPLACE FUNCTION private.comparte_pareja_con(p_otro_usuario_id uuid)
RETURNS boolean
LANGUAGE sql
STABLE
SECURITY DEFINER
SET search_path = ''
AS $$
    SELECT EXISTS (
        SELECT 1
        FROM public.pareja_miembros pm1
        JOIN public.pareja_miembros pm2 ON pm1.pareja_id = pm2.pareja_id
        WHERE pm1.usuario_id = (SELECT auth.uid())
          AND pm2.usuario_id = p_otro_usuario_id
    );
$$;

CREATE OR REPLACE FUNCTION private.generar_codigo_unico()
RETURNS varchar(8)
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = ''
AS $$
DECLARE
    v_chars CONSTANT text := 'ABCDEFGHJKLMNPQRSTUVWXYZ23456789';
    v_codigo text;
    i int;
BEGIN
    LOOP
        v_codigo := '';
        FOR i IN 1..8 LOOP
            v_codigo := v_codigo || substr(v_chars, floor(random() * length(v_chars) + 1)::int, 1);
        END LOOP;

        EXIT WHEN NOT EXISTS (
            SELECT 1 FROM public.invitaciones_pareja WHERE codigo = v_codigo
        );
    END LOOP;

    RETURN v_codigo::varchar(8);
END;
$$;

REVOKE EXECUTE ON ALL FUNCTIONS IN SCHEMA private FROM PUBLIC, anon;
GRANT EXECUTE ON FUNCTION private.es_miembro_pareja(uuid) TO authenticated;
GRANT EXECUTE ON FUNCTION private.comparte_pareja_con(uuid) TO authenticated;

-- =============================================================================
-- 6. FUNCIONES RPC TRANSACCIONALES (Exponibles a clientes autenticados)
-- =============================================================================

-- 6.1 Crear pareja + asignar creador + emitir código efímero inicial
CREATE OR REPLACE FUNCTION public.crear_pareja_con_codigo(
    p_nombre text,
    p_fecha_aniversario date DEFAULT NULL
)
RETURNS jsonb
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = ''
AS $$
DECLARE
    v_uid uuid := (SELECT auth.uid());
    v_pareja_id uuid;
    v_codigo varchar(8);
    v_expira timestamptz := now() + interval '48 hours';
    v_nombre_limpio text := COALESCE(NULLIF(TRIM(p_nombre), ''), 'Nuestra Pareja');
BEGIN
    IF v_uid IS NULL THEN
        RAISE EXCEPTION 'Debés iniciar sesión para crear una pareja.';
    END IF;

    IF EXISTS (SELECT 1 FROM public.pareja_miembros WHERE usuario_id = v_uid) THEN
        RAISE EXCEPTION 'Ya pertenecés a una pareja activa.';
    END IF;

    INSERT INTO public.parejas (nombre, fecha_aniversario)
    VALUES (v_nombre_limpio, p_fecha_aniversario)
    RETURNING id INTO v_pareja_id;

    INSERT INTO public.pareja_miembros (pareja_id, usuario_id, rol)
    VALUES (v_pareja_id, v_uid, 'creador');

    v_codigo := private.generar_codigo_unico();

    INSERT INTO public.invitaciones_pareja (pareja_id, creado_por, codigo, expira_en)
    VALUES (v_pareja_id, v_uid, v_codigo, v_expira);

    RETURN jsonb_build_object(
        'pareja_id', v_pareja_id,
        'codigo', v_codigo,
        'expira_en', v_expira
    );
END;
$$;

-- 6.2 Regenerar código efímero si el anterior venció y aún falta el 2° miembro
CREATE OR REPLACE FUNCTION public.regenerar_codigo_invitacion(p_pareja_id uuid)
RETURNS jsonb
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = ''
AS $$
DECLARE
    v_uid uuid := (SELECT auth.uid());
    v_codigo varchar(8);
    v_expira timestamptz := now() + interval '48 hours';
BEGIN
    IF v_uid IS NULL OR NOT private.es_miembro_pareja(p_pareja_id) THEN
        RAISE EXCEPTION 'No tenés permiso sobre esta pareja.';
    END IF;

    IF (SELECT COUNT(*) FROM public.pareja_miembros WHERE pareja_id = p_pareja_id) >= 2 THEN
        RAISE EXCEPTION 'La pareja ya cuenta con sus 2 integrantes.';
    END IF;

    -- Expirar códigos anteriores sin usar de esta pareja
    UPDATE public.invitaciones_pareja
    SET expira_en = now()
    WHERE pareja_id = p_pareja_id
      AND usado = false
      AND expira_en > now();

    v_codigo := private.generar_codigo_unico();

    INSERT INTO public.invitaciones_pareja (pareja_id, creado_por, codigo, expira_en)
    VALUES (p_pareja_id, v_uid, v_codigo, v_expira);

    RETURN jsonb_build_object(
        'pareja_id', p_pareja_id,
        'codigo', v_codigo,
        'expira_en', v_expira
    );
END;
$$;

-- 6.3 Validar y consumir un código efímero para unirse a la pareja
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
        RAISE EXCEPTION 'El código es inválido, ya fue utilizado o expiró.';
    END IF;

    IF v_inv.creado_por = v_uid THEN
        RAISE EXCEPTION 'No podés canjear tu propio código de invitación.';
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

-- 6.4 Previsualizar datos de la pareja antes de confirmar el canje (Doble Check)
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
        RAISE EXCEPTION 'El código no existe, ya fue usado o expiró.';
    END IF;

    IF v_inv.creado_por = v_uid THEN
        RAISE EXCEPTION 'Este código fue generado por vos para tu pareja.';
    END IF;

    RETURN jsonb_build_object(
        'pareja_id', v_inv.pareja_id,
        'pareja_nombre', v_inv.pareja_nombre,
        'creador_nombre', v_inv.creador_nombre,
        'creador_avatar_url', v_inv.creador_avatar_url
    );
END;
$$;

-- 6.5 Expulsar integrante / Abandonar pareja
CREATE OR REPLACE FUNCTION public.desvincular_miembro_pareja(p_pareja_id uuid, p_miembro_id uuid)
RETURNS jsonb
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = ''
AS $$
DECLARE
    v_uid uuid := (SELECT auth.uid());
    v_es_creador boolean;
    v_nuevo_codigo varchar(8);
    v_expira timestamptz := now() + interval '48 hours';
BEGIN
    IF v_uid IS NULL OR NOT private.es_miembro_pareja(p_pareja_id) THEN
        RAISE EXCEPTION 'No tenés permiso sobre esta pareja.';
    END IF;

    -- Solo el creador puede expulsar a otro, o un miembro puede auto-abandonar
    SELECT (rol = 'creador') INTO v_es_creador
    FROM public.pareja_miembros
    WHERE pareja_id = p_pareja_id AND usuario_id = v_uid;

    IF v_uid != p_miembro_id AND NOT COALESCE(v_es_creador, false) THEN
        RAISE EXCEPTION 'Solo quien creó la pareja puede expulsar integrantes.';
    END IF;

    -- Eliminar la membresía del usuario objetivo
    DELETE FROM public.pareja_miembros
    WHERE pareja_id = p_pareja_id AND usuario_id = p_miembro_id;

    -- Expirar invitaciones previas
    UPDATE public.invitaciones_pareja
    SET expira_en = now()
    WHERE pareja_id = p_pareja_id
      AND usado = false
      AND expira_en > now();

    -- Si queda el creador solo, generarle un nuevo código limpio
    IF EXISTS (SELECT 1 FROM public.pareja_miembros WHERE pareja_id = p_pareja_id) THEN
        v_nuevo_codigo := private.generar_codigo_unico();
        INSERT INTO public.invitaciones_pareja (pareja_id, creado_por, codigo, expira_en)
        VALUES (p_pareja_id, v_uid, v_nuevo_codigo, v_expira);

        RETURN jsonb_build_object(
            'desvinculado', true,
            'nuevo_codigo', v_nuevo_codigo,
            'expira_en', v_expira
        );
    END IF;

    RETURN jsonb_build_object('desvinculado', true);
END;
$$;

-- 6.6 Eliminar pareja por completo (Solo Creador)
CREATE OR REPLACE FUNCTION public.eliminar_pareja(p_pareja_id uuid)
RETURNS jsonb
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = ''
AS $$
DECLARE
    v_uid uuid := (SELECT auth.uid());
    v_es_creador boolean;
BEGIN
    IF v_uid IS NULL OR NOT private.es_miembro_pareja(p_pareja_id) THEN
        RAISE EXCEPTION 'No tenés permiso sobre esta pareja.';
    END IF;

    SELECT (rol = 'creador') INTO v_es_creador
    FROM public.pareja_miembros
    WHERE pareja_id = p_pareja_id AND usuario_id = v_uid;

    IF NOT COALESCE(v_es_creador, false) THEN
        RAISE EXCEPTION 'Solo quien creó la pareja puede eliminarla definitivamente.';
    END IF;

    -- Al borrar en parejas, CASCADE elimina pareja_miembros, invitaciones, eventos y recuerdos
    DELETE FROM public.parejas WHERE id = p_pareja_id;

    RETURN jsonb_build_object('eliminado', true);
END;
$$;

REVOKE EXECUTE ON FUNCTION public.crear_pareja_con_codigo(text, date) FROM PUBLIC, anon;
REVOKE EXECUTE ON FUNCTION public.regenerar_codigo_invitacion(uuid) FROM PUBLIC, anon;
REVOKE EXECUTE ON FUNCTION public.unirse_con_codigo(text) FROM PUBLIC, anon;
REVOKE EXECUTE ON FUNCTION public.previsualizar_invitacion(text) FROM PUBLIC, anon;
REVOKE EXECUTE ON FUNCTION public.desvincular_miembro_pareja(uuid, uuid) FROM PUBLIC, anon;
REVOKE EXECUTE ON FUNCTION public.eliminar_pareja(uuid) FROM PUBLIC, anon;

GRANT EXECUTE ON FUNCTION public.crear_pareja_con_codigo(text, date) TO authenticated;
GRANT EXECUTE ON FUNCTION public.regenerar_codigo_invitacion(uuid) TO authenticated;
GRANT EXECUTE ON FUNCTION public.unirse_con_codigo(text) TO authenticated;
GRANT EXECUTE ON FUNCTION public.previsualizar_invitacion(text) TO authenticated;
GRANT EXECUTE ON FUNCTION public.desvincular_miembro_pareja(uuid, uuid) TO authenticated;
GRANT EXECUTE ON FUNCTION public.eliminar_pareja(uuid) TO authenticated;

-- =============================================================================
-- 7. PERMISOS DE TABLA Y POLÍTICAS ROW LEVEL SECURITY (RLS)
-- =============================================================================

GRANT USAGE ON SCHEMA public TO authenticated;
GRANT SELECT, UPDATE ON public.usuarios TO authenticated;
GRANT SELECT, UPDATE ON public.parejas TO authenticated;
GRANT SELECT ON public.pareja_miembros TO authenticated;
GRANT SELECT ON public.invitaciones_pareja TO authenticated;
GRANT SELECT, INSERT, UPDATE, DELETE ON public.eventos TO authenticated;
GRANT SELECT, INSERT, UPDATE, DELETE ON public.evento_fotos TO authenticated;

ALTER TABLE public.usuarios ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.parejas ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.pareja_miembros ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.invitaciones_pareja ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.eventos ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.evento_fotos ENABLE ROW LEVEL SECURITY;

-- 7.1 Políticas de usuarios
DROP POLICY IF EXISTS "usuarios_select_propio_o_pareja" ON public.usuarios;
CREATE POLICY "usuarios_select_propio_o_pareja"
    ON public.usuarios FOR SELECT
    TO authenticated
    USING (
        id = (SELECT auth.uid())
        OR (SELECT private.comparte_pareja_con(id))
    );

DROP POLICY IF EXISTS "usuarios_update_propio" ON public.usuarios;
CREATE POLICY "usuarios_update_propio"
    ON public.usuarios FOR UPDATE
    TO authenticated
    USING (id = (SELECT auth.uid()))
    WITH CHECK (id = (SELECT auth.uid()));

-- 7.2 Políticas de parejas
DROP POLICY IF EXISTS "parejas_select_miembros" ON public.parejas;
CREATE POLICY "parejas_select_miembros"
    ON public.parejas FOR SELECT
    TO authenticated
    USING ((SELECT private.es_miembro_pareja(id)));

DROP POLICY IF EXISTS "parejas_update_miembros" ON public.parejas;
CREATE POLICY "parejas_update_miembros"
    ON public.parejas FOR UPDATE
    TO authenticated
    USING ((SELECT private.es_miembro_pareja(id)))
    WITH CHECK ((SELECT private.es_miembro_pareja(id)));

-- 7.3 Políticas de pareja_miembros (altas solo vía RPC)
DROP POLICY IF EXISTS "pareja_miembros_select" ON public.pareja_miembros;
CREATE POLICY "pareja_miembros_select"
    ON public.pareja_miembros FOR SELECT
    TO authenticated
    USING ((SELECT private.es_miembro_pareja(pareja_id)));

-- 7.4 Políticas de invitaciones_pareja (altas/canjes vía RPC)
DROP POLICY IF EXISTS "invitaciones_select_miembros" ON public.invitaciones_pareja;
CREATE POLICY "invitaciones_select_miembros"
    ON public.invitaciones_pareja FOR SELECT
    TO authenticated
    USING ((SELECT private.es_miembro_pareja(pareja_id)));

-- 7.5 Políticas de eventos
DROP POLICY IF EXISTS "eventos_select_miembros" ON public.eventos;
CREATE POLICY "eventos_select_miembros"
    ON public.eventos FOR SELECT
    TO authenticated
    USING ((SELECT private.es_miembro_pareja(pareja_id)));

DROP POLICY IF EXISTS "eventos_insert_miembros" ON public.eventos;
CREATE POLICY "eventos_insert_miembros"
    ON public.eventos FOR INSERT
    TO authenticated
    WITH CHECK (
        creado_por = (SELECT auth.uid())
        AND (SELECT private.es_miembro_pareja(pareja_id))
    );

DROP POLICY IF EXISTS "eventos_update_miembros" ON public.eventos;
CREATE POLICY "eventos_update_miembros"
    ON public.eventos FOR UPDATE
    TO authenticated
    USING ((SELECT private.es_miembro_pareja(pareja_id)))
    WITH CHECK ((SELECT private.es_miembro_pareja(pareja_id)));

DROP POLICY IF EXISTS "eventos_delete_miembros" ON public.eventos;
CREATE POLICY "eventos_delete_miembros"
    ON public.eventos FOR DELETE
    TO authenticated
    USING ((SELECT private.es_miembro_pareja(pareja_id)));

-- 7.6 Políticas de evento_fotos
DROP POLICY IF EXISTS "evento_fotos_select_miembros" ON public.evento_fotos;
CREATE POLICY "evento_fotos_select_miembros"
    ON public.evento_fotos FOR SELECT
    TO authenticated
    USING (
        EXISTS (
            SELECT 1
            FROM public.eventos e
            WHERE e.id = evento_fotos.evento_id
              AND (SELECT private.es_miembro_pareja(e.pareja_id))
        )
    );

DROP POLICY IF EXISTS "evento_fotos_insert_miembros" ON public.evento_fotos;
CREATE POLICY "evento_fotos_insert_miembros"
    ON public.evento_fotos FOR INSERT
    TO authenticated
    WITH CHECK (
        subido_por = (SELECT auth.uid())
        AND EXISTS (
            SELECT 1
            FROM public.eventos e
            WHERE e.id = evento_fotos.evento_id
              AND (SELECT private.es_miembro_pareja(e.pareja_id))
        )
    );

DROP POLICY IF EXISTS "evento_fotos_delete_miembros" ON public.evento_fotos;
CREATE POLICY "evento_fotos_delete_miembros"
    ON public.evento_fotos FOR DELETE
    TO authenticated
    USING (
        EXISTS (
            SELECT 1
            FROM public.eventos e
            WHERE e.id = evento_fotos.evento_id
              AND (SELECT private.es_miembro_pareja(e.pareja_id))
        )
    );

-- =============================================================================
-- 8. SUPABASE STORAGE: Bucket 'eventos-media' y Políticas
-- Estructura de rutas esperada: {pareja_id}/{nombre_archivo}.jpg
-- =============================================================================

INSERT INTO storage.buckets (id, name, public, file_size_limit, allowed_mime_types)
VALUES (
    'eventos-media',
    'eventos-media',
    true,
    5242880, -- 5 MB por imagen
    ARRAY['image/jpeg', 'image/png', 'image/webp']
)
ON CONFLICT (id) DO UPDATE
SET
    public = EXCLUDED.public,
    file_size_limit = EXCLUDED.file_size_limit,
    allowed_mime_types = EXCLUDED.allowed_mime_types;

DROP POLICY IF EXISTS "eventos_media_select_publico" ON storage.objects;
CREATE POLICY "eventos_media_select_publico"
    ON storage.objects FOR SELECT
    TO public
    USING (bucket_id = 'eventos-media');

DROP POLICY IF EXISTS "eventos_media_insert_pareja" ON storage.objects;
CREATE POLICY "eventos_media_insert_pareja"
    ON storage.objects FOR INSERT
    TO authenticated
    WITH CHECK (
        bucket_id = 'eventos-media'
        AND (storage.foldername(name))[1] ~* '^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$'
        AND (SELECT private.es_miembro_pareja(((storage.foldername(name))[1])::uuid))
    );

DROP POLICY IF EXISTS "eventos_media_update_pareja" ON storage.objects;
CREATE POLICY "eventos_media_update_pareja"
    ON storage.objects FOR UPDATE
    TO authenticated
    USING (
        bucket_id = 'eventos-media'
        AND (storage.foldername(name))[1] ~* '^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$'
        AND (SELECT private.es_miembro_pareja(((storage.foldername(name))[1])::uuid))
    )
    WITH CHECK (
        bucket_id = 'eventos-media'
        AND (storage.foldername(name))[1] ~* '^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$'
        AND (SELECT private.es_miembro_pareja(((storage.foldername(name))[1])::uuid))
    );

DROP POLICY IF EXISTS "eventos_media_delete_pareja" ON storage.objects;
CREATE POLICY "eventos_media_delete_pareja"
    ON storage.objects FOR DELETE
    TO authenticated
    USING (
        bucket_id = 'eventos-media'
        AND (storage.foldername(name))[1] ~* '^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$'
        AND (SELECT private.es_miembro_pareja(((storage.foldername(name))[1])::uuid))
    );

-- =============================================================================
-- 9. PUBLICACIÓN REALTIME
-- =============================================================================

DO $$
BEGIN
    IF EXISTS (SELECT 1 FROM pg_publication WHERE pubname = 'supabase_realtime') THEN
        IF NOT EXISTS (
            SELECT 1 FROM pg_publication_tables
            WHERE pubname = 'supabase_realtime' AND schemaname = 'public' AND tablename = 'eventos'
        ) THEN
            ALTER PUBLICATION supabase_realtime ADD TABLE public.eventos;
        END IF;

        IF NOT EXISTS (
            SELECT 1 FROM pg_publication_tables
            WHERE pubname = 'supabase_realtime' AND schemaname = 'public' AND tablename = 'pareja_miembros'
        ) THEN
            ALTER PUBLICATION supabase_realtime ADD TABLE public.pareja_miembros;
        END IF;
    END IF;
END;
$$;

COMMIT;

