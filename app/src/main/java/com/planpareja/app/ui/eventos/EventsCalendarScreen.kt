package com.planpareja.app.ui.eventos

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.planpareja.app.core.util.CeldaAlmanaque
import com.planpareja.app.core.util.FiltroEventos
import com.planpareja.app.core.util.IntentUtils
import com.planpareja.app.domain.model.EstadoEvento
import com.planpareja.app.domain.model.Evento
import com.planpareja.app.ui.components.PortadaEventoMinimalista
import com.planpareja.app.ui.theme.PlanParejaTheme
import com.planpareja.app.ui.theme.SurfaceWhite
import java.text.NumberFormat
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
            // 1. Header estilo PlanParejaEventsCalendar.png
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
                            text = "Nuestras Saliditas",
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
                                    text = "Hoy",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = colors.accentAccessibleText
                                )
                            }
                        }
                    }
                }
            }

            // 2. Chips de filtro: Próximos · Propuestas · Confirmados
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FiltroChipBanani(
                        texto = "Próximos",
                        seleccionado = filtroActual == FiltroEventos.PROXIMOS,
                        onClick = { onCambiarFiltro(FiltroEventos.PROXIMOS) }
                    )
                    FiltroChipBanani(
                        texto = "Propuestas",
                        seleccionado = filtroActual == FiltroEventos.PROPUESTAS,
                        onClick = { onCambiarFiltro(FiltroEventos.PROPUESTAS) }
                    )
                    FiltroChipBanani(
                        texto = "Confirmados",
                        seleccionado = filtroActual == FiltroEventos.CONFIRMADOS,
                        onClick = { onCambiarFiltro(FiltroEventos.CONFIRMADOS) }
                    )
                }
            }

            // 3. Tarjeta del Almanaque con fechas redondeadas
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

            // 4. Leyenda inferior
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

            // 5. Título de sección de saliditas inferiores
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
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
                                text = "Ver todos",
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
                    EventoCardBanani(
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
private fun AlmanaqueCard(
    mesTitulo: String,
    celdas: List<CeldaAlmanaque>,
    fechaSeleccionada: LocalDate?,
    onMesAnterior: () -> Unit,
    onMesSiguiente: () -> Unit,
    onDiaClick: (LocalDate) -> Unit
) {
    val colors = PlanParejaTheme.colors
    val diasSemana = listOf("L", "M", "M", "J", "V", "S", "D")
    val localeEs = remember { Locale.forLanguageTag("es-AR") }
    val fmtAccesible = remember { DateTimeFormatter.ofPattern("d 'de' MMMM", localeEs) }

    Card(
        shape = RoundedCornerShape(28.dp),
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
                Surface(
                    shape = CircleShape,
                    color = colors.softContainer,
                    modifier = Modifier.size(44.dp)
                ) {
                    IconButton(
                        onClick = onMesAnterior,
                        modifier = Modifier.fillMaxSize()
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowLeft,
                            contentDescription = "Mes anterior",
                            tint = colors.textPrimary
                        )
                    }
                }

                Text(
                    text = mesTitulo,
                    style = MaterialTheme.typography.titleLarge,
                    color = colors.textPrimary
                )

                Surface(
                    shape = CircleShape,
                    color = colors.softContainer,
                    modifier = Modifier.size(44.dp)
                ) {
                    IconButton(
                        onClick = onMesSiguiente,
                        modifier = Modifier.fillMaxSize()
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                            contentDescription = "Mes siguiente",
                            tint = colors.textPrimary
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Row(modifier = Modifier.fillMaxWidth()) {
                diasSemana.forEach { inicial ->
                    Text(
                        text = inicial,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        color = colors.textSecondary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            celdas.chunked(7).forEach { semana ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 2.dp)
                ) {
                    semana.forEach { celda ->
                        val estaSeleccionada = celda.fecha == fechaSeleccionada
                        val fondoDia = when {
                            estaSeleccionada -> colors.accent
                            celda.tieneAlgunEvento -> colors.heroContainer
                            celda.esHoy -> colors.softContainer
                            else -> Color.Transparent
                        }
                        val bordeDia = when {
                            celda.esHoy && !estaSeleccionada -> colors.accent
                            celda.tieneAlgunEvento && !estaSeleccionada -> colors.accent.copy(alpha = 0.45f)
                            else -> Color.Transparent
                        }
                        val colorNumero = when {
                            estaSeleccionada -> SurfaceWhite
                            !celda.esDelMesActual -> colors.textMuted
                            celda.esHoy || celda.tieneAlgunEvento -> colors.accentAccessibleText
                            else -> colors.textPrimary
                        }

                        val descripcionDia = remember(celda, estaSeleccionada) {
                            buildList {
                                add(celda.fecha.format(fmtAccesible))
                                if (celda.esHoy) add("hoy")
                                if (celda.tieneConfirmado) add("salidita confirmada")
                                if (celda.tienePropuesta) add("salidita propuesta")
                                if (celda.esDiaMesaniversario) add("mesaniversario")
                                if (estaSeleccionada) add("seleccionado")
                            }.joinToString(", ")
                        }

                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .semantics(mergeDescendants = true) {
                                    role = Role.Button
                                    contentDescription = descripcionDia
                                }
                                .clickable { onDiaClick(celda.fecha) }
                                .padding(vertical = 2.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(fondoDia)
                                    .border(
                                        width = if (bordeDia != Color.Transparent) 1.5.dp else 0.dp,
                                        color = bordeDia,
                                        shape = CircleShape
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = celda.fecha.dayOfMonth.toString(),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = colorNumero,
                                    fontWeight = if (celda.tieneAlgunEvento || celda.esHoy || estaSeleccionada) {
                                        FontWeight.ExtraBold
                                    } else {
                                        FontWeight.SemiBold
                                    }
                                )
                            }

                            Spacer(modifier = Modifier.height(3.dp))

                            // Puntos de estado debajo del día redondeado
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(3.dp),
                                modifier = Modifier.height(6.dp)
                            ) {
                                if (celda.tieneConfirmado) {
                                    PuntoIndicador(colors.accent)
                                }
                                if (celda.tienePropuesta) {
                                    PuntoIndicador(colors.proposalDot)
                                }
                                if (celda.esDiaMesaniversario) {
                                    PuntoIndicador(colors.goldStar)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PuntoIndicador(color: Color) {
    Box(
        modifier = Modifier
            .size(5.dp)
            .clip(CircleShape)
            .background(color)
    )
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
private fun FiltroChipBanani(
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

@Composable
private fun EventoCardBanani(
    evento: Evento,
    onConfirmar: () -> Unit,
    onEditar: () -> Unit,
    onMarcarCompletado: () -> Unit
) {
    val colors = PlanParejaTheme.colors
    val context = LocalContext.current
    val localeEs = remember { Locale.forLanguageTag("es-AR") }
    val fmtDia = remember { DateTimeFormatter.ofPattern("EEE d MMM", localeEs) }
    val fmtHora = remember { DateTimeFormatter.ofPattern("HH:mm", localeEs) }

    val textoFechaHorario = remember(evento.fechaInicio, evento.fechaFin) {
        val inicioDia = evento.fechaInicio.format(fmtDia).replace(".", "").replaceFirstChar { it.uppercase() }
        val horario = "${evento.fechaInicio.format(fmtHora)} a ${evento.fechaFin.format(fmtHora)}"
        if (evento.esMultiDia) {
            val finDia = evento.fechaFin.format(fmtDia).replace(".", "")
            "Del $inicioDia al $finDia · $horario"
        } else {
            "$inicioDia · $horario"
        }
    }

    val textoCosto = remember(evento.costoPorPersona) {
        if (evento.esGratis) {
            "Free"
        } else {
            val nf = NumberFormat.getCurrencyInstance(localeEs).apply { maximumFractionDigits = 0 }
            "${nf.format(evento.costoPorPersona)} c/u"
        }
    }

    Card(
        shape = RoundedCornerShape(26.dp),
        colors = CardDefaults.cardColors(containerColor = colors.surface),
        border = BorderStroke(1.dp, colors.border),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
            ) {
                PortadaEventoMinimalista(
                    portadaUrl = evento.portadaUrl,
                    categoria = evento.categoria,
                    iconoSize = 42.dp,
                    modifier = Modifier.fillMaxSize()
                )

                // Badge superior izquierdo: Confirmado / Propuesta
                Surface(
                    shape = CircleShape,
                    color = if (evento.estado == EstadoEvento.CONFIRMADO) colors.accent else colors.surface,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(12.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.CheckCircle,
                            contentDescription = null,
                            tint = if (evento.estado == EstadoEvento.CONFIRMADO) SurfaceWhite else colors.textPrimary,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = evento.estado.etiqueta,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (evento.estado == EstadoEvento.CONFIRMADO) SurfaceWhite else colors.textPrimary
                        )
                    }
                }

                // Badge superior derecho: Free o Costo por persona
                Surface(
                    shape = CircleShape,
                    color = if (evento.esGratis) colors.plumCard else colors.surface,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(12.dp)
                ) {
                    Text(
                        text = textoCosto,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (evento.esGratis) colors.onPlumText else colors.textPrimary,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }

            Column(modifier = Modifier.padding(18.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = evento.titulo,
                        style = MaterialTheme.typography.titleLarge,
                        color = colors.textPrimary,
                        modifier = Modifier.weight(1f)
                    )

                    if (!evento.linkPost.isNullOrBlank()) {
                        Spacer(modifier = Modifier.width(8.dp))
                        Surface(
                            shape = CircleShape,
                            color = colors.softContainer,
                            border = BorderStroke(1.dp, colors.border),
                            modifier = Modifier.size(44.dp)
                        ) {
                            IconButton(
                                onClick = { IntentUtils.abrirLinkPublicacion(context, evento.linkPost) },
                                modifier = Modifier.fillMaxSize()
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Link,
                                    contentDescription = "Ver publicación original",
                                    tint = colors.accentAccessibleText,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Outlined.CalendarMonth,
                        contentDescription = null,
                        tint = colors.accentAccessibleText,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = textoFechaHorario,
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.accentAccessibleText,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                if (!evento.ubicacionTexto.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Outlined.LocationOn,
                            contentDescription = null,
                            tint = colors.textSecondary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = evento.ubicacionTexto,
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                if (!evento.descripcion.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = evento.descripcion,
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textSecondary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (evento.estado == EstadoEvento.PROPUESTA) {
                        Button(
                            onClick = onConfirmar,
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(containerColor = colors.accent),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                        ) {
                            Text(
                                text = "Confirmar salidita",
                                style = MaterialTheme.typography.titleSmall,
                                color = SurfaceWhite
                            )
                        }
                        Button(
                            onClick = onEditar,
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = colors.softContainer,
                                contentColor = colors.textPrimary
                            ),
                            modifier = Modifier
                                .weight(0.75f)
                                .height(48.dp)
                        ) {
                            Text("Editar", style = MaterialTheme.typography.titleSmall)
                        }
                    } else {
                        Button(
                            onClick = onMarcarCompletado,
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(containerColor = colors.plumCard),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Check,
                                contentDescription = null,
                                tint = colors.onPlumText,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Marcar completada",
                                style = MaterialTheme.typography.titleSmall,
                                color = colors.onPlumText
                            )
                        }

                        Surface(
                            shape = CircleShape,
                            color = colors.softContainer,
                            border = BorderStroke(1.dp, colors.border),
                            modifier = Modifier.size(48.dp)
                        ) {
                            IconButton(
                                onClick = onEditar,
                                modifier = Modifier.fillMaxSize()
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Edit,
                                    contentDescription = "Editar salidita",
                                    tint = colors.textPrimary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }

                    // Botón circular Google Maps Intent (solo si hay ubicación cargada)
                    if (!evento.ubicacionTexto.isNullOrBlank()) {
                        Surface(
                            shape = CircleShape,
                            color = colors.surface,
                            border = BorderStroke(1.dp, colors.border),
                            modifier = Modifier.size(48.dp)
                        ) {
                            IconButton(
                                onClick = { IntentUtils.abrirEnGoogleMaps(context, evento.ubicacionTexto) },
                                modifier = Modifier.fillMaxSize()
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.LocationOn,
                                    contentDescription = "Abrir ubicación en Google Maps",
                                    tint = colors.textPrimary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
