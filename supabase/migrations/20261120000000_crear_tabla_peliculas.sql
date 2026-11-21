-- =============================================================================
-- Migración: Tabla de Películas (Watchlist y Reseñas Compartidas)
-- =============================================================================

CREATE TABLE IF NOT EXISTS public.peliculas (
    id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    pareja_id uuid NOT NULL REFERENCES public.parejas(id) ON DELETE CASCADE,
    creado_por uuid NOT NULL REFERENCES public.usuarios(id) ON DELETE CASCADE,
    titulo text NOT NULL,
    sinopsis text,
    foto_portada_url text,
    es_vista boolean NOT NULL DEFAULT false,
    puntuacion smallint,
    comentario_resena text,
    fecha_vista date,
    creado_en timestamptz NOT NULL DEFAULT now(),
    actualizado_en timestamptz NOT NULL DEFAULT now(),
    CONSTRAINT peliculas_puntuacion_valida CHECK (
        puntuacion IS NULL OR (puntuacion BETWEEN 1 AND 5)
    )
);

CREATE INDEX IF NOT EXISTS idx_peliculas_pareja_es_vista ON public.peliculas (pareja_id, es_vista);
CREATE INDEX IF NOT EXISTS idx_peliculas_fecha_vista ON public.peliculas (pareja_id, fecha_vista DESC);

GRANT SELECT, INSERT, UPDATE, DELETE ON public.peliculas TO authenticated;

ALTER TABLE public.peliculas ENABLE ROW LEVEL SECURITY;

DROP POLICY IF EXISTS "peliculas_select_miembros" ON public.peliculas;
CREATE POLICY "peliculas_select_miembros"
    ON public.peliculas FOR SELECT
    TO authenticated
    USING ((SELECT private.es_miembro_pareja(pareja_id)));

DROP POLICY IF EXISTS "peliculas_insert_miembros" ON public.peliculas;
CREATE POLICY "peliculas_insert_miembros"
    ON public.peliculas FOR INSERT
    TO authenticated
    WITH CHECK (
        creado_por = auth.uid()
        AND (SELECT private.es_miembro_pareja(pareja_id))
    );

DROP POLICY IF EXISTS "peliculas_update_miembros" ON public.peliculas;
CREATE POLICY "peliculas_update_miembros"
    ON public.peliculas FOR UPDATE
    TO authenticated
    USING ((SELECT private.es_miembro_pareja(pareja_id)))
    WITH CHECK ((SELECT private.es_miembro_pareja(pareja_id)));

DROP POLICY IF EXISTS "peliculas_delete_miembros" ON public.peliculas;
CREATE POLICY "peliculas_delete_miembros"
    ON public.peliculas FOR DELETE
    TO authenticated
    USING ((SELECT private.es_miembro_pareja(pareja_id)));

