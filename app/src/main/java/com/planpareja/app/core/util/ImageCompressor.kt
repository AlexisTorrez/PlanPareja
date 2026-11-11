package com.planpareja.app.core.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import kotlin.math.max
import kotlin.math.roundToInt

object ImageCompressor {

    suspend fun comprimirDesdeUri(
        context: Context,
        uri: Uri,
        ladoMaximoPx: Int = 1280,
        calidadJpeg: Int = 82
    ): ByteArray? = withContext(Dispatchers.IO) {
        runCatching {
            val bytesOriginales = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                ?: return@withContext null

            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(bytesOriginales, 0, bytesOriginales.size, bounds)

            var sampleSize = 1
            while (max(bounds.outWidth, bounds.outHeight) / sampleSize > ladoMaximoPx * 2) {
                sampleSize *= 2
            }

            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            val bitmap = BitmapFactory.decodeByteArray(bytesOriginales, 0, bytesOriginales.size, decodeOpts)
                ?: return@withContext null

            val ladoMayor = max(bitmap.width, bitmap.height)
            val bitmapFinal = if (ladoMayor > ladoMaximoPx) {
                val escala = ladoMaximoPx.toFloat() / ladoMayor.toFloat()
                val nuevoAncho = (bitmap.width * escala).roundToInt().coerceAtLeast(1)
                val nuevoAlto = (bitmap.height * escala).roundToInt().coerceAtLeast(1)
                Bitmap.createScaledBitmap(bitmap, nuevoAncho, nuevoAlto, true)
            } else {
                bitmap
            }

            ByteArrayOutputStream().use { output ->
                bitmapFinal.compress(Bitmap.CompressFormat.JPEG, calidadJpeg, output)
                output.toByteArray()
            }
        }.getOrNull()
    }
}

