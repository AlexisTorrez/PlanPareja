package com.planpareja.app.domain.repository

import com.planpareja.app.domain.model.EstadoSesionApp
import kotlinx.coroutines.flow.StateFlow

interface AuthRepository {
    val estadoSesion: StateFlow<EstadoSesionApp>

    fun iniciarModoDemo(saltarDirectoAPareja: Boolean = true)
    suspend fun cerrarSesion()
    suspend fun refrescarTodo()
    suspend fun actualizarPerfilUsuario(nuevoNombre: String): Result<Unit>
    fun sincronizarFcmToken(usuarioId: String)
    suspend fun actualizarFcmToken(token: String, usuarioId: String? = null): Result<Unit>
}
