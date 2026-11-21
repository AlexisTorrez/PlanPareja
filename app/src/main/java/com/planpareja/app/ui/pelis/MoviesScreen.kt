package com.planpareja.app.ui.pelis

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Movie
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material.icons.outlined.Theaters
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.planpareja.app.domain.model.Pelicula
import com.planpareja.app.ui.components.MinimalMovieCover
import com.planpareja.app.ui.theme.PlanParejaTheme
import java.time.format.DateTimeFormatter
import java.util.Locale

private enum class TabPeliculas {
    POR_VER,
    YA_VISTAS
}

@Composable
fun MoviesScreen(
    pelisPorVer: List<Pelicula>,
    pelisVistas: List<Pelicula>,
    promedioEstrellas: Double,
    onAgregarPeliClick: () -> Unit,
    onMarcarVistaClick: (Pelicula) -> Unit,
    onEliminarPeliClick: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = PlanParejaTheme.colors
    var tabActual by rememberSaveable { mutableStateOf(TabPeliculas.POR_VER) }
    var peliAEliminarId by remember { mutableStateOf<String?>(null) }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = colors.softContainer,
        floatingActionButton = {
            if (tabActual == TabPeliculas.POR_VER) {
                FloatingActionButton(
                    onClick = onAgregarPeliClick,
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    shape = CircleShape,
                    modifier = Modifier.size(56.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Add,
                        contentDescription = "Agregar película",
                        modifier = Modifier.size(28.dp)
                    )
                }
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Header Hero
            item {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = colors.heroContainer,
                    border = BorderStroke(1.5.dp, colors.border),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "CINE EN PAREJA",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = colors.accentAccessibleText,
                                    letterSpacing = 1.2.sp
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = if (tabActual == TabPeliculas.POR_VER) "¿Qué vemos hoy?" else "Nuestras pelis vistas",
                                    style = MaterialTheme.typography.headlineSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = colors.textPrimary
                                )
                            }
                            IconButton(
                                onClick = onAgregarPeliClick,
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primary)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Add,
                                    contentDescription = "Agregar película",
                                    tint = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        // Resumen en píldora
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = colors.pillContainer
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(text = "🍿", fontSize = 12.sp)
                                    Text(
                                        text = "${pelisPorVer.size} pendientes · ${pelisVistas.size} vistas",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = colors.accentAccessibleText
                                    )
                                }
                            }

                            if (tabActual == TabPeliculas.YA_VISTAS && pelisVistas.isNotEmpty() && promedioEstrellas > 0) {
                                Surface(
                                    shape = RoundedCornerShape(20.dp),
                                    color = Color(0xFFFEF3C7)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Star,
                                            contentDescription = null,
                                            tint = Color(0xFFB45309),
                                            modifier = Modifier.size(13.dp)
                                        )
                                        Text(
                                            text = String.format(Locale.US, "%.1f", promedioEstrellas),
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = Color(0xFFB45309)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Segmented Tabs: "Por ver" vs "Ya vistas"
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = colors.pillContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        val porVerActivo = tabActual == TabPeliculas.POR_VER
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = if (porVerActivo) colors.textPrimary else Color.Transparent,
                            modifier = Modifier
                                .weight(1f)
                                .clickable { tabActual = TabPeliculas.POR_VER }
                        ) {
                            Text(
                                text = "Por ver (${pelisPorVer.size})",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.ExtraBold,
                                color = if (porVerActivo) Color.White else colors.textSecondary,
                                modifier = Modifier
                                    .padding(vertical = 10.dp)
                                    .fillMaxWidth(),
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center
                            )
                        }

                        val vistasActivo = tabActual == TabPeliculas.YA_VISTAS
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = if (vistasActivo) colors.textPrimary else Color.Transparent,
                            modifier = Modifier
                                .weight(1f)
                                .clickable { tabActual = TabPeliculas.YA_VISTAS }
                        ) {
                            Text(
                                text = "Ya vistas (${pelisVistas.size})",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.ExtraBold,
                                color = if (vistasActivo) Color.White else colors.textSecondary,
                                modifier = Modifier
                                    .padding(vertical = 10.dp)
                                    .fillMaxWidth(),
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center
                            )
                        }
                    }
                }
            }

            // Lista según pestaña seleccionada
            if (tabActual == TabPeliculas.POR_VER) {
                if (pelisPorVer.isEmpty()) {
                    item {
                        EmptyMoviesCard(
                            mensaje = "¡No tienen pelis en la lista todavía!",
                            subtitulo = "Sumen títulos que quieran ver juntos un fin de semana o noche de cine.",
                            botonTexto = "Agregar la primera peli",
                            onBotonClick = onAgregarPeliClick
                        )
                    }
                } else {
                    items(pelisPorVer, key = { it.id }) { peli ->
                        PendingMovieCard(
                            pelicula = peli,
                            onMarcarVista = { onMarcarVistaClick(peli) },
                            onEliminar = { peliAEliminarId = peli.id }
                        )
                    }
                }
            } else {
                if (pelisVistas.isEmpty()) {
                    item {
                        EmptyMoviesCard(
                            mensaje = "Aún no marcaron ninguna peli como vista",
                            subtitulo = "Cuando terminen de ver una peli de la lista, márquenla para dejar su comentario y calificación.",
                            botonTexto = null,
                            onBotonClick = {}
                        )
                    }
                } else {
                    items(pelisVistas, key = { it.id }) { peli ->
                        WatchedMovieCard(
                            pelicula = peli,
                            onEliminar = { peliAEliminarId = peli.id }
                        )
                    }
                }
            }

            item {
                Spacer(modifier = Modifier.height(36.dp))
            }
        }
    }

    // Diálogo de confirmación para eliminar película
    peliAEliminarId?.let { id ->
        AlertDialog(
            onDismissRequest = { peliAEliminarId = null },
            title = {
                Text(
                    text = "¿Eliminar de la lista?",
                    fontWeight = FontWeight.Bold,
                    color = colors.textPrimary
                )
            },
            text = {
                Text(
                    text = "Esta acción quitará la película para ambos integrantes de la pareja.",
                    color = colors.textSecondary
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onEliminarPeliClick(id)
                        peliAEliminarId = null
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    )
                ) {
                    Text("Eliminar", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { peliAEliminarId = null }) {
                    Text("Cancelar", color = colors.textSecondary)
                }
            }
        )
    }
}

@Composable
private fun PendingMovieCard(
    pelicula: Pelicula,
    onMarcarVista: () -> Unit,
    onEliminar: () -> Unit
) {
    val colors = PlanParejaTheme.colors

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, colors.border),
        shadowElevation = 2.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.Top
        ) {
            // Póster o ilustración minimalista
            MinimalMovieCover(
                portadaUrl = pelicula.fotoPortadaUrl,
                modifier = Modifier
                    .size(width = 96.dp, height = 138.dp)
                    .clip(RoundedCornerShape(14.dp)),
                iconoSize = 26.dp
            )

            // Info y Acción
            Column(
                modifier = Modifier
                    .weight(1f)
                    .height(138.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Text(
                            text = pelicula.titulo,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = colors.textPrimary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(
                            onClick = onEliminar,
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.DeleteOutline,
                                contentDescription = "Eliminar",
                                tint = colors.textMuted,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    pelicula.nombreCreador?.let { creador ->
                        Text(
                            text = "Agregó $creador",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.textSecondary
                        )
                    }

                    if (!pelicula.sinopsis.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = pelicula.sinopsis,
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // Botón Marcar como vista
                Button(
                    onClick = onMarcarVista,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(40.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Check,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "¡Ya la vimos!",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun WatchedMovieCard(
    pelicula: Pelicula,
    onEliminar: () -> Unit
) {
    val colors = PlanParejaTheme.colors
    val formatter = remember {
        DateTimeFormatter.ofPattern("d 'de' MMMM, yyyy", Locale.forLanguageTag("es-ES"))
    }

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, colors.border),
        shadowElevation = 2.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.Top
        ) {
            MinimalMovieCover(
                portadaUrl = pelicula.fotoPortadaUrl,
                modifier = Modifier
                    .size(width = 86.dp, height = 124.dp)
                    .clip(RoundedCornerShape(12.dp)),
                iconoSize = 24.dp
            )

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = pelicula.titulo,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = colors.textPrimary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        pelicula.fechaVista?.let { fecha ->
                            Text(
                                text = "Vista el ${fecha.format(formatter)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.textSecondary
                            )
                        }
                    }
                    IconButton(
                        onClick = onEliminar,
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.DeleteOutline,
                            contentDescription = "Eliminar",
                            tint = colors.textMuted,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                // Estrellas
                pelicula.puntuacion?.let { puntuacion ->
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        for (i in 1..5) {
                            Icon(
                                imageVector = if (i <= puntuacion) Icons.Filled.Star else Icons.Outlined.Star,
                                contentDescription = null,
                                tint = if (i <= puntuacion) colors.goldStar else colors.textMuted.copy(alpha = 0.4f),
                                modifier = Modifier.size(15.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "$puntuacion.0",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = colors.accentAccessibleText
                        )
                    }
                }

                // Reseña / comentario
                if (!pelicula.comentarioResena.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Surface(
                        shape = RoundedCornerShape(topStart = 0.dp, topEnd = 12.dp, bottomEnd = 12.dp, bottomStart = 12.dp),
                        color = colors.softContainer,
                        border = BorderStroke(1.dp, colors.border),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "\"${pelicula.comentarioResena}\"",
                            style = MaterialTheme.typography.bodySmall,
                            fontStyle = FontStyle.Italic,
                            color = colors.textPrimary,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyMoviesCard(
    mensaje: String,
    subtitulo: String,
    botonTexto: String?,
    onBotonClick: () -> Unit
) {
    val colors = PlanParejaTheme.colors

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, colors.border),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(26.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(60.dp)
                    .clip(CircleShape)
                    .background(colors.pillContainer),
                contentAlignment = Alignment.Center
            ) {
                Text(text = "🍿", fontSize = 28.sp)
            }
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = mensaje,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = colors.textPrimary,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = subtitulo,
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )

            if (botonTexto != null) {
                Spacer(modifier = Modifier.height(18.dp))
                Button(
                    onClick = onBotonClick,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    )
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Add,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(text = botonTexto, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

