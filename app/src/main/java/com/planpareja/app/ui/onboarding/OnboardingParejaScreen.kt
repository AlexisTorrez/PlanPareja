package com.planpareja.app.ui.onboarding

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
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
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Favorite
import androidx.compose.material.icons.outlined.Key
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
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.planpareja.app.core.util.IntentUtils
import com.planpareja.app.domain.model.InvitacionActiva
import com.planpareja.app.domain.model.PrevisualizacionPareja
import com.planpareja.app.ui.components.PlanParejaLogo
import com.planpareja.app.ui.theme.BackgroundLight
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
import java.time.format.DateTimeFormatter
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OnboardingParejaScreen(
    nombreUsuario: String,
    cargando: Boolean,
    codigoRecienCreado: InvitacionActiva?,
    onCrearPareja: (nombrePareja: String, fechaInicio: LocalDate) -> Unit,
    onVerificarCodigo: (codigo: String, onResultado: (PrevisualizacionPareja) -> Unit) -> Unit,
    onConfirmarUnirse: (codigo: String) -> Unit,
    onContinuarAZonaPrincipal: () -> Unit,
    onCerrarSesion: () -> Unit,
    onMensajeCopiado: (String) -> Unit
) {
    val context = LocalContext.current
    var modoCrear by rememberSaveable { mutableStateOf(true) }
    var nombrePareja by rememberSaveable { mutableStateOf("$nombreUsuario & Mi Pareja") }
    var fechaInicioEpochDay by rememberSaveable { mutableStateOf(LocalDate.now().minusMonths(6).toEpochDay()) }
    var mostrarDatePicker by remember { mutableStateOf(false) }
    var codigoInput by rememberSaveable { mutableStateOf("") }
    var previsualizacionPendiente by remember { mutableStateOf<PrevisualizacionPareja?>(null) }

    val fechaInicio = LocalDate.ofEpochDay(fechaInicioEpochDay)
    val formatoFecha = remember {
        DateTimeFormatter.ofPattern("d 'de' MMMM 'de' yyyy", Locale.forLanguageTag("es-AR"))
    }

    if (previsualizacionPendiente != null) {
        val prev = previsualizacionPendiente!!
        AlertDialog(
            onDismissRequest = { previsualizacionPendiente = null },
            title = { Text("Confirmar unión") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Estás a punto de unirte a:",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Text(
                        text = prev.parejaNombre,
                        style = MaterialTheme.typography.titleLarge,
                        color = VioletPrimary
                    )
                    Text(
                        text = "Espacio creado por ${prev.creadorNombre}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        previsualizacionPendiente = null
                        onConfirmarUnirse(codigoInput)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = VioletPrimary)
                ) {
                    Text("Sí, unirme a mi pareja", color = SurfaceWhite, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { previsualizacionPendiente = null }) {
                    Text("Cancelar")
                }
            }
        )
    }

    if (mostrarDatePicker) {
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = fechaInicio.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        )
        DatePickerDialog(
            onDismissRequest = { mostrarDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        pickerState.selectedDateMillis?.let { millis ->
                            val elegida = Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate()
                            fechaInicioEpochDay = elegida.toEpochDay()
                        }
                        mostrarDatePicker = false
                    }
                ) {
                    Text("Confirmar", color = VioletPrimary)
                }
            },
            dismissButton = {
                TextButton(onClick = { mostrarDatePicker = false }) {
                    Text("Cancelar")
                }
            }
        ) {
            DatePicker(state = pickerState)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BackgroundLight)
            .verticalScroll(rememberScrollState())
            .padding(24.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                PlanParejaLogo(size = 38.dp)
                Spacer(modifier = Modifier.width(10.dp))
                Text("PlanPareja", style = MaterialTheme.typography.titleLarge)
            }
            IconButton(onClick = onCerrarSesion) {
                Icon(Icons.AutoMirrored.Outlined.Logout, contentDescription = "Cerrar sesión", tint = TextSecondary)
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        if (codigoRecienCreado != null) {
            TarjetaCodigoCreado(
                codigo = codigoRecienCreado.codigo,
                nombrePareja = nombrePareja,
                onCopiar = {
                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    clipboard.setPrimaryClip(ClipData.newPlainText("Código PlanPareja", codigoRecienCreado.codigo))
                    onMensajeCopiado("Código ${codigoRecienCreado.codigo} copiado al portapapeles")
                },
                onCompartir = {
                    IntentUtils.compartirCodigoPareja(context, codigoRecienCreado.codigo, nombrePareja)
                },
                onContinuar = onContinuarAZonaPrincipal
            )
            return@Column
        }

        Text(
            text = "BIENVENIDA/O, ${nombreUsuario.uppercase()}",
            style = MaterialTheme.typography.labelSmall
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "Conectá tu espacio en pareja",
            style = MaterialTheme.typography.headlineLarge
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "Creá el espacio de ustedes para generar un código de invitación o ingresá el código que te pasó tu pareja.",
            style = MaterialTheme.typography.bodyMedium
        )

        Spacer(modifier = Modifier.height(22.dp))

        // Selector estilo Banani (Pills)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(CircleShape)
                .background(LavenderHero)
                .padding(4.dp)
        ) {
            PillTab(
                texto = "Crear pareja",
                activo = modoCrear,
                onClick = { modoCrear = true },
                modifier = Modifier.weight(1f)
            )
            PillTab(
                texto = "Unirme con código",
                activo = !modoCrear,
                onClick = { modoCrear = false },
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(modifier = Modifier.height(24.dp))

        if (modoCrear) {
            Card(
                shape = RoundedCornerShape(28.dp),
                colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
                border = BorderStroke(1.dp, LavenderBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Text("Nombre de la pareja", style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = nombrePareja,
                        onValueChange = { nombrePareja = it },
                        placeholder = { Text("Ej: Sofía & Mateo") },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = LavenderSoft,
                            unfocusedContainerColor = LavenderSoft,
                            focusedBorderColor = VioletPrimary,
                            unfocusedBorderColor = LavenderBorder
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(18.dp))

                    Text("¿Cuándo empezaron a salir?", style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(LavenderSoft)
                            .clickable { mostrarDatePicker = true }
                            .padding(horizontal = 16.dp, vertical = 16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.CalendarMonth,
                            contentDescription = null,
                            tint = VioletPrimary
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = fechaInicio.format(formatoFecha),
                            style = MaterialTheme.typography.bodyLarge
                        )
                    }

                    Spacer(modifier = Modifier.height(24.dp))

                    Button(
                        onClick = { onCrearPareja(nombrePareja, fechaInicio) },
                        enabled = !cargando && nombrePareja.isNotBlank(),
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(containerColor = VioletPrimary),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                    ) {
                        Icon(Icons.Outlined.Favorite, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (cargando) "Creando..." else "Crear y generar código",
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        } else {
            Card(
                shape = RoundedCornerShape(28.dp),
                colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
                border = BorderStroke(1.dp, LavenderBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Text("Código de invitación", style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Ingresá el código de 8 caracteres que aparece en el teléfono de tu pareja.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    OutlinedTextField(
                        value = codigoInput,
                        onValueChange = { nuevo ->
                            codigoInput = nuevo.uppercase().filter { it.isLetterOrDigit() }.take(8)
                        },
                        placeholder = { Text("EJ: X9K2M7Q4") },
                        leadingIcon = {
                            Icon(Icons.Outlined.Key, contentDescription = null, tint = VioletPrimary)
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = LavenderSoft,
                            unfocusedContainerColor = LavenderSoft,
                            focusedBorderColor = VioletPrimary,
                            unfocusedBorderColor = LavenderBorder
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(22.dp))

                    Button(
                        onClick = {
                            onVerificarCodigo(codigoInput) { prev ->
                                previsualizacionPendiente = prev
                            }
                        },
                        enabled = !cargando && codigoInput.length >= 6,
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(containerColor = PlumDark),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                    ) {
                        Text(
                            text = if (cargando) "Verificando..." else "Verificar y unirme",
                            color = SurfaceWhite,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PillTab(
    texto: String,
    activo: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(CircleShape)
            .background(if (activo) PlumDark else LavenderHero)
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = texto,
            color = if (activo) SurfaceWhite else TextSecondary,
            fontWeight = FontWeight.Bold,
            fontSize = 14.sp
        )
    }
}

@Composable
private fun TarjetaCodigoCreado(
    codigo: String,
    nombrePareja: String,
    onCopiar: () -> Unit,
    onCompartir: () -> Unit,
    onContinuar: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(30.dp),
        colors = CardDefaults.cardColors(containerColor = LavenderHero),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("¡ESPACIO CREADO!", style = MaterialTheme.typography.labelSmall)
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = nombrePareja,
                style = MaterialTheme.typography.headlineMedium,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Compartile este código efímero a tu pareja para que se una. También podés continuar ahora e ir cargando planes.",
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(20.dp))

            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 22.dp, horizontal = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = codigo,
                        fontSize = 32.sp,
                        letterSpacing = 4.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = TextPrimary
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Válido por 48 horas · Un solo uso",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = onCopiar,
                    shape = CircleShape,
                    border = BorderStroke(1.dp, LavenderBorder),
                    colors = ButtonDefaults.outlinedButtonColors(containerColor = SurfaceWhite),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                ) {
                    Icon(Icons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Copiar", color = TextPrimary, fontWeight = FontWeight.SemiBold)
                }
                Button(
                    onClick = onCompartir,
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(containerColor = LavenderPill, contentColor = VioletPrimary),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                ) {
                    Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Compartir", fontWeight = FontWeight.Bold)
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            Button(
                onClick = onContinuar,
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(containerColor = VioletPrimary),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
            ) {
                Text("Continuar a la zona principal", fontWeight = FontWeight.Bold, color = SurfaceWhite)
            }
        }
    }
}

