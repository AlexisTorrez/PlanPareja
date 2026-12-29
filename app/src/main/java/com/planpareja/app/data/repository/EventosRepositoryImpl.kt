package com.planpareja.app.data.repository

import com.planpareja.app.data.remote.StorageMediaDataSource
import com.planpareja.app.data.remote.dto.EventoCompletarUpdateDto
import com.planpareja.app.data.remote.dto.EventoDto
import com.planpareja.app.data.remote.dto.EventoEstadoUpdateDto
import com.planpareja.app.data.remote.dto.EventoFotoDto
import com.planpareja.app.data.remote.dto.EventoInsertDto
import com.planpareja.app.data.remote.dto.EventoUpdateDto
import com.planpareja.app.data.remote.toDomain
import com.planpareja.app.domain.model.CompletarEventoInput
import com.planpareja.app.domain.model.EstadoEvento
import com.planpareja.app.domain.model.EstadoSesionApp
import com.planpareja.app.domain.model.Evento
import com.planpareja.app.domain.model.NuevoEventoInput
import com.planpareja.app.domain.model.UsuarioPerfil
import com.planpareja.app.domain.repository.EventosRepository
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.query.Order
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.time.format.DateTimeFormatter
import java.util.UUID

class EventosRepositoryImpl(
    private val sessionStore: SessionStore,
    private val storageMedia: StorageMediaDataSource
) : EventosRepository {

    private val _eventos = MutableStateFlow<List<Evento>>(emptyList())
    override val eventos: StateFlow<List<Evento>> = _eventos.asStateFlow()

    internal fun establecerEventos(lista: List<Evento>) {
        _eventos.value = lista
    }

    internal suspend fun cargarEventosDePareja(
        parejaId: String,
        miembros: List<UsuarioPerfil>
    ) {
        val supabase = sessionStore.client ?: return
        val mapaNombres = miembros.associate { it.id to it.nombre }

        val eventosDto = supabase.from("eventos")
            .select {
                filter { eq("pareja_id", parejaId) }
                order("fecha_inicio", Order.ASCENDING)
            }
            .decodeList<EventoDto>()

        val idsEventos = eventosDto.map { it.id }
        val fotosDto = if (idsEventos.isNotEmpty()) {
            runCatching {
                supabase.from("evento_fotos")
                    .select {
                        filter { isIn("evento_id", idsEventos) }
                    }
                    .decodeList<EventoFotoDto>()
            }.getOrDefault(emptyList())
        } else {
            emptyList()
        }

        val rutasAResolver = buildList {
            eventosDto.forEach { add(it.portadaUrl) }
            fotosDto.forEach { add(it.storagePath.ifBlank { it.urlPublica }) }
        }
        val urlsFirmadas = storageMedia.resolverUrlsImagenesPrivadas(rutasAResolver)

        val fotosPorEvento = fotosDto
            .map { dto ->
                val dominio = dto.toDomain()
                val raw = dto.storagePath.ifBlank { dto.urlPublica }
                val ruta = storageMedia.extraerRutaStorage(raw)
                val url = if (ruta != null) urlsFirmadas[ruta] else raw
                dominio.copy(urlPublica = url ?: dominio.urlPublica)
            }
            .groupBy { it.eventoId }

        _eventos.value = eventosDto.map { dto ->
            val evento = dto.toDomain(
                nombreCreador = mapaNombres[dto.creadoPor],
                fotos = fotosPorEvento[dto.id].orEmpty()
            )
            val rutaPortada = storageMedia.extraerRutaStorage(dto.portadaUrl)
            val urlPortada = if (rutaPortada != null) urlsFirmadas[rutaPortada] else dto.portadaUrl
            evento.copy(portadaUrl = urlPortada)
        }
    }

    override suspend fun guardarEvento(input: NuevoEventoInput): Result<Unit> = runCatching {
        val sesion = sessionStore.estadoSesion.value as? EstadoSesionApp.ConPareja
            ?: error("Debés estar en una pareja para guardar saliditas")

        val estadoObjetivo = if (input.confirmarDirectamente) {
            EstadoEvento.CONFIRMADO
        } else {
            EstadoEvento.PROPUESTA
        }

        if (sessionStore.estaEnModoDemo()) {
            val idEvento = input.eventoEditarId ?: UUID.randomUUID().toString()
            val nuevo = Evento(
                id = idEvento,
                parejaId = sesion.pareja.id,
                creadoPor = sesion.usuario.id,
                nombreCreador = sesion.usuario.nombre,
                titulo = input.titulo.trim(),
                descripcion = input.descripcion?.trim()?.ifEmpty { null },
                portadaUrl = input.portadaExistenteUrl,
                linkPost = input.linkPost?.trim()?.ifEmpty { null },
                fechaInicio = input.fechaInicio,
                fechaFin = input.fechaFin,
                ubicacionTexto = input.ubicacionTexto?.trim()?.ifEmpty { null },
                costoPorPersona = input.costoPorPersona.coerceAtLeast(0.0),
                estado = estadoObjetivo,
                categoria = input.categoria
            )
            val listaActual = _eventos.value.toMutableList()
            val idx = listaActual.indexOfFirst { it.id == idEvento }
            if (idx >= 0) {
                listaActual[idx] = nuevo
            } else {
                listaActual.add(nuevo)
            }
            _eventos.value = listaActual.sortedBy { it.fechaInicio }
            return@runCatching
        }

        val supabase = sessionStore.client ?: error("Supabase no configurado")
        var portadaFinalUrl = storageMedia.extraerRutaStorage(input.portadaExistenteUrl) ?: input.portadaExistenteUrl
        if (input.nuevaPortadaBytes != null) {
            val ruta = "${sesion.pareja.id}/portada_${UUID.randomUUID()}.jpg"
            storageMedia.subirImagenEventosMedia(supabase, ruta, input.nuevaPortadaBytes)
            portadaFinalUrl = ruta
        }

        val inicioIso = input.fechaInicio.toOffsetDateTime().format(DateTimeFormatter.ISO_OFFSET_DATE_TIME)
        val finIso = input.fechaFin.toOffsetDateTime().format(DateTimeFormatter.ISO_OFFSET_DATE_TIME)

        if (input.eventoEditarId == null) {
            supabase.from("eventos").insert(
                EventoInsertDto(
                    parejaId = sesion.pareja.id,
                    creadoPor = sesion.usuario.id,
                    titulo = input.titulo.trim(),
                    descripcion = input.descripcion?.trim()?.ifEmpty { null },
                    portadaUrl = portadaFinalUrl,
                    linkPost = input.linkPost?.trim()?.ifEmpty { null },
                    fechaInicio = inicioIso,
                    fechaFin = finIso,
                    ubicacionTexto = input.ubicacionTexto?.trim()?.ifEmpty { null },
                    costoPorPersona = input.costoPorPersona.coerceAtLeast(0.0),
                    estado = estadoObjetivo.dbValue,
                    categoria = input.categoria.etiqueta
                )
            )
        } else {
            supabase.from("eventos").update(
                EventoUpdateDto(
                    titulo = input.titulo.trim(),
                    descripcion = input.descripcion?.trim()?.ifEmpty { null },
                    portadaUrl = portadaFinalUrl,
                    linkPost = input.linkPost?.trim()?.ifEmpty { null },
                    fechaInicio = inicioIso,
                    fechaFin = finIso,
                    ubicacionTexto = input.ubicacionTexto?.trim()?.ifEmpty { null },
                    costoPorPersona = input.costoPorPersona.coerceAtLeast(0.0),
                    estado = estadoObjetivo.dbValue,
                    categoria = input.categoria.etiqueta
                )
            ) {
                filter { eq("id", input.eventoEditarId) }
            }
        }

        cargarEventosDePareja(sesion.pareja.id, sesion.pareja.miembros)
    }

    override suspend fun confirmarPropuesta(eventoId: String): Result<Unit> = runCatching {
        val sesion = sessionStore.estadoSesion.value as? EstadoSesionApp.ConPareja
            ?: error("Sin sesión activa")

        if (sessionStore.estaEnModoDemo()) {
            _eventos.value = _eventos.value.map {
                if (it.id == eventoId) it.copy(estado = EstadoEvento.CONFIRMADO) else it
            }
            return@runCatching
        }

        val supabase = sessionStore.client ?: error("Supabase no configurado")
        supabase.from("eventos").update(
            EventoEstadoUpdateDto(estado = EstadoEvento.CONFIRMADO.dbValue)
        ) {
            filter { eq("id", eventoId) }
        }
        cargarEventosDePareja(sesion.pareja.id, sesion.pareja.miembros)
    }

    override suspend fun marcarComoCompletado(input: CompletarEventoInput): Result<Unit> = runCatching {
        val sesion = sessionStore.estadoSesion.value as? EstadoSesionApp.ConPareja
            ?: error("Sin sesión activa")

        if (sessionStore.estaEnModoDemo()) {
            _eventos.value = _eventos.value.map { ev ->
                if (ev.id == input.eventoId) {
                    ev.copy(
                        estado = EstadoEvento.COMPLETADO,
                        puntuacion = input.puntuacion.coerceIn(1, 5),
                        notaRecuerdo = input.notaRecuerdo?.trim()?.ifEmpty { null },
                        categoria = input.categoria
                    )
                } else {
                    ev
                }
            }
            return@runCatching
        }

        val supabase = sessionStore.client ?: error("Supabase no configurado")
        supabase.from("eventos").update(
            EventoCompletarUpdateDto(
                estado = EstadoEvento.COMPLETADO.dbValue,
                puntuacion = input.puntuacion.coerceIn(1, 5),
                notaRecuerdo = input.notaRecuerdo?.trim()?.ifEmpty { null },
                categoria = input.categoria.etiqueta
            )
        ) {
            filter { eq("id", input.eventoId) }
        }

        if (input.nuevasFotosBytes.isNotEmpty()) {
            val nuevasFilas = input.nuevasFotosBytes.map { bytes ->
                val ruta = "${sesion.pareja.id}/recuerdo_${input.eventoId}_${UUID.randomUUID()}.jpg"
                storageMedia.subirImagenEventosMedia(supabase, ruta, bytes)
                EventoFotoDto(
                    eventoId = input.eventoId,
                    subidoPor = sesion.usuario.id,
                    storagePath = ruta,
                    urlPublica = ruta
                )
            }
            supabase.from("evento_fotos").insert(nuevasFilas)
        }

        cargarEventosDePareja(sesion.pareja.id, sesion.pareja.miembros)
    }

    override suspend fun eliminarEvento(eventoId: String): Result<Unit> = runCatching {
        val sesion = sessionStore.estadoSesion.value as? EstadoSesionApp.ConPareja
            ?: error("Sin sesión activa")

        if (sessionStore.estaEnModoDemo()) {
            _eventos.value = _eventos.value.filterNot { it.id == eventoId }
            return@runCatching
        }

        val supabase = sessionStore.client ?: error("Supabase no configurado")
        val eventoActual = _eventos.value.firstOrNull { it.id == eventoId }
        val rutasABorrar = buildList {
            add(eventoActual?.portadaUrl)
            eventoActual?.fotosRecuerdo?.forEach { foto ->
                add(foto.storagePath.ifBlank { foto.urlPublica })
            }
        }
        supabase.from("eventos").delete {
            filter { eq("id", eventoId) }
        }
        storageMedia.eliminarImagenesStorage(supabase, rutasABorrar)
        cargarEventosDePareja(sesion.pareja.id, sesion.pareja.miembros)
    }
}
