package com.planpareja.app.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.planpareja.app.core.util.FiltroEventos
import com.planpareja.app.data.repository.EstadoSesionApp
import com.planpareja.app.data.repository.PlanParejaRepository
import com.planpareja.app.domain.model.CategoriaEvento
import com.planpareja.app.domain.model.CompletarEventoInput
import com.planpareja.app.domain.model.Evento
import com.planpareja.app.domain.model.InvitacionActiva
import com.planpareja.app.domain.model.NuevoEventoInput
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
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
    private val repository: PlanParejaRepository
) : ViewModel() {

    val estadoSesion: StateFlow<EstadoSesionApp> = repository.estadoSesion
    val eventos: StateFlow<List<Evento>> = repository.eventos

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
        repository.iniciarModoDemo(saltarDirectoAPareja = conParejaCreada)
    }

    fun refrescarDatos() {
        viewModelScope.launch {
            repository.refrescarTodo()
        }
    }

    fun cerrarSesion() {
        viewModelScope.launch {
            repository.cerrarSesion()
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
            repository.crearPareja(nombrePareja, fechaInicio)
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
                    _feedback.update {
                        it.copy(
                            cargandoAccion = false,
                            mensaje = err.message ?: "No se pudo crear la pareja"
                        )
                    }
                }
        }
    }

    fun unirseConCodigo(codigo: String, onExito: () -> Unit = {}) {
        viewModelScope.launch {
            _feedback.update { it.copy(cargandoAccion = true) }
            repository.unirseConCodigo(codigo)
                .onSuccess {
                    _feedback.update {
                        it.copy(cargandoAccion = false, mensaje = "¡Te uniste a tu pareja!")
                    }
                    onExito()
                }
                .onFailure { err ->
                    _feedback.update {
                        it.copy(
                            cargandoAccion = false,
                            mensaje = err.message ?: "Código inválido o vencido"
                        )
                    }
                }
        }
    }

    fun previsualizarInvitacion(codigo: String, onResultado: (com.planpareja.app.domain.model.PrevisualizacionPareja) -> Unit) {
        viewModelScope.launch {
            _feedback.update { it.copy(cargandoAccion = true) }
            repository.previsualizarInvitacion(codigo)
                .onSuccess { prev ->
                    _feedback.update { it.copy(cargandoAccion = false) }
                    onResultado(prev)
                }
                .onFailure { err ->
                    _feedback.update {
                        it.copy(
                            cargandoAccion = false,
                            mensaje = err.message ?: "Código inválido o vencido"
                        )
                    }
                }
        }
    }

    fun desvincularMiembro(miembroId: String) {
        viewModelScope.launch {
            _feedback.update { it.copy(cargandoAccion = true) }
            repository.desvincularMiembro(miembroId)
                .onSuccess {
                    _feedback.update {
                        it.copy(
                            cargandoAccion = false,
                            mensaje = "Miembro desvinculado. Ya podés invitar a tu pareja."
                        )
                    }
                }
                .onFailure { err ->
                    _feedback.update {
                        it.copy(
                            cargandoAccion = false,
                            mensaje = err.message ?: "No se pudo desvincular al miembro"
                        )
                    }
                }
        }
    }

    fun eliminarParejaDefinitivamente(onEliminada: () -> Unit = {}) {
        viewModelScope.launch {
            _feedback.update { it.copy(cargandoAccion = true) }
            repository.eliminarPareja()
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
                    _feedback.update {
                        it.copy(
                            cargandoAccion = false,
                            mensaje = err.message ?: "No se pudo eliminar la pareja"
                        )
                    }
                }
        }
    }

    fun actualizarPerfil(nuevoNombre: String) {
        viewModelScope.launch {
            _feedback.update { it.copy(cargandoAccion = true) }
            repository.actualizarPerfilUsuario(nuevoNombre)
                .onSuccess {
                    _feedback.update {
                        it.copy(cargandoAccion = false, mensaje = "Perfil actualizado")
                    }
                }
                .onFailure { err ->
                    _feedback.update {
                        it.copy(cargandoAccion = false, mensaje = err.message ?: "Error al actualizar")
                    }
                }
        }
    }

    fun regenerarCodigo() {
        viewModelScope.launch {
            _feedback.update { it.copy(cargandoAccion = true) }
            repository.regenerarCodigoInvitacion()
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
                    _feedback.update {
                        it.copy(cargandoAccion = false, mensaje = err.message ?: "Error al regenerar")
                    }
                }
        }
    }

    fun editarHistoriaPareja(nombre: String, fechaInicio: LocalDate) {
        viewModelScope.launch {
            _feedback.update { it.copy(cargandoAccion = true) }
            repository.actualizarDatosPareja(nombre, fechaInicio)
                .onSuccess {
                    _feedback.update {
                        it.copy(cargandoAccion = false, mensaje = "Datos de pareja actualizados")
                    }
                }
                .onFailure { err ->
                    _feedback.update {
                        it.copy(cargandoAccion = false, mensaje = err.message ?: "No se pudo guardar")
                    }
                }
        }
    }

    fun guardarEvento(input: NuevoEventoInput, onGuardado: () -> Unit) {
        viewModelScope.launch {
            _feedback.update { it.copy(cargandoAccion = true) }
            repository.guardarEvento(input)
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
                    _feedback.update {
                        it.copy(cargandoAccion = false, mensaje = err.message ?: "Error al guardar el plan")
                    }
                }
        }
    }

    fun confirmarPropuesta(eventoId: String) {
        viewModelScope.launch {
            repository.confirmarPropuesta(eventoId)
                .onSuccess {
                    _feedback.update { it.copy(mensaje = "¡Salidita confirmada!") }
                }
                .onFailure { err ->
                    _feedback.update { it.copy(mensaje = err.message ?: "No se pudo confirmar") }
                }
        }
    }

    fun marcarEventoCompletado(input: CompletarEventoInput, onCompletado: () -> Unit) {
        viewModelScope.launch {
            _feedback.update { it.copy(cargandoAccion = true) }
            repository.marcarComoCompletado(input)
                .onSuccess {
                    _feedback.update {
                        it.copy(cargandoAccion = false, mensaje = "¡Guardado en su Álbum de Recuerdos!")
                    }
                    onCompletado()
                }
                .onFailure { err ->
                    _feedback.update {
                        it.copy(cargandoAccion = false, mensaje = err.message ?: "Error al guardar recuerdo")
                    }
                }
        }
    }

    fun eliminarEvento(eventoId: String) {
        viewModelScope.launch {
            repository.eliminarEvento(eventoId)
                .onSuccess {
                    _feedback.update { it.copy(mensaje = "Salidita eliminada") }
                }
        }
    }

    companion object {
        fun provideFactory(repository: PlanParejaRepository): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return PlanParejaViewModel(repository) as T
                }
            }
    }
}

