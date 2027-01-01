package com.planpareja.app.domain.repository

import com.planpareja.app.domain.model.DibujoPareja
import kotlinx.coroutines.flow.StateFlow

interface DibujosRepository {
    val dibujos: StateFlow<List<DibujoPareja>>

    suspend fun enviarDibujo(webpBytes: ByteArray): Result<Unit>

    suspend fun refrescarDibujos() {}
}
