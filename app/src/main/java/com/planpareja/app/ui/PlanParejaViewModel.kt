package com.planpareja.app.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.planpareja.app.core.util.AlmanaqueHelper
import com.planpareja.app.core.util.CeldaAlmanaque
import com.planpareja.app.core.util.ErrorMapper
import com.planpareja.app.core.util.FiltroEventos
import com.planpareja.app.domain.model.CategoriaEvento
import com.planpareja.app.domain.model.CompletarEventoInput
import com.planpareja.app.domain.model.DibujoPareja
import com.planpareja.app.domain.model.EstadoEvento
import com.planpareja.app.domain.model.EstadoSesionApp
import com.planpareja.app.domain.model.Evento
import com.planpareja.app.domain.model.GuardarPeliculaInput
import com.planpareja.app.domain.model.InvitacionActiva
import com.planpareja.app.domain.model.NuevoEventoInput
import com.planpareja.app.domain.model.Pelicula
import com.planpareja.app.domain.model.ToqueAmor
import com.planpareja.app.domain.repository.AuthRepository
import com.planpareja.app.domain.repository.DibujosRepository
import com.planpareja.app.domain.repository.EventosRepository
import com.planpareja.app.domain.repository.LatidosRepository
import com.planpareja.app.domain.repository.ParejaRepository
import com.planpareja.app.domain.repository.PeliculasRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth

data class UiFeedbackState(
    val cargandoAccion: Boolean = false,
    val mensaje: String? = null,
    val ultimoCodigoGenerado: InvitacionActiva? = null
)

class PlanParejaViewModel(
    private val authRepository: AuthRepository,
    private val parejaRepository: ParejaRepository,
    private val eventosRepository: EventosRepository,
    private val peliculasRepository: PeliculasRepository,
    private val latidosRepository: LatidosRepository,
    private val dibujosRepository: DibujosRepository
) : ViewModel() {

    val estadoSesion: StateFlow<EstadoSesionApp> = authRepository.estadoSesion
    val eventos: StateFlow<List<Evento>> = eventosRepository.eventos
    val dibujos: StateFlow<List<DibujoPareja>> = dibujosRepository.dibujos

    private val _mesSeleccionado = MutableStateFlow(YearMonth.now())
    val mesSeleccionado: StateFlow<YearMonth> = _mesSeleccionado.asStateFlow()

    private val _fechaSeleccionada = MutableStateFlow<LocalDate?>(null)
    val fechaSeleccionada: StateFlow<LocalDate?> = _fechaSeleccionada.asStateFlow()

    private val _filtroEventos = MutableStateFlow(FiltroEventos.PROXIMOS)
    val filtroEventos: StateFlow<FiltroEventos> = _filtroEventos.asStateFlow()

    private val _filtroCategoriaRecuerdos = MutableStateFlow<CategoriaEvento?>(null)
    val filtroCategoriaRecuerdos: StateFlow<CategoriaEvento?> = _filtroCategoriaRecuerdos.asStateFlow()

    private val _feedback = MutableStateFlow(UiFeedbackState())
    val feedback: StateFlow<UiFeedbackState> = _feedback.asStateFlow()

    val proximaSalidita: StateFlow<Evento?> = eventos
        .map { lista ->
            val hoy = LocalDate.now()
            lista
                .filter { it.estado != EstadoEvento.COMPLETADO && it.estado != EstadoEvento.CANCELADO }
                .filter { !it.fechaFinLocal.isBefore(hoy) }
                .minByOrNull { it.fechaInicio }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val saliditasFiltradas: StateFlow<List<Evento>> = combine(
        eventos,
        _filtroEventos,
        _fechaSeleccionada
    ) { lista, filtro, fecha ->
        AlmanaqueHelper.filtrarEventosActivos(lista, filtro, fecha)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val celdasAlmanaque: StateFlow<List<CeldaAlmanaque>> = combine(
        _mesSeleccionado,
        eventos,
        estadoSesion
    ) { mes, lista, sesion ->
        val fechaAniversario = (sesion as? EstadoSesionApp.ConPareja)?.pareja?.fechaAniversario
        AlmanaqueHelper.construirGrillaMensual(
            mes = mes,
            eventosActivos = lista,
            fechaAniversario = fechaAniversario
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val saliditasCompletadas: StateFlow<List<Evento>> = eventos
        .map { lista ->
            lista.filter { it.estado == EstadoEvento.COMPLETADO }
                .sortedByDescending { it.fechaInicio }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val cantidadRecuerdos: StateFlow<Int> = saliditasCompletadas
        .map { it.size }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    val totalFotosRecuerdos: StateFlow<Int> = saliditasCompletadas
        .map { lista ->
            lista.sumOf { ev ->
                ev.fotosRecuerdo.size + if (!ev.portadaUrl.isNullOrBlank()) 1 else 0
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    val recuerdosFiltrados: StateFlow<List<Evento>> = combine(
        saliditasCompletadas,
        _filtroCategoriaRecuerdos
    ) { completados, categoria ->
        if (categoria == null) {
            completados
        } else {
            completados.filter { it.categoria == categoria }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val peliculas: StateFlow<List<Pelicula>> = peliculasRepository.peliculas

    val pelisPorVer: StateFlow<List<Pelicula>> = peliculas
        .map { lista ->
            lista.filter { !it.esVista }
                .sortedByDescending { it.creadoEn }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val pelisVistas: StateFlow<List<Pelicula>> = peliculas
        .map { lista ->
            lista.filter { it.esVista }
                .sortedByDescending { it.fechaVista ?: it.creadoEn?.toLocalDate() ?: LocalDate.MIN }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val promedioEstrellasPelis: StateFlow<Double> = pelisVistas
        .map { vistas ->
            val puntuadas = vistas.mapNotNull { it.puntuacion }
            if (puntuadas.isNotEmpty()) {
                puntuadas.average()
            } else {
                0.0
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0.0)

    val ultimoToqueEnviadoMillis: StateFlow<Long> = latidosRepository.ultimoToqueEnviadoMillis
    val toqueAmorRecibido: SharedFlow<ToqueAmor> = latidosRepository.toqueAmorRecibido

    fun enviarToqueAmor() {
        viewModelScope.launch {
            latidosRepository.enviarToqueAmor()
                .onSuccess {
                    _feedback.update { it.copy(mensaje = "¡Latido de amor enviado a tu pareja! ❤️") }
                }
                .onFailure { err ->
                    reportarError(err, "No se pudo enviar el latido")
                }
        }
    }

    fun enviarDibujo(webpBytes: ByteArray, onEnviado: () -> Unit) {
        viewModelScope.launch {
            _feedback.update { it.copy(cargandoAccion = true) }
            dibujosRepository.enviarDibujo(webpBytes)
                .onSuccess {
                    _feedback.update {
                        it.copy(cargandoAccion = false, mensaje = "¡Dibujito enviado al widget! 🎨")
                    }
                    onEnviado()
                }
                .onFailure { err ->
                    reportarError(err, "No se pudo enviar el dibujito", detenerCarga = true)
                }
        }
    }

    fun limpiarMensaje() {
        _feedback.update { it.copy(mensaje = null) }
    }

    fun limpiarCodigoOnboarding() {
        _feedback.update { it.copy(ultimoCodigoGenerado = null) }
    }

    fun mostrarMensaje(texto: String) {
        _feedback.update { it.copy(mensaje = texto) }
    }

    fun entrarModoDemo(conParejaCreada: Boolean = true) {
        authRepository.iniciarModoDemo(saltarDirectoAPareja = conParejaCreada)
    }

    fun refrescarDatos() {
        viewModelScope.launch {
            runCatching { authRepository.refrescarTodo() }
        }
    }

    fun cerrarSesion() {
        viewModelScope.launch {
            runCatching { authRepository.cerrarSesion() }
        }
    }

    fun cambiarMesAlmanaque(deltaMeses: Long) {
        _mesSeleccionado.update { it.plusMonths(deltaMeses) }
        _fechaSeleccionada.value = null
    }

    fun irAlMesDeHoy() {
        _mesSeleccionado.value = YearMonth.now()
        _fechaSeleccionada.value = null
    }

    fun alternarSeleccionFecha(fecha: LocalDate) {
        _fechaSeleccionada.update { actual -> if (actual == fecha) null else fecha }
    }

    fun cambiarFiltroEventos(nuevo: FiltroEventos) {
        _filtroEventos.value = nuevo
    }

    fun cambiarFiltroRecuerdos(categoria: CategoriaEvento?) {
        _filtroCategoriaRecuerdos.value = categoria
    }

    fun crearPareja(
        nombrePareja: String,
        fechaInicio: LocalDate,
        onCreada: (InvitacionActiva) -> Unit = {}
    ) {
        viewModelScope.launch {
            _feedback.update { it.copy(cargandoAccion = true) }
            parejaRepository.crearPareja(nombrePareja, fechaInicio)
                .onSuccess { inv ->
                    _feedback.update {
                        it.copy(
                            cargandoAccion = false,
                            ultimoCodigoGenerado = inv,
                            mensaje = "¡Pareja creada! Compartí el código con tu pareja."
                        )
                    }
                    onCreada(inv)
                }
                .onFailure { err ->
                    reportarError(err, "No se pudo crear la pareja", detenerCarga = true)
                }
        }
    }

    fun unirseConCodigo(codigo: String, onExito: () -> Unit = {}) {
        viewModelScope.launch {
            _feedback.update { it.copy(cargandoAccion = true) }
            parejaRepository.unirseConCodigo(codigo)
                .onSuccess {
                    _feedback.update {
                        it.copy(cargandoAccion = false, mensaje = "¡Te uniste a tu pareja!")
                    }
                    onExito()
                }
                .onFailure { err ->
                    reportarError(err, "Código inválido o vencido", detenerCarga = true)
                }
        }
    }

    fun previsualizarInvitacion(codigo: String, onResultado: (com.planpareja.app.domain.model.PrevisualizacionPareja) -> Unit) {
        viewModelScope.launch {
            _feedback.update { it.copy(cargandoAccion = true) }
            parejaRepository.previsualizarInvitacion(codigo)
                .onSuccess { prev ->
                    _feedback.update { it.copy(cargandoAccion = false) }
                    onResultado(prev)
                }
                .onFailure { err ->
                    reportarError(err, "Código inválido o vencido", detenerCarga = true)
                }
        }
    }

    fun desvincularMiembro(miembroId: String) {
        viewModelScope.launch {
            _feedback.update { it.copy(cargandoAccion = true) }
            parejaRepository.desvincularMiembro(miembroId)
                .onSuccess {
                    _feedback.update {
                        it.copy(
                            cargandoAccion = false,
                            mensaje = "Miembro desvinculado. Ya podés invitar a tu pareja."
                        )
                    }
                }
                .onFailure { err ->
                    reportarError(err, "No se pudo desvincular al miembro", detenerCarga = true)
                }
        }
    }

    fun eliminarParejaDefinitivamente(onEliminada: () -> Unit = {}) {
        viewModelScope.launch {
            _feedback.update { it.copy(cargandoAccion = true) }
            parejaRepository.eliminarPareja()
                .onSuccess {
                    _feedback.update {
                        it.copy(
                            cargandoAccion = false,
                            mensaje = "Pareja eliminada correctamente"
                        )
                    }
                    onEliminada()
                }
                .onFailure { err ->
                    reportarError(err, "No se pudo eliminar la pareja", detenerCarga = true)
                }
        }
    }

    fun actualizarPerfil(nuevoNombre: String) {
        viewModelScope.launch {
            _feedback.update { it.copy(cargandoAccion = true) }
            authRepository.actualizarPerfilUsuario(nuevoNombre)
                .onSuccess {
                    _feedback.update {
                        it.copy(cargandoAccion = false, mensaje = "Perfil actualizado")
                    }
                }
                .onFailure { err ->
                    reportarError(err, "Error al actualizar", detenerCarga = true)
                }
        }
    }

    fun regenerarCodigo() {
        viewModelScope.launch {
            _feedback.update { it.copy(cargandoAccion = true) }
            parejaRepository.regenerarCodigoInvitacion()
                .onSuccess { inv ->
                    _feedback.update {
                        it.copy(
                            cargandoAccion = false,
                            ultimoCodigoGenerado = inv,
                            mensaje = "Nuevo código generado: ${inv.codigo}"
                        )
                    }
                }
                .onFailure { err ->
                    reportarError(err, "Error al regenerar", detenerCarga = true)
                }
        }
    }

    fun editarHistoriaPareja(nombre: String, fechaInicio: LocalDate) {
        viewModelScope.launch {
            _feedback.update { it.copy(cargandoAccion = true) }
            parejaRepository.actualizarDatosPareja(nombre, fechaInicio)
                .onSuccess {
                    _feedback.update {
                        it.copy(cargandoAccion = false, mensaje = "Datos de pareja actualizados")
                    }
                }
                .onFailure { err ->
                    reportarError(err, "No se pudo guardar", detenerCarga = true)
                }
        }
    }

    fun guardarEvento(input: NuevoEventoInput, onGuardado: () -> Unit) {
        viewModelScope.launch {
            _feedback.update { it.copy(cargandoAccion = true) }
            eventosRepository.guardarEvento(input)
                .onSuccess {
                    _feedback.update {
                        it.copy(
                            cargandoAccion = false,
                            mensaje = if (input.eventoEditarId == null) "¡Plan guardado!" else "Plan actualizado"
                        )
                    }
                    onGuardado()
                }
                .onFailure { err ->
                    reportarError(err, "Error al guardar el plan", detenerCarga = true)
                }
        }
    }

    fun confirmarPropuesta(eventoId: String) {
        viewModelScope.launch {
            eventosRepository.confirmarPropuesta(eventoId)
                .onSuccess {
                    _feedback.update { it.copy(mensaje = "¡Salidita confirmada!") }
                }
                .onFailure { err ->
                    reportarError(err, "No se pudo confirmar")
                }
        }
    }

    fun marcarEventoCompletado(input: CompletarEventoInput, onCompletado: () -> Unit) {
        viewModelScope.launch {
            _feedback.update { it.copy(cargandoAccion = true) }
            eventosRepository.marcarComoCompletado(input)
                .onSuccess {
                    _feedback.update {
                        it.copy(cargandoAccion = false, mensaje = "¡Guardado en su Álbum de Recuerdos!")
                    }
                    onCompletado()
                }
                .onFailure { err ->
                    reportarError(err, "Error al guardar recuerdo", detenerCarga = true)
                }
        }
    }

    fun eliminarEvento(eventoId: String) {
        viewModelScope.launch {
            eventosRepository.eliminarEvento(eventoId)
                .onSuccess {
                    _feedback.update { it.copy(mensaje = "Salidita eliminada") }
                }
                .onFailure { err ->
                    reportarError(err, "No se pudo eliminar la salidita")
                }
        }
    }

    fun guardarPelicula(
        titulo: String,
        sinopsis: String?,
        fotoBytes: ByteArray?,
        onCompletado: (Boolean) -> Unit
    ) {
        viewModelScope.launch {
            _feedback.update { it.copy(cargandoAccion = true) }
            val input = GuardarPeliculaInput(
                titulo = titulo,
                sinopsis = sinopsis,
                nuevaPortadaBytes = fotoBytes
            )
            val res = peliculasRepository.guardarPelicula(input)
            val mensaje = if (res.isSuccess) {
                "Película agregada a la lista 🎬"
            } else {
                val err = res.exceptionOrNull()
                if (err != null) ErrorMapper.registrarSiDebug("PlanParejaVM", err)
                err?.let { ErrorMapper.mensajeAmigable(it, "No se pudo guardar la película") }
                    ?: "No se pudo guardar la película"
            }
            _feedback.update {
                it.copy(
                    cargandoAccion = false,
                    mensaje = mensaje
                )
            }
            onCompletado(res.isSuccess)
        }
    }

    fun marcarPeliculaVista(
        peliculaId: String,
        puntuacion: Int,
        comentario: String?,
        fechaVista: LocalDate = LocalDate.now(),
        onCompletado: (Boolean) -> Unit
    ) {
        viewModelScope.launch {
            _feedback.update { it.copy(cargandoAccion = true) }
            val res = peliculasRepository.marcarPeliculaVista(
                peliculaId = peliculaId,
                puntuacion = puntuacion,
                comentario = comentario,
                fechaVista = fechaVista
            )
            val mensaje = if (res.isSuccess) {
                "¡Película marcada como vista! 🍿"
            } else {
                val err = res.exceptionOrNull()
                if (err != null) ErrorMapper.registrarSiDebug("PlanParejaVM", err)
                err?.let { ErrorMapper.mensajeAmigable(it, "No se pudo actualizar la película") }
                    ?: "No se pudo actualizar la película"
            }
            _feedback.update {
                it.copy(
                    cargandoAccion = false,
                    mensaje = mensaje
                )
            }
            onCompletado(res.isSuccess)
        }
    }

    fun eliminarPelicula(peliculaId: String) {
        viewModelScope.launch {
            peliculasRepository.eliminarPelicula(peliculaId)
                .onSuccess {
                    _feedback.update { it.copy(mensaje = "Película eliminada") }
                }
                .onFailure { err ->
                    reportarError(err, "No se pudo eliminar la película")
                }
        }
    }

    fun refrescarDibujosEnPrimerPlano() {
        viewModelScope.launch {
            dibujosRepository.refrescarDibujos()
        }
    }

    private fun reportarError(err: Throwable, fallback: String, detenerCarga: Boolean = false) {
        ErrorMapper.registrarSiDebug("PlanParejaVM", err)
        val amigable = ErrorMapper.mensajeAmigable(err, fallback)
        _feedback.update {
            if (detenerCarga) it.copy(cargandoAccion = false, mensaje = amigable)
            else it.copy(mensaje = amigable)
        }
    }
}

