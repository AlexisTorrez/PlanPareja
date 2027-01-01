package com.planpareja.app

import com.planpareja.app.domain.model.CompletarEventoInput
import com.planpareja.app.domain.model.DibujoPareja
import com.planpareja.app.domain.model.EstadoEvento
import com.planpareja.app.domain.model.EstadoSesionApp
import com.planpareja.app.domain.model.Evento
import com.planpareja.app.domain.model.GuardarPeliculaInput
import com.planpareja.app.domain.model.InvitacionActiva
import com.planpareja.app.domain.model.NuevoEventoInput
import com.planpareja.app.domain.model.Pelicula
import com.planpareja.app.domain.model.PrevisualizacionPareja
import com.planpareja.app.domain.model.ToqueAmor
import com.planpareja.app.domain.repository.AuthRepository
import com.planpareja.app.domain.repository.DibujosRepository
import com.planpareja.app.domain.repository.EventosRepository
import com.planpareja.app.domain.repository.LatidosRepository
import com.planpareja.app.domain.repository.ParejaRepository
import com.planpareja.app.domain.repository.PeliculasRepository
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import java.time.LocalDate
import java.time.ZonedDateTime
import java.util.UUID

class FakeAuthRepository : AuthRepository {
    val _estadoSesion = MutableStateFlow<EstadoSesionApp>(EstadoSesionApp.NoAutenticado)
    override val estadoSesion: StateFlow<EstadoSesionApp> = _estadoSesion.asStateFlow()

    var modoDemoIniciado = false
    var refrescarLlamado = false
    var cerrarSesionLlamado = false

    override fun iniciarModoDemo(saltarDirectoAPareja: Boolean) {
        modoDemoIniciado = true
    }

    override suspend fun cerrarSesion() {
        cerrarSesionLlamado = true
        _estadoSesion.value = EstadoSesionApp.NoAutenticado
    }

    override suspend fun refrescarTodo() {
        refrescarLlamado = true
    }

    override suspend fun actualizarPerfilUsuario(nuevoNombre: String): Result<Unit> = Result.success(Unit)
    override fun sincronizarFcmToken(usuarioId: String) = Unit
    override suspend fun actualizarFcmToken(token: String, usuarioId: String?): Result<Unit> = Result.success(Unit)
}

class FakeParejaRepository : ParejaRepository {
    var errorForzado: Throwable? = null
    var invitacionARetornar = InvitacionActiva(
        codigo = "PAREJA26",
        expiraEn = ZonedDateTime.now().plusHours(48)
    )

    override suspend fun crearPareja(
        nombrePareja: String,
        fechaInicioRelacion: LocalDate
    ): Result<InvitacionActiva> = errorForzado?.let { Result.failure(it) }
        ?: Result.success(invitacionARetornar)

    override suspend fun previsualizarInvitacion(codigo: String): Result<PrevisualizacionPareja> =
        errorForzado?.let { Result.failure(it) }
            ?: Result.success(
                PrevisualizacionPareja(
                    parejaId = "p1",
                    parejaNombre = "Sofía & Mateo",
                    creadorNombre = "Sofía"
                )
            )

    override suspend fun unirseConCodigo(codigo: String): Result<Unit> =
        errorForzado?.let { Result.failure(it) } ?: Result.success(Unit)

    override suspend fun desvincularMiembro(miembroId: String): Result<Unit> =
        errorForzado?.let { Result.failure(it) } ?: Result.success(Unit)

    override suspend fun eliminarPareja(): Result<Unit> =
        errorForzado?.let { Result.failure(it) } ?: Result.success(Unit)

    override suspend fun regenerarCodigoInvitacion(): Result<InvitacionActiva> =
        errorForzado?.let { Result.failure(it) } ?: Result.success(invitacionARetornar)

    override suspend fun actualizarDatosPareja(
        nuevoNombre: String,
        nuevaFechaAniversario: LocalDate
    ): Result<Unit> = errorForzado?.let { Result.failure(it) } ?: Result.success(Unit)
}

class FakeEventosRepository : EventosRepository {
    val _eventos = MutableStateFlow<List<Evento>>(emptyList())
    override val eventos: StateFlow<List<Evento>> = _eventos.asStateFlow()

    var errorForzado: Throwable? = null

    override suspend fun guardarEvento(input: NuevoEventoInput): Result<Unit> {
        errorForzado?.let { return Result.failure(it) }
        val nuevo = Evento(
            id = input.eventoEditarId ?: UUID.randomUUID().toString(),
            parejaId = "p1",
            creadoPor = "u1",
            titulo = input.titulo,
            fechaInicio = input.fechaInicio,
            fechaFin = input.fechaFin,
            estado = if (input.confirmarDirectamente) EstadoEvento.CONFIRMADO else EstadoEvento.PROPUESTA,
            categoria = input.categoria
        )
        _eventos.value = _eventos.value + nuevo
        return Result.success(Unit)
    }

    override suspend fun confirmarPropuesta(eventoId: String): Result<Unit> {
        errorForzado?.let { return Result.failure(it) }
        _eventos.value = _eventos.value.map {
            if (it.id == eventoId) it.copy(estado = EstadoEvento.CONFIRMADO) else it
        }
        return Result.success(Unit)
    }

    override suspend fun marcarComoCompletado(input: CompletarEventoInput): Result<Unit> {
        errorForzado?.let { return Result.failure(it) }
        _eventos.value = _eventos.value.map {
            if (it.id == input.eventoId) {
                it.copy(
                    estado = EstadoEvento.COMPLETADO,
                    puntuacion = input.puntuacion,
                    notaRecuerdo = input.notaRecuerdo,
                    categoria = input.categoria
                )
            } else {
                it
            }
        }
        return Result.success(Unit)
    }

    override suspend fun eliminarEvento(eventoId: String): Result<Unit> {
        errorForzado?.let { return Result.failure(it) }
        _eventos.value = _eventos.value.filterNot { it.id == eventoId }
        return Result.success(Unit)
    }
}

class FakePeliculasRepository : PeliculasRepository {
    val _peliculas = MutableStateFlow<List<Pelicula>>(emptyList())
    override val peliculas: StateFlow<List<Pelicula>> = _peliculas.asStateFlow()

    var errorForzado: Throwable? = null

    override suspend fun guardarPelicula(input: GuardarPeliculaInput): Result<Unit> {
        errorForzado?.let { return Result.failure(it) }
        val nueva = Pelicula(
            id = UUID.randomUUID().toString(),
            parejaId = "p1",
            creadoPor = "u1",
            titulo = input.titulo,
            sinopsis = input.sinopsis,
            esVista = false,
            creadoEn = ZonedDateTime.now()
        )
        _peliculas.value = listOf(nueva) + _peliculas.value
        return Result.success(Unit)
    }

    override suspend fun marcarPeliculaVista(
        peliculaId: String,
        puntuacion: Int,
        comentario: String?,
        fechaVista: LocalDate
    ): Result<Unit> {
        errorForzado?.let { return Result.failure(it) }
        _peliculas.value = _peliculas.value.map {
            if (it.id == peliculaId) {
                it.copy(
                    esVista = true,
                    puntuacion = puntuacion,
                    comentarioResena = comentario,
                    fechaVista = fechaVista
                )
            } else {
                it
            }
        }
        return Result.success(Unit)
    }

    override suspend fun eliminarPelicula(peliculaId: String): Result<Unit> {
        errorForzado?.let { return Result.failure(it) }
        _peliculas.value = _peliculas.value.filterNot { it.id == peliculaId }
        return Result.success(Unit)
    }
}

class FakeLatidosRepository : LatidosRepository {
    val _ultimoToque = MutableStateFlow(0L)
    override val ultimoToqueEnviadoMillis: StateFlow<Long> = _ultimoToque.asStateFlow()

    val _toquesRecibidos = MutableSharedFlow<ToqueAmor>(extraBufferCapacity = 1)
    override val toqueAmorRecibido: SharedFlow<ToqueAmor> = _toquesRecibidos.asSharedFlow()

    var errorForzado: Throwable? = null

    override suspend fun enviarToqueAmor(): Result<Unit> {
        errorForzado?.let { return Result.failure(it) }
        _ultimoToque.value = System.currentTimeMillis()
        return Result.success(Unit)
    }
}

class FakeDibujosRepository : DibujosRepository {
    val _dibujos = MutableStateFlow<List<DibujoPareja>>(emptyList())
    override val dibujos: StateFlow<List<DibujoPareja>> = _dibujos.asStateFlow()

    override suspend fun enviarDibujo(webpBytes: ByteArray): Result<Unit> = Result.success(Unit)
}
