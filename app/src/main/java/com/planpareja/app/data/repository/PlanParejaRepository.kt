package com.planpareja.app.data.repository

import android.content.Context
import com.google.firebase.messaging.FirebaseMessaging
import com.planpareja.app.core.network.SupabaseProvider
import com.planpareja.app.core.util.ImageValidator
import com.planpareja.app.data.remote.dto.CrearParejaRpcResponse
import com.planpareja.app.data.remote.dto.DesvincularMiembroRpcResponse
import com.planpareja.app.data.remote.dto.EventoCompletarUpdateDto
import com.planpareja.app.data.remote.dto.EventoDto
import com.planpareja.app.data.remote.dto.EventoEstadoUpdateDto
import com.planpareja.app.data.remote.dto.EventoFotoDto
import com.planpareja.app.data.remote.dto.EventoInsertDto
import com.planpareja.app.data.remote.dto.EventoUpdateDto
import com.planpareja.app.data.remote.dto.InvitacionParejaDto
import com.planpareja.app.data.remote.dto.ParejaDto
import com.planpareja.app.data.remote.dto.ParejaMiembroDto
import com.planpareja.app.data.remote.dto.ParejaUpdateDto
import com.planpareja.app.data.remote.dto.PeliculaDto
import com.planpareja.app.data.remote.dto.PeliculaInsertDto
import com.planpareja.app.data.remote.dto.PeliculaMarcarVistaDto
import com.planpareja.app.data.remote.dto.PrevisualizarInvitacionRpcResponse
import com.planpareja.app.data.remote.dto.ToqueAmorDto
import com.planpareja.app.data.remote.dto.UnirseParejaRpcResponse
import com.planpareja.app.data.remote.dto.UsuarioDto
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import com.planpareja.app.domain.model.CategoriaEvento
import com.planpareja.app.domain.model.CompletarEventoInput
import com.planpareja.app.domain.model.EstadoEvento
import com.planpareja.app.domain.model.Evento
import com.planpareja.app.domain.model.EventoFoto
import com.planpareja.app.domain.model.GuardarPeliculaInput
import com.planpareja.app.domain.model.InvitacionActiva
import com.planpareja.app.domain.model.NuevoEventoInput
import com.planpareja.app.domain.model.ParejaInfo
import com.planpareja.app.domain.model.Pelicula
import com.planpareja.app.domain.model.PrevisualizacionPareja
import com.planpareja.app.domain.model.ToqueAmor
import com.planpareja.app.domain.model.UsuarioPerfil
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.status.SessionStatus
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.query.Order
import io.github.jan.supabase.postgrest.query.filter.FilterOperation
import io.github.jan.supabase.postgrest.query.filter.FilterOperator
import io.github.jan.supabase.realtime.PostgresAction
import io.github.jan.supabase.realtime.RealtimeChannel
import io.github.jan.supabase.realtime.broadcast
import io.github.jan.supabase.realtime.broadcastFlow
import io.github.jan.supabase.realtime.channel
import io.github.jan.supabase.realtime.postgresChangeFlow
import io.github.jan.supabase.realtime.realtime
import io.github.jan.supabase.storage.storage
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.UUID
import kotlin.time.Duration.Companion.hours

sealed interface EstadoSesionApp {
    data object Cargando : EstadoSesionApp
    data object NoAutenticado : EstadoSesionApp
    data class SinPareja(val usuario: UsuarioPerfil, val esDemo: Boolean = false) : EstadoSesionApp
    data class ConPareja(
        val usuario: UsuarioPerfil,
        val pareja: ParejaInfo,
        val esDemo: Boolean = false
    ) : EstadoSesionApp
}

class PlanParejaRepository(private val context: Context? = null) {

    private val exceptionHandler = CoroutineExceptionHandler { _, _ ->
        // Evita que una excepción no capturada en tareas en segundo plano cierre la app
    }
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO + exceptionHandler)
    private val client: SupabaseClient? = SupabaseProvider.clientOrNull

    private val _estadoSesion = MutableStateFlow<EstadoSesionApp>(EstadoSesionApp.Cargando)
    val estadoSesion: StateFlow<EstadoSesionApp> = _estadoSesion.asStateFlow()

    private val _eventos = MutableStateFlow<List<Evento>>(emptyList())
    val eventos: StateFlow<List<Evento>> = _eventos.asStateFlow()

    private val _peliculas = MutableStateFlow<List<Pelicula>>(emptyList())
    val peliculas: StateFlow<List<Pelicula>> = _peliculas.asStateFlow()

    private val _ultimoToqueEnviadoMillis = MutableStateFlow<Long>(0L)
    val ultimoToqueEnviadoMillis: StateFlow<Long> = _ultimoToqueEnviadoMillis.asStateFlow()

    private val _toqueAmorRecibido = MutableSharedFlow<ToqueAmor>(extraBufferCapacity = 1)
    val toqueAmorRecibido: SharedFlow<ToqueAmor> = _toqueAmorRecibido.asSharedFlow()

    private var canalRealtimeLatidos: RealtimeChannel? = null
    private var jobRealtimeLatidos: Job? = null
    private var parejaIdSuscriptaLatidos: String? = null
    private var canalRealtimeCambios: RealtimeChannel? = null
    private var jobRealtimeCambios: Job? = null
    private var parejaIdSuscriptaCambios: String? = null
    private var enModoDemo: Boolean = false

    private fun estaEnModoDemo(): Boolean = when (val s = _estadoSesion.value) {
        is EstadoSesionApp.SinPareja -> s.esDemo
        is EstadoSesionApp.ConPareja -> s.esDemo
        else -> enModoDemo
    }

    init {
        if (client == null) {
            _estadoSesion.value = EstadoSesionApp.NoAutenticado
        } else {
            scope.launch {
                client.auth.sessionStatus.collect { status ->
                    if (enModoDemo) return@collect
                    when (status) {
                        is SessionStatus.Initializing -> {
                            _estadoSesion.value = EstadoSesionApp.Cargando
                        }
                        is SessionStatus.Authenticated -> {
                            refrescarContextoRemoto()
                        }
                        is SessionStatus.NotAuthenticated,
                        is SessionStatus.RefreshFailure -> {
                            desuscribirCanalLatidos()
                            desuscribirCanalCambiosPareja()
                            _eventos.value = emptyList()
                            _peliculas.value = emptyList()
                            _ultimoToqueEnviadoMillis.value = 0L
                            _estadoSesion.value = EstadoSesionApp.NoAutenticado
                        }
                    }
                }
            }
        }
    }

    // =========================================================================
    // MODO DEMO INTERACTIVO (Precargado con los planes de ejemplo del proyecto)
    // =========================================================================

    fun iniciarModoDemo(saltarDirectoAPareja: Boolean = true) {
        enModoDemo = true
        val usuarioDemo = UsuarioPerfil(
            id = "demo-user-1",
            email = "sofia@planpareja.app",
            nombre = "Sofía"
        )
        val companeroDemo = UsuarioPerfil(
            id = "demo-user-2",
            email = "mateo@planpareja.app",
            nombre = "Mateo"
        )

        if (!saltarDirectoAPareja) {
            _eventos.value = emptyList()
            _peliculas.value = emptyList()
            _estadoSesion.value = EstadoSesionApp.SinPareja(usuario = usuarioDemo, esDemo = true)
            return
        }

        val parejaDemo = ParejaInfo(
            id = "demo-pareja-1",
            nombre = "Sofía & Mateo",
            fechaAniversario = LocalDate.of(2024, 6, 14),
            miembros = listOf(usuarioDemo, companeroDemo),
            invitacionActiva = null
        )

        _eventos.value = crearEventosEjemplo(parejaDemo.id, usuarioDemo, companeroDemo)
        _peliculas.value = crearPeliculasEjemplo(parejaDemo.id, usuarioDemo, companeroDemo)
        _estadoSesion.value = EstadoSesionApp.ConPareja(
            usuario = usuarioDemo,
            pareja = parejaDemo,
            esDemo = true
        )
    }

    suspend fun cerrarSesion() {
        desuscribirCanalLatidos()
        desuscribirCanalCambiosPareja()
        val usuarioActualId = when (val s = _estadoSesion.value) {
            is EstadoSesionApp.ConPareja -> s.usuario.id
            is EstadoSesionApp.SinPareja -> s.usuario.id
            else -> null
        }

        if (estaEnModoDemo()) {
            enModoDemo = false
            _eventos.value = emptyList()
            _peliculas.value = emptyList()
            _ultimoToqueEnviadoMillis.value = 0L
            _estadoSesion.value = EstadoSesionApp.NoAutenticado
            return
        }

        // Limpiar fcm_token del usuario antes de cerrar sesión para no seguir recibiendo push en este dispositivo
        if (usuarioActualId != null) {
            runCatching {
                client?.from("usuarios")?.update(mapOf<String, String?>("fcm_token" to null)) {
                    filter { eq("id", usuarioActualId) }
                }
            }
        }

        runCatching { client?.auth?.signOut() }
        _eventos.value = emptyList()
        _peliculas.value = emptyList()
        _ultimoToqueEnviadoMillis.value = 0L
        _estadoSesion.value = EstadoSesionApp.NoAutenticado
    }

    // =========================================================================
    // SINCRONIZACIÓN REMOTA CON SUPABASE
    // =========================================================================

    suspend fun refrescarTodo() {
        if (estaEnModoDemo()) return
        refrescarContextoRemoto()
    }

    private suspend fun refrescarContextoRemoto() {
        runCatching {
            val supabase = client ?: return
            val authUser = supabase.auth.currentUserOrNull() ?: run {
                desuscribirCanalLatidos()
                desuscribirCanalCambiosPareja()
                _estadoSesion.value = EstadoSesionApp.NoAutenticado
                return
            }

            cargarCooldownLocal(authUser.id)

            val perfil = runCatching {
                supabase.from("usuarios")
                    .select {
                        filter { eq("id", authUser.id) }
                    }
                    .decodeSingleOrNull<UsuarioDto>()
            }.getOrNull()?.toDomain() ?: UsuarioPerfil(
                id = authUser.id,
                email = authUser.email.orEmpty(),
                nombre = authUser.userMetadata?.get("full_name")?.toString()?.trim('"')
                    ?: authUser.email?.substringBefore("@")
                    ?: "Usuario"
            )

            sincronizarFcmToken(perfil.id)

            val membresia = runCatching {
                supabase.from("pareja_miembros")
                    .select {
                        filter { eq("usuario_id", authUser.id) }
                    }
                    .decodeSingleOrNull<ParejaMiembroDto>()
            }.getOrNull()

            if (membresia == null) {
                desuscribirCanalLatidos()
                _eventos.value = emptyList()
                _peliculas.value = emptyList()
                _estadoSesion.value = EstadoSesionApp.SinPareja(usuario = perfil, esDemo = false)
                return
            }

            val parejaDto = supabase.from("parejas")
                .select {
                    filter { eq("id", membresia.parejaId) }
                }
                .decodeSingleOrNull<ParejaDto>()

            if (parejaDto == null) {
                desuscribirCanalLatidos()
                _eventos.value = emptyList()
                _peliculas.value = emptyList()
                _estadoSesion.value = EstadoSesionApp.SinPareja(usuario = perfil, esDemo = false)
                return
            }

            val todasMembresias = supabase.from("pareja_miembros")
                .select {
                    filter { eq("pareja_id", parejaDto.id) }
                }
                .decodeList<ParejaMiembroDto>()

            val miembrosIds = todasMembresias.map { it.usuarioId }
            val creadorId = todasMembresias.firstOrNull { it.rol == "creador" }?.usuarioId

            val miembrosPerfiles = if (miembrosIds.isNotEmpty()) {
                supabase.from("usuarios")
                    .select {
                        filter { isIn("id", miembrosIds) }
                    }
                    .decodeList<UsuarioDto>()
                    .map { it.toDomain() }
            } else {
                listOf(perfil)
            }

            val invitacionActiva = if (miembrosPerfiles.size < 2) {
                runCatching {
                    supabase.from("invitaciones_pareja")
                        .select {
                            filter {
                                eq("pareja_id", parejaDto.id)
                                eq("usado", false)
                            }
                            order("creado_en", Order.DESCENDING)
                            limit(1)
                        }
                        .decodeSingleOrNull<InvitacionParejaDto>()
                }.getOrNull()?.let { inv ->
                    val expira = parseTimestamp(inv.expiraEn)
                    if (expira.isAfter(ZonedDateTime.now())) {
                        InvitacionActiva(codigo = inv.codigo, expiraEn = expira)
                    } else {
                        null
                    }
                }
            } else {
                null
            }

            val parejaInfo = ParejaInfo(
                id = parejaDto.id,
                nombre = parejaDto.nombre,
                fechaAniversario = parejaDto.fechaAniversario?.let { runCatching { LocalDate.parse(it) }.getOrNull() },
                creadorId = creadorId,
                miembros = miembrosPerfiles,
                invitacionActiva = invitacionActiva
            )

            _estadoSesion.value = EstadoSesionApp.ConPareja(
                usuario = perfil,
                pareja = parejaInfo,
                esDemo = false
            )

            cargarEventosDePareja(parejaInfo.id, miembrosPerfiles)
            runCatching { cargarPeliculasDePareja(parejaInfo.id, miembrosPerfiles) }
            suscribirCanalLatidos(parejaInfo.id, perfil.id)
            suscribirCanalCambiosPareja(parejaInfo.id)
            cargarUltimoToqueRemoto(parejaInfo.id, perfil.id)
        }
    }

    private fun extraerRutaStorage(valor: String?): String? {
        val limpio = valor?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        val marcadores = listOf(
            "/storage/v1/object/public/eventos-media/",
            "/storage/v1/object/sign/eventos-media/"
        )
        for (marcador in marcadores) {
            val idx = limpio.indexOf(marcador)
            if (idx >= 0) {
                return limpio.substring(idx + marcador.length).substringBefore("?")
            }
        }
        return if (limpio.startsWith("http://", true) || limpio.startsWith("https://", true)) null else limpio
    }

    private suspend fun subirImagenEventosMedia(
        supabase: SupabaseClient,
        ruta: String,
        bytes: ByteArray
    ) {
        ImageValidator.validarImagen(bytes)
        supabase.storage.from("eventos-media").upload(path = ruta, data = bytes) {
            upsert = false
        }
    }

    private suspend fun eliminarImagenesStorage(
        supabase: SupabaseClient,
        rutas: List<String?>
    ) {
        val limpias = rutas.mapNotNull { extraerRutaStorage(it) }.distinct()
        if (limpias.isEmpty()) return
        runCatching {
            supabase.storage.from("eventos-media").delete(limpias)
        }
    }

    private suspend fun resolverUrlImagenPrivada(valor: String?): String? {
        if (valor.isNullOrBlank()) return null
        val ruta = extraerRutaStorage(valor) ?: return valor
        return runCatching {
            client?.storage?.from("eventos-media")?.createSignedUrl(path = ruta, expiresIn = 1.hours)
        }.getOrNull()
    }

    private suspend fun cargarEventosDePareja(
        parejaId: String,
        miembros: List<UsuarioPerfil>
    ) {
        val supabase = client ?: return
        val mapaNombres = miembros.associate { it.id to it.nombre }

        val eventosDto = supabase.from("eventos")
            .select {
                filter { eq("pareja_id", parejaId) }
                order("fecha_inicio", Order.ASCENDING)
            }
            .decodeList<EventoDto>()

        val idsEventos = eventosDto.map { it.id }
        val fotosPorEvento = if (idsEventos.isNotEmpty()) {
            runCatching {
                supabase.from("evento_fotos")
                    .select {
                        filter { isIn("evento_id", idsEventos) }
                    }
                    .decodeList<EventoFotoDto>()
            }.getOrDefault(emptyList())
                .map { dto ->
                    val dominio = dto.toDomain()
                    val urlFirmada = resolverUrlImagenPrivada(dto.storagePath.ifBlank { dto.urlPublica })
                    dominio.copy(urlPublica = urlFirmada ?: dominio.urlPublica)
                }
                .groupBy { it.eventoId }
        } else {
            emptyMap()
        }

        _eventos.value = eventosDto.map { dto ->
            val evento = dto.toDomain(
                nombreCreador = mapaNombres[dto.creadoPor],
                fotos = fotosPorEvento[dto.id].orEmpty()
            )
            evento.copy(portadaUrl = resolverUrlImagenPrivada(dto.portadaUrl))
        }
    }

    // =========================================================================
    // OPERACIONES DE PAREJA (CREAR / UNIRSE / EDITAR / REGENERAR CÓDIGO)
    // =========================================================================

    suspend fun crearPareja(
        nombrePareja: String,
        fechaInicioRelacion: LocalDate
    ): Result<InvitacionActiva> = runCatching {
        val actual = _estadoSesion.value
        if (estaEnModoDemo()) {
            val usuario = (actual as? EstadoSesionApp.SinPareja)?.usuario
                ?: UsuarioPerfil("demo-user-1", "demo@planpareja.app", "Vos")
            val inv = InvitacionActiva(
                codigo = "AMOR2026",
                expiraEn = ZonedDateTime.now().plusHours(48)
            )
            val pareja = ParejaInfo(
                id = "demo-pareja-creada",
                nombre = nombrePareja.ifBlank { "Nuestra Pareja" },
                fechaAniversario = fechaInicioRelacion,
                miembros = listOf(usuario),
                invitacionActiva = inv
            )
            _eventos.value = crearEventosEjemplo(pareja.id, usuario, null)
            _estadoSesion.value = EstadoSesionApp.ConPareja(usuario, pareja, esDemo = true)
            return@runCatching inv
        }

        val supabase = client ?: error("Falta configurar SUPABASE_URL en local.properties")
        val response = supabase.postgrest.rpc(
            function = "crear_pareja_con_codigo",
            parameters = buildJsonObject {
                put("p_nombre", nombrePareja.trim().ifEmpty { "Nuestra Pareja" })
                put("p_fecha_aniversario", fechaInicioRelacion.toString())
            }
        ).decodeAs<CrearParejaRpcResponse>()

        val inv = InvitacionActiva(
            codigo = response.codigo,
            expiraEn = parseTimestamp(response.expiraEn)
        )
        refrescarContextoRemoto()
        inv
    }

    suspend fun previsualizarInvitacion(codigo: String): Result<PrevisualizacionPareja> = runCatching {
        val limpio = codigo.uppercase().replace(Regex("[^A-Z0-9]"), "")
        require(limpio.length >= 6) { "Ingresá un código válido de invitación." }

        if (estaEnModoDemo()) {
            return@runCatching PrevisualizacionPareja(
                parejaId = "demo-pareja-1",
                parejaNombre = "Sofía & Mateo",
                creadorNombre = "Sofía"
            )
        }

        val supabase = client ?: error("Falta configurar SUPABASE_URL en local.properties")
        val res = supabase.postgrest.rpc(
            function = "previsualizar_invitacion",
            parameters = buildJsonObject {
                put("p_codigo", limpio)
            }
        ).decodeAs<PrevisualizarInvitacionRpcResponse>()

        res.error?.let { error(it) }

        PrevisualizacionPareja(
            parejaId = res.parejaId ?: error("Respuesta inválida del servidor"),
            parejaNombre = res.parejaNombre ?: error("Respuesta inválida del servidor"),
            creadorNombre = res.creadorNombre ?: error("Respuesta inválida del servidor"),
            creadorAvatarUrl = res.creadorAvatarUrl
        )
    }

    suspend fun unirseConCodigo(codigo: String): Result<Unit> = runCatching {
        val limpio = codigo.uppercase().replace(Regex("[^A-Z0-9]"), "")
        require(limpio.length >= 6) { "Ingresá un código válido de invitación." }

        if (estaEnModoDemo()) {
            iniciarModoDemo(saltarDirectoAPareja = true)
            return@runCatching
        }

        val supabase = client ?: error("Falta configurar SUPABASE_URL en local.properties")
        val res = supabase.postgrest.rpc(
            function = "unirse_con_codigo",
            parameters = buildJsonObject {
                put("p_codigo", limpio)
            }
        ).decodeAs<UnirseParejaRpcResponse>()

        res.error?.let { error(it) }

        refrescarContextoRemoto()
    }

    suspend fun desvincularMiembro(miembroId: String): Result<Unit> = runCatching {
        val sesion = _estadoSesion.value as? EstadoSesionApp.ConPareja
            ?: error("No hay una pareja activa")

        if (estaEnModoDemo()) {
            val nuevoCodigo = InvitacionActiva(
                codigo = "AMOR2026",
                expiraEn = ZonedDateTime.now().plusHours(48)
            )
            val usuarioActual = sesion.usuario
            val parejaActualizada = sesion.pareja.copy(
                miembros = listOf(usuarioActual),
                invitacionActiva = nuevoCodigo
            )
            _estadoSesion.value = EstadoSesionApp.ConPareja(
                usuario = usuarioActual,
                pareja = parejaActualizada,
                esDemo = true
            )
            return@runCatching
        }

        val supabase = client ?: error("Supabase no configurado")
        supabase.postgrest.rpc(
            function = "desvincular_miembro_pareja",
            parameters = buildJsonObject {
                put("p_pareja_id", sesion.pareja.id)
                put("p_miembro_id", miembroId)
            }
        ).decodeAs<DesvincularMiembroRpcResponse>()

        refrescarContextoRemoto()
    }

    suspend fun eliminarPareja(): Result<Unit> = runCatching {
        val sesion = _estadoSesion.value as? EstadoSesionApp.ConPareja
            ?: error("No hay una pareja activa")

        if (estaEnModoDemo()) {
            _eventos.value = emptyList()
            _estadoSesion.value = EstadoSesionApp.SinPareja(
                usuario = sesion.usuario,
                esDemo = true
            )
            return@runCatching
        }

        val supabase = client ?: error("Supabase no configurado")
        runCatching {
            val archivos = supabase.storage.from("eventos-media").list(prefix = sesion.pareja.id)
                .mapNotNull { item -> item.name.takeIf { it.isNotBlank() }?.let { "${sesion.pareja.id}/$it" } }
            eliminarImagenesStorage(supabase, archivos)
        }
        supabase.postgrest.rpc(
            function = "eliminar_pareja",
            parameters = buildJsonObject {
                put("p_pareja_id", sesion.pareja.id)
            }
        )

        refrescarContextoRemoto()
    }

    suspend fun actualizarPerfilUsuario(nuevoNombre: String): Result<Unit> = runCatching {
        val actual = _estadoSesion.value
        val usuario = when (actual) {
            is EstadoSesionApp.SinPareja -> actual.usuario
            is EstadoSesionApp.ConPareja -> actual.usuario
            else -> error("No hay usuario autenticado")
        }

        val nombreLimpio = nuevoNombre.trim().ifEmpty { usuario.nombre }

        if (estaEnModoDemo()) {
            val actualizado = usuario.copy(nombre = nombreLimpio)
            when (actual) {
                is EstadoSesionApp.SinPareja -> {
                    _estadoSesion.value = actual.copy(usuario = actualizado)
                }
                is EstadoSesionApp.ConPareja -> {
                    val miembrosNuevos = actual.pareja.miembros.map {
                        if (it.id == usuario.id) actualizado else it
                    }
                    _estadoSesion.value = actual.copy(
                        usuario = actualizado,
                        pareja = actual.pareja.copy(miembros = miembrosNuevos)
                    )
                }
                is EstadoSesionApp.Cargando,
                is EstadoSesionApp.NoAutenticado -> Unit
            }
            return@runCatching
        }

        val supabase = client ?: error("Supabase no configurado")
        supabase.from("usuarios").update(
            buildJsonObject { put("nombre", nombreLimpio) }
        ) {
            filter { eq("id", usuario.id) }
        }

        refrescarContextoRemoto()
    }

    suspend fun regenerarCodigoInvitacion(): Result<InvitacionActiva> = runCatching {
        val sesion = _estadoSesion.value as? EstadoSesionApp.ConPareja
            ?: error("No hay una pareja activa")

        if (estaEnModoDemo()) {
            val nuevo = InvitacionActiva(
                codigo = UUID.randomUUID().toString().replace("-", "").take(8).uppercase(),
                expiraEn = ZonedDateTime.now().plusHours(48)
            )
            _estadoSesion.value = sesion.copy(
                pareja = sesion.pareja.copy(invitacionActiva = nuevo)
            )
            return@runCatching nuevo
        }

        val supabase = client ?: error("Supabase no configurado")
        val res = supabase.postgrest.rpc(
            function = "regenerar_codigo_invitacion",
            parameters = buildJsonObject {
                put("p_pareja_id", sesion.pareja.id)
            }
        ).decodeAs<CrearParejaRpcResponse>()

        refrescarContextoRemoto()
        InvitacionActiva(codigo = res.codigo, expiraEn = parseTimestamp(res.expiraEn))
    }

    suspend fun actualizarDatosPareja(
        nuevoNombre: String,
        nuevaFechaAniversario: LocalDate
    ): Result<Unit> = runCatching {
        val sesion = _estadoSesion.value as? EstadoSesionApp.ConPareja
            ?: error("No hay pareja activa")

        if (estaEnModoDemo()) {
            _estadoSesion.value = sesion.copy(
                pareja = sesion.pareja.copy(
                    nombre = nuevoNombre.trim().ifEmpty { sesion.pareja.nombre },
                    fechaAniversario = nuevaFechaAniversario
                )
            )
            return@runCatching
        }

        val supabase = client ?: error("Supabase no configurado")
        supabase.from("parejas").update(
            ParejaUpdateDto(
                nombre = nuevoNombre.trim().ifEmpty { sesion.pareja.nombre },
                fechaAniversario = nuevaFechaAniversario.toString()
            )
        ) {
            filter { eq("id", sesion.pareja.id) }
        }
        refrescarContextoRemoto()
    }

    // =========================================================================
    // OPERACIONES DE EVENTOS Y ÁLBUM DE RECUERDOS
    // =========================================================================

    suspend fun guardarEvento(input: NuevoEventoInput): Result<Unit> = runCatching {
        val sesion = _estadoSesion.value as? EstadoSesionApp.ConPareja
            ?: error("Debés estar en una pareja para guardar saliditas")

        val estadoObjetivo = if (input.confirmarDirectamente) {
            EstadoEvento.CONFIRMADO
        } else {
            EstadoEvento.PROPUESTA
        }

        if (estaEnModoDemo()) {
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

        val supabase = client ?: error("Supabase no configurado")
        var portadaFinalUrl = extraerRutaStorage(input.portadaExistenteUrl) ?: input.portadaExistenteUrl
        if (input.nuevaPortadaBytes != null) {
            val ruta = "${sesion.pareja.id}/portada_${UUID.randomUUID()}.jpg"
            subirImagenEventosMedia(supabase, ruta, input.nuevaPortadaBytes)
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

    suspend fun confirmarPropuesta(eventoId: String): Result<Unit> = runCatching {
        val sesion = _estadoSesion.value as? EstadoSesionApp.ConPareja
            ?: error("Sin sesión activa")

        if (estaEnModoDemo()) {
            _eventos.value = _eventos.value.map {
                if (it.id == eventoId) it.copy(estado = EstadoEvento.CONFIRMADO) else it
            }
            return@runCatching
        }

        val supabase = client ?: error("Supabase no configurado")
        supabase.from("eventos").update(
            EventoEstadoUpdateDto(estado = EstadoEvento.CONFIRMADO.dbValue)
        ) {
            filter { eq("id", eventoId) }
        }
        cargarEventosDePareja(sesion.pareja.id, sesion.pareja.miembros)
    }

    suspend fun marcarComoCompletado(input: CompletarEventoInput): Result<Unit> = runCatching {
        val sesion = _estadoSesion.value as? EstadoSesionApp.ConPareja
            ?: error("Sin sesión activa")

        if (estaEnModoDemo()) {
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

        val supabase = client ?: error("Supabase no configurado")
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
                subirImagenEventosMedia(supabase, ruta, bytes)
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

    suspend fun eliminarEvento(eventoId: String): Result<Unit> = runCatching {
        val sesion = _estadoSesion.value as? EstadoSesionApp.ConPareja
            ?: error("Sin sesión activa")

        if (estaEnModoDemo()) {
            _eventos.value = _eventos.value.filterNot { it.id == eventoId }
            return@runCatching
        }

        val supabase = client ?: error("Supabase no configurado")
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
        eliminarImagenesStorage(supabase, rutasABorrar)
        cargarEventosDePareja(sesion.pareja.id, sesion.pareja.miembros)
    }

    // =========================================================================
    // HELPERS DE MAPEO Y DATOS DE EJEMPLO (PlanPareja.md)
    // =========================================================================

    private fun UsuarioDto.toDomain() = UsuarioPerfil(
        id = id,
        email = email,
        nombre = nombre,
        avatarUrl = avatarUrl
    )

    private fun EventoFotoDto.toDomain() = EventoFoto(
        id = id ?: UUID.randomUUID().toString(),
        eventoId = eventoId,
        subidoPor = subidoPor,
        storagePath = storagePath,
        urlPublica = urlPublica
    )

    private fun EventoDto.toDomain(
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

    private fun parseTimestamp(raw: String): ZonedDateTime {
        val zone = ZoneId.systemDefault()
        return runCatching {
            OffsetDateTime.parse(raw).atZoneSameInstant(zone)
        }.recoverCatching {
            Instant.parse(raw).atZone(zone)
        }.getOrElse {
            ZonedDateTime.now(zone)
        }
    }

    private fun crearEventosEjemplo(
        parejaId: String,
        usuario1: UsuarioPerfil,
        usuario2: UsuarioPerfil?
    ): List<Evento> {
        val zone = ZoneId.systemDefault()
        val hoy = LocalDate.now()
        val anio = hoy.year
        val mes = hoy.monthValue

        fun fechaEnMesActualOSiguiente(dia: Int, hora: Int, minuto: Int = 0): ZonedDateTime {
            val baseMes = LocalDate.of(anio, mes, dia.coerceAtMost(hoy.lengthOfMonth()))
            val fechaReal = if (baseMes.isBefore(hoy)) baseMes.plusMonths(1) else baseMes
            return fechaReal.atTime(hora, minuto).atZone(zone)
        }

        val inicioRango = fechaEnMesActualOSiguiente(22, 10, 0)
        val finRango = inicioRango.plusDays(6).withHour(18).withMinute(0)

        return listOf(
            Evento(
                id = "ev-ejemplo-1",
                parejaId = parejaId,
                creadoPor = usuario1.id,
                nombreCreador = usuario1.nombre,
                titulo = "Inauguración Paseo Costero San Isidro",
                descripcion = "Recital de Adrián Berra, DJ en vivo, stands de gastronomía junto al río.",
                linkPost = "https://instagram.com",
                fechaInicio = fechaEnMesActualOSiguiente(15, 15, 0),
                fechaFin = fechaEnMesActualOSiguiente(15, 19, 0),
                ubicacionTexto = "Sebastián Elcano 1600, Martínez",
                costoPorPersona = 0.0,
                estado = EstadoEvento.CONFIRMADO,
                categoria = CategoriaEvento.MUSICA
            ),
            Evento(
                id = "ev-ejemplo-2",
                parejaId = parejaId,
                creadoPor = usuario2?.id ?: usuario1.id,
                nombreCreador = usuario2?.nombre ?: usuario1.nombre,
                titulo = "Feria de la Chinita · Cultura Venezolana",
                descripcion = "Stands de comida típica, artesanías, música en vivo y paseo al aire libre.",
                linkPost = "https://instagram.com",
                fechaInicio = fechaEnMesActualOSiguiente(22, 10, 0),
                fechaFin = fechaEnMesActualOSiguiente(22, 18, 0),
                ubicacionTexto = "Parque 3 de Febrero, Palermo",
                costoPorPersona = 0.0,
                estado = EstadoEvento.PROPUESTA,
                categoria = CategoriaEvento.COMIDA
            ),
            Evento(
                id = "ev-ejemplo-3",
                parejaId = parejaId,
                creadoPor = usuario1.id,
                nombreCreador = usuario1.nombre,
                titulo = "Semana de Feria de Verano",
                descripcion = "Salidita multi-día con stands gastronómicos, artesanías y música al atardecer.",
                linkPost = "https://instagram.com",
                fechaInicio = inicioRango,
                fechaFin = finRango,
                ubicacionTexto = "Parque 3 de Febrero, Palermo",
                costoPorPersona = 0.0,
                estado = EstadoEvento.CONFIRMADO,
                categoria = CategoriaEvento.PASEO
            ),
            Evento(
                id = "ev-recuerdo-1",
                parejaId = parejaId,
                creadoPor = usuario1.id,
                nombreCreador = usuario1.nombre,
                titulo = "Noche de las Heladerías · CafecitoBA",
                descripcion = "Probamos tres gustos nuevos caminando por Palermo.",
                fechaInicio = hoy.minusDays(18).atTime(20, 0).atZone(zone),
                fechaFin = hoy.minusDays(18).atTime(23, 0).atZone(zone),
                ubicacionTexto = "Palermo Soho, CABA",
                costoPorPersona = 6500.0,
                estado = EstadoEvento.COMPLETADO,
                categoria = CategoriaEvento.COMIDA,
                puntuacion = 5,
                notaRecuerdo = "Caminamos bajo las luces y terminamos eligiendo pistacho en las dos heladerías."
            ),
            Evento(
                id = "ev-recuerdo-2",
                parejaId = parejaId,
                creadoPor = usuario2?.id ?: usuario1.id,
                nombreCreador = usuario2?.nombre ?: usuario1.nombre,
                titulo = "La Noche de los Museos",
                descripcion = "Recorrido cultural nocturno con música en los jardines.",
                fechaInicio = hoy.minusDays(34).atTime(19, 30).atZone(zone),
                fechaFin = hoy.minusDays(34).atTime(23, 30).atZone(zone),
                ubicacionTexto = "Av. del Libertador 1473, CABA",
                costoPorPersona = 0.0,
                estado = EstadoEvento.COMPLETADO,
                categoria = CategoriaEvento.PASEO,
                puntuacion = 5,
                notaRecuerdo = "Nos perdimos buscando la terraza y encontramos el mejor concierto acústico."
            )
        )
    }

    // =========================================================================
    // GESTIÓN DE PELÍCULAS (WATCHLIST Y YA VISTAS)
    // =========================================================================

    private suspend fun cargarPeliculasDePareja(
        parejaId: String,
        miembros: List<UsuarioPerfil>
    ) {
        val supabase = client ?: return
        val mapaNombres = miembros.associate { it.id to it.nombre }

        val peliculasDto = supabase.from("peliculas")
            .select {
                filter { eq("pareja_id", parejaId) }
                order("creado_en", Order.DESCENDING)
            }
            .decodeList<PeliculaDto>()

        _peliculas.value = peliculasDto.map { dto ->
            val pelicula = dto.toDomain(nombreCreador = mapaNombres[dto.creadoPor] ?: "Compañero/a")
            pelicula.copy(fotoPortadaUrl = resolverUrlImagenPrivada(dto.fotoPortadaUrl))
        }
    }

    suspend fun guardarPelicula(input: GuardarPeliculaInput): Result<Unit> = runCatching {
        val sesion = _estadoSesion.value as? EstadoSesionApp.ConPareja
            ?: error("No hay una sesión activa de pareja")

        if (estaEnModoDemo()) {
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

        val supabase = client ?: error("Supabase no configurado")
        var portadaUrl: String? = null
        if (input.nuevaPortadaBytes != null) {
            val ruta = "${sesion.pareja.id}/pelicula_${UUID.randomUUID()}.jpg"
            subirImagenEventosMedia(supabase, ruta, input.nuevaPortadaBytes)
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

    suspend fun marcarPeliculaVista(
        peliculaId: String,
        puntuacion: Int,
        comentario: String?,
        fechaVista: LocalDate = LocalDate.now()
    ): Result<Unit> = runCatching {
        val sesion = _estadoSesion.value as? EstadoSesionApp.ConPareja
            ?: error("No hay una sesión activa de pareja")

        val puntajeValido = puntuacion.coerceIn(1, 5)

        if (estaEnModoDemo()) {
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

        val supabase = client ?: error("Supabase no configurado")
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

    suspend fun eliminarPelicula(peliculaId: String): Result<Unit> = runCatching {
        val sesion = _estadoSesion.value as? EstadoSesionApp.ConPareja
            ?: error("No hay una sesión activa de pareja")

        if (estaEnModoDemo()) {
            _peliculas.value = _peliculas.value.filterNot { it.id == peliculaId }
            return@runCatching
        }

        val supabase = client ?: error("Supabase no configurado")
        val portadaABorrar = _peliculas.value.firstOrNull { it.id == peliculaId }?.fotoPortadaUrl
        supabase.from("peliculas").delete {
            filter {
                eq("id", peliculaId)
                eq("pareja_id", sesion.pareja.id)
            }
        }
        eliminarImagenesStorage(supabase, listOf(portadaABorrar))
        cargarPeliculasDePareja(sesion.pareja.id, sesion.pareja.miembros)
    }

    private fun PeliculaDto.toDomain(nombreCreador: String?): Pelicula = Pelicula(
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

    private fun crearPeliculasEjemplo(
        parejaId: String,
        usuario1: UsuarioPerfil,
        usuario2: UsuarioPerfil?
    ): List<Pelicula> {
        val hoy = LocalDate.now()
        val zone = ZoneId.systemDefault()
        return listOf(
            Pelicula(
                id = "peli-ejemplo-1",
                parejaId = parejaId,
                creadoPor = usuario1.id,
                nombreCreador = usuario1.nombre,
                titulo = "Interestelar",
                sinopsis = "Un grupo de astronautas viaja a través de un agujero de gusano para salvar a la humanidad.",
                fotoPortadaUrl = null,
                esVista = false,
                creadoEn = hoy.minusDays(5).atStartOfDay(zone)
            ),
            Pelicula(
                id = "peli-ejemplo-2",
                parejaId = parejaId,
                creadoPor = usuario2?.id ?: usuario1.id,
                nombreCreador = usuario2?.nombre ?: usuario1.nombre,
                titulo = "Amélie",
                sinopsis = "Una joven camarera parisina decide ayudar en secreto a cambiar la vida de las personas.",
                fotoPortadaUrl = null,
                esVista = false,
                creadoEn = hoy.minusDays(2).atStartOfDay(zone)
            ),
            Pelicula(
                id = "peli-ejemplo-3",
                parejaId = parejaId,
                creadoPor = usuario1.id,
                nombreCreador = usuario1.nombre,
                titulo = "El Viaje de Chihiro",
                sinopsis = "Chihiro entra a un mundo mágico gobernado por dioses y brujas.",
                fotoPortadaUrl = null,
                esVista = true,
                puntuacion = 5,
                comentarioResena = "Hermosa animación de Ghibli. La vimos comiendo ramen casero en una noche de lluvia 🍜🌧️",
                fechaVista = hoy.minusDays(14),
                creadoEn = hoy.minusDays(20).atStartOfDay(zone)
            )
        )
    }

    // =========================================================================
    // LATIDOS / TOQUES DE AMOR EN TIEMPO REAL
    // =========================================================================

    private fun cargarCooldownLocal(usuarioId: String) {
        val prefs = context?.getSharedPreferences("planpareja_prefs", Context.MODE_PRIVATE) ?: return
        val guardado = prefs.getLong("ultimo_toque_amor_ms_$usuarioId", 0L)
        _ultimoToqueEnviadoMillis.value = guardado
    }

    private fun guardarCooldownLocal(usuarioId: String, timestampMillis: Long) {
        _ultimoToqueEnviadoMillis.value = timestampMillis
        context?.getSharedPreferences("planpareja_prefs", Context.MODE_PRIVATE)?.edit()
            ?.putLong("ultimo_toque_amor_ms_$usuarioId", timestampMillis)
            ?.apply()
    }

    private suspend fun desuscribirCanalCambiosPareja() {
        jobRealtimeCambios?.cancel()
        jobRealtimeCambios = null
        parejaIdSuscriptaCambios = null
        val canal = canalRealtimeCambios
        canalRealtimeCambios = null
        if (canal != null) {
            runCatching { canal.unsubscribe() }
            runCatching { client?.realtime?.removeChannel(canal) }
        }
    }

    private suspend fun suscribirCanalCambiosPareja(parejaId: String) {
        val supabase = client ?: return
        if (parejaIdSuscriptaCambios == parejaId && jobRealtimeCambios?.isActive == true) {
            return
        }
        runCatching {
            desuscribirCanalCambiosPareja()
            val canal = supabase.channel("pareja_cambios_$parejaId")
            canalRealtimeCambios = canal
            parejaIdSuscriptaCambios = parejaId

            val flujoEventos = canal.postgresChangeFlow<PostgresAction>(schema = "public") {
                table = "eventos"
                filter(FilterOperation("pareja_id", FilterOperator.EQ, parejaId))
            }
            val flujoEventoFotos = canal.postgresChangeFlow<PostgresAction>(schema = "public") {
                table = "evento_fotos"
            }
            val flujoPeliculas = canal.postgresChangeFlow<PostgresAction>(schema = "public") {
                table = "peliculas"
                filter(FilterOperation("pareja_id", FilterOperator.EQ, parejaId))
            }
            val flujoMiembros = canal.postgresChangeFlow<PostgresAction>(schema = "public") {
                table = "pareja_miembros"
                filter(FilterOperation("pareja_id", FilterOperator.EQ, parejaId))
            }

            jobRealtimeCambios = scope.launch {
                launch {
                    flujoEventos.collect {
                        val actual = _estadoSesion.value as? EstadoSesionApp.ConPareja ?: return@collect
                        if (actual.pareja.id == parejaId && !actual.esDemo) {
                            runCatching { cargarEventosDePareja(parejaId, actual.pareja.miembros) }
                        }
                    }
                }
                launch {
                    flujoEventoFotos.collect {
                        val actual = _estadoSesion.value as? EstadoSesionApp.ConPareja ?: return@collect
                        if (actual.pareja.id == parejaId && !actual.esDemo) {
                            runCatching { cargarEventosDePareja(parejaId, actual.pareja.miembros) }
                        }
                    }
                }
                launch {
                    flujoPeliculas.collect {
                        val actual = _estadoSesion.value as? EstadoSesionApp.ConPareja ?: return@collect
                        if (actual.pareja.id == parejaId && !actual.esDemo) {
                            runCatching { cargarPeliculasDePareja(parejaId, actual.pareja.miembros) }
                        }
                    }
                }
                launch {
                    flujoMiembros.collect {
                        val actual = _estadoSesion.value as? EstadoSesionApp.ConPareja ?: return@collect
                        if (actual.pareja.id == parejaId && !actual.esDemo) {
                            refrescarContextoRemoto()
                        }
                    }
                }
            }
            canal.subscribe()
        }
    }

    private suspend fun desuscribirCanalLatidos() {
        jobRealtimeLatidos?.cancel()
        jobRealtimeLatidos = null
        parejaIdSuscriptaLatidos = null
        val canal = canalRealtimeLatidos
        canalRealtimeLatidos = null
        if (canal != null) {
            runCatching { canal.unsubscribe() }
            runCatching { client?.realtime?.removeChannel(canal) }
        }
    }

    private suspend fun suscribirCanalLatidos(parejaId: String, usuarioActualId: String) {
        val supabase = client ?: return
        if (parejaIdSuscriptaLatidos == parejaId && jobRealtimeLatidos?.isActive == true) {
            return
        }
        runCatching {
            desuscribirCanalLatidos()
            val canal = supabase.channel("pareja_latidos_$parejaId")
            canalRealtimeLatidos = canal
            parejaIdSuscriptaLatidos = parejaId
            jobRealtimeLatidos = scope.launch {
                canal.broadcastFlow<ToqueAmorDto>("latido").collect { dto ->
                    if (dto.enviadoPor != usuarioActualId) {
                        _toqueAmorRecibido.emit(
                            ToqueAmor(
                                id = dto.id ?: UUID.randomUUID().toString(),
                                parejaId = dto.parejaId,
                                enviadoPor = dto.enviadoPor,
                                nombreRemitente = dto.nombreRemitente,
                                creadoEn = ZonedDateTime.now()
                            )
                        )
                    }
                }
            }
            canal.subscribe()
        }
    }

    private suspend fun cargarUltimoToqueRemoto(parejaId: String, usuarioActualId: String) {
        val supabase = client ?: return
        runCatching {
            val ultimo = supabase.from("toques_amor")
                .select {
                    filter {
                        eq("pareja_id", parejaId)
                        eq("enviado_por", usuarioActualId)
                    }
                    order("creado_en", Order.DESCENDING)
                    limit(1)
                }
                .decodeSingleOrNull<ToqueAmorDto>()

            ultimo?.creadoEn?.let { ts ->
                val instantMillis = parseTimestamp(ts).toInstant().toEpochMilli()
                if (instantMillis > _ultimoToqueEnviadoMillis.value) {
                    guardarCooldownLocal(usuarioActualId, instantMillis)
                }
            }
        }
    }

    suspend fun enviarToqueAmor(): Result<Unit> = runCatching {
        val sesion = _estadoSesion.value as? EstadoSesionApp.ConPareja
            ?: error("No hay una sesión activa de pareja")

        val ahora = System.currentTimeMillis()
        val transcurrido = ahora - _ultimoToqueEnviadoMillis.value
        if (transcurrido < COOLDOWN_TOQUE_AMOR_MS) {
            val segRestantes = ((COOLDOWN_TOQUE_AMOR_MS - transcurrido + 999L) / 1000L).coerceAtLeast(1)
            error("Recargando latido... faltan $segRestantes seg ⏳")
        }

        if (estaEnModoDemo()) {
            _ultimoToqueEnviadoMillis.value = ahora
            // En demo, simulamos que la pareja responde con un latido a los 3 segundos
            scope.launch {
                delay(3000)
                val nombreCompanero = sesion.pareja.miembros.firstOrNull { it.id != sesion.usuario.id }?.nombre ?: "Mateo"
                _toqueAmorRecibido.emit(
                    ToqueAmor(
                        id = "demo-latido-${UUID.randomUUID()}",
                        parejaId = sesion.pareja.id,
                        enviadoPor = "demo-companero",
                        nombreRemitente = nombreCompanero,
                        creadoEn = ZonedDateTime.now()
                    )
                )
            }
            return@runCatching
        }

        val supabase = client ?: error("Supabase no configurado")
        val dto = ToqueAmorDto(
            parejaId = sesion.pareja.id,
            enviadoPor = sesion.usuario.id,
            nombreRemitente = sesion.usuario.nombre
        )

        // 1. Guardar en base de datos primero; solo si tiene éxito se activa el cooldown
        supabase.from("toques_amor").insert(dto)
        guardarCooldownLocal(sesion.usuario.id, ahora)

        // 2. Transmitir por canal Realtime para la pareja (best-effort; el push ya salió por webhook)
        runCatching {
            canalRealtimeLatidos?.broadcast(event = "latido", message = dto)
        }
    }

    fun sincronizarFcmToken(usuarioId: String) {
        if (estaEnModoDemo()) return
        try {
            FirebaseMessaging.getInstance().token
                .addOnSuccessListener { token ->
                    if (!token.isNullOrBlank()) {
                        scope.launch {
                            actualizarFcmToken(token, usuarioId)
                        }
                    }
                }
        } catch (_: Exception) {
            // Firebase no inicializado o sin conectividad
        }
    }

    suspend fun actualizarFcmToken(token: String, usuarioId: String? = null): Result<Unit> = runCatching {
        if (estaEnModoDemo()) return@runCatching
        val supabase = client ?: return@runCatching
        val uid = usuarioId ?: when (val s = _estadoSesion.value) {
            is EstadoSesionApp.ConPareja -> s.usuario.id
            is EstadoSesionApp.SinPareja -> s.usuario.id
            else -> null
        } ?: return@runCatching

        supabase.from("usuarios").update(mapOf("fcm_token" to token)) {
            filter { eq("id", uid) }
        }
    }

    companion object {
        const val COOLDOWN_TOQUE_AMOR_MS = 60 * 1000L // 1 minuto
    }
}

