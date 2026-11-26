package com.planpareja.app.core.util

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast

object IntentUtils {

    fun abrirEnGoogleMaps(context: Context, ubicacion: String?) {
        val query = ubicacion?.trim().orEmpty()
        if (query.isEmpty()) {
            Toast.makeText(context, "Esta salidita no tiene ubicación cargada", Toast.LENGTH_SHORT).show()
            return
        }

        val geoUri = Uri.parse("geo:0,0?q=${Uri.encode(query)}")
        val mapIntent = Intent(Intent.ACTION_VIEW, geoUri).apply {
            setPackage("com.google.android.apps.maps")
        }

        try {
            context.startActivity(mapIntent)
        } catch (_: ActivityNotFoundException) {
            val webUri = Uri.parse("https://www.google.com/maps/search/?api=1&query=${Uri.encode(query)}")
            runCatching {
                context.startActivity(Intent(Intent.ACTION_VIEW, webUri))
            }.onFailure {
                Toast.makeText(context, "No se pudo abrir el mapa", Toast.LENGTH_SHORT).show()
            }
        }
    }

    fun abrirLinkPublicacion(context: Context, rawUrl: String?) {
        val limpio = rawUrl?.trim().orEmpty()
        if (limpio.isEmpty()) {
            Toast.makeText(context, "No hay link cargado para este plan", Toast.LENGTH_SHORT).show()
            return
        }

        val urlNormalizada = when {
            limpio.startsWith("https://", ignoreCase = true) -> limpio
            limpio.startsWith("http://", ignoreCase = true) -> "https://" + limpio.substring(7)
            else -> "https://$limpio"
        }

        val uri = Uri.parse(urlNormalizada)
        if (!uri.scheme.equals("https", ignoreCase = true) || uri.host.isNullOrBlank()) {
            Toast.makeText(context, "El enlace no es válido", Toast.LENGTH_SHORT).show()
            return
        }

        runCatching {
            context.startActivity(Intent(Intent.ACTION_VIEW, uri))
        }.onFailure {
            Toast.makeText(context, "No se pudo abrir el enlace", Toast.LENGTH_SHORT).show()
        }
    }

    fun compartirCodigoPareja(context: Context, codigo: String, nombrePareja: String) {
        val mensaje = "¡Sumate a nuestro espacio \"$nombrePareja\" en PlanPareja! " +
            "Ingresá este código de invitación: $codigo"
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, mensaje)
        }
        runCatching {
            context.startActivity(Intent.createChooser(sendIntent, "Compartir código de pareja"))
        }.onFailure {
            Toast.makeText(context, "No se encontró una app para compartir", Toast.LENGTH_SHORT).show()
        }
    }
}

