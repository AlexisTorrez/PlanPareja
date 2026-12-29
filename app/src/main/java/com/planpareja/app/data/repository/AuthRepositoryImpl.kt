package com.planpareja.app.data.repository

import com.planpareja.app.domain.model.EstadoSesionApp
import com.planpareja.app.domain.repository.AuthRepository
import io.github.jan.supabase.postgrest.from
import kotlinx.coroutines.flow.StateFlow
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

class AuthRepositoryImpl(
    private val sessionStore: SessionStore,
    private val syncManager: SessionSyncManager
) : AuthRepository {

    override val estadoSesion: StateFlow<EstadoSesionApp> = sessionStore.estadoSesion

    override fun iniciarModoDemo(saltarDirectoAPareja: Boolean) {
        syncManager.iniciarModoDemo(saltarDirectoAPareja)
    }

    override suspend fun cerrarSesion() {
        syncManager.cerrarSesion()
    }

    override suspend fun refrescarTodo() {
        if (sessionStore.estaEnModoDemo()) return
        syncManager.refrescarContextoRemoto()
    }

    override suspend fun actualizarPerfilUsuario(nuevoNombre: String): Result<Unit> = runCatching {
        val actual = sessionStore.estadoSesion.value
        val usuario = when (actual) {
            is EstadoSesionApp.SinPareja -> actual.usuario
            is EstadoSesionApp.ConPareja -> actual.usuario
            else -> error("No hay usuario autenticado")
        }

        val nombreLimpio = nuevoNombre.trim().ifEmpty { usuario.nombre }

        if (sessionStore.estaEnModoDemo()) {
            val actualizado = usuario.copy(nombre = nombreLimpio)
            when (actual) {
                is EstadoSesionApp.SinPareja -> {
                    sessionStore.actualizarEstado(actual.copy(usuario = actualizado))
                }
                is EstadoSesionApp.ConPareja -> {
                    val miembrosNuevos = actual.pareja.miembros.map {
                        if (it.id == usuario.id) actualizado else it
                    }
                    sessionStore.actualizarEstado(
                        actual.copy(
                            usuario = actualizado,
                            pareja = actual.pareja.copy(miembros = miembrosNuevos)
                        )
                    )
                }
                is EstadoSesionApp.Cargando,
                is EstadoSesionApp.NoAutenticado -> Unit
            }
            return@runCatching
        }

        val supabase = sessionStore.client ?: error("Supabase no configurado")
        supabase.from("usuarios").update(
            buildJsonObject { put("nombre", nombreLimpio) }
        ) {
            filter { eq("id", usuario.id) }
        }

        syncManager.refrescarContextoRemoto()
    }

    override fun sincronizarFcmToken(usuarioId: String) {
        syncManager.sincronizarFcmToken(usuarioId)
    }

    override suspend fun actualizarFcmToken(token: String, usuarioId: String?): Result<Unit> =
        syncManager.actualizarFcmToken(token, usuarioId)
}
