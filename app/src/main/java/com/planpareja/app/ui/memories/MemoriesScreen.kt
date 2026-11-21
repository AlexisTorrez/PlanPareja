package com.planpareja.app.ui.memories

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridItemSpan
import androidx.compose.foundation.lazy.staggeredgrid.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.planpareja.app.domain.model.CategoriaEvento
import com.planpareja.app.domain.model.Evento
import com.planpareja.app.ui.components.PortadaEventoMinimalista
import com.planpareja.app.ui.theme.PlanParejaTheme
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun MemoriesScreen(
    recuerdosFiltrados: List<Evento>,
    totalRecuerdos: Int,
    totalFotos: Int,
    categoriaSeleccionada: CategoriaEvento?,
    onSeleccionarCategoria: (CategoriaEvento?) -> Unit,
    onVerRecuerdo: (Evento) -> Unit
) {
    val colors = PlanParejaTheme.colors

    LazyVerticalStaggeredGrid(
        columns = StaggeredGridCells.Fixed(2),
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 0.dp, bottom = 24.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalItemSpacing = 12.dp
    ) {
        // Cabecera estilo PlanParejaMemoriesAlbum.png
        item(span = StaggeredGridItemSpan.FullLine) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 18.dp)
                    .clip(RoundedCornerShape(28.dp))
                    .background(colors.heroContainer)
                    .padding(18.dp)
            ) {
                Column {
                    Text(
                        text = "ÁLBUM DIGITAL",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.accentAccessibleText
                    )
                    Text(
                        text = "Recuerdos",
                        style = MaterialTheme.typography.headlineLarge,
                        color = colors.textPrimary
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = colors.surface),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp)
                    ) {
                        val etiquetaRecuerdos = if (totalRecuerdos == 1) "recuerdo" else "recuerdos"
                        val etiquetaFotos = if (totalFotos == 1) "foto" else "fotos"
                        Text(
                            text = "Momentos guardados",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.textSecondary
                        )
                        Text(
                            text = "$totalRecuerdos $etiquetaRecuerdos · $totalFotos $etiquetaFotos",
                            style = MaterialTheme.typography.titleLarge,
                            color = colors.textPrimary
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ChipCategoriaRecuerdo(
                        texto = "Todos",
                        activo = categoriaSeleccionada == null,
                        onClick = { onSeleccionarCategoria(null) }
                    )
                    CategoriaEvento.entries.forEach { cat ->
                        ChipCategoriaRecuerdo(
                            texto = cat.etiqueta,
                            activo = categoriaSeleccionada == cat,
                            onClick = { onSeleccionarCategoria(cat) }
                        )
                    }
                }
            }
        }

        item(span = StaggeredGridItemSpan.FullLine) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(top = 6.dp, bottom = 2.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.AutoAwesome,
                    contentDescription = null,
                    tint = colors.accentAccessibleText,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "SALIDITAS VIVIDAS · ${recuerdosFiltrados.size}",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.accentAccessibleText
                )
            }
        }

        if (recuerdosFiltrados.isEmpty()) {
            item(span = StaggeredGridItemSpan.FullLine) {
                Card(
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = colors.softContainer),
                    border = BorderStroke(1.dp, colors.border),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.PhotoLibrary,
                            contentDescription = null,
                            tint = colors.accentAccessibleText,
                            modifier = Modifier.size(36.dp)
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "Su álbum está esperando la primera salidita completada",
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.textPrimary,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Cuando marquen una salida como completada en Saliditas, aparecerá acá con sus fotos y nota.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.textSecondary,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        } else {
            itemsIndexed(recuerdosFiltrados, key = { _, ev -> ev.id }) { index, recuerdo ->
                ScrapbookMemoryCard(
                    evento = recuerdo,
                    alturaImagen = if (index % 2 == 0) 178.dp else 142.dp,
                    onClick = { onVerRecuerdo(recuerdo) }
                )
            }
        }
    }
}

@Composable
private fun ChipCategoriaRecuerdo(
    texto: String,
    activo: Boolean,
    onClick: () -> Unit
) {
    val colors = PlanParejaTheme.colors
    Surface(
        shape = CircleShape,
        color = if (activo) colors.plumCard else colors.surface,
        modifier = Modifier
            .defaultMinSize(minHeight = 44.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            Text(
                text = texto,
                style = MaterialTheme.typography.labelMedium,
                color = if (activo) colors.onPlumText else colors.textPrimary
            )
        }
    }
}

@Composable
private fun ScrapbookMemoryCard(
    evento: Evento,
    alturaImagen: androidx.compose.ui.unit.Dp,
    onClick: () -> Unit
) {
    val colors = PlanParejaTheme.colors
    val fmt = remember {
        DateTimeFormatter.ofPattern("d MMM yyyy", Locale.forLanguageTag("es-AR"))
    }
    val urlPrincipal = evento.fotosRecuerdo.firstOrNull()?.urlPublica ?: evento.portadaUrl

    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = colors.surface),
        border = BorderStroke(1.dp, colors.border),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(alturaImagen)
            ) {
                PortadaEventoMinimalista(
                    portadaUrl = urlPrincipal,
                    categoria = evento.categoria,
                    iconoSize = 34.dp,
                    modifier = Modifier.fillMaxSize()
                )

                Surface(
                    shape = CircleShape,
                    color = colors.surface,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(10.dp)
                ) {
                    Text(
                        text = evento.categoria.etiqueta,
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textPrimary,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            Column(modifier = Modifier.padding(14.dp)) {
                Text(
                    text = evento.titulo,
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.textPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(modifier = Modifier.height(6.dp))

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Outlined.CalendarMonth,
                        contentDescription = null,
                        tint = colors.accentAccessibleText,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = evento.fechaInicio.format(fmt).replace(".", ""),
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.accentAccessibleText
                    )
                }

                if (evento.puntuacion != null) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Row {
                        repeat(evento.puntuacion) {
                            Icon(
                                imageVector = Icons.Filled.Star,
                                contentDescription = null,
                                tint = colors.goldStar,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                }

                val textoNota = evento.notaRecuerdo ?: evento.descripcion
                if (!textoNota.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "“$textoNota”",
                        style = MaterialTheme.typography.bodyMedium.copy(fontStyle = FontStyle.Italic),
                        color = colors.textSecondary,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}
