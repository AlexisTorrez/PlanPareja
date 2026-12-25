package com.planpareja.app.core.util

import android.util.Log
import com.planpareja.app.BuildConfig
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException

object ErrorMapper {

    private val marcadoresTecnicos = listOf(
        "http://",
        "https://",
        "supabase",
        "postgres",
        "postgrest",
        "pgrst",
        "sql",
        "constraint",
        "relation ",
        "column ",
        "schema ",
        "jwt",
        "ktor",
        "serialization",
        "exception",
        "socket",
        "timeout",
        "unable to resolve"
    )

    fun registrarSiDebug(tag: String, err: Throwable) {
        if (BuildConfig.DEBUG) {
            runCatching { Log.e(tag, err.message ?: err::class.simpleName.orEmpty(), err) }
        }
    }

    fun mensajeAmigable(err: Throwable, fallback: String): String {
        if (err is UnknownHostException || err is ConnectException || err is SocketTimeoutException) {
            return "Sin conexión o tiempo de espera agotado. Intentá de nuevo."
        }

        val raw = err.message?.trim().orEmpty()
        val lower = raw.lowercase()

        if (lower.contains("unable to resolve host") ||
            lower.contains("failed to connect") ||
            lower.contains("timeout")
        ) {
            return "Sin conexión o tiempo de espera agotado. Intentá de nuevo."
        }

        if (lower.contains("jwt") ||
            lower.contains("unauthorized") ||
            lower.contains("invalid refresh token")
        ) {
            return "Tu sesión venció. Volvé a iniciar sesión."
        }

        val esValidacionDominio = err is IllegalArgumentException || err is IllegalStateException
        val contieneDetalleTecnico = marcadoresTecnicos.any { lower.contains(it) }
        if (esValidacionDominio && raw.isNotEmpty() && !contieneDetalleTecnico) {
            return raw
        }

        return fallback
    }
}
