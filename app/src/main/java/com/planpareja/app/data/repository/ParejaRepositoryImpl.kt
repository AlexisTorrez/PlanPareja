package com.planpareja.app.data.repository

import com.planpareja.app.data.demo.DemoDataFactory
import com.planpareja.app.data.remote.StorageMediaDataSource
import com.planpareja.app.data.remote.dto.CrearParejaRpcResponse
import com.planpareja.app.data.remote.dto.DesvincularMiembroRpcResponse
import com.planpareja.app.data.remote.dto.ParejaUpdateDto
import com.planpareja.app.data.remote.dto.PrevisualizarInvitacionRpcResponse
import com.planpareja.app.data.remote.dto.UnirseParejaRpcResponse
import com.planpareja.app.data.remote.parseTimestamp
import com.planpareja.app.domain.model.EstadoSesionApp
import com.planpareja.app.domain.model.InvitacionActiva
import com.planpareja.app.domain.model.ParejaInfo
import com.planpareja.app.domain.model.PrevisualizacionPareja
import com.planpareja.app.domain.model.UsuarioPerfil
import com.planpareja.app.domain.repository.ParejaRepository
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.postgrest
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import java.time.LocalDate
import java.time.ZonedDateTime
import java.util.UUID

class ParejaRepositoryImpl(
    private val sessionStore: SessionStore,
    private val syncManager: SessionSyncManager,
    private val storageMedia: StorageMediaDataSource,
    private val eventosRepo: EventosRepositoryImpl
) : ParejaRepository {

    override suspend fun crearPareja(
        nombrePareja: String,
        fechaInicioRelacion: LocalDate
    ): Result<InvitacionActiva> = runCatching {
        val actual = sessionStore.estadoSesion.value
        if (sessionStore.estaEnModoDemo()) {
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
            eventosRepo.establecerEventos(DemoDataFactory.crearEventosEjemplo(pareja.id, usuario, null))
            sessionStore.actualizarEstado(EstadoSesionApp.ConPareja(usuario, pareja, esDemo = true))
            return@runCatching inv
        }

        val supabase = sessionStore.client ?: error("Falta configurar SUPABASE_URL en local.properties")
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
        syncManager.refrescarContextoRemoto()
        inv
    }

    override suspend fun previsualizarInvitacion(codigo: String): Result<PrevisualizacionPareja> = runCatching {
        val limpio = codigo.uppercase().replace(Regex("[^A-Z0-9]"), "")
        require(limpio.length >= 6) { "Ingresá un código válido de invitación." }

        if (sessionStore.estaEnModoDemo()) {
            return@runCatching PrevisualizacionPareja(
                parejaId = "demo-pareja-1",
                parejaNombre = "Sofía & Mateo",
                creadorNombre = "Sofía"
            )
        }

        val supabase = sessionStore.client ?: error("Falta configurar SUPABASE_URL en local.properties")
        val res = supabase.postgrest.rpc(
            function = "previsualizar_invitacion",
            parameters = buildJsonObject { put("p_codigo", limpio) }
        ).decodeAs<PrevisualizarInvitacionRpcResponse>()

        res.error?.let { error(it) }

        PrevisualizacionPareja(
            parejaId = res.parejaId ?: error("Respuesta inválida del servidor"),
            parejaNombre = res.parejaNombre ?: error("Respuesta inválida del servidor"),
            creadorNombre = res.creadorNombre ?: error("Respuesta inválida del servidor"),
            creadorAvatarUrl = res.creadorAvatarUrl
        )
    }

    override suspend fun unirseConCodigo(codigo: String): Result<Unit> = runCatching {
        val limpio = codigo.uppercase().replace(Regex("[^A-Z0-9]"), "")
        require(limpio.length >= 6) { "Ingresá un código válido de invitación." }

        if (sessionStore.estaEnModoDemo()) {
            syncManager.iniciarModoDemo(saltarDirectoAPareja = true)
            return@runCatching
        }

        val supabase = sessionStore.client ?: error("Falta configurar SUPABASE_URL en local.properties")
        val res = supabase.postgrest.rpc(
            function = "unirse_con_codigo",
            parameters = buildJsonObject { put("p_codigo", limpio) }
        ).decodeAs<UnirseParejaRpcResponse>()

        res.error?.let { error(it) }

        syncManager.refrescarContextoRemoto()
    }

    override suspend fun desvincularMiembro(miembroId: String): Result<Unit> = runCatching {
        val sesion = sessionStore.estadoSesion.value as? EstadoSesionApp.ConPareja
            ?: error("No hay una pareja activa")

        if (sessionStore.estaEnModoDemo()) {
            val nuevoCodigo = InvitacionActiva(
                codigo = "AMOR2026",
                expiraEn = ZonedDateTime.now().plusHours(48)
            )
            val usuarioActual = sesion.usuario
            val parejaActualizada = sesion.pareja.copy(
                miembros = listOf(usuarioActual),
                invitacionActiva = nuevoCodigo
            )
            sessionStore.actualizarEstado(
                EstadoSesionApp.ConPareja(
                    usuario = usuarioActual,
                    pareja = parejaActualizada,
                    esDemo = true
                )
            )
            return@runCatching
        }

        val supabase = sessionStore.client ?: error("Supabase no configurado")
        supabase.postgrest.rpc(
            function = "desvincular_miembro_pareja",
            parameters = buildJsonObject {
                put("p_pareja_id", sesion.pareja.id)
                put("p_miembro_id", miembroId)
            }
        ).decodeAs<DesvincularMiembroRpcResponse>()

        syncManager.refrescarContextoRemoto()
    }

    override suspend fun eliminarPareja(): Result<Unit> = runCatching {
        val sesion = sessionStore.estadoSesion.value as? EstadoSesionApp.ConPareja
            ?: error("No hay una pareja activa")

        if (sessionStore.estaEnModoDemo()) {
            eventosRepo.establecerEventos(emptyList())
            sessionStore.actualizarEstado(
                EstadoSesionApp.SinPareja(
                    usuario = sesion.usuario,
                    esDemo = true
                )
            )
            return@runCatching
        }

        val supabase = sessionStore.client ?: error("Supabase no configurado")
        storageMedia.eliminarCarpetaPareja(supabase, sesion.pareja.id)
        supabase.postgrest.rpc(
            function = "eliminar_pareja",
            parameters = buildJsonObject { put("p_pareja_id", sesion.pareja.id) }
        )

        syncManager.refrescarContextoRemoto()
    }

    override suspend fun regenerarCodigoInvitacion(): Result<InvitacionActiva> = runCatching {
        val sesion = sessionStore.estadoSesion.value as? EstadoSesionApp.ConPareja
            ?: error("No hay una pareja activa")

        if (sessionStore.estaEnModoDemo()) {
            val nuevo = InvitacionActiva(
                codigo = UUID.randomUUID().toString().replace("-", "").take(8).uppercase(),
                expiraEn = ZonedDateTime.now().plusHours(48)
            )
            sessionStore.actualizarEstado(
                sesion.copy(pareja = sesion.pareja.copy(invitacionActiva = nuevo))
            )
            return@runCatching nuevo
        }

        val supabase = sessionStore.client ?: error("Supabase no configurado")
        val res = supabase.postgrest.rpc(
            function = "regenerar_codigo_invitacion",
            parameters = buildJsonObject { put("p_pareja_id", sesion.pareja.id) }
        ).decodeAs<CrearParejaRpcResponse>()

        syncManager.refrescarContextoRemoto()
        InvitacionActiva(codigo = res.codigo, expiraEn = parseTimestamp(res.expiraEn))
    }

    override suspend fun actualizarDatosPareja(
        nuevoNombre: String,
        nuevaFechaAniversario: LocalDate
    ): Result<Unit> = runCatching {
        val sesion = sessionStore.estadoSesion.value as? EstadoSesionApp.ConPareja
            ?: error("No hay pareja activa")

        if (sessionStore.estaEnModoDemo()) {
            sessionStore.actualizarEstado(
                sesion.copy(
                    pareja = sesion.pareja.copy(
                        nombre = nuevoNombre.trim().ifEmpty { sesion.pareja.nombre },
                        fechaAniversario = nuevaFechaAniversario
                    )
                )
            )
            return@runCatching
        }

        val supabase = sessionStore.client ?: error("Supabase no configurado")
        supabase.from("parejas").update(
            ParejaUpdateDto(
                nombre = nuevoNombre.trim().ifEmpty { sesion.pareja.nombre },
                fechaAniversario = nuevaFechaAniversario.toString()
            )
        ) {
            filter { eq("id", sesion.pareja.id) }
        }
        syncManager.refrescarContextoRemoto()
    }
}
