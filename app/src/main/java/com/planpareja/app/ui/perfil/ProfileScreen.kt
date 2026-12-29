package com.planpareja.app.ui.perfil

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.DeleteForever
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.planpareja.app.R
import com.planpareja.app.BuildConfig
import com.planpareja.app.core.util.IntentUtils
import com.planpareja.app.domain.model.ParejaInfo
import com.planpareja.app.domain.model.UsuarioPerfil
import com.planpareja.app.ui.components.AvatarMinimalista
import com.planpareja.app.ui.theme.PlanParejaTheme
import com.planpareja.app.ui.theme.SurfaceWhite
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(
    usuarioActual: UsuarioPerfil,
    pareja: ParejaInfo,
    cargando: Boolean,
    onActualizarNombrePerfil: (String) -> Unit,
    onEditarPareja: (nombre: String, fechaAniversario: LocalDate) -> Unit,
    onDesvincularMiembro: (miembroId: String) -> Unit,
    onEliminarPareja: () -> Unit,
    onRegenerarCodigo: () -> Unit,
    onCerrarSesion: () -> Unit
) {
    val colors = PlanParejaTheme.colors
    val context = LocalContext.current
    val esCreador = remember(pareja, usuarioActual.id) { pareja.esCreador(usuarioActual.id) }
    val otroMiembro = remember(pareja.miembros, usuarioActual.id) {
        pareja.miembros.firstOrNull { it.id != usuarioActual.id }
    }

    val fechaBase = pareja.fechaAniversario ?: LocalDate.now()
    val formatoFechaEs = remember {
        DateTimeFormatter.ofPattern("d 'de' MMMM 'de' yyyy", Locale.forLanguageTag("es-AR"))
    }

    var mostrarDialogoEditarNombre by remember { mutableStateOf(false) }
    var nombreEdit by remember(usuarioActual.nombre) { mutableStateOf(usuarioActual.nombre) }

    var mostrarDialogoEditarHistoria by remember { mutableStateOf(false) }
    var mostrarDatePickerHistoria by remember { mutableStateOf(false) }
    var nombreParejaEdit by remember(pareja.nombre) { mutableStateOf(pareja.nombre) }
    var fechaParejaEdit by remember(fechaBase) { mutableStateOf(fechaBase) }

    var miembroADesvincular by remember { mutableStateOf<UsuarioPerfil?>(null) }
    var mostrarDialogoEliminarPareja by remember { mutableStateOf(false) }
    var accionPendienteEnDialogo by remember { mutableStateOf(false) }
    var vioCargandoEnDialogo by remember { mutableStateOf(false) }

    androidx.compose.runtime.LaunchedEffect(cargando, accionPendienteEnDialogo) {
        if (!accionPendienteEnDialogo) {
            vioCargandoEnDialogo = false
            return@LaunchedEffect
        }
        if (cargando) {
            vioCargandoEnDialogo = true
        } else {
            if (!vioCargandoEnDialogo) {
                kotlinx.coroutines.delay(150L)
            }
            accionPendienteEnDialogo = false
            vioCargandoEnDialogo = false
            mostrarDialogoEditarHistoria = false
            mostrarDialogoEditarNombre = false
            miembroADesvincular = null
            mostrarDialogoEliminarPareja = false
        }
    }

    val cerrarEditarHistoria = {
        nombreParejaEdit = pareja.nombre
        fechaParejaEdit = fechaBase
        mostrarDialogoEditarHistoria = false
    }
    val cerrarEditarNombre = {
        nombreEdit = usuarioActual.nombre
        mostrarDialogoEditarNombre = false
    }

    val campoColores = OutlinedTextFieldDefaults.colors(
        focusedContainerColor = colors.softContainer,
        unfocusedContainerColor = colors.softContainer,
        focusedBorderColor = colors.accent,
        unfocusedBorderColor = colors.border,
        focusedLabelColor = colors.accentAccessibleText,
        unfocusedLabelColor = colors.textSecondary,
        focusedTextColor = colors.textPrimary,
        unfocusedTextColor = colors.textPrimary
    )

    // Diálogo editar Nuestra Historia (Nombre pareja + Fecha inicio)
    if (mostrarDialogoEditarHistoria) {
        val parejaInvalida = nombreParejaEdit.isBlank()
        AlertDialog(
            onDismissRequest = { if (!cargando) cerrarEditarHistoria() },
            title = { Text("Editar Nuestra Historia") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = nombreParejaEdit,
                        onValueChange = { nombreParejaEdit = it },
                        label = { Text("Nombre de la pareja") },
                        isError = parejaInvalida,
                        supportingText = if (parejaInvalida) {
                            { Text("Ingresá un nombre para su espacio", color = colors.danger) }
                        } else {
                            null
                        },
                        singleLine = true,
                        colors = campoColores
                    )
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = colors.softContainer,
                        border = BorderStroke(1.dp, colors.border),
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable(enabled = !cargando) { mostrarDatePickerHistoria = true }
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Outlined.CalendarMonth, contentDescription = null, tint = colors.accentAccessibleText)
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = "Fecha de inicio: ${fechaParejaEdit.format(formatoFechaEs)}",
                                color = colors.textPrimary
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        accionPendienteEnDialogo = true
                        onEditarPareja(nombreParejaEdit, fechaParejaEdit)
                    },
                    enabled = !cargando && !parejaInvalida,
                    colors = ButtonDefaults.buttonColors(containerColor = colors.accent)
                ) {
                    if (cargando) {
                        CircularProgressIndicator(
                            color = SurfaceWhite,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                    }
                    Text(
                        text = if (cargando) "Guardando..." else "Guardar",
                        style = MaterialTheme.typography.labelLarge,
                        color = SurfaceWhite
                    )
                }
            },
            dismissButton = {
                TextButton(
                    onClick = cerrarEditarHistoria,
                    enabled = !cargando
                ) { Text("Cancelar") }
            }
        )
    }

    if (mostrarDatePickerHistoria) {
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = fechaParejaEdit.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        )
        DatePickerDialog(
            onDismissRequest = { mostrarDatePickerHistoria = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        pickerState.selectedDateMillis?.let { millis ->
                            fechaParejaEdit = Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate()
                        }
                        mostrarDatePickerHistoria = false
                    }
                ) {
                    Text(
                        text = "Elegir",
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.accentAccessibleText
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { mostrarDatePickerHistoria = false }) { Text("Cancelar") }
            }
        ) {
            DatePicker(state = pickerState)
        }
    }

    // Diálogo editar mi nombre
    if (mostrarDialogoEditarNombre) {
        val nombreInvalido = nombreEdit.isBlank()
        AlertDialog(
            onDismissRequest = { if (!cargando) cerrarEditarNombre() },
            title = { Text("Editar mi nombre") },
            text = {
                OutlinedTextField(
                    value = nombreEdit,
                    onValueChange = { nombreEdit = it },
                    label = { Text("Tu nombre") },
                    isError = nombreInvalido,
                    supportingText = if (nombreInvalido) {
                        { Text("El nombre no puede quedar vacío", color = colors.danger) }
                    } else {
                        null
                    },
                    singleLine = true,
                    colors = campoColores
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        accionPendienteEnDialogo = true
                        onActualizarNombrePerfil(nombreEdit)
                    },
                    enabled = !cargando && !nombreInvalido,
                    colors = ButtonDefaults.buttonColors(containerColor = colors.accent)
                ) {
                    if (cargando) {
                        CircularProgressIndicator(
                            color = SurfaceWhite,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                    }
                    Text(
                        text = if (cargando) "Guardando..." else "Guardar",
                        style = MaterialTheme.typography.labelLarge,
                        color = SurfaceWhite
                    )
                }
            },
            dismissButton = {
                TextButton(
                    onClick = cerrarEditarNombre,
                    enabled = !cargando
                ) { Text("Cancelar") }
            }
        )
    }

    // Diálogo confirmar desvinculación
    miembroADesvincular?.let { target ->
        val esAutoDesvinculacion = target.id == usuarioActual.id

        AlertDialog(
            onDismissRequest = { if (!cargando) miembroADesvincular = null },
            title = {
                Text(
                    if (esAutoDesvinculacion) stringResource(R.string.profile_unlink_self_title)
                    else stringResource(R.string.profile_unlink_other_title, target.nombre)
                )
            },
            text = {
                Text(
                    text = if (esAutoDesvinculacion) {
                        stringResource(R.string.profile_unlink_self_body, pareja.nombre)
                    } else {
                        stringResource(R.string.profile_unlink_other_body, target.nombre, target.email)
                    },
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        accionPendienteEnDialogo = true
                        onDesvincularMiembro(target.id)
                    },
                    enabled = !cargando,
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    if (cargando) {
                        CircularProgressIndicator(
                            color = MaterialTheme.colorScheme.onError,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                    }
                    Text(
                        text = if (esAutoDesvinculacion) "Salir de la pareja" else "Desvincular",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onError
                    )
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { miembroADesvincular = null },
                    enabled = !cargando
                ) { Text("Cancelar") }
            }
        )
    }

    // Diálogo seguro de eliminación definitiva de pareja
    if (mostrarDialogoEliminarPareja) {
        AlertDialog(
            onDismissRequest = { if (!cargando) mostrarDialogoEliminarPareja = false },
            title = { Text(stringResource(R.string.profile_delete_couple_title)) },
            text = {
                Text(
                    text = stringResource(R.string.profile_delete_couple_body, pareja.nombre),
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        accionPendienteEnDialogo = true
                        onEliminarPareja()
                    },
                    enabled = !cargando,
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    if (cargando) {
                        CircularProgressIndicator(
                            color = MaterialTheme.colorScheme.onError,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                    }
                    Text(
                        text = "Sí, eliminar pareja",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onError
                    )
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { mostrarDialogoEliminarPareja = false },
                    enabled = !cargando
                ) { Text("Cancelar") }
            }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        // Cabecera Perfil
        Column {
            Text(
                text = stringResource(R.string.profile_eyebrow),
                style = MaterialTheme.typography.labelSmall,
                color = colors.accentAccessibleText
            )
            Text(
                text = stringResource(R.string.profile_title),
                style = MaterialTheme.typography.headlineLarge,
                color = colors.textPrimary
            )
        }

        if (cargando) {
            LinearProgressIndicator(
                color = colors.accent,
                trackColor = colors.pillContainer,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(CircleShape)
            )
        }

        // 1. Tarjeta Mi Usuario
        Card(
            shape = RoundedCornerShape(26.dp),
            colors = CardDefaults.cardColors(containerColor = colors.surface),
            border = BorderStroke(1.dp, colors.border),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AvatarMinimalista(
                    usuario = usuarioActual,
                    placeholderLetra = usuarioActual.nombre.firstOrNull()?.uppercase() ?: "♥",
                    fondo = colors.accent,
                    colorTexto = SurfaceWhite,
                    size = 54.dp
                )
                Spacer(modifier = Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = usuarioActual.nombre,
                        style = MaterialTheme.typography.titleLarge,
                        color = colors.textPrimary
                    )
                    Text(
                        text = usuarioActual.email,
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textSecondary
                    )
                }
                Surface(
                    shape = CircleShape,
                    color = colors.softContainer,
                    modifier = Modifier.size(44.dp)
                ) {
                    IconButton(
                        onClick = { mostrarDialogoEditarNombre = true },
                        enabled = !cargando,
                        modifier = Modifier.fillMaxSize()
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Edit,
                            contentDescription = "Editar nombre",
                            tint = colors.textPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }

        // 2. Sección Integrantes de la Pareja
        Card(
            shape = RoundedCornerShape(26.dp),
            colors = CardDefaults.cardColors(containerColor = colors.surface),
            border = BorderStroke(1.dp, colors.border),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Nuestra Historia",
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.textPrimary
                        )
                        Text(
                            text = "${pareja.nombre} · Desde ${pareja.fechaAniversario?.format(formatoFechaEs) ?: "Sin fecha"}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.accentAccessibleText
                        )
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = colors.softContainer,
                            modifier = Modifier
                                .defaultMinSize(minHeight = 44.dp)
                                .clip(CircleShape)
                                .clickable(enabled = !cargando) { mostrarDialogoEditarHistoria = true }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Edit,
                                    contentDescription = null,
                                    tint = colors.textPrimary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Editar",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = colors.textPrimary
                                )
                            }
                        }

                        if (esCreador) {
                            Surface(shape = CircleShape, color = colors.pillContainer) {
                                Text(
                                    text = "Creador",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.accentAccessibleText,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Fila Usuario 1 (actual)
                FilaMiembroPerfil(
                    usuario = usuarioActual,
                    rolEtiqueta = if (esCreador) "Creador (Vos)" else "Miembro (Vos)",
                    accionTexto = if (!esCreador) "Salir" else null,
                    habilitado = !cargando,
                    onAccion = { miembroADesvincular = usuarioActual }
                )

                Spacer(modifier = Modifier.height(10.dp))

                // Fila Usuario 2 (pareja) o Esperando
                if (otroMiembro != null) {
                    FilaMiembroPerfil(
                        usuario = otroMiembro,
                        rolEtiqueta = if (pareja.esCreador(otroMiembro.id)) "Creador" else "Miembro",
                        accionTexto = if (esCreador) "Desvincular" else null,
                        habilitado = !cargando,
                        onAccion = { miembroADesvincular = otroMiembro }
                    )
                } else {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = colors.heroContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val codigo = pareja.invitacionActiva?.codigo
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (codigo != null) "Código activo: $codigo" else "Esperando a tu pareja",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = colors.textPrimary
                                )
                                Text(
                                    text = "Compartíselo para que se una",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colors.textSecondary
                                )
                            }
                            TextButton(
                                onClick = {
                                    if (codigo != null) {
                                        IntentUtils.compartirCodigoPareja(context, codigo, pareja.nombre)
                                    } else {
                                        onRegenerarCodigo()
                                    }
                                },
                                enabled = !cargando
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Share,
                                    contentDescription = null,
                                    tint = colors.accentAccessibleText,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (cargando && codigo == null) "Generando..." else if (codigo != null) "Enviar" else "Generar",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = colors.accentAccessibleText
                                )
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        // 3. Zona de Acciones Inferiores (Cerrar sesión + Eliminar pareja)
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedButton(
                onClick = onCerrarSesion,
                enabled = !cargando,
                shape = CircleShape,
                border = BorderStroke(1.dp, colors.border),
                colors = ButtonDefaults.outlinedButtonColors(containerColor = colors.surface),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.Logout,
                    contentDescription = null,
                    tint = colors.textPrimary,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Cerrar sesión",
                    style = MaterialTheme.typography.titleSmall,
                    color = colors.textPrimary
                )
            }

            if (esCreador) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = colors.blushCard,
                    border = BorderStroke(1.dp, colors.blushBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .clickable(enabled = !cargando) { mostrarDialogoEliminarPareja = true }
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(colors.dangerContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            if (cargando) {
                                CircularProgressIndicator(
                                    color = colors.dangerOnBlush,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(18.dp)
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Outlined.DeleteForever,
                                    contentDescription = null,
                                    tint = colors.dangerOnBlush,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Eliminar esta pareja",
                                style = MaterialTheme.typography.titleMedium,
                                color = colors.dangerOnBlush
                            )
                            Text(
                                text = "Borra el espacio, saliditas y recuerdos para ambos",
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.textSecondary
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        Text(
            text = stringResource(R.string.profile_version_format, BuildConfig.VERSION_NAME),
            style = MaterialTheme.typography.labelSmall,
            color = colors.textMuted,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(24.dp))
    }
}

@Composable
private fun FilaMiembroPerfil(
    usuario: UsuarioPerfil,
    rolEtiqueta: String,
    accionTexto: String?,
    habilitado: Boolean,
    onAccion: () -> Unit
) {
    val colors = PlanParejaTheme.colors
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = colors.softContainer,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AvatarMinimalista(
                usuario = usuario,
                placeholderLetra = usuario.nombre.firstOrNull()?.uppercase() ?: "♥",
                fondo = colors.plumCard,
                colorTexto = colors.onPlumText,
                size = 44.dp
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = usuario.nombre,
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.textPrimary
                )
                Text(
                    text = rolEtiqueta,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textSecondary
                )
            }
            if (accionTexto != null) {
                TextButton(
                    onClick = onAccion,
                    enabled = habilitado
                ) {
                    Text(
                        text = accionTexto,
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.danger
                    )
                }
            }
        }
    }
}
