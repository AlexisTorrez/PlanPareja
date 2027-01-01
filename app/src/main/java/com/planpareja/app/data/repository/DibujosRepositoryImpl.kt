package com.planpareja.app.data.repository

import android.content.Context
import com.planpareja.app.data.remote.StorageMediaDataSource
import com.planpareja.app.data.remote.dto.DibujoParejaDto
import com.planpareja.app.data.remote.parseTimestamp
import com.planpareja.app.domain.model.DibujoPareja
import com.planpareja.app.domain.model.EstadoSesionApp
import com.planpareja.app.domain.model.UsuarioPerfil
import com.planpareja.app.domain.repository.DibujosRepository
import com.planpareja.app.ui.widget.WidgetDibujosStorage
import io.github.jan.supabase.postgrest.from
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.time.ZonedDateTime

class DibujosRepositoryImpl(
    private val context: Context?,
    private val sessionStore: SessionStore,
    private val storageMedia: StorageMediaDataSource
) : DibujosRepository {

    private val _dibujos = MutableStateFlow<List<DibujoPareja>>(emptyList())
    override val dibujos: StateFlow<List<DibujoPareja>> = _dibujos.asStateFlow()

    @Volatile
    private var ultimoRefrescoMs = 0L

    internal fun establecerDibujos(lista: List<DibujoPareja>) {
        _dibujos.value = lista
    }

    override suspend fun refrescarDibujos() {
        val sesion = sessionStore.estadoSesion.value as? EstadoSesionApp.ConPareja ?: return
        if (sesion.esDemo) return
        val ahora = System.currentTimeMillis()
        if (ahora - ultimoRefrescoMs < 3_000L) return
        ultimoRefrescoMs = ahora
        runCatching {
            cargarDibujosDePareja(sesion.pareja.id, sesion.usuario.id, sesion.pareja.miembros)
        }
    }

    internal suspend fun cargarDibujosDePareja(
        parejaId: String,
        usuarioActualId: String,
        miembros: List<UsuarioPerfil>
    ) {
        val supabase = sessionStore.client ?: return
        val dtos = runCatching {
            supabase.from("dibujos_pareja")
                .select {
                    filter { eq("pareja_id", parejaId) }
                }
                .decodeList<DibujoParejaDto>()
        }.getOrDefault(emptyList())

        val rutas = dtos.map { it.storagePath }
        storageMedia.invalidarCacheRutas(rutas)
        val urlsFirmadas = storageMedia.resolverUrlsImagenesPrivadas(rutas)
        val nombres = miembros.associate { it.id to it.nombre }

        val dominio = dtos.map { dto ->
            val ruta = storageMedia.extraerRutaStorage(dto.storagePath) ?: dto.storagePath
            DibujoPareja(
                parejaId = dto.parejaId,
                autorId = dto.autorId,
                storagePath = dto.storagePath,
                urlFirmada = urlsFirmadas[ruta],
                actualizadoEn = dto.actualizadoEn?.let { parseTimestamp(it) } ?: ZonedDateTime.now()
            )
        }
        _dibujos.value = dominio

        // Sincronizar caché del Widget Glance en segundo plano
        val ctx = context ?: return
        sessionStore.scope.launch {
            dominio.forEach { d ->
                val url = d.urlFirmada ?: return@forEach
                val esPropio = d.autorId == usuarioActualId
                WidgetDibujosStorage.descargarYGuardarDesdeUrl(
                    context = ctx,
                    signedUrl = url,
                    esPropio = esPropio,
                    nombreAutor = if (!esPropio) nombres[d.autorId] else null
                )
            }
        }
    }

    override suspend fun enviarDibujo(webpBytes: ByteArray): Result<Unit> = runCatching {
        val sesion = sessionStore.estadoSesion.value as? EstadoSesionApp.ConPareja
            ?: error("Debés estar en una pareja para enviar dibujitos")

        if (sessionStore.estaEnModoDemo()) {
            context?.let {
                WidgetDibujosStorage.guardarBytesPropioYActualizarWidget(it, webpBytes)
            }
            val rutaLocal = context?.let { WidgetDibujosStorage.archivoPropio(it).toURI().toString() }
            val nuevo = DibujoPareja(
                parejaId = sesion.pareja.id,
                autorId = sesion.usuario.id,
                storagePath = "demo/${sesion.usuario.id}.webp",
                urlFirmada = rutaLocal,
                actualizadoEn = ZonedDateTime.now()
            )
            _dibujos.value = _dibujos.value.filterNot { it.autorId == sesion.usuario.id } + nuevo
            return@runCatching
        }

        val supabase = sessionStore.client ?: error("Supabase no configurado")
        val ruta = "${sesion.pareja.id}/dibujos/${sesion.usuario.id}.webp"

        storageMedia.subirDibujoUpsert(supabase, ruta, webpBytes)

        val dto = DibujoParejaDto(
            parejaId = sesion.pareja.id,
            autorId = sesion.usuario.id,
            storagePath = ruta,
            actualizadoEn = ZonedDateTime.now().toOffsetDateTime().toString()
        )
        supabase.from("dibujos_pareja").upsert(dto)

        context?.let {
            WidgetDibujosStorage.guardarBytesPropioYActualizarWidget(it, webpBytes)
        }
        cargarDibujosDePareja(sesion.pareja.id, sesion.usuario.id, sesion.pareja.miembros)
    }
}
