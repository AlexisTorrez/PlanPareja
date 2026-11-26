package com.planpareja.app.core.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayInputStream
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

            val orientacion = runCatching {
                ExifInterface(ByteArrayInputStream(bytesOriginales))
                    .getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)
            }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)

            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(bytesOriginales, 0, bytesOriginales.size, bounds)

            var sampleSize = 1
            while (max(bounds.outWidth, bounds.outHeight) / sampleSize > ladoMaximoPx * 2) {
                sampleSize *= 2
            }

            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            val bitmapDecodificado = BitmapFactory.decodeByteArray(bytesOriginales, 0, bytesOriginales.size, decodeOpts)
                ?: return@withContext null

            val bitmapOrientado = aplicarOrientacionExif(bitmapDecodificado, orientacion)
            if (bitmapOrientado !== bitmapDecodificado) {
                bitmapDecodificado.recycle()
            }

            val ladoMayor = max(bitmapOrientado.width, bitmapOrientado.height)
            val bitmapFinal = if (ladoMayor > ladoMaximoPx) {
                val escala = ladoMaximoPx.toFloat() / ladoMayor.toFloat()
                val nuevoAncho = (bitmapOrientado.width * escala).roundToInt().coerceAtLeast(1)
                val nuevoAlto = (bitmapOrientado.height * escala).roundToInt().coerceAtLeast(1)
                Bitmap.createScaledBitmap(bitmapOrientado, nuevoAncho, nuevoAlto, true).also {
                    if (it !== bitmapOrientado) bitmapOrientado.recycle()
                }
            } else {
                bitmapOrientado
            }

            try {
                ByteArrayOutputStream().use { output ->
                    bitmapFinal.compress(Bitmap.CompressFormat.JPEG, calidadJpeg, output)
                    output.toByteArray()
                }
            } finally {
                bitmapFinal.recycle()
            }
        }.getOrNull()
    }

    private fun aplicarOrientacionExif(bitmap: Bitmap, orientacion: Int): Bitmap {
        val matrix = Matrix()
        when (orientacion) {
            ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
            ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
            ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.postScale(-1f, 1f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.postScale(1f, -1f)
            ExifInterface.ORIENTATION_TRANSPOSE -> {
                matrix.postRotate(90f)
                matrix.postScale(-1f, 1f)
            }
            ExifInterface.ORIENTATION_TRANSVERSE -> {
                matrix.postRotate(270f)
                matrix.postScale(-1f, 1f)
            }
            else -> return bitmap
        }
        return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
    }
}

