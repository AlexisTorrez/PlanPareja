package com.planpareja.app.domain.model

import java.time.LocalDate
import java.time.ZonedDateTime

enum class EstadoEvento(val dbValue: String, val etiqueta: String) {
    PROPUESTA("propuesta", "Propuesta"),
    CONFIRMADO("confirmado", "Confirmado"),
    COMPLETADO("completado", "Completado"),
    CANCELADO("cancelado", "Cancelado");

    companion object {
        fun fromDb(value: String?): EstadoEvento =
            entries.firstOrNull { it.dbValue.equals(value, ignoreCase = true) } ?: PROPUESTA
    }
}

enum class CategoriaEvento(val etiqueta: String) {
    CITA("Cita"),
    PASEO("Paseo"),
    COMIDA("Comida"),
    MUSICA("Música"),
    VIAJE("Viaje"),
    ANIVERSARIO("Aniversario");

    companion object {
        fun fromEtiqueta(value: String?): CategoriaEvento =
            entries.firstOrNull { it.etiqueta.equals(value, ignoreCase = true) } ?: CITA
    }
}

data class UsuarioPerfil(
    val id: String,
    val email: String,
    val nombre: String,
    val avatarUrl: String? = null
)

data class ParejaInfo(
    val id: String,
    val nombre: String,
    val fechaAniversario: LocalDate?,
    val creadorId: String? = null,
    val miembros: List<UsuarioPerfil> = emptyList(),
    val invitacionActiva: InvitacionActiva? = null
) {
    val estaCompleta: Boolean get() = miembros.size >= 2
    fun esCreador(usuarioId: String): Boolean = creadorId == usuarioId
}

data class InvitacionActiva(
    val codigo: String,
    val expiraEn: ZonedDateTime
)

data class PrevisualizacionPareja(
    val parejaId: String,
    val parejaNombre: String,
    val creadorNombre: String,
    val creadorAvatarUrl: String? = null
)

data class EventoFoto(
    val id: String,
    val eventoId: String,
    val subidoPor: String,
    val storagePath: String,
    val urlPublica: String
)

data class Evento(
    val id: String,
    val parejaId: String,
    val creadoPor: String,
    val nombreCreador: String? = null,
    val titulo: String,
    val descripcion: String? = null,
    val portadaUrl: String? = null,
    val linkPost: String? = null,
    val fechaInicio: ZonedDateTime,
    val fechaFin: ZonedDateTime,
    val ubicacionTexto: String? = null,
    val costoPorPersona: Double = 0.0,
    val estado: EstadoEvento = EstadoEvento.PROPUESTA,
    val categoria: CategoriaEvento = CategoriaEvento.CITA,
    val puntuacion: Int? = null,
    val notaRecuerdo: String? = null,
    val fotosRecuerdo: List<EventoFoto> = emptyList()
) {
    val esGratis: Boolean get() = costoPorPersona <= 0.001

    val fechaInicioLocal: LocalDate get() = fechaInicio.toLocalDate()
    val fechaFinLocal: LocalDate get() = fechaFin.toLocalDate()

    val esMultiDia: Boolean get() = fechaFinLocal.isAfter(fechaInicioLocal)

    fun ocurreEnFecha(fecha: LocalDate): Boolean =
        !fecha.isBefore(fechaInicioLocal) && !fecha.isAfter(fechaFinLocal)
}

data class NuevoEventoInput(
    val eventoEditarId: String? = null,
    val titulo: String,
    val descripcion: String?,
    val linkPost: String?,
    val ubicacionTexto: String?,
    val fechaInicio: ZonedDateTime,
    val fechaFin: ZonedDateTime,
    val costoPorPersona: Double,
    val confirmarDirectamente: Boolean,
    val categoria: CategoriaEvento,
    val nuevaPortadaBytes: ByteArray? = null,
    val portadaExistenteUrl: String? = null
)

data class CompletarEventoInput(
    val eventoId: String,
    val puntuacion: Int,
    val notaRecuerdo: String?,
    val categoria: CategoriaEvento,
    val nuevasFotosBytes: List<ByteArray> = emptyList()
)

data class Pelicula(
    val id: String,
    val parejaId: String,
    val creadoPor: String,
    val nombreCreador: String? = null,
    val titulo: String,
    val sinopsis: String? = null,
    val fotoPortadaUrl: String? = null,
    val esVista: Boolean = false,
    val puntuacion: Int? = null,
    val comentarioResena: String? = null,
    val fechaVista: LocalDate? = null,
    val creadoEn: ZonedDateTime? = null
)

data class GuardarPeliculaInput(
    val titulo: String,
    val sinopsis: String? = null,
    val nuevaPortadaBytes: ByteArray? = null
)

data class ToqueAmor(
    val id: String,
    val parejaId: String,
    val enviadoPor: String,
    val nombreRemitente: String,
    val creadoEn: ZonedDateTime
)

data class DibujoPareja(
    val parejaId: String,
    val autorId: String,
    val storagePath: String,
    val urlFirmada: String? = null,
    val actualizadoEn: ZonedDateTime
)



