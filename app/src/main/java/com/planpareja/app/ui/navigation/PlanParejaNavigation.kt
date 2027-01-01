package com.planpareja.app.ui.navigation

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.activity.compose.BackHandler
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.Theaters
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import com.planpareja.app.R
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.planpareja.app.domain.model.EstadoSesionApp
import com.planpareja.app.domain.model.Evento
import com.planpareja.app.domain.model.ToqueAmor
import com.planpareja.app.ui.PlanParejaViewModel
import com.planpareja.app.ui.auth.LoginScreen
import com.planpareja.app.ui.dibujos.DrawingCanvasScreen
import com.planpareja.app.ui.eventos.AddEditEventScreen
import com.planpareja.app.ui.eventos.EventsCalendarScreen
import com.planpareja.app.ui.eventos.MarkCompletedSheet
import com.planpareja.app.ui.home.HomeDashboardScreen
import com.planpareja.app.ui.memories.MemoriesScreen
import com.planpareja.app.ui.memories.MemoryDetailSheet
import com.planpareja.app.ui.onboarding.OnboardingParejaScreen
import com.planpareja.app.ui.pelis.AddMovieSheet
import com.planpareja.app.ui.pelis.MarkMovieWatchedSheet
import com.planpareja.app.ui.pelis.MoviesScreen
import com.planpareja.app.ui.perfil.ProfileScreen
import com.planpareja.app.ui.theme.PlanParejaTheme

private enum class TabPrincipal(
    val tituloRes: Int,
    val icono: ImageVector
) {
    INICIO(R.string.tab_inicio, Icons.Outlined.Home),
    EVENTOS(R.string.tab_saliditas, Icons.Outlined.CalendarMonth),
    PELIS(R.string.tab_pelis, Icons.Outlined.Theaters),
    RECUERDOS(R.string.tab_recuerdos, Icons.Outlined.PhotoLibrary),
    PERFIL(R.string.tab_perfil, Icons.Outlined.Person)
}

private sealed interface ModalPelicula {
    data object Ninguno : ModalPelicula
    data object Agregar : ModalPelicula
    data class MarcarVista(val peliculaId: String) : ModalPelicula

    companion object {
        val Saver: Saver<ModalPelicula, List<String>> = Saver(
            save = { modal ->
                when (modal) {
                    Ninguno -> listOf("0")
                    Agregar -> listOf("1")
                    is MarcarVista -> listOf("2", modal.peliculaId)
                }
            },
            restore = { saved ->
                val id = saved.getOrNull(1).orEmpty()
                when {
                    saved.firstOrNull() == "1" -> Agregar
                    saved.firstOrNull() == "2" && id.isNotEmpty() -> MarcarVista(id)
                    else -> Ninguno
                }
            }
        )
    }
}

private sealed interface RutaEditor {
    data object Cerrado : RutaEditor
    data class Abierto(val eventoId: String? = null) : RutaEditor

    companion object {
        val Saver: Saver<RutaEditor, List<String>> = Saver(
            save = { ruta ->
                when (ruta) {
                    Cerrado -> listOf("0")
                    is Abierto -> listOf("1", ruta.eventoId.orEmpty())
                }
            },
            restore = { saved ->
                if (saved.firstOrNull() == "1") {
                    Abierto(saved.getOrNull(1)?.takeIf { it.isNotEmpty() })
                } else {
                    Cerrado
                }
            }
        )
    }
}

private sealed interface ModalSalidita {
    data object Ninguno : ModalSalidita
    data class DetalleRecuerdo(val eventoId: String) : ModalSalidita
    data class MarcarCompletada(val eventoId: String) : ModalSalidita

    companion object {
        val Saver: Saver<ModalSalidita, List<String>> = Saver(
            save = { modal ->
                when (modal) {
                    Ninguno -> listOf("0")
                    is DetalleRecuerdo -> listOf("1", modal.eventoId)
                    is MarcarCompletada -> listOf("2", modal.eventoId)
                }
            },
            restore = { saved ->
                val id = saved.getOrNull(1).orEmpty()
                when {
                    saved.firstOrNull() == "1" && id.isNotEmpty() -> DetalleRecuerdo(id)
                    saved.firstOrNull() == "2" && id.isNotEmpty() -> MarcarCompletada(id)
                    else -> Ninguno
                }
            }
        )
    }
}

@Composable
fun PlanParejaAppRoot(
    vm: PlanParejaViewModel,
    abrirLienzoSolicitado: Boolean = false,
    onConsumirAbrirLienzo: () -> Unit = {}
) {
    val colors = PlanParejaTheme.colors
    val estadoSesion by vm.estadoSesion.collectAsStateWithLifecycle()
    val eventos by vm.eventos.collectAsStateWithLifecycle()
    val dibujos by vm.dibujos.collectAsStateWithLifecycle()
    val proximaSalidita by vm.proximaSalidita.collectAsStateWithLifecycle()
    val saliditasFiltradas by vm.saliditasFiltradas.collectAsStateWithLifecycle()
    val celdasAlmanaque by vm.celdasAlmanaque.collectAsStateWithLifecycle()
    val recuerdosFiltrados by vm.recuerdosFiltrados.collectAsStateWithLifecycle()
    val cantidadRecuerdos by vm.cantidadRecuerdos.collectAsStateWithLifecycle()
    val totalFotosRecuerdos by vm.totalFotosRecuerdos.collectAsStateWithLifecycle()

    val mesSeleccionado by vm.mesSeleccionado.collectAsStateWithLifecycle()
    val fechaSeleccionada by vm.fechaSeleccionada.collectAsStateWithLifecycle()
    val filtroEventos by vm.filtroEventos.collectAsStateWithLifecycle()
    val filtroRecuerdos by vm.filtroCategoriaRecuerdos.collectAsStateWithLifecycle()
    val feedback by vm.feedback.collectAsStateWithLifecycle()

    val pelisPorVer by vm.pelisPorVer.collectAsStateWithLifecycle()
    val pelisVistas by vm.pelisVistas.collectAsStateWithLifecycle()
    val promedioEstrellasPelis by vm.promedioEstrellasPelis.collectAsStateWithLifecycle()
    val peliculas by vm.peliculas.collectAsStateWithLifecycle()
    val ultimoToqueMillis by vm.ultimoToqueEnviadoMillis.collectAsStateWithLifecycle()

    val context = LocalContext.current
    var latidoRecibidoAlerta by remember { mutableStateOf<ToqueAmor?>(null) }

    LaunchedEffect(Unit) {
        vm.toqueAmorRecibido.collect { toque ->
            latidoRecibidoAlerta = toque
            vibrarLatido(context)
        }
    }

    val snackbarHostState = remember { SnackbarHostState() }

    var tabActual by rememberSaveable { mutableStateOf(TabPrincipal.INICIO) }
    val tabStateHolder = rememberSaveableStateHolder()
    var rutaEditor by rememberSaveable(stateSaver = RutaEditor.Saver) { mutableStateOf(RutaEditor.Cerrado) }
    var modalActivo by rememberSaveable(stateSaver = ModalSalidita.Saver) { mutableStateOf(ModalSalidita.Ninguno) }
    var modalPelicula by rememberSaveable(stateSaver = ModalPelicula.Saver) { mutableStateOf(ModalPelicula.Ninguno) }
    var mostrandoPantallaCodigoCreado by rememberSaveable { mutableStateOf(false) }
    var mostrandoLienzo by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(abrirLienzoSolicitado, estadoSesion) {
        if (abrirLienzoSolicitado && estadoSesion is EstadoSesionApp.ConPareja) {
            mostrandoLienzo = true
            onConsumirAbrirLienzo()
        }
    }

    val haySheetAbierto = modalActivo is ModalSalidita.MarcarCompletada || modalPelicula != ModalPelicula.Ninguno

    LaunchedEffect(feedback.mensaje, haySheetAbierto) {
        val msg = feedback.mensaje
        if (!msg.isNullOrBlank() && !haySheetAbierto) {
            snackbarHostState.showSnackbar(msg)
            vm.limpiarMensaje()
        }
    }

    val eventoAEditar: Evento? = remember(eventos, rutaEditor) {
        (rutaEditor as? RutaEditor.Abierto)?.eventoId?.let { id ->
            eventos.firstOrNull { it.id == id }
        }
    }

    when (val modal = modalActivo) {
        ModalSalidita.Ninguno -> Unit
        is ModalSalidita.DetalleRecuerdo -> {
            val recuerdo = eventos.firstOrNull { it.id == modal.eventoId }
            if (recuerdo != null) {
                MemoryDetailSheet(
                    evento = recuerdo,
                    onDismiss = { modalActivo = ModalSalidita.Ninguno },
                    onEditarRecuerdo = { ev ->
                        modalActivo = ModalSalidita.MarcarCompletada(ev.id)
                    }
                )
            }
        }
        is ModalSalidita.MarcarCompletada -> {
            val salidita = eventos.firstOrNull { it.id == modal.eventoId }
            if (salidita != null) {
                MarkCompletedSheet(
                    evento = salidita,
                    guardando = feedback.cargandoAccion,
                    errorMensaje = feedback.mensaje,
                    onDismiss = {
                        vm.limpiarMensaje()
                        modalActivo = ModalSalidita.Ninguno
                    },
                    onGuardarRecuerdo = { input ->
                        vm.limpiarMensaje()
                        vm.marcarEventoCompletado(input) {
                            modalActivo = ModalSalidita.Ninguno
                            tabActual = TabPrincipal.RECUERDOS
                        }
                    }
                )
            }
        }
    }

    latidoRecibidoAlerta?.let { toque ->
        LatidoRecibidoDialog(
            toque = toque,
            onDismiss = { latidoRecibidoAlerta = null }
        )
    }

    when (val modal = modalPelicula) {
        ModalPelicula.Ninguno -> Unit
        ModalPelicula.Agregar -> {
            AddMovieSheet(
                guardando = feedback.cargandoAccion,
                errorMensaje = feedback.mensaje,
                onDismiss = {
                    vm.limpiarMensaje()
                    modalPelicula = ModalPelicula.Ninguno
                },
                onGuardar = { titulo, sinopsis, fotoBytes ->
                    vm.limpiarMensaje()
                    vm.guardarPelicula(titulo, sinopsis, fotoBytes) { exito ->
                        if (exito) {
                            modalPelicula = ModalPelicula.Ninguno
                        }
                    }
                }
            )
        }
        is ModalPelicula.MarcarVista -> {
            val peli = peliculas.firstOrNull { it.id == modal.peliculaId }
            if (peli != null) {
                MarkMovieWatchedSheet(
                    pelicula = peli,
                    guardando = feedback.cargandoAccion,
                    errorMensaje = feedback.mensaje,
                    onDismiss = {
                        vm.limpiarMensaje()
                        modalPelicula = ModalPelicula.Ninguno
                    },
                    onGuardar = { puntuacion, comentario, fechaVista ->
                        vm.limpiarMensaje()
                        vm.marcarPeliculaVista(peli.id, puntuacion, comentario, fechaVista) { exito ->
                            if (exito) {
                                modalPelicula = ModalPelicula.Ninguno
                            }
                        }
                    }
                )
            }
        }
    }

    Scaffold(
        containerColor = colors.background,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        bottomBar = {
            if (estadoSesion is EstadoSesionApp.ConPareja &&
                rutaEditor is RutaEditor.Cerrado &&
                !mostrandoPantallaCodigoCreado &&
                !mostrandoLienzo
            ) {
                PlanParejaBottomNavigationBar(
                    tabActual = tabActual,
                    onTabClick = { tabActual = it }
                )
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .imePadding()
        ) {
            when (val sesion = estadoSesion) {
                EstadoSesionApp.Cargando -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = colors.accent)
                    }
                }

                EstadoSesionApp.NoAutenticado -> {
                    LoginScreen(
                        onLoginExitoso = { vm.refrescarDatos() },
                        onErrorLogin = { vm.mostrarMensaje(it) },
                        onEntrarDemoConPareja = {
                            mostrandoPantallaCodigoCreado = false
                            vm.entrarModoDemo(conParejaCreada = true)
                        },
                        onEntrarDemoOnboarding = {
                            mostrandoPantallaCodigoCreado = false
                            vm.entrarModoDemo(conParejaCreada = false)
                        }
                    )
                }

                is EstadoSesionApp.SinPareja -> {
                    OnboardingParejaScreen(
                        nombreUsuario = sesion.usuario.nombre,
                        cargando = feedback.cargandoAccion,
                        codigoRecienCreado = feedback.ultimoCodigoGenerado,
                        onCrearPareja = { nombre, fecha ->
                            mostrandoPantallaCodigoCreado = true
                            vm.crearPareja(nombre, fecha)
                        },
                        onVerificarCodigo = { codigo, callback ->
                            vm.previsualizarInvitacion(codigo, callback)
                        },
                        onConfirmarUnirse = { codigo ->
                            mostrandoPantallaCodigoCreado = false
                            vm.unirseConCodigo(codigo)
                        },
                        onContinuarAZonaPrincipal = {
                            mostrandoPantallaCodigoCreado = false
                            vm.limpiarCodigoOnboarding()
                        },
                        onCerrarSesion = { vm.cerrarSesion() },
                        onMensajeCopiado = { vm.mostrarMensaje(it) }
                    )
                }

                is EstadoSesionApp.ConPareja -> {
                    if (mostrandoPantallaCodigoCreado && feedback.ultimoCodigoGenerado != null) {
                        OnboardingParejaScreen(
                            nombreUsuario = sesion.usuario.nombre,
                            cargando = feedback.cargandoAccion,
                            codigoRecienCreado = feedback.ultimoCodigoGenerado,
                            onCrearPareja = { _, _ -> },
                            onVerificarCodigo = { _, _ -> },
                            onConfirmarUnirse = { _ -> },
                            onContinuarAZonaPrincipal = {
                                mostrandoPantallaCodigoCreado = false
                                vm.limpiarCodigoOnboarding()
                            },
                            onCerrarSesion = { vm.cerrarSesion() },
                            onMensajeCopiado = { vm.mostrarMensaje(it) }
                        )
                    } else if (mostrandoLienzo) {
                        BackHandler {
                            mostrandoLienzo = false
                        }
                        val nombreCompanero = sesion.pareja.miembros
                            .firstOrNull { it.id != sesion.usuario.id }
                            ?.nombre
                            ?: sesion.pareja.nombre
                        DrawingCanvasScreen(
                            nombrePareja = nombreCompanero,
                            enviando = feedback.cargandoAccion,
                            onVolver = { mostrandoLienzo = false },
                            onEnviarDibujo = { bytes ->
                                vm.enviarDibujo(bytes) {
                                    mostrandoLienzo = false
                                }
                            }
                        )
                    } else if (rutaEditor is RutaEditor.Abierto) {
                        BackHandler {
                            rutaEditor = RutaEditor.Cerrado
                        }
                        AddEditEventScreen(
                            nombreUsuarioActual = sesion.usuario.nombre,
                            eventoInicial = eventoAEditar,
                            guardando = feedback.cargandoAccion,
                            onVolver = { rutaEditor = RutaEditor.Cerrado },
                            onGuardar = { input ->
                                vm.guardarEvento(input) {
                                    rutaEditor = RutaEditor.Cerrado
                                    tabActual = TabPrincipal.EVENTOS
                                }
                            },
                            onEliminar = { id ->
                                vm.eliminarEvento(id)
                                rutaEditor = RutaEditor.Cerrado
                            }
                        )
                    } else {
                        Crossfade(
                            targetState = tabActual,
                            animationSpec = tween(durationMillis = 150),
                            label = "tabCrossfade"
                        ) { tab ->
                            tabStateHolder.SaveableStateProvider(tab.name) {
                                when (tab) {
                                    TabPrincipal.INICIO -> {
                                        HomeDashboardScreen(
                                            pareja = sesion.pareja,
                                            usuarioActualId = sesion.usuario.id,
                                            dibujos = dibujos,
                                            proximaCita = proximaSalidita,
                                            esModoDemo = sesion.esDemo,
                                            ultimoToqueMillis = ultimoToqueMillis,
                                            onEnviarLatido = { vm.enviarToqueAmor() },
                                            onMostrarMensaje = { vm.mostrarMensaje(it) },
                                            onIrAEventos = { tabActual = TabPrincipal.EVENTOS },
                                            onIrARecuerdos = { tabActual = TabPrincipal.RECUERDOS },
                                            onCrearNuevaCita = {
                                                rutaEditor = RutaEditor.Abierto(eventoId = null)
                                            },
                                            onCompletarProximaCita = { ev ->
                                                modalActivo = ModalSalidita.MarcarCompletada(ev.id)
                                            },
                                            onRegenerarCodigo = { vm.regenerarCodigo() },
                                            onAbrirLienzo = { mostrandoLienzo = true }
                                        )
                                    }

                                    TabPrincipal.EVENTOS -> {
                                        EventsCalendarScreen(
                                            eventosFiltrados = saliditasFiltradas,
                                            celdasAlmanaque = celdasAlmanaque,
                                            mesSeleccionado = mesSeleccionado,
                                            fechaSeleccionada = fechaSeleccionada,
                                            filtroActual = filtroEventos,
                                            onCambiarMes = { vm.cambiarMesAlmanaque(it) },
                                            onIrAHoy = { vm.irAlMesDeHoy() },
                                            onSeleccionarFecha = { vm.alternarSeleccionFecha(it) },
                                            onCambiarFiltro = { vm.cambiarFiltroEventos(it) },
                                            onCrearEvento = {
                                                rutaEditor = RutaEditor.Abierto(eventoId = null)
                                            },
                                            onEditarEvento = { ev ->
                                                rutaEditor = RutaEditor.Abierto(eventoId = ev.id)
                                            },
                                            onConfirmarPropuesta = { vm.confirmarPropuesta(it) },
                                            onMarcarCompletado = { ev ->
                                                modalActivo = ModalSalidita.MarcarCompletada(ev.id)
                                            }
                                        )
                                    }

                                    TabPrincipal.PELIS -> {
                                        MoviesScreen(
                                            pelisPorVer = pelisPorVer,
                                            pelisVistas = pelisVistas,
                                            promedioEstrellas = promedioEstrellasPelis,
                                            onAgregarPeliClick = { modalPelicula = ModalPelicula.Agregar },
                                            onMarcarVistaClick = { peli ->
                                                modalPelicula = ModalPelicula.MarcarVista(peli.id)
                                            },
                                            onEliminarPeliClick = { id -> vm.eliminarPelicula(id) }
                                        )
                                    }

                                    TabPrincipal.RECUERDOS -> {
                                        MemoriesScreen(
                                            recuerdosFiltrados = recuerdosFiltrados,
                                            totalRecuerdos = cantidadRecuerdos,
                                            totalFotos = totalFotosRecuerdos,
                                            categoriaSeleccionada = filtroRecuerdos,
                                            onSeleccionarCategoria = { vm.cambiarFiltroRecuerdos(it) },
                                            onVerRecuerdo = { ev ->
                                                modalActivo = ModalSalidita.DetalleRecuerdo(ev.id)
                                            }
                                        )
                                    }

                                    TabPrincipal.PERFIL -> {
                                        ProfileScreen(
                                            usuarioActual = sesion.usuario,
                                            pareja = sesion.pareja,
                                            cargando = feedback.cargandoAccion,
                                            onActualizarNombrePerfil = { vm.actualizarPerfil(it) },
                                            onEditarPareja = { nombre, fecha ->
                                                vm.editarHistoriaPareja(nombre, fecha)
                                            },
                                            onDesvincularMiembro = { vm.desvincularMiembro(it) },
                                            onEliminarPareja = {
                                                vm.eliminarParejaDefinitivamente()
                                            },
                                            onRegenerarCodigo = { vm.regenerarCodigo() },
                                            onCerrarSesion = { vm.cerrarSesion() }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LatidoRecibidoDialog(
    toque: ToqueAmor,
    onDismiss: () -> Unit
) {
    val colors = PlanParejaTheme.colors
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(24.dp),
        containerColor = colors.surface,
        titleContentColor = colors.textPrimary,
        textContentColor = colors.textSecondary,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("❤️ ", fontSize = 22.sp)
                Text(
                    text = "¡Latido de amor recibido!",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = colors.accentAccessibleText
                )
            }
        },
        text = {
            Text(
                text = "${toque.nombreRemitente} te envió un latido de amor para recordarte cuánto te ama.",
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textPrimary
            )
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.accentAccessibleText,
                    contentColor = Color.White
                ),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text("¡Aww, te amo!", fontWeight = FontWeight.SemiBold)
            }
        }
    )
}

@Composable
private fun PlanParejaBottomNavigationBar(
    tabActual: TabPrincipal,
    onTabClick: (TabPrincipal) -> Unit
) {
    val colors = PlanParejaTheme.colors
    Surface(
        color = colors.surface,
        shadowElevation = 6.dp
    ) {
        Column(modifier = Modifier.navigationBarsPadding()) {
            HorizontalDivider(thickness = 0.5.dp, color = colors.border)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceAround,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TabPrincipal.entries.forEach { tab ->
                    val seleccionado = tab == tabActual
                    val tituloTab = stringResource(tab.tituloRes)
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .semantics(mergeDescendants = true) {
                                role = Role.Tab
                                selected = seleccionado
                            }
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) { onTabClick(tab) }
                            .padding(horizontal = 4.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(if (seleccionado) colors.pillContainer else Color.Transparent)
                                .padding(horizontal = 14.dp, vertical = 6.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = tab.icono,
                                contentDescription = tituloTab,
                                tint = if (seleccionado) colors.accentAccessibleText else colors.textSecondary,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = tituloTab,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (seleccionado) FontWeight.Bold else FontWeight.Medium,
                            color = if (seleccionado) colors.textPrimary else colors.textSecondary
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        Box(
                            modifier = Modifier
                                .size(4.dp)
                                .clip(CircleShape)
                                .background(if (seleccionado) colors.accentAccessibleText else Color.Transparent)
                        )
                    }
                }
            }
        }
    }
}

private fun vibrarLatido(context: Context) {
    val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        (context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
    } else {
        @Suppress("DEPRECATION")
        context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
    }
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        vibrator?.vibrate(VibrationEffect.createWaveform(longArrayOf(0, 160, 100, 220), -1))
    } else {
        @Suppress("DEPRECATION")
        vibrator?.vibrate(longArrayOf(0, 160, 100, 220), -1)
    }
}
