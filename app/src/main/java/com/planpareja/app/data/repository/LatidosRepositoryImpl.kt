package com.planpareja.app.data.repository

import android.content.Context
import com.planpareja.app.data.remote.dto.ToqueAmorDto
import com.planpareja.app.data.remote.parseTimestamp
import com.planpareja.app.domain.model.EstadoSesionApp
import com.planpareja.app.domain.model.ToqueAmor
import com.planpareja.app.domain.repository.LatidosRepository
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.query.Order
import io.github.jan.supabase.realtime.RealtimeChannel
import io.github.jan.supabase.realtime.broadcast
import io.github.jan.supabase.realtime.broadcastFlow
import io.github.jan.supabase.realtime.channel
import io.github.jan.supabase.realtime.realtime
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.time.ZonedDateTime
import java.util.UUID

class LatidosRepositoryImpl(
    private val context: Context?,
    private val sessionStore: SessionStore
) : LatidosRepository {

    private val _ultimoToqueEnviadoMillis = MutableStateFlow(0L)
    override val ultimoToqueEnviadoMillis: StateFlow<Long> = _ultimoToqueEnviadoMillis.asStateFlow()

    private val _toqueAmorRecibido = MutableSharedFlow<ToqueAmor>(extraBufferCapacity = 1)
    override val toqueAmorRecibido: SharedFlow<ToqueAmor> = _toqueAmorRecibido.asSharedFlow()

    private var canalRealtimeLatidos: RealtimeChannel? = null
    private var jobRealtimeLatidos: Job? = null
    private var parejaIdSuscriptaLatidos: String? = null

    internal fun resetearCooldown() {
        _ultimoToqueEnviadoMillis.value = 0L
    }

    internal fun cargarCooldownLocal(usuarioId: String) {
        val prefs = context?.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE) ?: return
        val guardado = prefs.getLong("ultimo_toque_amor_ms_$usuarioId", 0L)
        _ultimoToqueEnviadoMillis.value = guardado
    }

    private fun guardarCooldownLocal(usuarioId: String, timestampMillis: Long) {
        _ultimoToqueEnviadoMillis.value = timestampMillis
        context?.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)?.edit()
            ?.putLong("ultimo_toque_amor_ms_$usuarioId", timestampMillis)
            ?.apply()
    }

    internal suspend fun desuscribirCanalLatidos() {
        jobRealtimeLatidos?.cancel()
        jobRealtimeLatidos = null
        parejaIdSuscriptaLatidos = null
        val canal = canalRealtimeLatidos
        canalRealtimeLatidos = null
        if (canal != null) {
            runCatching { canal.unsubscribe() }
            runCatching { sessionStore.client?.realtime?.removeChannel(canal) }
        }
    }

    internal suspend fun suscribirCanalLatidos(parejaId: String, usuarioActualId: String) {
        val supabase = sessionStore.client ?: return
        if (parejaIdSuscriptaLatidos == parejaId && jobRealtimeLatidos?.isActive == true) {
            return
        }
        runCatching {
            desuscribirCanalLatidos()
            val canal = supabase.channel("pareja_latidos_$parejaId")
            canalRealtimeLatidos = canal
            parejaIdSuscriptaLatidos = parejaId
            jobRealtimeLatidos = sessionStore.scope.launch {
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

    internal suspend fun cargarUltimoToqueRemoto(parejaId: String, usuarioActualId: String) {
        val supabase = sessionStore.client ?: return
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

    override suspend fun enviarToqueAmor(): Result<Unit> = runCatching {
        val sesion = sessionStore.estadoSesion.value as? EstadoSesionApp.ConPareja
            ?: error("No hay una sesión activa de pareja")

        val ahora = System.currentTimeMillis()
        val transcurrido = ahora - _ultimoToqueEnviadoMillis.value
        if (transcurrido < LatidosRepository.COOLDOWN_TOQUE_AMOR_MS) {
            val segRestantes = ((LatidosRepository.COOLDOWN_TOQUE_AMOR_MS - transcurrido + 999L) / 1000L).coerceAtLeast(1)
            error("Recargando latido... faltan $segRestantes seg ⏳")
        }

        if (sessionStore.estaEnModoDemo()) {
            _ultimoToqueEnviadoMillis.value = ahora
            sessionStore.scope.launch {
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

        val supabase = sessionStore.client ?: error("Supabase no configurado")
        val dto = ToqueAmorDto(
            parejaId = sesion.pareja.id,
            enviadoPor = sesion.usuario.id,
            nombreRemitente = sesion.usuario.nombre
        )

        supabase.from("toques_amor").insert(dto)
        guardarCooldownLocal(sesion.usuario.id, ahora)

        runCatching {
            canalRealtimeLatidos?.broadcast(event = "latido", message = dto)
        }
    }

    companion object {
        private const val PREFS_NAME = "planpareja_prefs"
    }
}
