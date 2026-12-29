package com.planpareja.app.data.remote

import com.planpareja.app.core.util.ImageValidator
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.storage.storage
import kotlin.time.Duration.Companion.hours

/**
 * Encapsula las operaciones sobre el bucket privado `eventos-media` en Supabase Storage,
 * incluyendo validación de imágenes por magic bytes y resolución de Signed URLs.
 */
class StorageMediaDataSource(
    private val client: SupabaseClient?
) {

    fun extraerRutaStorage(valor: String?): String? {
        val limpio = valor?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        val marcadores = listOf(
            "/storage/v1/object/public/eventos-media/",
            "/storage/v1/object/sign/eventos-media/"
        )
        for (marcador in marcadores) {
            val idx = limpio.indexOf(marcador)
            if (idx >= 0) {
                return limpio.substring(idx + marcador.length).substringBefore("?")
            }
        }
        return if (limpio.startsWith("http://", true) || limpio.startsWith("https://", true)) null else limpio
    }

    suspend fun subirImagenEventosMedia(
        supabase: SupabaseClient,
        ruta: String,
        bytes: ByteArray
    ) {
        ImageValidator.validarImagen(bytes)
        supabase.storage.from(BUCKET_EVENTOS_MEDIA).upload(path = ruta, data = bytes) {
            upsert = false
        }
    }

    suspend fun eliminarImagenesStorage(
        supabase: SupabaseClient,
        rutas: List<String?>
    ) {
        val limpias = rutas.mapNotNull { extraerRutaStorage(it) }.distinct()
        if (limpias.isEmpty()) return
        runCatching {
            supabase.storage.from(BUCKET_EVENTOS_MEDIA).delete(limpias)
        }
    }

    suspend fun eliminarCarpetaPareja(
        supabase: SupabaseClient,
        parejaId: String
    ) {
        runCatching {
            val archivos = supabase.storage.from(BUCKET_EVENTOS_MEDIA).list(prefix = parejaId)
                .mapNotNull { item -> item.name.takeIf { it.isNotBlank() }?.let { "$parejaId/$it" } }
            eliminarImagenesStorage(supabase, archivos)
        }
    }

    suspend fun resolverUrlImagenPrivada(valor: String?): String? {
        if (valor.isNullOrBlank()) return null
        val ruta = extraerRutaStorage(valor) ?: return valor
        return runCatching {
            client?.storage?.from(BUCKET_EVENTOS_MEDIA)?.createSignedUrl(path = ruta, expiresIn = 1.hours)
        }.getOrNull()
    }

    companion object {
        const val BUCKET_EVENTOS_MEDIA = "eventos-media"
    }
}
