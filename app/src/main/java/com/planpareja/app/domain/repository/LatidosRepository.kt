package com.planpareja.app.domain.repository

import com.planpareja.app.domain.model.ToqueAmor
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow

interface LatidosRepository {
    val ultimoToqueEnviadoMillis: StateFlow<Long>
    val toqueAmorRecibido: SharedFlow<ToqueAmor>

    suspend fun enviarToqueAmor(): Result<Unit>

    companion object {
        const val COOLDOWN_TOQUE_AMOR_MS = 60 * 1000L // 1 minuto
    }
}
