package com.planpareja.app.ui.eventos

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Book
import androidx.compose.material.icons.outlined.Celebration
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.planpareja.app.core.util.ImageCompressor
import com.planpareja.app.domain.model.CategoriaEvento
import com.planpareja.app.domain.model.CompletarEventoInput
import com.planpareja.app.domain.model.Evento
import com.planpareja.app.ui.theme.PlanParejaTheme
import com.planpareja.app.ui.theme.SurfaceWhite
import kotlinx.coroutines.launch
import java.time.format.DateTimeFormatter
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MarkCompletedSheet(
    evento: Evento,
    guardando: Boolean,
    errorMensaje: String? = null,
    onDismiss: () -> Unit,
    onGuardarRecuerdo: (CompletarEventoInput) -> Unit
) {
    val colors = PlanParejaTheme.colors
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var estrellas by remember { mutableIntStateOf(evento.puntuacion ?: 5) }
    var nota by remember { mutableStateOf(evento.notaRecuerdo.orEmpty()) }
    var categoria by remember { mutableStateOf(evento.categoria) }
    val urisFotos = remember { mutableStateListOf<Uri>() }
    val bytesFotos = remember { mutableStateListOf<ByteArray>() }
    var comprimiendoFotos by remember { mutableIntStateOf(0) }

    val multiPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 6)
    ) { uris ->
        if (uris.isNotEmpty()) {
            urisFotos.addAll(uris)
            comprimiendoFotos += uris.size
            scope.launch {
                try {
                    uris.forEach { uri ->
                        ImageCompressor.comprimirDesdeUri(context, uri)?.let { bytesFotos.add(it) }
                    }
                } finally {
                    comprimiendoFotos = (comprimiendoFotos - uris.size).coerceAtLeast(0)
                }
            }
        }
    }

    val fmt = remember { DateTimeFormatter.ofPattern("d MMM", Locale.forLanguageTag("es-AR")) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = colors.surface,
        shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 22.dp, vertical = 8.dp)
        ) {
            // Cabecera lavanda
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = colors.heroContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(colors.accent),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Celebration,
                            contentDescription = null,
                            tint = SurfaceWhite
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "¿Qué tal estuvo?",
                            style = MaterialTheme.typography.headlineMedium,
                            color = colors.textPrimary
                        )
                        Text(
                            text = "${evento.titulo} · ${evento.fechaInicio.format(fmt).replace(".", "")}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.accentAccessibleText
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = "Cerrar",
                            tint = colors.textPrimary
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            Text(
                text = "Fotos de la salida (opcional)",
                style = MaterialTheme.typography.titleMedium,
                color = colors.textPrimary
            )
            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                urisFotos.forEachIndexed { idx, uri ->
                    AsyncImage(
                        model = uri,
                        contentDescription = "Foto seleccionada ${idx + 1}",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(88.dp)
                            .clip(RoundedCornerShape(18.dp))
                    )
                }

                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = colors.softContainer,
                    border = BorderStroke(1.5.dp, colors.border),
                    modifier = Modifier
                        .size(88.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .clickable {
                            multiPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        }
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                        modifier = Modifier.fillMaxSize()
                    ) {
                        Icon(Icons.Outlined.Add, contentDescription = null, tint = colors.accentAccessibleText)
                        Text(
                            text = "Sumar",
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.accentAccessibleText
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Calificación de estrellas con objetivos táctiles >= 44dp
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = colors.blushCard,
                border = BorderStroke(1.dp, colors.blushBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                ) {
                    Text(
                        text = "Calificar la salidita",
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.textPrimary
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        (1..5).forEach { valor ->
                            IconButton(
                                onClick = { estrellas = valor },
                                modifier = Modifier
                                    .size(44.dp)
                                    .semantics { selected = valor <= estrellas }
                            ) {
                                Icon(
                                    imageVector = if (valor <= estrellas) Icons.Filled.Star else Icons.Outlined.StarOutline,
                                    contentDescription = "$valor de 5 estrellas",
                                    tint = colors.goldStar,
                                    modifier = Modifier.size(30.dp)
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            OutlinedTextField(
                value = nota,
                onValueChange = { nota = it },
                label = { Text("Escribí un recuerdo") },
                placeholder = { Text("¿Qué fue lo más lindo o gracioso que pasó en esta salidita?") },
                minLines = 3,
                shape = RoundedCornerShape(18.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = colors.softContainer,
                    unfocusedContainerColor = colors.softContainer,
                    focusedBorderColor = colors.accent,
                    unfocusedBorderColor = colors.border,
                    focusedLabelColor = colors.accentAccessibleText,
                    unfocusedLabelColor = colors.textSecondary,
                    focusedTextColor = colors.textPrimary,
                    unfocusedTextColor = colors.textPrimary
                ),
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Etiquetas de categoría
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CategoriaEvento.entries.forEach { cat ->
                    val seleccionada = cat == categoria
                    Surface(
                        shape = CircleShape,
                        color = if (seleccionada) colors.plumCard else colors.pillContainer,
                        modifier = Modifier
                            .defaultMinSize(minHeight = 40.dp)
                            .clip(CircleShape)
                            .clickable { categoria = cat }
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                        ) {
                            Text(
                                text = "#${cat.etiqueta.lowercase()}",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (seleccionada) colors.onPlumText else colors.accentAccessibleText
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            if (!errorMensaje.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.errorContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = errorMensaje,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                    )
                }
                Spacer(modifier = Modifier.height(12.dp))
            }

            Button(
                onClick = {
                    onGuardarRecuerdo(
                        CompletarEventoInput(
                            eventoId = evento.id,
                            puntuacion = estrellas,
                            notaRecuerdo = nota,
                            categoria = categoria,
                            nuevasFotosBytes = bytesFotos.toList()
                        )
                    )
                },
                enabled = !guardando && comprimiendoFotos == 0,
                shape = RoundedCornerShape(20.dp),
                colors = ButtonDefaults.buttonColors(containerColor = colors.plumCard),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
            ) {
                if (guardando || comprimiendoFotos > 0) {
                    CircularProgressIndicator(
                        color = colors.onPlumText,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(20.dp)
                    )
                } else {
                    Icon(Icons.Outlined.Book, contentDescription = null, tint = colors.onPlumText)
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = when {
                        comprimiendoFotos > 0 -> "Procesando fotos..."
                        guardando -> "Guardando..."
                        else -> "Guardar en Recuerdos"
                    },
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.onPlumText
                )
            }

            Spacer(modifier = Modifier.height(40.dp))
        }
    }
}
