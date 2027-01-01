package com.planpareja.app.data.repository

import com.google.firebase.messaging.FirebaseMessaging
import com.planpareja.app.data.demo.DemoDataFactory
import com.planpareja.app.data.remote.dto.ContextoParejaRpcResponse
import com.planpareja.app.data.remote.parseTimestamp
import com.planpareja.app.data.remote.toDomain
import com.planpareja.app.domain.model.EstadoSesionApp
import com.planpareja.app.domain.model.InvitacionActiva
import com.planpareja.app.domain.model.ParejaInfo
import com.planpareja.app.domain.model.UsuarioPerfil
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.status.SessionStatus
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.query.filter.FilterOperation
import io.github.jan.supabase.postgrest.query.filter.FilterOperator
import io.github.jan.supabase.realtime.PostgresAction
import io.github.jan.supabase.realtime.RealtimeChannel
import io.github.jan.supabase.realtime.channel
import io.github.jan.supabase.realtime.postgresChangeFlow
import io.github.jan.supabase.realtime.realtime
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.ZonedDateTime

/**
 * Coordina el ciclo de vida de la sesión (remota y demo), la carga inicial de datos
 * de pareja y las suscripciones Realtime a cambios en Supabase.
 */
class SessionSyncManager(
    private val sessionStore: SessionStore,
    private val eventosRepo: EventosRepositoryImpl,
    private val peliculasRepo: PeliculasRepositoryImpl,
    private val latidosRepo: LatidosRepositoryImpl,
    private val dibujosRepo: DibujosRepositoryImpl
) {
    private var canalRealtimeCambios: RealtimeChannel? = null
    private var jobRealtimeCambios: Job? = null
    private var parejaIdSuscriptaCambios: String? = null

    init {
        val client = sessionStore.client
        if (client == null) {
            sessionStore.actualizarEstado(EstadoSesionApp.NoAutenticado)
        } else {
            sessionStore.scope.launch {
                client.auth.sessionStatus.collect { status ->
                    if (sessionStore.enModoDemo) return@collect
                    when (status) {
                        is SessionStatus.Initializing -> {
                            sessionStore.actualizarEstado(EstadoSesionApp.Cargando)
                        }
                        is SessionStatus.Authenticated -> {
                            refrescarContextoRemoto()
                        }
                        is SessionStatus.NotAuthenticated,
                        is SessionStatus.RefreshFailure -> {
                            limpiarEstadoYLimpiaRealtime()
                            sessionStore.actualizarEstado(EstadoSesionApp.NoAutenticado)
                        }
                    }
                }
            }
        }
    }

    fun iniciarModoDemo(saltarDirectoAPareja: Boolean = true) {
        sessionStore.enModoDemo = true
        val usuarioDemo = DemoDataFactory.usuarioDemo()
        val companeroDemo = DemoDataFactory.companeroDemo()

        if (!saltarDirectoAPareja) {
            eventosRepo.establecerEventos(emptyList())
            peliculasRepo.establecerPeliculas(emptyList())
            dibujosRepo.establecerDibujos(emptyList())
            sessionStore.actualizarEstado(EstadoSesionApp.SinPareja(usuario = usuarioDemo, esDemo = true))
            return
        }

        val parejaDemo = DemoDataFactory.parejaDemo(usuarioDemo, companeroDemo)
        eventosRepo.establecerEventos(
            DemoDataFactory.crearEventosEjemplo(parejaDemo.id, usuarioDemo, companeroDemo)
        )
        peliculasRepo.establecerPeliculas(
            DemoDataFactory.crearPeliculasEjemplo(parejaDemo.id, usuarioDemo, companeroDemo)
        )
        sessionStore.actualizarEstado(
            EstadoSesionApp.ConPareja(
                usuario = usuarioDemo,
                pareja = parejaDemo,
                esDemo = true
            )
        )
    }

    suspend fun cerrarSesion() {
        latidosRepo.desuscribirCanalLatidos()
        desuscribirCanalCambiosPareja()
        val usuarioActualId = when (val s = sessionStore.estadoSesion.value) {
            is EstadoSesionApp.ConPareja -> s.usuario.id
            is EstadoSesionApp.SinPareja -> s.usuario.id
            else -> null
        }

        if (sessionStore.estaEnModoDemo()) {
            sessionStore.enModoDemo = false
            eventosRepo.establecerEventos(emptyList())
            peliculasRepo.establecerPeliculas(emptyList())
            dibujosRepo.establecerDibujos(emptyList())
            latidosRepo.resetearCooldown()
            sessionStore.actualizarEstado(EstadoSesionApp.NoAutenticado)
            return
        }

        if (usuarioActualId != null) {
            runCatching {
                sessionStore.client?.from("usuarios")
                    ?.update(mapOf<String, String?>("fcm_token" to null)) {
                        filter { eq("id", usuarioActualId) }
                    }
            }
        }

        runCatching { sessionStore.client?.auth?.signOut() }
        eventosRepo.establecerEventos(emptyList())
        peliculasRepo.establecerPeliculas(emptyList())
        dibujosRepo.establecerDibujos(emptyList())
        latidosRepo.resetearCooldown()
        sessionStore.actualizarEstado(EstadoSesionApp.NoAutenticado)
    }

    suspend fun refrescarContextoRemoto() {
        runCatching {
            val supabase = sessionStore.client ?: return
            val authUser = supabase.auth.currentUserOrNull() ?: run {
                latidosRepo.desuscribirCanalLatidos()
                desuscribirCanalCambiosPareja()
                sessionStore.actualizarEstado(EstadoSesionApp.NoAutenticado)
                return
            }

            latidosRepo.cargarCooldownLocal(authUser.id)

            val contexto = supabase.postgrest.rpc("obtener_contexto_pareja")
                .decodeAsOrNull<ContextoParejaRpcResponse>()

            val perfil = contexto?.usuario?.toDomain() ?: UsuarioPerfil(
                id = authUser.id,
                email = authUser.email.orEmpty(),
                nombre = authUser.userMetadata?.get("full_name")?.toString()?.trim('"')
                    ?: authUser.email?.substringBefore("@")
                    ?: "Usuario"
            )

            sincronizarFcmToken(perfil.id)

            val parejaContexto = contexto?.pareja
            if (parejaContexto == null) {
                latidosRepo.desuscribirCanalLatidos()
                eventosRepo.establecerEventos(emptyList())
                peliculasRepo.establecerPeliculas(emptyList())
                dibujosRepo.establecerDibujos(emptyList())
                sessionStore.actualizarEstado(EstadoSesionApp.SinPareja(usuario = perfil, esDemo = false))
                return
            }

            val miembrosPerfiles = parejaContexto.miembros.map { it.toDomain() }
                .ifEmpty { listOf(perfil) }

            val invitacionActiva = parejaContexto.invitacionActiva?.let { inv ->
                val expira = parseTimestamp(inv.expiraEn)
                if (expira.isAfter(ZonedDateTime.now())) {
                    InvitacionActiva(codigo = inv.codigo, expiraEn = expira)
                } else {
                    null
                }
            }

            val parejaInfo = ParejaInfo(
                id = parejaContexto.id,
                nombre = parejaContexto.nombre,
                fechaAniversario = parejaContexto.fechaAniversario?.let { runCatching { LocalDate.parse(it) }.getOrNull() },
                creadorId = parejaContexto.creadorId,
                miembros = miembrosPerfiles,
                invitacionActiva = invitacionActiva
            )

            sessionStore.actualizarEstado(
                EstadoSesionApp.ConPareja(
                    usuario = perfil,
                    pareja = parejaInfo,
                    esDemo = false
                )
            )

            coroutineScope {
                launch { eventosRepo.cargarEventosDePareja(parejaInfo.id, miembrosPerfiles) }
                launch { runCatching { peliculasRepo.cargarPeliculasDePareja(parejaInfo.id, miembrosPerfiles) } }
                launch { runCatching { dibujosRepo.cargarDibujosDePareja(parejaInfo.id, perfil.id, miembrosPerfiles) } }
                launch { latidosRepo.suscribirCanalLatidos(parejaInfo.id, perfil.id) }
                launch { suscribirCanalCambiosPareja(parejaInfo.id) }
                launch { latidosRepo.cargarUltimoToqueRemoto(parejaInfo.id, perfil.id) }
            }
        }
    }

    fun sincronizarFcmToken(usuarioId: String) {
        if (sessionStore.estaEnModoDemo()) return
        try {
            FirebaseMessaging.getInstance().token
                .addOnSuccessListener { token ->
                    if (!token.isNullOrBlank()) {
                        sessionStore.scope.launch {
                            actualizarFcmToken(token, usuarioId)
                        }
                    }
                }
        } catch (_: Exception) {
            // Firebase no inicializado o sin conectividad
        }
    }

    suspend fun actualizarFcmToken(token: String, usuarioId: String? = null): Result<Unit> = runCatching {
        if (sessionStore.estaEnModoDemo()) return@runCatching
        val supabase = sessionStore.client ?: return@runCatching
        val uid = usuarioId ?: when (val s = sessionStore.estadoSesion.value) {
            is EstadoSesionApp.ConPareja -> s.usuario.id
            is EstadoSesionApp.SinPareja -> s.usuario.id
            else -> null
        } ?: return@runCatching

        supabase.from("usuarios").update(mapOf("fcm_token" to token)) {
            filter { eq("id", uid) }
        }
    }

    private suspend fun limpiarEstadoYLimpiaRealtime() {
        latidosRepo.desuscribirCanalLatidos()
        desuscribirCanalCambiosPareja()
        eventosRepo.establecerEventos(emptyList())
        peliculasRepo.establecerPeliculas(emptyList())
        latidosRepo.resetearCooldown()
    }

    private suspend fun desuscribirCanalCambiosPareja() {
        jobRealtimeCambios?.cancel()
        jobRealtimeCambios = null
        parejaIdSuscriptaCambios = null
        val canal = canalRealtimeCambios
        canalRealtimeCambios = null
        if (canal != null) {
            runCatching { canal.unsubscribe() }
            runCatching { sessionStore.client?.realtime?.removeChannel(canal) }
        }
    }

    private suspend fun suscribirCanalCambiosPareja(parejaId: String) {
        val supabase = sessionStore.client ?: return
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
            val flujoDibujos = canal.postgresChangeFlow<PostgresAction>(schema = "public") {
                table = "dibujos_pareja"
                filter(FilterOperation("pareja_id", FilterOperator.EQ, parejaId))
            }

            jobRealtimeCambios = sessionStore.scope.launch {
                launch {
                    flujoEventos.collect {
                        val actual = sessionStore.estadoSesion.value as? EstadoSesionApp.ConPareja ?: return@collect
                        if (actual.pareja.id == parejaId && !actual.esDemo) {
                            runCatching { eventosRepo.cargarEventosDePareja(parejaId, actual.pareja.miembros) }
                        }
                    }
                }
                launch {
                    flujoEventoFotos.collect {
                        val actual = sessionStore.estadoSesion.value as? EstadoSesionApp.ConPareja ?: return@collect
                        if (actual.pareja.id == parejaId && !actual.esDemo) {
                            runCatching { eventosRepo.cargarEventosDePareja(parejaId, actual.pareja.miembros) }
                        }
                    }
                }
                launch {
                    flujoPeliculas.collect {
                        val actual = sessionStore.estadoSesion.value as? EstadoSesionApp.ConPareja ?: return@collect
                        if (actual.pareja.id == parejaId && !actual.esDemo) {
                            runCatching { peliculasRepo.cargarPeliculasDePareja(parejaId, actual.pareja.miembros) }
                        }
                    }
                }
                launch {
                    flujoMiembros.collect {
                        val actual = sessionStore.estadoSesion.value as? EstadoSesionApp.ConPareja ?: return@collect
                        if (actual.pareja.id == parejaId && !actual.esDemo) {
                            refrescarContextoRemoto()
                        }
                    }
                }
                launch {
                    flujoDibujos.collect {
                        val actual = sessionStore.estadoSesion.value as? EstadoSesionApp.ConPareja ?: return@collect
                        if (actual.pareja.id == parejaId && !actual.esDemo) {
                            runCatching {
                                dibujosRepo.cargarDibujosDePareja(parejaId, actual.usuario.id, actual.pareja.miembros)
                            }
                        }
                    }
                }
            }
            canal.subscribe()
        }
    }
}
