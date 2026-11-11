-- =============================================================================
-- PlanPareja - Script para REINICIAR / LIMPIAR la Base de Datos en Supabase
-- Copiá y pegá este código en el "SQL Editor" de tu panel de Supabase y dale a RUN.
-- =============================================================================

BEGIN;

-- 1. Eliminar el trigger del sistema en auth.users
DROP TRIGGER IF EXISTS on_auth_user_created ON auth.users;

-- 2. Eliminar todas las tablas de PlanPareja (con CASCADE borra índices y políticas RLS)
DROP TABLE IF EXISTS public.evento_fotos CASCADE;
DROP TABLE IF EXISTS public.eventos CASCADE;
DROP TABLE IF EXISTS public.invitaciones_pareja CASCADE;
DROP TABLE IF EXISTS public.pareja_miembros CASCADE;
DROP TABLE IF EXISTS public.parejas CASCADE;
DROP TABLE IF EXISTS public.usuarios CASCADE;

-- 3. Eliminar funciones RPC y triggers del esquema public
DROP FUNCTION IF EXISTS public.handle_new_auth_user() CASCADE;
DROP FUNCTION IF EXISTS public.check_limite_pareja() CASCADE;
DROP FUNCTION IF EXISTS public.set_actualizado_en() CASCADE;
DROP FUNCTION IF EXISTS public.crear_pareja_con_codigo(text, date) CASCADE;
DROP FUNCTION IF EXISTS public.regenerar_codigo_invitacion() CASCADE;
DROP FUNCTION IF EXISTS public.unirse_con_codigo(varchar) CASCADE;
DROP FUNCTION IF EXISTS public.previsualizar_invitacion(varchar) CASCADE;
DROP FUNCTION IF EXISTS public.desvincular_miembro_pareja(uuid) CASCADE;
DROP FUNCTION IF EXISTS public.eliminar_pareja() CASCADE;

-- 4. Eliminar políticas de storage previas (sin tocar los archivos directos de storage)
DROP POLICY IF EXISTS "eventos_media_select_publico" ON storage.objects;
DROP POLICY IF EXISTS "eventos_media_insert_pareja" ON storage.objects;
DROP POLICY IF EXISTS "eventos_media_update_pareja" ON storage.objects;
DROP POLICY IF EXISTS "eventos_media_delete_pareja" ON storage.objects;

-- 5. Eliminar esquema privado y sus funciones auxiliares
DROP SCHEMA IF EXISTS private CASCADE;

COMMIT;
