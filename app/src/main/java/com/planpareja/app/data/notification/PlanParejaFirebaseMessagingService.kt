package com.planpareja.app.data.notification

import android.app.PendingIntent
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import com.planpareja.app.MainActivity
import com.planpareja.app.PlanParejaApplication
import com.planpareja.app.R
import com.planpareja.app.domain.repository.AuthRepository
import com.planpareja.app.ui.widget.DibujosGlanceWidget
import com.planpareja.app.ui.widget.WidgetDibujosStorage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeoutOrNull
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject

class PlanParejaFirebaseMessagingService : FirebaseMessagingService(), KoinComponent {

    private val authRepository: AuthRepository by inject()
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onDestroy() {
        super.onDestroy()
        serviceScope.cancel()
    }

    override fun onNewToken(token: String) {
        super.onNewToken(token)
        serviceScope.launch {
            authRepository.actualizarFcmToken(token)
        }
    }

    override fun onMessageReceived(remoteMessage: RemoteMessage) {
        super.onMessageReceived(remoteMessage)

        val tipo = remoteMessage.data["tipo"]
        val remitente = remoteMessage.data["remitente"]
            ?.takeIf { it.isNotBlank() }
            ?: remoteMessage.data["nombre_remitente"]?.takeIf { it.isNotBlank() }

        if (tipo == "dibujo") {
            val signedUrl = remoteMessage.data["signed_url"].orEmpty()
            if (signedUrl.isNotBlank()) {
                // Esperar la descarga y actualización del widget dentro de la ventana WakeLock de FCM
                // para evitar que Android congele el proceso antes de reflejar el nuevo dibujo.
                runBlocking(Dispatchers.IO) {
                    withTimeoutOrNull(8_000L) {
                        WidgetDibujosStorage.descargarYGuardarDesdeUrl(
                            context = applicationContext,
                            signedUrl = signedUrl,
                            esPropio = false,
                            nombreAutor = remitente
                        )
                    }
                }
            }
            val tituloDibujo = "Nuevo dibujito 🎨"
            val cuerpoDibujo = if (remitente != null) {
                "¡$remitente te envió un dibujito nuevo!"
            } else {
                "Tu pareja te envió un dibujito nuevo"
            }
            mostrarNotificacion(tituloDibujo, cuerpoDibujo, abrirLienzo = true)
            return
        }

        val titulo = remoteMessage.notification?.title
            ?: remoteMessage.data["titulo"]
            ?: "Latido de amor ❤️"

        val cuerpo = remoteMessage.notification?.body
            ?: remoteMessage.data["mensaje"]
            ?: if (remitente != null) {
                "¡$remitente te acaba de enviar un latido de amor!"
            } else {
                "Tu pareja te acaba de enviar un latido de amor"
            }

        mostrarNotificacion(titulo, cuerpo, abrirLienzo = false)
    }

    private fun mostrarNotificacion(titulo: String, cuerpo: String, abrirLienzo: Boolean = false) {
        val intent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            if (abrirLienzo) {
                putExtra(DibujosGlanceWidget.EXTRA_ABRIR_LIENZO, true)
            }
        }

        val pendingIntentFlags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE

        val pendingIntent = PendingIntent.getActivity(
            this,
            0,
            intent,
            pendingIntentFlags
        )

        val builder = NotificationCompat.Builder(this, PlanParejaApplication.CANAL_LATIDOS_AMOR)
            .setSmallIcon(R.drawable.ic_stat_latido)
            .setContentTitle(titulo)
            .setContentText(cuerpo)
            .setStyle(NotificationCompat.BigTextStyle().bigText(cuerpo))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .setVibrate(longArrayOf(0, 160, 100, 220))

        try {
            val notificationManager = NotificationManagerCompat.from(this)
            notificationManager.notify(ID_NOTIFICACION_LATIDO, builder.build())
        } catch (_: SecurityException) {
            // Permiso POST_NOTIFICATIONS denegado por el usuario en Android 13+
        }
    }

    companion object {
        const val ID_NOTIFICACION_LATIDO = 1001
    }
}

