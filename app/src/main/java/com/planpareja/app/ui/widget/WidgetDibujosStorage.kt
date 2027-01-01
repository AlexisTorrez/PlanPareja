package com.planpareja.app.ui.widget

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.glance.appwidget.updateAll
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import com.planpareja.app.BuildConfig
import java.io.ByteArrayOutputStream
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

/**
 * Administra el almacenamiento local de los últimos dibujos para el Widget Glance 4x2,
 * asegurando un tamaño seguro (< 540x360 px) para evitar TransactionTooLargeException en RemoteViews.
 */
object WidgetDibujosStorage {

    private const val DIR_DIBUJOS = "dibujos_widget"
    private const val FILE_PROPIO = "dibujo_propio.webp"
    private const val FILE_PAREJA = "dibujo_pareja.webp"
    private const val PREFS_NAME = "planpareja_widget_dibujos"
    private const val KEY_AUTOR_PAREJA = "autor_pareja_nombre"
    private const val MAX_WIDTH = 540
    private const val MAX_HEIGHT = 360
    private const val MAX_DOWNLOAD_BYTES = 2 * 1024 * 1024 // 2 MB máximo para descarga segura del widget

    private fun carpeta(context: Context): File =
        File(context.applicationContext.filesDir, DIR_DIBUJOS).apply {
            if (!exists()) mkdirs()
        }

    fun archivoPropio(context: Context): File = File(carpeta(context), FILE_PROPIO)
    fun archivoPareja(context: Context): File = File(carpeta(context), FILE_PAREJA)

    fun obtenerNombrePareja(context: Context): String? =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_AUTOR_PAREJA, null)

    fun guardarNombrePareja(context: Context, nombre: String?) {
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_AUTOR_PAREJA, nombre)
            .apply()
    }

    fun cargarBitmapSeguro(file: File): Bitmap? {
        if (!file.exists() || file.length() == 0L) return null
        val raw = runCatching { BitmapFactory.decodeFile(file.absolutePath) }.getOrNull() ?: return null
        if (raw.width <= MAX_WIDTH && raw.height <= MAX_HEIGHT) return raw
        val ratio = minOf(MAX_WIDTH.toFloat() / raw.width, MAX_HEIGHT.toFloat() / raw.height)
        val w = (raw.width * ratio).toInt().coerceAtLeast(1)
        val h = (raw.height * ratio).toInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(raw, w, h, true).also {
            if (it !== raw) raw.recycle()
        }
    }

    suspend fun guardarBytesPropioYActualizarWidget(context: Context, bytes: ByteArray) {
        withContext(Dispatchers.IO) {
            val reducido = reducirParaWidget(bytes)
            archivoPropio(context).writeBytes(reducido)
        }
        runCatching { DibujosGlanceWidget().updateAll(context.applicationContext) }
    }

    suspend fun guardarBytesParejaYActualizarWidget(
        context: Context,
        bytes: ByteArray,
        nombreAutor: String?
    ) {
        withContext(Dispatchers.IO) {
            val reducido = reducirParaWidget(bytes)
            archivoPareja(context).writeBytes(reducido)
            if (!nombreAutor.isNullOrBlank()) {
                guardarNombrePareja(context, nombreAutor)
            }
        }
        runCatching { DibujosGlanceWidget().updateAll(context.applicationContext) }
    }

    suspend fun descargarYGuardarDesdeUrl(
        context: Context,
        signedUrl: String,
        esPropio: Boolean,
        nombreAutor: String? = null
    ) {
        if (!esUrlSupabaseSegura(signedUrl)) return
        val bytes = withContext(Dispatchers.IO) {
            runCatching {
                val conn = (URL(signedUrl).openConnection() as HttpURLConnection).apply {
                    connectTimeout = 8000
                    readTimeout = 8000
                    requestMethod = "GET"
                    instanceFollowRedirects = false
                }
                try {
                    if (conn.responseCode !in 200..299) return@runCatching null
                    conn.inputStream.use { input ->
                        val buffer = ByteArray(8192)
                        val out = ByteArrayOutputStream()
                        var total = 0
                        while (true) {
                            val read = input.read(buffer)
                            if (read == -1) break
                            total += read
                            if (total > MAX_DOWNLOAD_BYTES) return@runCatching null
                            out.write(buffer, 0, read)
                        }
                        out.toByteArray()
                    }
                } finally {
                    conn.disconnect()
                }
            }.getOrNull()
        } ?: return

        if (esPropio) {
            guardarBytesPropioYActualizarWidget(context, bytes)
        } else {
            guardarBytesParejaYActualizarWidget(context, bytes, nombreAutor)
        }
    }

    private fun esUrlSupabaseSegura(rawUrl: String): Boolean {
        val trimmed = rawUrl.trim()
        if (trimmed.isEmpty()) return false
        val parsed = runCatching { URL(trimmed) }.getOrNull() ?: return false
        if (!parsed.protocol.equals("https", ignoreCase = true)) return false
        val supabaseBase = BuildConfig.SUPABASE_URL.trim()
        if (supabaseBase.isNotEmpty()) {
            val expectedHost = runCatching { URL(supabaseBase).host }.getOrNull() ?: return false
            if (!parsed.host.equals(expectedHost, ignoreCase = true)) return false
        }
        return true
    }

    suspend fun limpiarTodoYActualizarWidget(context: Context) {
        withContext(Dispatchers.IO) {
            runCatching { archivoPropio(context).delete() }
            runCatching { archivoPareja(context).delete() }
            guardarNombrePareja(context, null)
        }
        runCatching { DibujosGlanceWidget().updateAll(context.applicationContext) }
    }

    private fun reducirParaWidget(bytes: ByteArray): ByteArray {
        val decoded = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return bytes
        val ratio = minOf(MAX_WIDTH.toFloat() / decoded.width, MAX_HEIGHT.toFloat() / decoded.height, 1f)
        val target = if (ratio < 1f) {
            Bitmap.createScaledBitmap(
                decoded,
                (decoded.width * ratio).toInt().coerceAtLeast(1),
                (decoded.height * ratio).toInt().coerceAtLeast(1),
                true
            )
        } else {
            decoded
        }
        val out = ByteArrayOutputStream()
        @Suppress("DEPRECATION")
        target.compress(Bitmap.CompressFormat.WEBP, 82, out)
        if (target !== decoded) target.recycle()
        decoded.recycle()
        return out.toByteArray()
    }
}
