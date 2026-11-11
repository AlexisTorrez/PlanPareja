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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.planpareja.app.core.util.ImageCompressor
import com.planpareja.app.domain.model.CategoriaEvento
import com.planpareja.app.domain.model.CompletarEventoInput
import com.planpareja.app.domain.model.Evento
import com.planpareja.app.ui.theme.BlushPinkBorder
import com.planpareja.app.ui.theme.BlushPinkCard
import com.planpareja.app.ui.theme.GoldStar
import com.planpareja.app.ui.theme.LavenderBorder
import com.planpareja.app.ui.theme.LavenderHero
import com.planpareja.app.ui.theme.LavenderPill
import com.planpareja.app.ui.theme.LavenderSoft
import com.planpareja.app.ui.theme.PlumDark
import com.planpareja.app.ui.theme.SurfaceWhite
import com.planpareja.app.ui.theme.TextPrimary
import com.planpareja.app.ui.theme.VioletPrimary
import kotlinx.coroutines.launch
import java.time.format.DateTimeFormatter
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MarkCompletedSheet(
    evento: Evento,
    guardando: Boolean,
    onDismiss: () -> Unit,
    onGuardarRecuerdo: (CompletarEventoInput) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var estrellas by remember { mutableIntStateOf(evento.puntuacion ?: 5) }
    var nota by remember { mutableStateOf(evento.notaRecuerdo.orEmpty()) }
    var categoria by remember { mutableStateOf(evento.categoria) }
    val urisFotos = remember { mutableStateListOf<Uri>() }
    val bytesFotos = remember { mutableStateListOf<ByteArray>() }

    val multiPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 6)
    ) { uris ->
        if (uris.isNotEmpty()) {
            urisFotos.addAll(uris)
            scope.launch {
                uris.forEach { uri ->
                    ImageCompressor.comprimirDesdeUri(context, uri)?.let { bytesFotos.add(it) }
                }
            }
        }
    }

    val fmt = remember { DateTimeFormatter.ofPattern("d MMM", Locale.forLanguageTag("es-AR")) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = SurfaceWhite,
        shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 22.dp, vertical = 8.dp)
        ) {
            // Cabecera lavanda estilo PlanParejaMarkasCompleted.png
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = LavenderHero,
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
                            .background(VioletPrimary),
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
                        Text("¿Qué tal estuvo?", style = MaterialTheme.typography.headlineMedium)
                        Text(
                            text = "${evento.titulo} · ${evento.fechaInicio.format(fmt).replace(".", "")}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = VioletPrimary
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Outlined.Close, contentDescription = "Cerrar")
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            Text("Fotos de la salida (opcional)", style = MaterialTheme.typography.titleMedium)
            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                urisFotos.forEach { uri ->
                    AsyncImage(
                        model = uri,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(88.dp)
                            .clip(RoundedCornerShape(18.dp))
                    )
                }

                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = LavenderSoft,
                    border = BorderStroke(1.5.dp, LavenderBorder),
                    modifier = Modifier
                        .size(88.dp)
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
                        Icon(Icons.Outlined.Add, contentDescription = null, tint = VioletPrimary)
                        Text("Sumar", color = VioletPrimary, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Calificación de estrellas en tarjeta rosa pálido
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = BlushPinkCard,
                border = BorderStroke(1.dp, BlushPinkBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Calificar la salidita", style = MaterialTheme.typography.titleMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        (1..5).forEach { valor ->
                            Icon(
                                imageVector = if (valor <= estrellas) Icons.Filled.Star else Icons.Outlined.StarOutline,
                                contentDescription = "$valor estrellas",
                                tint = GoldStar,
                                modifier = Modifier
                                    .size(28.dp)
                                    .clickable { estrellas = valor }
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Text("Escribí un recuerdo", style = MaterialTheme.typography.titleMedium)
            Spacer(modifier = Modifier.height(6.dp))
            OutlinedTextField(
                value = nota,
                onValueChange = { nota = it },
                placeholder = { Text("¿Qué fue lo más lindo o gracioso que pasó en esta salidita?") },
                minLines = 3,
                shape = RoundedCornerShape(18.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = LavenderSoft,
                    unfocusedContainerColor = LavenderSoft,
                    focusedBorderColor = VioletPrimary,
                    unfocusedBorderColor = LavenderBorder
                ),
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Etiquetas de categoría estilo Banani
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CategoriaEvento.entries.forEach { cat ->
                    val seleccionada = cat == categoria
                    Surface(
                        shape = CircleShape,
                        color = if (seleccionada) PlumDark else LavenderPill,
                        modifier = Modifier.clickable { categoria = cat }
                    ) {
                        Text(
                            text = "#${cat.etiqueta.lowercase()}",
                            color = if (seleccionada) SurfaceWhite else VioletPrimary,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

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
                enabled = !guardando,
                shape = RoundedCornerShape(20.dp),
                colors = ButtonDefaults.buttonColors(containerColor = PlumDark),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
            ) {
                Icon(Icons.Outlined.Book, contentDescription = null, tint = SurfaceWhite)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (guardando) "Guardando..." else "Guardar en Recuerdos",
                    color = SurfaceWhite,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp
                )
            }

            Spacer(modifier = Modifier.height(40.dp))
        }
    }
}

