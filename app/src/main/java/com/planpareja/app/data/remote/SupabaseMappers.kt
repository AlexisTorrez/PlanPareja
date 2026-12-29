package com.planpareja.app.data.remote

import com.planpareja.app.data.remote.dto.EventoDto
import com.planpareja.app.data.remote.dto.EventoFotoDto
import com.planpareja.app.data.remote.dto.PeliculaDto
import com.planpareja.app.data.remote.dto.UsuarioDto
import com.planpareja.app.domain.model.CategoriaEvento
import com.planpareja.app.domain.model.EstadoEvento
import com.planpareja.app.domain.model.Evento
import com.planpareja.app.domain.model.EventoFoto
import com.planpareja.app.domain.model.Pelicula
import com.planpareja.app.domain.model.UsuarioPerfil
import java.time.Instant
import java.time.LocalDate
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.ZonedDateTime
import java.util.UUID

internal fun UsuarioDto.toDomain() = UsuarioPerfil(
    id = id,
    email = email,
    nombre = nombre,
    avatarUrl = avatarUrl
)

internal fun EventoFotoDto.toDomain() = EventoFoto(
    id = id ?: UUID.randomUUID().toString(),
    eventoId = eventoId,
    subidoPor = subidoPor,
    storagePath = storagePath,
    urlPublica = urlPublica
)

internal fun EventoDto.toDomain(
    nombreCreador: String?,
    fotos: List<EventoFoto>
) = Evento(
    id = id,
    parejaId = parejaId,
    creadoPor = creadoPor,
    nombreCreador = nombreCreador,
    titulo = titulo,
    descripcion = descripcion,
    portadaUrl = portadaUrl,
    linkPost = linkPost,
    fechaInicio = parseTimestamp(fechaInicio),
    fechaFin = parseTimestamp(fechaFin),
    ubicacionTexto = ubicacionTexto,
    costoPorPersona = costoPorPersona,
    estado = EstadoEvento.fromDb(estado),
    categoria = CategoriaEvento.fromEtiqueta(categoria),
    puntuacion = puntuacion,
    notaRecuerdo = notaRecuerdo,
    fotosRecuerdo = fotos
)

internal fun PeliculaDto.toDomain(nombreCreador: String?): Pelicula = Pelicula(
    id = id,
    parejaId = parejaId,
    creadoPor = creadoPor,
    nombreCreador = nombreCreador,
    titulo = titulo,
    sinopsis = sinopsis,
    fotoPortadaUrl = fotoPortadaUrl,
    esVista = esVista,
    puntuacion = puntuacion,
    comentarioResena = comentarioResena,
    fechaVista = fechaVista?.let { runCatching { LocalDate.parse(it) }.getOrNull() },
    creadoEn = creadoEn?.let { runCatching { parseTimestamp(it) }.getOrNull() }
)

internal fun parseTimestamp(raw: String): ZonedDateTime {
    val zone = ZoneId.systemDefault()
    return runCatching {
        OffsetDateTime.parse(raw).atZoneSameInstant(zone)
    }.recoverCatching {
        Instant.parse(raw).atZone(zone)
    }.getOrElse {
        ZonedDateTime.now(zone)
    }
}
