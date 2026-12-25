-- =============================================================================
-- Migración: Habilitar Realtime para la tabla public.evento_fotos
-- =============================================================================

BEGIN;

DO $$
BEGIN
    IF EXISTS (SELECT 1 FROM pg_publication WHERE pubname = 'supabase_realtime') THEN
        IF NOT EXISTS (
            SELECT 1 FROM pg_publication_tables
            WHERE pubname = 'supabase_realtime' AND schemaname = 'public' AND tablename = 'evento_fotos'
        ) THEN
            ALTER PUBLICATION supabase_realtime ADD TABLE public.evento_fotos;
        END IF;
    END IF;
END;
$$;

COMMIT;
