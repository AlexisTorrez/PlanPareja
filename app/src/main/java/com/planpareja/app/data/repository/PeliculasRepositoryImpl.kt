package com.planpareja.app.data.repository

import com.planpareja.app.data.remote.StorageMediaDataSource
import com.planpareja.app.data.remote.dto.PeliculaDto
import com.planpareja.app.data.remote.dto.PeliculaInsertDto
import com.planpareja.app.data.remote.dto.PeliculaMarcarVistaDto
import com.planpareja.app.data.remote.toDomain
import com.planpareja.app.domain.model.EstadoSesionApp
import com.planpareja.app.domain.model.GuardarPeliculaInput
import com.planpareja.app.domain.model.Pelicula
import com.planpareja.app.domain.model.UsuarioPerfil
import com.planpareja.app.domain.repository.PeliculasRepository
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.query.Order
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.time.LocalDate
import java.time.ZonedDateTime
import java.util.UUID

class PeliculasRepositoryImpl(
    private val sessionStore: SessionStore,
    private val storageMedia: StorageMediaDataSource
) : PeliculasRepository {

    private val _peliculas = MutableStateFlow<List<Pelicula>>(emptyList())
    override val peliculas: StateFlow<List<Pelicula>> = _peliculas.asStateFlow()

    internal fun establecerPeliculas(lista: List<Pelicula>) {
        _peliculas.value = lista
    }

    internal suspend fun cargarPeliculasDePareja(
        parejaId: String,
        miembros: List<UsuarioPerfil>
    ) {
        val supabase = sessionStore.client ?: return
        val mapaNombres = miembros.associate { it.id to it.nombre }

        val peliculasDto = supabase.from("peliculas")
            .select {
                filter { eq("pareja_id", parejaId) }
                order("creado_en", Order.DESCENDING)
            }
            .decodeList<PeliculaDto>()

        val urlsFirmadas = storageMedia.resolverUrlsImagenesPrivadas(peliculasDto.map { it.fotoPortadaUrl })

        _peliculas.value = peliculasDto.map { dto ->
            val pelicula = dto.toDomain(nombreCreador = mapaNombres[dto.creadoPor] ?: "Compañero/a")
            val ruta = storageMedia.extraerRutaStorage(dto.fotoPortadaUrl)
            val url = if (ruta != null) urlsFirmadas[ruta] else dto.fotoPortadaUrl
            pelicula.copy(fotoPortadaUrl = url)
        }
    }

    override suspend fun guardarPelicula(input: GuardarPeliculaInput): Result<Unit> = runCatching {
        val sesion = sessionStore.estadoSesion.value as? EstadoSesionApp.ConPareja
            ?: error("No hay una sesión activa de pareja")

        if (sessionStore.estaEnModoDemo()) {
            val nueva = Pelicula(
                id = "peli-demo-${UUID.randomUUID()}",
                parejaId = sesion.pareja.id,
                creadoPor = sesion.usuario.id,
                nombreCreador = sesion.usuario.nombre,
                titulo = input.titulo.trim(),
                sinopsis = input.sinopsis?.trim()?.ifEmpty { null },
                fotoPortadaUrl = null,
                esVista = false,
                creadoEn = ZonedDateTime.now()
            )
            _peliculas.value = listOf(nueva) + _peliculas.value
            return@runCatching
        }

        val supabase = sessionStore.client ?: error("Supabase no configurado")
        var portadaUrl: String? = null
        if (input.nuevaPortadaBytes != null) {
            val ruta = "${sesion.pareja.id}/pelicula_${UUID.randomUUID()}.jpg"
            storageMedia.subirImagenEventosMedia(supabase, ruta, input.nuevaPortadaBytes)
            portadaUrl = ruta
        }

        val insertDto = PeliculaInsertDto(
            parejaId = sesion.pareja.id,
            creadoPor = sesion.usuario.id,
            titulo = input.titulo.trim(),
            sinopsis = input.sinopsis?.trim()?.ifEmpty { null },
            fotoPortadaUrl = portadaUrl,
            esVista = false
        )
        supabase.from("peliculas").insert(insertDto)
        cargarPeliculasDePareja(sesion.pareja.id, sesion.pareja.miembros)
    }

    override suspend fun marcarPeliculaVista(
        peliculaId: String,
        puntuacion: Int,
        comentario: String?,
        fechaVista: LocalDate
    ): Result<Unit> = runCatching {
        val sesion = sessionStore.estadoSesion.value as? EstadoSesionApp.ConPareja
            ?: error("No hay una sesión activa de pareja")

        val puntajeValido = puntuacion.coerceIn(1, 5)

        if (sessionStore.estaEnModoDemo()) {
            _peliculas.value = _peliculas.value.map { peli ->
                if (peli.id == peliculaId) {
                    peli.copy(
                        esVista = true,
                        puntuacion = puntajeValido,
                        comentarioResena = comentario?.trim()?.ifEmpty { null },
                        fechaVista = fechaVista
                    )
                } else peli
            }
            return@runCatching
        }

        val supabase = sessionStore.client ?: error("Supabase no configurado")
        val updateDto = PeliculaMarcarVistaDto(
            esVista = true,
            puntuacion = puntajeValido,
            comentarioResena = comentario?.trim()?.ifEmpty { null },
            fechaVista = fechaVista.toString()
        )
        supabase.from("peliculas").update(updateDto) {
            filter {
                eq("id", peliculaId)
                eq("pareja_id", sesion.pareja.id)
            }
        }
        cargarPeliculasDePareja(sesion.pareja.id, sesion.pareja.miembros)
    }

    override suspend fun eliminarPelicula(peliculaId: String): Result<Unit> = runCatching {
        val sesion = sessionStore.estadoSesion.value as? EstadoSesionApp.ConPareja
            ?: error("No hay una sesión activa de pareja")

        if (sessionStore.estaEnModoDemo()) {
            _peliculas.value = _peliculas.value.filterNot { it.id == peliculaId }
            return@runCatching
        }

        val supabase = sessionStore.client ?: error("Supabase no configurado")
        val portadaABorrar = _peliculas.value.firstOrNull { it.id == peliculaId }?.fotoPortadaUrl
        supabase.from("peliculas").delete {
            filter {
                eq("id", peliculaId)
                eq("pareja_id", sesion.pareja.id)
            }
        }
        storageMedia.eliminarImagenesStorage(supabase, listOf(portadaABorrar))
        cargarPeliculasDePareja(sesion.pareja.id, sesion.pareja.miembros)
    }
}
