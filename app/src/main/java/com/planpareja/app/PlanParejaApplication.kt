package com.planpareja.app

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.os.Build
import com.planpareja.app.core.network.SupabaseProvider
import com.planpareja.app.di.appModule
import org.koin.android.ext.koin.androidContext
import org.koin.core.context.startKoin

class PlanParejaApplication : Application() {

    override fun onCreate() {
        super.onCreate()
        SupabaseProvider.inicializar(this)
        startKoin {
            androidContext(this@PlanParejaApplication)
            modules(appModule)
        }
        crearCanalesDeNotificacion()
    }

    private fun crearCanalesDeNotificacion() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val canal = NotificationChannel(
                CANAL_LATIDOS_AMOR,
                "Latidos de Amor",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Notificaciones de toques y latidos enviados por tu pareja"
                enableVibration(true)
                vibrationPattern = longArrayOf(0, 160, 100, 220)
            }
            val manager = getSystemService(NotificationManager::class.java)
            manager?.createNotificationChannel(canal)
        }
    }

    companion object {
        const val CANAL_LATIDOS_AMOR = "canal_latidos_amor"
    }
}
