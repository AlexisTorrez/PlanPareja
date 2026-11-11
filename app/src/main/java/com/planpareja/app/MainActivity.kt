package com.planpareja.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.planpareja.app.data.repository.EstadoSesionApp
import com.planpareja.app.domain.model.Evento
import com.planpareja.app.ui.PlanParejaViewModel
import com.planpareja.app.ui.auth.LoginScreen
import com.planpareja.app.ui.eventos.AddEditEventScreen
import com.planpareja.app.ui.eventos.EventsCalendarScreen
import com.planpareja.app.ui.eventos.MarkCompletedSheet
import com.planpareja.app.ui.home.HomeDashboardScreen
import com.planpareja.app.ui.memories.MemoriesScreen
import com.planpareja.app.ui.memories.MemoryDetailSheet
import com.planpareja.app.ui.onboarding.OnboardingParejaScreen
import com.planpareja.app.ui.perfil.ProfileScreen
import com.planpareja.app.ui.theme.BackgroundLight
import com.planpareja.app.ui.theme.LavenderBorder
import com.planpareja.app.ui.theme.LavenderPill
import com.planpareja.app.ui.theme.PlanParejaTheme
import com.planpareja.app.ui.theme.SurfaceWhite
import com.planpareja.app.ui.theme.TextPrimary
import com.planpareja.app.ui.theme.TextSecondary
import com.planpareja.app.ui.theme.VioletPrimary

private enum class TabPrincipal(
    val titulo: String,
    val icono: ImageVector
) {
    INICIO("Inicio", Icons.Outlined.Home),
    EVENTOS("Saliditas", Icons.Outlined.CalendarMonth),
    RECUERDOS("Recuerdos", Icons.Outlined.PhotoLibrary),
    PERFIL("Perfil", Icons.Outlined.Person)
}

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val app = application as PlanParejaApplication

        setContent {
            PlanParejaTheme {
                val vm: PlanParejaViewModel = viewModel(
                    factory = PlanParejaViewModel.provideFactory(app.repository)
                )
                PlanParejaAppRoot(vm = vm)
            }
        }
    }
}

@Composable
private fun PlanParejaAppRoot(vm: PlanParejaViewModel) {
    val estadoSesion by vm.estadoSesion.collectAsStateWithLifecycle()
    val eventos by vm.eventos.collectAsStateWithLifecycle()
    val mesSeleccionado by vm.mesSeleccionado.collectAsStateWithLifecycle()
    val fechaSeleccionada by vm.fechaSeleccionada.collectAsStateWithLifecycle()
    val filtroEventos by vm.filtroEventos.collectAsStateWithLifecycle()
    val filtroRecuerdos by vm.filtroCategoriaRecuerdos.collectAsStateWithLifecycle()
    val feedback by vm.feedback.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }

    var tabActual by rememberSaveable { mutableStateOf(TabPrincipal.INICIO) }
    var abriendoEditorEvento by rememberSaveable { mutableStateOf(false) }
    var eventoAEditarId by rememberSaveable { mutableStateOf<String?>(null) }
    var eventoACompletarId by rememberSaveable { mutableStateOf<String?>(null) }
    var recuerdoADetallarId by rememberSaveable { mutableStateOf<String?>(null) }
    var mostrandoPantallaCodigoCreado by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(feedback.mensaje) {
        val msg = feedback.mensaje
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            vm.limpiarMensaje()
        }
    }

    val eventoAEditar: Evento? = remember(eventos, eventoAEditarId) {
        eventos.firstOrNull { it.id == eventoAEditarId }
    }
    val eventoACompletar: Evento? = remember(eventos, eventoACompletarId) {
        eventos.firstOrNull { it.id == eventoACompletarId }
    }
    val recuerdoADetallar: Evento? = remember(eventos, recuerdoADetallarId) {
        eventos.firstOrNull { it.id == recuerdoADetallarId }
    }

    if (recuerdoADetallar != null) {
        MemoryDetailSheet(
            evento = recuerdoADetallar,
            onDismiss = { recuerdoADetallarId = null },
            onEditarRecuerdo = { ev ->
                recuerdoADetallarId = null
                eventoACompletarId = ev.id
            }
        )
    }

    if (eventoACompletar != null) {
        MarkCompletedSheet(
            evento = eventoACompletar,
            guardando = feedback.cargandoAccion,
            onDismiss = { eventoACompletarId = null },
            onGuardarRecuerdo = { input ->
                vm.marcarEventoCompletado(input) {
                    eventoACompletarId = null
                    tabActual = TabPrincipal.RECUERDOS
                }
            }
        )
    }

    Scaffold(
        containerColor = BackgroundLight,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        bottomBar = {
            if (estadoSesion is EstadoSesionApp.ConPareja && !abriendoEditorEvento && !mostrandoPantallaCodigoCreado) {
                BananiBottomNavigationBar(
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
                        CircularProgressIndicator(color = VioletPrimary)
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
                    } else if (abriendoEditorEvento) {
                        BackHandler {
                            abriendoEditorEvento = false
                            eventoAEditarId = null
                        }
                        AddEditEventScreen(
                            nombreUsuarioActual = sesion.usuario.nombre,
                            eventoInicial = eventoAEditar,
                            guardando = feedback.cargandoAccion,
                            onVolver = {
                                abriendoEditorEvento = false
                                eventoAEditarId = null
                            },
                            onGuardar = { input ->
                                vm.guardarEvento(input) {
                                    abriendoEditorEvento = false
                                    eventoAEditarId = null
                                    tabActual = TabPrincipal.EVENTOS
                                }
                            },
                            onEliminar = { id ->
                                vm.eliminarEvento(id)
                                abriendoEditorEvento = false
                                eventoAEditarId = null
                            }
                        )
                    } else {
                        when (tabActual) {
                            TabPrincipal.INICIO -> {
                                HomeDashboardScreen(
                                    pareja = sesion.pareja,
                                    usuarioActualId = sesion.usuario.id,
                                    eventos = eventos,
                                    esModoDemo = sesion.esDemo,
                                    onIrAEventos = { tabActual = TabPrincipal.EVENTOS },
                                    onIrARecuerdos = { tabActual = TabPrincipal.RECUERDOS },
                                    onIrAPerfil = { tabActual = TabPrincipal.PERFIL },
                                    onCrearNuevaCita = {
                                        eventoAEditarId = null
                                        abriendoEditorEvento = true
                                    },
                                    onCompletarProximaCita = { ev ->
                                        eventoACompletarId = ev.id
                                    },
                                    onRegenerarCodigo = { vm.regenerarCodigo() }
                                )
                            }

                            TabPrincipal.EVENTOS -> {
                                EventsCalendarScreen(
                                    eventos = eventos,
                                    mesSeleccionado = mesSeleccionado,
                                    fechaSeleccionada = fechaSeleccionada,
                                    filtroActual = filtroEventos,
                                    fechaAniversario = sesion.pareja.fechaAniversario,
                                    onCambiarMes = { vm.cambiarMesAlmanaque(it) },
                                    onIrAHoy = { vm.irAlMesDeHoy() },
                                    onSeleccionarFecha = { vm.alternarSeleccionFecha(it) },
                                    onCambiarFiltro = { vm.cambiarFiltroEventos(it) },
                                    onCrearEvento = {
                                        eventoAEditarId = null
                                        abriendoEditorEvento = true
                                    },
                                    onEditarEvento = { ev ->
                                        eventoAEditarId = ev.id
                                        abriendoEditorEvento = true
                                    },
                                    onConfirmarPropuesta = { vm.confirmarPropuesta(it) },
                                    onMarcarCompletado = { ev -> eventoACompletarId = ev.id },
                                    onEliminarEvento = { vm.eliminarEvento(it) }
                                )
                            }

                            TabPrincipal.RECUERDOS -> {
                                MemoriesScreen(
                                    eventos = eventos,
                                    categoriaSeleccionada = filtroRecuerdos,
                                    onSeleccionarCategoria = { vm.cambiarFiltroRecuerdos(it) },
                                    onVerRecuerdo = { ev -> recuerdoADetallarId = ev.id }
                                )
                            }

                            TabPrincipal.PERFIL -> {
                                ProfileScreen(
                                    usuarioActual = sesion.usuario,
                                    pareja = sesion.pareja,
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

@Composable
private fun BananiBottomNavigationBar(
    tabActual: TabPrincipal,
    onTabClick: (TabPrincipal) -> Unit
) {
    Surface(
        color = SurfaceWhite,
        shadowElevation = 6.dp
    ) {
        Column(modifier = Modifier.navigationBarsPadding()) {
            HorizontalDivider(thickness = 0.5.dp, color = LavenderBorder)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceAround,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TabPrincipal.entries.forEach { tab ->
                    val seleccionado = tab == tabActual
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) { onTabClick(tab) }
                            .padding(horizontal = 12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(if (seleccionado) LavenderPill else Color.Transparent)
                                .padding(horizontal = 20.dp, vertical = 7.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = tab.icono,
                                contentDescription = tab.titulo,
                                tint = if (seleccionado) VioletPrimary else TextSecondary,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = tab.titulo,
                            fontSize = 12.sp,
                            fontWeight = if (seleccionado) FontWeight.Bold else FontWeight.Medium,
                            color = if (seleccionado) TextPrimary else TextSecondary
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        Box(
                            modifier = Modifier
                                .size(4.dp)
                                .clip(CircleShape)
                                .background(if (seleccionado) VioletPrimary else Color.Transparent)
                        )
                    }
                }
            }
        }
    }
}

