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
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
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
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.planpareja.app.R
import com.planpareja.app.core.util.IntentUtils
import com.planpareja.app.domain.model.InvitacionActiva
import com.planpareja.app.domain.model.PrevisualizacionPareja
import com.planpareja.app.ui.components.PlanParejaLogo
import com.planpareja.app.ui.theme.PlanParejaTheme
import com.planpareja.app.ui.theme.SurfaceWhite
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
    val colors = PlanParejaTheme.colors
    val context = LocalContext.current
    var modoCrear by rememberSaveable { mutableStateOf(true) }
    var nombrePareja by rememberSaveable { mutableStateOf("") }
    var tocoNombrePareja by rememberSaveable { mutableStateOf(false) }
    var fechaInicioEpochDay by rememberSaveable { mutableStateOf(LocalDate.now().minusMonths(6).toEpochDay()) }
    var mostrarDatePicker by remember { mutableStateOf(false) }
    var codigoInput by rememberSaveable { mutableStateOf("") }
    var previsualizacionPendiente by remember { mutableStateOf<PrevisualizacionPareja?>(null) }

    val fechaInicio = LocalDate.ofEpochDay(fechaInicioEpochDay)
    val formatoFecha = remember {
        DateTimeFormatter.ofPattern("d 'de' MMMM 'de' yyyy", Locale.forLanguageTag("es-AR"))
    }

    previsualizacionPendiente?.let { prev ->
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
                        color = colors.accentAccessibleText
                    )
                    Text(
                        text = "Espacio creado por ${prev.creadorNombre}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textSecondary
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        previsualizacionPendiente = null
                        onConfirmarUnirse(codigoInput)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = colors.accent)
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
                    Text("Confirmar", color = colors.accentAccessibleText)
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
            .background(colors.background)
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(24.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                PlanParejaLogo(size = 40.dp)
                Spacer(modifier = Modifier.width(10.dp))
                Text("PlanPareja", style = MaterialTheme.typography.titleLarge, color = colors.textPrimary)
            }
            IconButton(
                onClick = onCerrarSesion,
                modifier = Modifier.size(48.dp)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.Logout,
                    contentDescription = "Cerrar sesión",
                    tint = colors.textSecondary
                )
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
            text = stringResource(R.string.onboarding_welcome, nombreUsuario.uppercase()),
            style = MaterialTheme.typography.labelSmall,
            color = colors.accentAccessibleText
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = stringResource(R.string.onboarding_title),
            style = MaterialTheme.typography.headlineLarge,
            color = colors.textPrimary
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = stringResource(R.string.onboarding_subtitle),
            style = MaterialTheme.typography.bodyMedium,
            color = colors.textSecondary
        )

        Spacer(modifier = Modifier.height(22.dp))

        // Selector estilo Banani (Pills)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(CircleShape)
                .background(colors.heroContainer)
                .padding(4.dp)
        ) {
            PillTab(
                texto = stringResource(R.string.onboarding_tab_create),
                activo = modoCrear,
                onClick = { modoCrear = true },
                modifier = Modifier.weight(1f)
            )
            PillTab(
                texto = stringResource(R.string.onboarding_tab_join),
                activo = !modoCrear,
                onClick = { modoCrear = false },
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(modifier = Modifier.height(24.dp))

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

        if (modoCrear) {
            val nombreInvalido = nombrePareja.isBlank()
            val mostrarErrorNombre = tocoNombrePareja && nombreInvalido
            Card(
                shape = RoundedCornerShape(28.dp),
                colors = CardDefaults.cardColors(containerColor = colors.surface),
                border = BorderStroke(1.dp, colors.border),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    OutlinedTextField(
                        value = nombrePareja,
                        onValueChange = {
                            tocoNombrePareja = true
                            nombrePareja = it
                        },
                        label = { Text(stringResource(R.string.onboarding_couple_name_label)) },
                        placeholder = { Text(stringResource(R.string.onboarding_couple_name_placeholder)) },
                        isError = mostrarErrorNombre,
                        supportingText = if (mostrarErrorNombre) {
                            { Text(stringResource(R.string.onboarding_couple_name_error), color = colors.danger) }
                        } else {
                            null
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        colors = campoColores,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    Text(
                        text = stringResource(R.string.onboarding_start_date_question),
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.textPrimary
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 52.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(colors.softContainer)
                            .clickable { mostrarDatePicker = true }
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.CalendarMonth,
                            contentDescription = null,
                            tint = colors.accentAccessibleText
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = fechaInicio.format(formatoFecha),
                            style = MaterialTheme.typography.bodyLarge,
                            color = colors.textPrimary
                        )
                    }

                    Spacer(modifier = Modifier.height(24.dp))

                    Button(
                        onClick = { onCrearPareja(nombrePareja, fechaInicio) },
                        enabled = !cargando && !nombreInvalido,
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(containerColor = colors.accent),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                    ) {
                        if (cargando) {
                            CircularProgressIndicator(
                                color = SurfaceWhite,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(18.dp)
                            )
                        } else {
                            Icon(Icons.Outlined.Favorite, contentDescription = null, modifier = Modifier.size(18.dp))
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (cargando) "Creando..." else "Crear y generar código",
                            style = MaterialTheme.typography.titleSmall,
                            color = SurfaceWhite
                        )
                    }
                }
            }
        } else {
            Card(
                shape = RoundedCornerShape(28.dp),
                colors = CardDefaults.cardColors(containerColor = colors.surface),
                border = BorderStroke(1.dp, colors.border),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Text(
                        text = "Código de invitación",
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.textPrimary
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Ingresá el código de 8 caracteres que aparece en el teléfono de tu pareja.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textSecondary
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    OutlinedTextField(
                        value = codigoInput,
                        onValueChange = { nuevo ->
                            codigoInput = nuevo.uppercase().filter { it.isLetterOrDigit() }.take(8)
                        },
                        label = { Text("Código de invitación") },
                        placeholder = { Text("EJ: X9K2M7Q4") },
                        leadingIcon = {
                            Icon(Icons.Outlined.Key, contentDescription = null, tint = colors.accentAccessibleText)
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        colors = campoColores,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(22.dp))

                    Button(
                        onClick = {
                            onVerificarCodigo(codigoInput) { prev ->
                                previsualizacionPendiente = prev
                            }
                        },
                        enabled = !cargando && codigoInput.length == 8,
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(containerColor = colors.plumCard),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                    ) {
                        if (cargando) {
                            CircularProgressIndicator(
                                color = colors.onPlumText,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                        }
                        Text(
                            text = if (cargando) "Verificando..." else "Verificar y unirme",
                            style = MaterialTheme.typography.titleSmall,
                            color = colors.onPlumText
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
    val colors = PlanParejaTheme.colors
    Box(
        modifier = modifier
            .defaultMinSize(minHeight = 46.dp)
            .clip(CircleShape)
            .background(if (activo) colors.plumCard else colors.heroContainer)
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = texto,
            style = MaterialTheme.typography.titleSmall,
            color = if (activo) colors.onPlumText else colors.textSecondary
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
    val colors = PlanParejaTheme.colors
    Card(
        shape = RoundedCornerShape(30.dp),
        colors = CardDefaults.cardColors(containerColor = colors.heroContainer),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "¡ESPACIO CREADO!",
                style = MaterialTheme.typography.labelSmall,
                color = colors.accentAccessibleText
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = nombrePareja,
                style = MaterialTheme.typography.headlineMedium,
                color = colors.textPrimary,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Compartile este código efímero a tu pareja para que se una. También podés continuar ahora e ir cargando planes.",
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textSecondary,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(20.dp))

            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = colors.surface),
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
                        style = MaterialTheme.typography.displayMedium.copy(letterSpacing = 4.sp),
                        color = colors.textPrimary
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Válido por 48 horas · Un solo uso",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textSecondary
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
                    border = BorderStroke(1.dp, colors.border),
                    colors = ButtonDefaults.outlinedButtonColors(containerColor = colors.surface),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                ) {
                    Icon(Icons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Copiar", style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                }
                Button(
                    onClick = onCompartir,
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.pillContainer,
                        contentColor = colors.accentAccessibleText
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                ) {
                    Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Compartir", style = MaterialTheme.typography.titleSmall)
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            Button(
                onClick = onContinuar,
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(containerColor = colors.accent),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
            ) {
                Text("Continuar a la zona principal", style = MaterialTheme.typography.titleSmall, color = SurfaceWhite)
            }
        }
    }
}
