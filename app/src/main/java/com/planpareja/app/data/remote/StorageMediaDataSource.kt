package com.planpareja.app.data.remote

import com.planpareja.app.core.util.ImageValidator
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.storage.storage
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import java.util.concurrent.ConcurrentHashMap
import kotlin.time.Duration.Companion.hours

/**
 * Encapsula las operaciones sobre el bucket privado `eventos-media` en Supabase Storage,
 * incluyendo validación de imágenes por magic bytes y resolución paralela con caché de Signed URLs.
 */
class StorageMediaDataSource(
    private val client: SupabaseClient?
) {
    private data class CachedSignedUrl(
        val url: String,
        val expiresAtMillis: Long
    )

    private val signedUrlCache = ConcurrentHashMap<String, CachedSignedUrl>()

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

    suspend fun subirDibujoUpsert(
        supabase: SupabaseClient,
        ruta: String,
        bytes: ByteArray
    ) {
        ImageValidator.validarImagen(bytes)
        supabase.storage.from(BUCKET_EVENTOS_MEDIA).upload(path = ruta, data = bytes) {
            upsert = true
        }
        signedUrlCache.remove(ruta)
    }

    suspend fun eliminarImagenesStorage(
        supabase: SupabaseClient,
        rutas: List<String?>
    ) {
        val limpias = rutas.mapNotNull { extraerRutaStorage(it) }.distinct()
        if (limpias.isEmpty()) return
        limpias.forEach { signedUrlCache.remove(it) }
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

    fun invalidarCacheRutas(rutas: List<String?>) {
        rutas.mapNotNull { extraerRutaStorage(it) }.forEach { signedUrlCache.remove(it) }
    }

    suspend fun resolverUrlImagenPrivada(valor: String?): String? {
        if (valor.isNullOrBlank()) return null
        val ruta = extraerRutaStorage(valor) ?: return valor
        val ahora = System.currentTimeMillis()
        signedUrlCache[ruta]?.takeIf { it.expiresAtMillis > ahora }?.let { return it.url }

        val url = runCatching {
            client?.storage?.from(BUCKET_EVENTOS_MEDIA)?.createSignedUrl(path = ruta, expiresIn = 1.hours)
        }.getOrNull()
        if (url != null) {
            signedUrlCache[ruta] = CachedSignedUrl(url, ahora + CACHE_TTL_MS)
        }
        return url
    }

    /**
     * Resuelve múltiples rutas de Storage en paralelo reutilizando la caché en memoria
     * para evitar N+1 requests secuenciales al cargar listas o recibir eventos Realtime.
     */
    suspend fun resolverUrlsImagenesPrivadas(valores: List<String?>): Map<String, String> {
        val rutasUnicas = valores.mapNotNull { v ->
            if (v.isNullOrBlank()) null else extraerRutaStorage(v)
        }.distinct()
        if (rutasUnicas.isEmpty()) return emptyMap()

        val ahora = System.currentTimeMillis()
        val resultado = HashMap<String, String>(rutasUnicas.size)
        val faltantes = ArrayList<String>()

        for (ruta in rutasUnicas) {
            val cached = signedUrlCache[ruta]
            if (cached != null && cached.expiresAtMillis > ahora) {
                resultado[ruta] = cached.url
            } else {
                faltantes.add(ruta)
            }
        }

        if (faltantes.isNotEmpty() && client != null) {
            val resueltas = coroutineScope {
                faltantes.map { ruta ->
                    async {
                        val url = runCatching {
                            client.storage.from(BUCKET_EVENTOS_MEDIA)
                                .createSignedUrl(path = ruta, expiresIn = 1.hours)
                        }.getOrNull()
                        ruta to url
                    }
                }.awaitAll()
            }
            val expira = System.currentTimeMillis() + CACHE_TTL_MS
            for ((ruta, url) in resueltas) {
                if (url != null) {
                    signedUrlCache[ruta] = CachedSignedUrl(url, expira)
                    resultado[ruta] = url
                }
            }
        }

        return resultado
    }

    companion object {
        const val BUCKET_EVENTOS_MEDIA = "eventos-media"
        private const val CACHE_TTL_MS = 50 * 60 * 1000L // 50 min (URLs expiran en 60 min)
    }
}
