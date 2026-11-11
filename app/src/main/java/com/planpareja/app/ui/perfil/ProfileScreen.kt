package com.planpareja.app.ui.perfil

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.PersonRemove
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.planpareja.app.core.util.IntentUtils
import com.planpareja.app.domain.model.ParejaInfo
import com.planpareja.app.domain.model.UsuarioPerfil
import com.planpareja.app.ui.components.AvatarMinimalista
import com.planpareja.app.ui.theme.BackgroundLight
import com.planpareja.app.ui.theme.BlushPinkBorder
import com.planpareja.app.ui.theme.BlushPinkCard
import com.planpareja.app.ui.theme.LavenderBorder
import com.planpareja.app.ui.theme.LavenderHero
import com.planpareja.app.ui.theme.LavenderPill
import com.planpareja.app.ui.theme.LavenderSoft
import com.planpareja.app.ui.theme.PlumDark
import com.planpareja.app.ui.theme.SurfaceWhite
import com.planpareja.app.ui.theme.TextPrimary
import com.planpareja.app.ui.theme.TextSecondary
import com.planpareja.app.ui.theme.VioletPrimary
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(
    usuarioActual: UsuarioPerfil,
    pareja: ParejaInfo,
    onActualizarNombrePerfil: (String) -> Unit,
    onEditarPareja: (nombre: String, fechaAniversario: LocalDate) -> Unit,
    onDesvincularMiembro: (miembroId: String) -> Unit,
    onEliminarPareja: () -> Unit,
    onRegenerarCodigo: () -> Unit,
    onCerrarSesion: () -> Unit
) {
    val context = LocalContext.current
    val esCreador = remember(pareja, usuarioActual.id) { pareja.esCreador(usuarioActual.id) }
    val otroMiembro = remember(pareja.miembros, usuarioActual.id) {
        pareja.miembros.firstOrNull { it.id != usuarioActual.id }
    }

    val fechaBase = pareja.fechaAniversario ?: LocalDate.now()

    var mostrarDialogoEditarNombre by remember { mutableStateOf(false) }
    var nombreEdit by remember(usuarioActual.nombre) { mutableStateOf(usuarioActual.nombre) }

    var mostrarDialogoEditarHistoria by remember { mutableStateOf(false) }
    var mostrarDatePickerHistoria by remember { mutableStateOf(false) }
    var nombreParejaEdit by remember(pareja.nombre) { mutableStateOf(pareja.nombre) }
    var fechaParejaEdit by remember(fechaBase) { mutableStateOf(fechaBase) }

    var miembroADesvincular by remember { mutableStateOf<UsuarioPerfil?>(null) }
    var mostrarDialogoEliminarPareja by remember { mutableStateOf(false) }

    // Diálogo editar Nuestra Historia (Nombre pareja + Fecha inicio)
    if (mostrarDialogoEditarHistoria) {
        AlertDialog(
            onDismissRequest = { mostrarDialogoEditarHistoria = false },
            title = { Text("Editar Nuestra Historia") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = nombreParejaEdit,
                        onValueChange = { nombreParejaEdit = it },
                        label = { Text("Nombre de la pareja") },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = LavenderSoft,
                            unfocusedContainerColor = LavenderSoft,
                            focusedBorderColor = VioletPrimary,
                            unfocusedBorderColor = LavenderBorder
                        )
                    )
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = LavenderSoft,
                        border = BorderStroke(1.dp, LavenderBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { mostrarDatePickerHistoria = true }
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Outlined.CalendarMonth, contentDescription = null, tint = VioletPrimary)
                            Spacer(modifier = Modifier.width(10.dp))
                            Text("Fecha de inicio: $fechaParejaEdit", color = TextPrimary)
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onEditarPareja(nombreParejaEdit, fechaParejaEdit)
                        mostrarDialogoEditarHistoria = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = VioletPrimary)
                ) {
                    Text("Guardar", color = SurfaceWhite, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { mostrarDialogoEditarHistoria = false }) { Text("Cancelar") }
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
                    Text("Elegir", color = VioletPrimary)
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
        AlertDialog(
            onDismissRequest = { mostrarDialogoEditarNombre = false },
            title = { Text("Editar mi nombre") },
            text = {
                OutlinedTextField(
                    value = nombreEdit,
                    onValueChange = { nombreEdit = it },
                    label = { Text("Tu nombre") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = LavenderSoft,
                        unfocusedContainerColor = LavenderSoft,
                        focusedBorderColor = VioletPrimary,
                        unfocusedBorderColor = LavenderBorder
                    )
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onActualizarNombrePerfil(nombreEdit)
                        mostrarDialogoEditarNombre = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = VioletPrimary)
                ) {
                    Text("Guardar", color = SurfaceWhite, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { mostrarDialogoEditarNombre = false }) { Text("Cancelar") }
            }
        )
    }

    // Diálogo confirmar desvinculación
    if (miembroADesvincular != null) {
        val target = miembroADesvincular!!
        val esAutoDesvinculacion = target.id == usuarioActual.id

        AlertDialog(
            onDismissRequest = { miembroADesvincular = null },
            title = { Text(if (esAutoDesvinculacion) "Salir de la pareja" else "Desvincular a ${target.nombre}") },
            text = {
                Text(
                    text = if (esAutoDesvinculacion) {
                        "¿Estás seguro de que querés salir de la pareja '${pareja.nombre}'? Dejarás de tener acceso a las saliditas compartidas."
                    } else {
                        "¿Desvincular a ${target.nombre} (${target.email})? Se generará un nuevo código limpio para que invites a tu pareja."
                    },
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDesvincularMiembro(target.id)
                        miembroADesvincular = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFC0392B))
                ) {
                    Text(
                        text = if (esAutoDesvinculacion) "Salir de la pareja" else "Desvincular",
                        color = SurfaceWhite,
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { miembroADesvincular = null }) { Text("Cancelar") }
            }
        )
    }

    // Diálogo seguro de eliminación definitiva de pareja
    if (mostrarDialogoEliminarPareja) {
        AlertDialog(
            onDismissRequest = { mostrarDialogoEliminarPareja = false },
            title = { Text("¿Eliminar la pareja definitivamente?") },
            text = {
                Text(
                    text = "Esta acción es irreversible: se borrará la pareja '${pareja.nombre}', todas las saliditas, fotos y recuerdos guardados.",
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        mostrarDialogoEliminarPareja = false
                        onEliminarPareja()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFC0392B))
                ) {
                    Text("Sí, eliminar pareja", color = SurfaceWhite, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { mostrarDialogoEliminarPareja = false }) { Text("Cancelar") }
            }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BackgroundLight)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        // Cabecera Perfil
        Column {
            Text("AJUSTES Y COMUNIDAD", style = MaterialTheme.typography.labelSmall)
            Text("Mi Perfil", style = MaterialTheme.typography.headlineLarge)
        }

        // 1. Tarjeta Mi Usuario
        Card(
            shape = RoundedCornerShape(26.dp),
            colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
            border = BorderStroke(1.dp, LavenderBorder),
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
                    fondo = VioletPrimary,
                    colorTexto = SurfaceWhite,
                    size = 54.dp
                )
                Spacer(modifier = Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = usuarioActual.nombre,
                        style = MaterialTheme.typography.titleLarge
                    )
                    Text(
                        text = usuarioActual.email,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
                Surface(
                    shape = CircleShape,
                    color = LavenderSoft,
                    modifier = Modifier.clickable { mostrarDialogoEditarNombre = true }
                ) {
                    Box(modifier = Modifier.padding(10.dp), contentAlignment = Alignment.Center) {
                        Icon(Icons.Outlined.Edit, contentDescription = "Editar nombre", tint = TextPrimary, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }

        // 2. Sección Integrantes de la Pareja
        Card(
            shape = RoundedCornerShape(26.dp),
            colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
            border = BorderStroke(1.dp, LavenderBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Nuestra Historia", style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = "${pareja.nombre} · Desde ${pareja.fechaAniversario ?: "Sin fecha"}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = VioletPrimary
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            shape = CircleShape,
                            color = LavenderSoft,
                            modifier = Modifier.clickable { mostrarDialogoEditarHistoria = true }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Outlined.Edit, contentDescription = null, tint = TextPrimary, modifier = Modifier.size(14.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Editar", style = MaterialTheme.typography.labelLarge, color = TextPrimary, fontSize = 12.sp)
                            }
                        }

                        if (esCreador) {
                            Surface(shape = CircleShape, color = LavenderPill) {
                                Text(
                                    text = "Creador",
                                    color = VioletPrimary,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.sp,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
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
                    onAccion = { miembroADesvincular = usuarioActual }
                )

                Spacer(modifier = Modifier.height(10.dp))

                // Fila Usuario 2 (pareja) o Esperando
                if (otroMiembro != null) {
                    FilaMiembroPerfil(
                        usuario = otroMiembro,
                        rolEtiqueta = if (pareja.esCreador(otroMiembro.id)) "Creador" else "Miembro",
                        accionTexto = if (esCreador) "Desvincular" else null,
                        onAccion = { miembroADesvincular = otroMiembro }
                    )
                } else {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = LavenderHero,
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
                                    color = TextPrimary
                                )
                                Text("Compartíselo para que se una", style = MaterialTheme.typography.bodyMedium)
                            }
                            TextButton(
                                onClick = {
                                    if (codigo != null) {
                                        IntentUtils.compartirCodigoPareja(context, codigo, pareja.nombre)
                                    } else {
                                        onRegenerarCodigo()
                                    }
                                }
                            ) {
                                Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(if (codigo != null) "Enviar" else "Generar", color = VioletPrimary)
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        // 3. Zona de Acciones Inferiores (Cerrar sesión + Eliminar pareja)
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            // Cerrar Sesión
            OutlinedButton(
                onClick = onCerrarSesion,
                shape = CircleShape,
                border = BorderStroke(1.dp, LavenderBorder),
                colors = ButtonDefaults.outlinedButtonColors(containerColor = SurfaceWhite),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
            ) {
                Icon(Icons.AutoMirrored.Outlined.Logout, contentDescription = null, tint = TextPrimary, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Cerrar sesión", fontWeight = FontWeight.Bold, color = TextPrimary)
            }

            // Eliminar pareja (Solo visible para el Creador)
            if (esCreador) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = BlushPinkCard,
                    border = BorderStroke(1.dp, BlushPinkBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { mostrarDialogoEliminarPareja = true }
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(Color(0xFFFCE8E6)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Outlined.DeleteForever, contentDescription = null, tint = Color(0xFFC0392B), modifier = Modifier.size(20.dp))
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Eliminar esta pareja", style = MaterialTheme.typography.titleMedium.copy(color = Color(0xFFC0392B)))
                            Text("Borra el espacio, saliditas y recuerdos para ambos", style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(30.dp))
    }
}

@Composable
private fun FilaMiembroPerfil(
    usuario: UsuarioPerfil,
    rolEtiqueta: String,
    accionTexto: String?,
    onAccion: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = LavenderSoft,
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
                fondo = PlumDark,
                colorTexto = SurfaceWhite,
                size = 42.dp
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(usuario.nombre, style = MaterialTheme.typography.titleMedium)
                Text(rolEtiqueta, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
            }
            if (accionTexto != null) {
                TextButton(onClick = onAccion) {
                    Text(
                        text = accionTexto,
                        color = Color(0xFFC0392B),
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp
                    )
                }
            }
        }
    }
}

