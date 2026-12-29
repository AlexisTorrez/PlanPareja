package com.planpareja.app.ui.eventos

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.planpareja.app.R
import com.planpareja.app.core.util.CeldaAlmanaque
import com.planpareja.app.core.util.FiltroEventos
import com.planpareja.app.domain.model.Evento
import com.planpareja.app.ui.theme.PlanParejaTheme
import com.planpareja.app.ui.theme.SurfaceWhite
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun EventsCalendarScreen(
    eventosFiltrados: List<Evento>,
    celdasAlmanaque: List<CeldaAlmanaque>,
    mesSeleccionado: YearMonth,
    fechaSeleccionada: LocalDate?,
    filtroActual: FiltroEventos,
    onCambiarMes: (Long) -> Unit,
    onIrAHoy: () -> Unit,
    onSeleccionarFecha: (LocalDate) -> Unit,
    onCambiarFiltro: (FiltroEventos) -> Unit,
    onCrearEvento: () -> Unit,
    onEditarEvento: (Evento) -> Unit,
    onConfirmarPropuesta: (String) -> Unit,
    onMarcarCompletado: (Evento) -> Unit
) {
    val colors = PlanParejaTheme.colors
    val localeEs = remember { Locale.forLanguageTag("es-AR") }
    val formatoMesAnio = remember { DateTimeFormatter.ofPattern("MMMM yyyy", localeEs) }
    val mesTitulo = remember(mesSeleccionado) {
        mesSeleccionado.format(formatoMesAnio).replaceFirstChar { it.uppercase() }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 18.dp, bottom = 92.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = mesTitulo.uppercase(localeEs),
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.accentAccessibleText
                        )
                        Text(
                            text = stringResource(R.string.events_title),
                            style = MaterialTheme.typography.headlineLarge,
                            color = colors.textPrimary
                        )
                    }

                    if (mesSeleccionado != YearMonth.now() || fechaSeleccionada != null) {
                        Surface(
                            shape = CircleShape,
                            color = colors.pillContainer,
                            modifier = Modifier
                                .defaultMinSize(minHeight = 44.dp)
                                .clip(CircleShape)
                                .clickable(onClick = onIrAHoy)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.events_today),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = colors.accentAccessibleText
                                )
                            }
                        }
                    }
                }
            }

            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FiltroChipSaliditas(
                        texto = stringResource(R.string.events_filter_upcoming),
                        seleccionado = filtroActual == FiltroEventos.PROXIMOS,
                        onClick = { onCambiarFiltro(FiltroEventos.PROXIMOS) }
                    )
                    FiltroChipSaliditas(
                        texto = stringResource(R.string.events_filter_proposals),
                        seleccionado = filtroActual == FiltroEventos.PROPUESTAS,
                        onClick = { onCambiarFiltro(FiltroEventos.PROPUESTAS) }
                    )
                    FiltroChipSaliditas(
                        texto = stringResource(R.string.events_filter_confirmed),
                        seleccionado = filtroActual == FiltroEventos.CONFIRMADOS,
                        onClick = { onCambiarFiltro(FiltroEventos.CONFIRMADOS) }
                    )
                }
            }

            item {
                AlmanaqueCard(
                    mesTitulo = mesTitulo,
                    celdas = celdasAlmanaque,
                    fechaSeleccionada = fechaSeleccionada,
                    onMesAnterior = { onCambiarMes(-1) },
                    onMesSiguiente = { onCambiarMes(1) },
                    onDiaClick = onSeleccionarFecha
                )
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    LeyendaPunto(color = colors.accent, etiqueta = "Confirmado")
                    LeyendaPunto(color = colors.proposalDot, etiqueta = "Propuesta")
                    LeyendaPunto(color = colors.goldStar, etiqueta = "Mesaniv.")
                }
            }

            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(end = if (fechaSeleccionada != null) 72.dp else 0.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val tituloLista = if (fechaSeleccionada != null) {
                        val fmt = DateTimeFormatter.ofPattern("d 'de' MMMM", localeEs)
                        "Planes del ${fechaSeleccionada.format(fmt)} · ${eventosFiltrados.size}"
                    } else {
                        when (filtroActual) {
                            FiltroEventos.PROXIMOS -> "Próximos no finalizados · ${eventosFiltrados.size}"
                            FiltroEventos.PROPUESTAS -> "Propuestas activas · ${eventosFiltrados.size}"
                            FiltroEventos.CONFIRMADOS -> "Confirmados activos · ${eventosFiltrados.size}"
                        }
                    }
                    Text(
                        text = tituloLista,
                        style = MaterialTheme.typography.titleLarge,
                        color = colors.textPrimary,
                        modifier = Modifier.weight(1f)
                    )

                    if (fechaSeleccionada != null) {
                        TextButton(onClick = { onSeleccionarFecha(fechaSeleccionada) }) {
                            Text(
                                text = stringResource(R.string.events_see_all),
                                style = MaterialTheme.typography.labelLarge,
                                color = colors.accentAccessibleText
                            )
                        }
                    }
                }
            }

            if (eventosFiltrados.isEmpty()) {
                item {
                    Card(
                        shape = RoundedCornerShape(24.dp),
                        colors = CardDefaults.cardColors(containerColor = colors.softContainer),
                        border = BorderStroke(1.dp, colors.border),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.CalendarMonth,
                                contentDescription = null,
                                tint = colors.accentAccessibleText,
                                modifier = Modifier.size(34.dp)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "No hay saliditas activas para este filtro",
                                style = MaterialTheme.typography.titleMedium,
                                color = colors.textPrimary,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Tocá el botón + para agendar una feria, recital o salida en pareja.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.textSecondary,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            } else {
                items(eventosFiltrados, key = { it.id }) { evento ->
                    EventoCard(
                        evento = evento,
                        onConfirmar = { onConfirmarPropuesta(evento.id) },
                        onEditar = { onEditarEvento(evento) },
                        onMarcarCompletado = { onMarcarCompletado(evento) }
                    )
                }
            }
        }

        FloatingActionButton(
            onClick = onCrearEvento,
            shape = CircleShape,
            containerColor = colors.accent,
            contentColor = SurfaceWhite,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(20.dp)
        ) {
            Icon(Icons.Outlined.Add, contentDescription = "Agregar salidita")
        }
    }
}

@Composable
private fun LeyendaPunto(color: Color, etiqueta: String) {
    val colors = PlanParejaTheme.colors
    Row(verticalAlignment = Alignment.CenterVertically) {
        PuntoIndicador(color)
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = etiqueta,
            style = MaterialTheme.typography.bodySmall,
            color = colors.textSecondary
        )
    }
}

@Composable
private fun FiltroChipSaliditas(
    texto: String,
    seleccionado: Boolean,
    onClick: () -> Unit
) {
    val colors = PlanParejaTheme.colors
    Surface(
        shape = CircleShape,
        color = if (seleccionado) colors.plumCard else colors.softContainer,
        border = if (seleccionado) null else BorderStroke(1.dp, colors.border),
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
                style = MaterialTheme.typography.labelLarge,
                color = if (seleccionado) colors.onPlumText else colors.textPrimary
            )
        }
    }
}
