-- =============================================================================
-- Migración: Eliminar política UPDATE en Storage 'eventos-media' (fotos inmutables)
-- =============================================================================

BEGIN;

DROP POLICY IF EXISTS "eventos_media_update_pareja" ON storage.objects;

COMMIT;
