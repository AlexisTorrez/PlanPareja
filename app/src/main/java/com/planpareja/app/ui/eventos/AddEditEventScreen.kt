package com.planpareja.app.ui.eventos

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.AccessTime
import androidx.compose.material.icons.outlined.AddPhotoAlternate
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DateRangePicker
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDateRangePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.planpareja.app.core.util.ImageCompressor
import com.planpareja.app.domain.model.CategoriaEvento
import com.planpareja.app.domain.model.EstadoEvento
import com.planpareja.app.domain.model.Evento
import com.planpareja.app.domain.model.NuevoEventoInput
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
import com.planpareja.app.ui.theme.WarmCreamBadge
import com.planpareja.app.ui.theme.WarmCreamBorder
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddEditEventScreen(
    nombreUsuarioActual: String,
    eventoInicial: Evento?,
    guardando: Boolean,
    onVolver: () -> Unit,
    onGuardar: (NuevoEventoInput) -> Unit,
    onEliminar: ((String) -> Unit)? = null
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val localeEs = remember { Locale.forLanguageTag("es-AR") }
    val fmtFechaCorta = remember { DateTimeFormatter.ofPattern("d MMM", localeEs) }

    var mostrarDialogoEliminar by rememberSaveable { mutableStateOf(false) }
    var titulo by rememberSaveable { mutableStateOf(eventoInicial?.titulo.orEmpty()) }
    var descripcion by rememberSaveable { mutableStateOf(eventoInicial?.descripcion.orEmpty()) }
    var ubicacion by rememberSaveable { mutableStateOf(eventoInicial?.ubicacionTexto.orEmpty()) }
    var linkPost by rememberSaveable { mutableStateOf(eventoInicial?.linkPost.orEmpty()) }
    var esGratis by rememberSaveable { mutableStateOf(eventoInicial?.esGratis ?: true) }
    var costoTexto by rememberSaveable {
        mutableStateOf(
            if (eventoInicial != null && !eventoInicial.esGratis) {
                eventoInicial.costoPorPersona.toInt().toString()
            } else {
                ""
            }
        )
    }
    var confirmarDirecto by rememberSaveable {
        mutableStateOf(eventoInicial?.estado == EstadoEvento.CONFIRMADO)
    }
    var categoriaNombre by rememberSaveable {
        mutableStateOf((eventoInicial?.categoria ?: CategoriaEvento.CITA).etiqueta)
    }

    var fechaInicioEpoch by rememberSaveable {
        mutableStateOf((eventoInicial?.fechaInicioLocal ?: LocalDate.now()).toEpochDay())
    }
    var fechaFinEpoch by rememberSaveable {
        mutableStateOf((eventoInicial?.fechaFinLocal ?: LocalDate.now()).toEpochDay())
    }

    var horaInicioH by rememberSaveable { mutableIntStateOf(eventoInicial?.fechaInicio?.hour ?: 15) }
    var horaInicioM by rememberSaveable { mutableIntStateOf(eventoInicial?.fechaInicio?.minute ?: 0) }
    var horaFinH by rememberSaveable { mutableIntStateOf(eventoInicial?.fechaFin?.hour ?: 19) }
    var horaFinM by rememberSaveable { mutableIntStateOf(eventoInicial?.fechaFin?.minute ?: 0) }

    var uriSeleccionada by remember { mutableStateOf<Uri?>(null) }
    var bytesImagenComprimida by remember { mutableStateOf<ByteArray?>(null) }

    var mostrarSelectorFechas by remember { mutableStateOf(false) }
    var mostrarHoraInicio by remember { mutableStateOf(false) }
    var mostrarHoraFin by remember { mutableStateOf(false) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            uriSeleccionada = uri
            scope.launch {
                bytesImagenComprimida = ImageCompressor.comprimirDesdeUri(context, uri)
            }
        }
    }

    val fechaInicioLocal = LocalDate.ofEpochDay(fechaInicioEpoch)
    val fechaFinLocal = LocalDate.ofEpochDay(fechaFinEpoch)

    if (mostrarSelectorFechas) {
        val rangeState = rememberDateRangePickerState(
            initialSelectedStartDateMillis = fechaInicioLocal.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(),
            initialSelectedEndDateMillis = fechaFinLocal.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        )
        DatePickerDialog(
            onDismissRequest = { mostrarSelectorFechas = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        val startMillis = rangeState.selectedStartDateMillis
                        val endMillis = rangeState.selectedEndDateMillis ?: startMillis
                        if (startMillis != null && endMillis != null) {
                            fechaInicioEpoch = Instant.ofEpochMilli(startMillis).atZone(ZoneOffset.UTC).toLocalDate().toEpochDay()
                            fechaFinEpoch = Instant.ofEpochMilli(endMillis).atZone(ZoneOffset.UTC).toLocalDate().toEpochDay()
                        }
                        mostrarSelectorFechas = false
                    }
                ) {
                    Text("Aplicar fechas", color = VioletPrimary, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { mostrarSelectorFechas = false }) { Text("Cancelar") }
            }
        ) {
            DateRangePicker(
                state = rangeState,
                title = {
                    Text(
                        text = "Tocá un día (o inicio y fin para varios días)",
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(start = 24.dp, end = 12.dp, top = 16.dp)
                    )
                },
                headline = {
                    val inicioSel = rangeState.selectedStartDateMillis?.let {
                        Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate().format(fmtFechaCorta).replace(".", "")
                    } ?: "Inicio"
                    val finSel = (rangeState.selectedEndDateMillis ?: rangeState.selectedStartDateMillis)?.let {
                        Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate().format(fmtFechaCorta).replace(".", "")
                    } ?: "Fin"
                    val rangoTxt = if (inicioSel == finSel) inicioSel else "$inicioSel – $finSel"
                    Text(
                        text = rangoTxt,
                        style = MaterialTheme.typography.titleLarge,
                        modifier = Modifier.padding(start = 24.dp, end = 12.dp, bottom = 12.dp)
                    )
                },
                showModeToggle = false,
                modifier = Modifier.height(460.dp)
            )
        }
    }

    if (mostrarHoraInicio) {
        val timeState = rememberTimePickerState(initialHour = horaInicioH, initialMinute = horaInicioM, is24Hour = true)
        AlertDialog(
            onDismissRequest = { mostrarHoraInicio = false },
            title = { Text("Horario de inicio") },
            text = { TimePicker(state = timeState) },
            confirmButton = {
                TextButton(
                    onClick = {
                        horaInicioH = timeState.hour
                        horaInicioM = timeState.minute
                        mostrarHoraInicio = false
                        mostrarHoraFin = true
                    }
                ) {
                    Text("Siguiente (Fin)", color = VioletPrimary, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { mostrarHoraInicio = false }) { Text("Cancelar") }
            }
        )
    }

    if (mostrarHoraFin) {
        val timeState = rememberTimePickerState(initialHour = horaFinH, initialMinute = horaFinM, is24Hour = true)
        AlertDialog(
            onDismissRequest = { mostrarHoraFin = false },
            title = { Text("Horario de fin") },
            text = { TimePicker(state = timeState) },
            confirmButton = {
                TextButton(
                    onClick = {
                        horaFinH = timeState.hour
                        horaFinM = timeState.minute
                        mostrarHoraFin = false
                    }
                ) {
                    Text("Confirmar", color = VioletPrimary, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { mostrarHoraFin = false }) { Text("Cancelar") }
            }
        )
    }

    val campoColores = OutlinedTextFieldDefaults.colors(
        focusedContainerColor = LavenderSoft,
        unfocusedContainerColor = LavenderSoft,
        focusedBorderColor = VioletPrimary,
        unfocusedBorderColor = LavenderBorder
    )

    val focusManager = LocalFocusManager.current
    val scrollState = rememberScrollState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BackgroundLight)
            .imePadding()
            .verticalScroll(scrollState)
            .padding(horizontal = 20.dp, vertical = 18.dp)
    ) {
        // 1. Top bar estilo PlanParejaAddNewEvent.png
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = CircleShape,
                    color = LavenderSoft,
                    border = BorderStroke(1.dp, LavenderBorder),
                    modifier = Modifier
                        .size(42.dp)
                        .clickable(onClick = onVolver)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Volver", tint = TextPrimary)
                    }
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (eventoInicial == null) "Planear nueva salidita" else "Editar salidita",
                        style = MaterialTheme.typography.headlineMedium
                    )
                    Text(
                        text = "Guardalo como propuesta o confirmado",
                        style = MaterialTheme.typography.bodyMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            Surface(
                shape = CircleShape,
                color = if (confirmarDirecto) LavenderPill else WarmCreamBadge,
                border = BorderStroke(1.dp, if (confirmarDirecto) LavenderBorder else WarmCreamBorder)
            ) {
                Text(
                    text = if (confirmarDirecto) "Confirmado" else "Propuesta",
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        // 2. Caja punteada de foto de portada (opcional; si no hay foto usa logo minimalista)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(176.dp)
                .clip(RoundedCornerShape(24.dp))
                .background(LavenderSoft)
                .clickable {
                    photoPickerLauncher.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                },
            contentAlignment = Alignment.Center
        ) {
            val previewModel: Any? = uriSeleccionada ?: eventoInicial?.portadaUrl
            if (previewModel != null) {
                AsyncImage(
                    model = previewModel,
                    contentDescription = "Portada seleccionada",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Surface(
                    shape = CircleShape,
                    color = SurfaceWhite.copy(alpha = 0.92f),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 12.dp)
                ) {
                    Text(
                        text = "Cambiar imagen",
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        color = TextPrimary,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                    )
                }
            } else {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawRoundRect(
                        color = LavenderBorder,
                        cornerRadius = CornerRadius(24.dp.toPx(), 24.dp.toPx()),
                        style = Stroke(
                            width = 2.dp.toPx(),
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(16f, 12f), 0f)
                        )
                    )
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(
                        modifier = Modifier
                            .size(52.dp)
                            .clip(CircleShape)
                            .background(LavenderPill),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.AddPhotoAlternate,
                            contentDescription = null,
                            tint = VioletPrimary,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("Agregar foto de portada", style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = "Opcional · Si lo dejás vacío usa portada minimalista",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Surface(
                        shape = CircleShape,
                        color = SurfaceWhite,
                        border = BorderStroke(1.dp, LavenderBorder)
                    ) {
                        Text(
                            text = "Subir imagen",
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            color = TextPrimary,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 7.dp)
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        // 3. Título y Categoría
        Text("Título de la salidita", style = MaterialTheme.typography.titleMedium)
        Spacer(modifier = Modifier.height(6.dp))
        OutlinedTextField(
            value = titulo,
            onValueChange = { titulo = it },
            placeholder = { Text("Ej: Inauguración Paseo Costero San Isidro") },
            leadingIcon = { Icon(Icons.Outlined.AutoAwesome, contentDescription = null, tint = TextSecondary) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
            shape = RoundedCornerShape(16.dp),
            colors = campoColores,
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            CategoriaEvento.entries.forEach { cat ->
                val activa = cat.etiqueta == categoriaNombre
                FilterChip(
                    selected = activa,
                    onClick = { categoriaNombre = cat.etiqueta },
                    label = { Text(cat.etiqueta, fontWeight = FontWeight.SemiBold) },
                    shape = CircleShape,
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = PlumDark,
                        selectedLabelColor = SurfaceWhite,
                        containerColor = LavenderSoft,
                        labelColor = TextPrimary
                    )
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // 4. Fechas y Horario lado a lado
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(modifier = Modifier.weight(1.1f)) {
                Text("Fechas", style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(6.dp))
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = LavenderSoft,
                    border = BorderStroke(1.dp, LavenderBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .clickable { mostrarSelectorFechas = true }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Outlined.CalendarMonth, contentDescription = null, tint = VioletPrimary)
                        Spacer(modifier = Modifier.width(8.dp))
                        val textoFechas = if (fechaInicioLocal == fechaFinLocal) {
                            fechaInicioLocal.format(fmtFechaCorta).replace(".", "")
                        } else {
                            "${fechaInicioLocal.format(fmtFechaCorta).replace(".", "")} – ${fechaFinLocal.format(fmtFechaCorta).replace(".", "")}"
                        }
                        Text(textoFechas, style = MaterialTheme.typography.bodyLarge, fontSize = 14.sp)
                    }
                }
            }

            Column(modifier = Modifier.weight(0.9f)) {
                Text("Horario", style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(6.dp))
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = LavenderSoft,
                    border = BorderStroke(1.dp, LavenderBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .clickable { mostrarHoraInicio = true }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Outlined.AccessTime, contentDescription = null, tint = VioletPrimary)
                        Spacer(modifier = Modifier.width(8.dp))
                        val hTxt = String.format(
                            Locale.US,
                            "%02d:%02d - %02d:%02d",
                            horaInicioH,
                            horaInicioM,
                            horaFinH,
                            horaFinM
                        )
                        Text(hTxt, style = MaterialTheme.typography.bodyLarge, fontSize = 13.sp)
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // 5. Ubicación
        Text("Ubicación", style = MaterialTheme.typography.titleMedium)
        Spacer(modifier = Modifier.height(6.dp))
        OutlinedTextField(
            value = ubicacion,
            onValueChange = { ubicacion = it },
            placeholder = { Text("Ej: Sebastián Elcano 1600, Martínez") },
            leadingIcon = { Icon(Icons.Outlined.LocationOn, contentDescription = null, tint = VioletPrimary) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
            shape = RoundedCornerShape(16.dp),
            colors = campoColores,
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(14.dp))

        // 6. Descripción
        Text("Descripción", style = MaterialTheme.typography.titleMedium)
        Spacer(modifier = Modifier.height(6.dp))
        OutlinedTextField(
            value = descripcion,
            onValueChange = { descripcion = it },
            placeholder = { Text("Recital en vivo, DJ, gastronomía, stands...") },
            minLines = 3,
            shape = RoundedCornerShape(16.dp),
            colors = campoColores,
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(14.dp))

        // 7. Link al post + Costo por persona (Free / Monto)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Link al post", style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(6.dp))
                OutlinedTextField(
                    value = linkPost,
                    onValueChange = { linkPost = it },
                    placeholder = { Text("Pegar URL") },
                    leadingIcon = { Icon(Icons.Outlined.Link, contentDescription = null, tint = TextSecondary) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Uri,
                        imeAction = ImeAction.Next
                    ),
                    shape = RoundedCornerShape(16.dp),
                    colors = campoColores,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Costo c/u", style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = if (esGratis) "✓ Free" else "Usar Free",
                        color = VioletPrimary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        modifier = Modifier.clickable {
                            esGratis = !esGratis
                            if (esGratis) costoTexto = ""
                        }
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                OutlinedTextField(
                    value = if (esGratis) "Free" else costoTexto,
                    onValueChange = { txt ->
                        esGratis = false
                        costoTexto = txt.filter { it.isDigit() || it == '.' }
                    },
                    leadingIcon = { Icon(Icons.Outlined.Payments, contentDescription = null, tint = TextSecondary) },
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Number,
                        imeAction = ImeAction.Done
                    ),
                    keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    colors = campoColores,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        // 8. Tarjeta "Propuesto por..." con Switch (igual a PlanParejaAddNewEvent.png)
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = LavenderHero,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(VioletPrimary),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = nombreUsuarioActual.firstOrNull()?.uppercase() ?: "♥",
                        color = SurfaceWhite,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Propuesto por $nombreUsuarioActual",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = if (confirmarDirecto) "Se agenda como salidita confirmada" else "Tu pareja podrá confirmarla luego",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
                Switch(
                    checked = confirmarDirecto,
                    onCheckedChange = { confirmarDirecto = it },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = SurfaceWhite,
                        checkedTrackColor = VioletPrimary
                    )
                )
            }
        }

        Spacer(modifier = Modifier.height(22.dp))

        // Diálogo de confirmación para eliminar
        if (mostrarDialogoEliminar && eventoInicial != null) {
            AlertDialog(
                onDismissRequest = { mostrarDialogoEliminar = false },
                title = { Text("¿Eliminar esta salidita?", fontWeight = FontWeight.Bold) },
                text = { Text("¿Estás seguro de que querés eliminar \"${eventoInicial.titulo}\"? Esta acción no se puede deshacer.") },
                confirmButton = {
                    Button(
                        onClick = {
                            mostrarDialogoEliminar = false
                            onEliminar?.invoke(eventoInicial.id)
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                    ) {
                        Text("Eliminar", color = SurfaceWhite, fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { mostrarDialogoEliminar = false }) {
                        Text("Cancelar", color = TextPrimary)
                    }
                }
            )
        }

        // Fila inferior de acciones: [Tacho de basura (si es editar)] + [Guardar]
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (eventoInicial != null && onEliminar != null) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.5f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.25f)),
                    modifier = Modifier
                        .size(56.dp)
                        .clip(CircleShape)
                        .clickable(enabled = !guardando) {
                            mostrarDialogoEliminar = true
                        }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Outlined.DeleteOutline,
                            contentDescription = "Eliminar salidita",
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
            }

            Button(
                onClick = {
                    val zone = ZoneId.systemDefault()
                    val inicioZdt = fechaInicioLocal.atTime(LocalTime.of(horaInicioH, horaInicioM)).atZone(zone)
                    val finBruto = fechaFinLocal.atTime(LocalTime.of(horaFinH, horaFinM)).atZone(zone)
                    val finZdt = if (finBruto.isBefore(inicioZdt)) inicioZdt.plusHours(2) else finBruto
                    val costo = if (esGratis) 0.0 else (costoTexto.toDoubleOrNull() ?: 0.0)

                    onGuardar(
                        NuevoEventoInput(
                            eventoEditarId = eventoInicial?.id,
                            titulo = titulo,
                            descripcion = descripcion,
                            linkPost = linkPost,
                            ubicacionTexto = ubicacion,
                            fechaInicio = inicioZdt,
                            fechaFin = finZdt,
                            costoPorPersona = costo,
                            confirmarDirectamente = confirmarDirecto,
                            categoria = CategoriaEvento.fromEtiqueta(categoriaNombre),
                            nuevaPortadaBytes = bytesImagenComprimida,
                            portadaExistenteUrl = eventoInicial?.portadaUrl
                        )
                    )
                },
                enabled = !guardando && titulo.isNotBlank(),
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(containerColor = VioletPrimary),
                modifier = Modifier
                    .weight(1f)
                    .height(56.dp)
            ) {
                Icon(Icons.Outlined.FavoriteBorder, contentDescription = null, tint = SurfaceWhite)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = when {
                        guardando -> "Guardando..."
                        confirmarDirecto -> "Guardar Salidita Confirmada"
                        else -> "Guardar Propuesta"
                    },
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    color = SurfaceWhite
                )
            }
        }

        Spacer(modifier = Modifier.height(140.dp))
    }
}

