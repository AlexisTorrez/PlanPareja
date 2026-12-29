package com.planpareja.app.data.repository

import com.planpareja.app.domain.model.EstadoSesionApp
import io.github.jan.supabase.SupabaseClient
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Contenedor de estado de sesión compartido entre los repositorios de dominio.
 */
class SessionStore(
    val client: SupabaseClient?
) {
    private val exceptionHandler = CoroutineExceptionHandler { _, _ ->
        // Evita que una excepción no capturada en tareas en segundo plano cierre la app
    }
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO + exceptionHandler)

    private val _estadoSesion = MutableStateFlow<EstadoSesionApp>(EstadoSesionApp.Cargando)
    val estadoSesion: StateFlow<EstadoSesionApp> = _estadoSesion.asStateFlow()

    @Volatile
    var enModoDemo: Boolean = false

    fun estaEnModoDemo(): Boolean = when (val s = _estadoSesion.value) {
        is EstadoSesionApp.SinPareja -> s.esDemo
        is EstadoSesionApp.ConPareja -> s.esDemo
        else -> enModoDemo
    }

    fun actualizarEstado(nuevoEstado: EstadoSesionApp) {
        _estadoSesion.value = nuevoEstado
    }
}
