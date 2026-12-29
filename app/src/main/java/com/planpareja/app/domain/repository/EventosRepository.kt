package com.planpareja.app.domain.repository

import com.planpareja.app.domain.model.CompletarEventoInput
import com.planpareja.app.domain.model.Evento
import com.planpareja.app.domain.model.NuevoEventoInput
import kotlinx.coroutines.flow.StateFlow

interface EventosRepository {
    val eventos: StateFlow<List<Evento>>

    suspend fun guardarEvento(input: NuevoEventoInput): Result<Unit>
    suspend fun confirmarPropuesta(eventoId: String): Result<Unit>
    suspend fun marcarComoCompletado(input: CompletarEventoInput): Result<Unit>
    suspend fun eliminarEvento(eventoId: String): Result<Unit>
}
