package com.planpareja.app.domain.repository

import com.planpareja.app.domain.model.GuardarPeliculaInput
import com.planpareja.app.domain.model.Pelicula
import kotlinx.coroutines.flow.StateFlow
import java.time.LocalDate

interface PeliculasRepository {
    val peliculas: StateFlow<List<Pelicula>>

    suspend fun guardarPelicula(input: GuardarPeliculaInput): Result<Unit>
    suspend fun marcarPeliculaVista(
        peliculaId: String,
        puntuacion: Int,
        comentario: String?,
        fechaVista: LocalDate = LocalDate.now()
    ): Result<Unit>
    suspend fun eliminarPelicula(peliculaId: String): Result<Unit>
}
