package com.planpareja.app.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import coil3.request.ImageRequest
import coil3.request.crossfade

private fun extraerClaveEstable(url: String): String {
    val sinQuery = url.substringBefore("?")
    return if (sinQuery.startsWith("http", ignoreCase = true)) {
        sinQuery.substringAfter("/storage/v1/object/", sinQuery)
    } else {
        sinQuery
    }
}

/**
 * Construye un ImageRequest optimizado para imágenes inmutables (recuerdos, pelis, avatares):
 * - Decodifica al tamaño máximo necesario para ahorrar RAM.
 * - Usa la ruta sin `?token=` como cacheKey para reutilizar caché de disco aunque cambie el Signed URL.
 */
@Composable
fun rememberImmutableImageRequest(
    url: String,
    maxSizePx: Int = 640
): ImageRequest {
    val context = LocalContext.current
    return remember(url, maxSizePx) {
        val claveEstable = "inm_${extraerClaveEstable(url)}_${maxSizePx}"
        ImageRequest.Builder(context)
            .data(url)
            .size(maxSizePx)
            .memoryCacheKey(claveEstable)
            .diskCacheKey(claveEstable)
            .crossfade(true)
            .build()
    }
}

/**
 * Construye un ImageRequest para imágenes mutables (dibujitos del widget que sobrescriben el mismo archivo):
 * - Incluye `versionKey` (timestamp de actualización) para invalidar caché apenas llega un dibujo nuevo.
 */
@Composable
fun rememberMutableImageRequest(
    url: String,
    versionKey: String?,
    maxSizePx: Int = 540
): ImageRequest {
    val context = LocalContext.current
    return remember(url, versionKey, maxSizePx) {
        val claveVersionada = "mut_${extraerClaveEstable(url)}_${versionKey.orEmpty()}_${maxSizePx}"
        ImageRequest.Builder(context)
            .data(url)
            .size(maxSizePx)
            .memoryCacheKey(claveVersionada)
            .diskCacheKey(claveVersionada)
            .crossfade(true)
            .build()
    }
}
