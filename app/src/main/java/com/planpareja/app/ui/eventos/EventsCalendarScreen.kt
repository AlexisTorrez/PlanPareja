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
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Map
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.planpareja.app.core.util.AlmanaqueHelper
import com.planpareja.app.core.util.CeldaAlmanaque
import com.planpareja.app.core.util.FiltroEventos
import com.planpareja.app.core.util.IntentUtils
import com.planpareja.app.domain.model.EstadoEvento
import com.planpareja.app.domain.model.Evento
import com.planpareja.app.ui.components.PortadaEventoMinimalista
import com.planpareja.app.ui.theme.BackgroundLight
import com.planpareja.app.ui.theme.GoldStar
import com.planpareja.app.ui.theme.LavenderBorder
import com.planpareja.app.ui.theme.LavenderHero
import com.planpareja.app.ui.theme.LavenderPill
import com.planpareja.app.ui.theme.LavenderSoft
import com.planpareja.app.ui.theme.PlumDark
import com.planpareja.app.ui.theme.SurfaceWhite
import com.planpareja.app.ui.theme.TextMuted
import com.planpareja.app.ui.theme.TextPrimary
import com.planpareja.app.ui.theme.TextSecondary
import com.planpareja.app.ui.theme.VioletPrimary
import java.text.NumberFormat
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun EventsCalendarScreen(
    eventos: List<Evento>,
    mesSeleccionado: YearMonth,
    fechaSeleccionada: LocalDate?,
    filtroActual: FiltroEventos,
    fechaAniversario: LocalDate?,
    onCambiarMes: (Long) -> Unit,
    onIrAHoy: () -> Unit,
    onSeleccionarFecha: (LocalDate) -> Unit,
    onCambiarFiltro: (FiltroEventos) -> Unit,
    onCrearEvento: () -> Unit,
    onEditarEvento: (Evento) -> Unit,
    onConfirmarPropuesta: (String) -> Unit,
    onMarcarCompletado: (Evento) -> Unit,
    onEliminarEvento: (String) -> Unit
) {
    val context = LocalContext.current
    val localeEs = remember { Locale.forLanguageTag("es-AR") }
    val formatoMesAnio = remember { DateTimeFormatter.ofPattern("MMMM yyyy", localeEs) }
    val mesTitulo = remember(mesSeleccionado) {
        mesSeleccionado.format(formatoMesAnio).replaceFirstChar { it.uppercase() }
    }

    val celdasAlmanaque = remember(mesSeleccionado, eventos, fechaAniversario) {
        AlmanaqueHelper.construirGrillaMensual(
            mes = mesSeleccionado,
            eventosActivos = eventos,
            fechaAniversario = fechaAniversario
        )
    }

    val eventosFiltrados = remember(eventos, filtroActual, fechaSeleccionada) {
        AlmanaqueHelper.filtrarEventosActivos(
            eventos = eventos,
            filtro = filtroActual,
            fechaSeleccionada = fechaSeleccionada
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(BackgroundLight)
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
                            style = MaterialTheme.typography.labelSmall
                        )
                        Text(
                            text = "Nuestras Saliditas",
                            style = MaterialTheme.typography.headlineLarge
                        )
                    }

                    if (mesSeleccionado != YearMonth.now() || fechaSeleccionada != null) {
                        Surface(
                            shape = CircleShape,
                            color = LavenderPill,
                            modifier = Modifier.clickable(onClick = onIrAHoy)
                        ) {
                            Text(
                                text = "Hoy",
                                color = VioletPrimary,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                            )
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

            // 4. Leyenda inferior + atajo a Mapa
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        LeyendaPunto(color = VioletPrimary, etiqueta = "Confirmado")
                        LeyendaPunto(color = Color(0xFFF098BF), etiqueta = "Propuesta")
                        LeyendaPunto(color = GoldStar, etiqueta = "Mesaniv.")
                    }
                }
            }

            // 5. Título de sección de eventos inferiores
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
                        "Próximos no finalizados · ${eventosFiltrados.size}"
                    }
                    Text(text = tituloLista, style = MaterialTheme.typography.titleLarge)

                    if (fechaSeleccionada != null) {
                        TextButton(onClick = { onSeleccionarFecha(fechaSeleccionada) }) {
                            Text("Ver todos", color = VioletPrimary)
                        }
                    }
                }
            }

            if (eventosFiltrados.isEmpty()) {
                item {
                    Card(
                        shape = RoundedCornerShape(24.dp),
                        colors = CardDefaults.cardColors(containerColor = LavenderSoft),
                        border = BorderStroke(1.dp, LavenderBorder),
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
                                tint = VioletPrimary,
                                modifier = Modifier.size(34.dp)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "No hay saliditas activas para este filtro",
                                style = MaterialTheme.typography.titleMedium,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Tocá el botón + para agendar una feria, recital o salida en pareja.",
                                style = MaterialTheme.typography.bodyMedium,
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
            containerColor = VioletPrimary,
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
    val diasSemana = listOf("L", "M", "M", "J", "V", "S", "D")

    Card(
        shape = RoundedCornerShape(28.dp),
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
                Surface(
                    shape = CircleShape,
                    color = LavenderSoft,
                    modifier = Modifier
                        .size(36.dp)
                        .clickable(onClick = onMesAnterior)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowLeft,
                            contentDescription = "Mes anterior",
                            tint = TextPrimary
                        )
                    }
                }

                Text(
                    text = mesTitulo,
                    style = MaterialTheme.typography.titleLarge
                )

                Surface(
                    shape = CircleShape,
                    color = LavenderSoft,
                    modifier = Modifier
                        .size(36.dp)
                        .clickable(onClick = onMesSiguiente)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                            contentDescription = "Mes siguiente",
                            tint = TextPrimary
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Row(modifier = Modifier.fillMaxWidth()) {
                diasSemana.forEach { inicial ->
                    Text(
                        text = inicial,
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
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
                        .padding(vertical = 3.dp)
                ) {
                    semana.forEach { celda ->
                        val estaSeleccionada = celda.fecha == fechaSeleccionada
                        val fondoDia = when {
                            estaSeleccionada -> VioletPrimary
                            celda.tieneAlgunEvento -> LavenderHero
                            celda.esHoy -> LavenderSoft
                            else -> Color.Transparent
                        }
                        val bordeDia = when {
                            celda.esHoy && !estaSeleccionada -> VioletPrimary
                            celda.tieneAlgunEvento && !estaSeleccionada -> VioletPrimary.copy(alpha = 0.45f)
                            else -> Color.Transparent
                        }
                        val colorNumero = when {
                            estaSeleccionada -> SurfaceWhite
                            !celda.esDelMesActual -> TextMuted
                            celda.esHoy || celda.tieneAlgunEvento -> VioletPrimary
                            else -> TextPrimary
                        }

                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clickable { onDiaClick(celda.fecha) },
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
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
                                    color = colorNumero,
                                    fontWeight = if (celda.tieneAlgunEvento || celda.esHoy || estaSeleccionada) {
                                        FontWeight.ExtraBold
                                    } else {
                                        FontWeight.SemiBold
                                    },
                                    fontSize = 14.sp
                                )
                            }

                            Spacer(modifier = Modifier.height(3.dp))

                            // Puntos de estado debajo del día redondeado
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(3.dp),
                                modifier = Modifier.height(6.dp)
                            ) {
                                if (celda.tieneConfirmado) {
                                    PuntoIndicador(VioletPrimary)
                                }
                                if (celda.tienePropuesta) {
                                    PuntoIndicador(Color(0xFFF098BF))
                                }
                                if (celda.esDiaMesaniversario) {
                                    PuntoIndicador(GoldStar)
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
    Row(verticalAlignment = Alignment.CenterVertically) {
        PuntoIndicador(color)
        Spacer(modifier = Modifier.width(5.dp))
        Text(text = etiqueta, fontSize = 12.sp, color = TextSecondary)
    }
}

@Composable
private fun FiltroChipBanani(
    texto: String,
    seleccionado: Boolean,
    onClick: () -> Unit
) {
    Surface(
        shape = CircleShape,
        color = if (seleccionado) PlumDark else LavenderSoft,
        border = if (seleccionado) null else BorderStroke(1.dp, LavenderBorder),
        modifier = Modifier.clickable(onClick = onClick)
    ) {
        Text(
            text = texto,
            color = if (seleccionado) SurfaceWhite else TextPrimary,
            fontWeight = FontWeight.Bold,
            fontSize = 13.sp,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp)
        )
    }
}

@Composable
private fun EventoCardBanani(
    evento: Evento,
    onConfirmar: () -> Unit,
    onEditar: () -> Unit,
    onMarcarCompletado: () -> Unit
) {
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
        colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
        border = BorderStroke(1.dp, LavenderBorder),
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
                    color = if (evento.estado == EstadoEvento.CONFIRMADO) VioletPrimary else SurfaceWhite,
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
                            tint = if (evento.estado == EstadoEvento.CONFIRMADO) SurfaceWhite else TextPrimary,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = evento.estado.etiqueta,
                            color = if (evento.estado == EstadoEvento.CONFIRMADO) SurfaceWhite else TextPrimary,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp
                        )
                    }
                }

                // Badge superior derecho: Free o Costo por persona
                Surface(
                    shape = CircleShape,
                    color = if (evento.esGratis) PlumDark else SurfaceWhite,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(12.dp)
                ) {
                    Text(
                        text = textoCosto,
                        color = if (evento.esGratis) SurfaceWhite else PlumDark,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 12.sp,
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
                        modifier = Modifier.weight(1f)
                    )

                    if (!evento.linkPost.isNullOrBlank()) {
                        Surface(
                            shape = CircleShape,
                            color = LavenderSoft,
                            modifier = Modifier
                                .size(36.dp)
                                .clickable {
                                    IntentUtils.abrirLinkPublicacion(context, evento.linkPost)
                                }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Outlined.Link,
                                    contentDescription = "Ver post original",
                                    tint = VioletPrimary,
                                    modifier = Modifier.size(18.dp)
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
                        tint = VioletPrimary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = textoFechaHorario,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            color = VioletPrimary,
                            fontWeight = FontWeight.SemiBold
                        )
                    )
                }

                if (!evento.ubicacionTexto.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Outlined.LocationOn,
                            contentDescription = null,
                            tint = TextSecondary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = evento.ubicacionTexto,
                            style = MaterialTheme.typography.bodyMedium,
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
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Botonera inferior según estado (idéntica a PlanParejaEventsCalendar.png)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (evento.estado == EstadoEvento.PROPUESTA) {
                        Button(
                            onClick = onConfirmar,
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(containerColor = VioletPrimary),
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                        ) {
                            Text("Confirmar salidita", fontWeight = FontWeight.Bold, color = SurfaceWhite)
                        }
                        Button(
                            onClick = onEditar,
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = LavenderSoft,
                                contentColor = TextPrimary
                            ),
                            modifier = Modifier
                                .weight(0.75f)
                                .height(46.dp)
                        ) {
                            Text("Editar", fontWeight = FontWeight.Bold)
                        }
                    } else {
                        Button(
                            onClick = onMarcarCompletado,
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(containerColor = PlumDark),
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Check,
                                contentDescription = null,
                                tint = SurfaceWhite,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Marcar completada", fontWeight = FontWeight.Bold, color = SurfaceWhite)
                        }

                        Surface(
                            shape = CircleShape,
                            color = LavenderSoft,
                            border = BorderStroke(1.dp, LavenderBorder),
                            modifier = Modifier
                                .size(46.dp)
                                .clickable(onClick = onEditar)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Outlined.Edit,
                                    contentDescription = "Editar",
                                    tint = TextPrimary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }

                    // Botón circular Google Maps Intent
                    Surface(
                        shape = CircleShape,
                        color = SurfaceWhite,
                        border = BorderStroke(1.dp, LavenderBorder),
                        modifier = Modifier
                            .size(46.dp)
                            .clickable {
                                IntentUtils.abrirEnGoogleMaps(context, evento.ubicacionTexto)
                            }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Outlined.LocationOn,
                                contentDescription = "Abrir en Google Maps",
                                tint = PlumDark,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

