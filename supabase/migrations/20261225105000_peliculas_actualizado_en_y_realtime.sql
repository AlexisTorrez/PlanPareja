-- =============================================================================
-- Migración: Trigger actualizado_en en peliculas + Realtime para peliculas
-- =============================================================================

BEGIN;

DROP TRIGGER IF EXISTS tr_peliculas_actualizado_en ON public.peliculas;
CREATE TRIGGER tr_peliculas_actualizado_en
    BEFORE UPDATE ON public.peliculas
    FOR EACH ROW
    EXECUTE FUNCTION public.set_actualizado_en();

DO $$
BEGIN
    IF EXISTS (SELECT 1 FROM pg_publication WHERE pubname = 'supabase_realtime') THEN
        IF NOT EXISTS (
            SELECT 1 FROM pg_publication_tables
            WHERE pubname = 'supabase_realtime' AND schemaname = 'public' AND tablename = 'peliculas'
        ) THEN
            ALTER PUBLICATION supabase_realtime ADD TABLE public.peliculas;
        END IF;
    END IF;
END;
$$;

COMMIT;
