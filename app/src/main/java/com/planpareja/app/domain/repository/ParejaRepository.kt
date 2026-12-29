package com.planpareja.app.domain.repository

import com.planpareja.app.domain.model.InvitacionActiva
import com.planpareja.app.domain.model.PrevisualizacionPareja
import java.time.LocalDate

interface ParejaRepository {
    suspend fun crearPareja(nombrePareja: String, fechaInicioRelacion: LocalDate): Result<InvitacionActiva>
    suspend fun previsualizarInvitacion(codigo: String): Result<PrevisualizacionPareja>
    suspend fun unirseConCodigo(codigo: String): Result<Unit>
    suspend fun desvincularMiembro(miembroId: String): Result<Unit>
    suspend fun eliminarPareja(): Result<Unit>
    suspend fun regenerarCodigoInvitacion(): Result<InvitacionActiva>
    suspend fun actualizarDatosPareja(nuevoNombre: String, nuevaFechaAniversario: LocalDate): Result<Unit>
}
