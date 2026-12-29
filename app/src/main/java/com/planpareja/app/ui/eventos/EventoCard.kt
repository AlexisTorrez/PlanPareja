package com.planpareja.app.ui.eventos

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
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
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.planpareja.app.R
import com.planpareja.app.core.util.IntentUtils
import com.planpareja.app.domain.model.EstadoEvento
import com.planpareja.app.domain.model.Evento
import com.planpareja.app.ui.components.PortadaEventoMinimalista
import com.planpareja.app.ui.theme.PlanParejaTheme
import com.planpareja.app.ui.theme.SurfaceWhite
import java.text.NumberFormat
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
internal fun EventoCard(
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
                                text = stringResource(R.string.events_confirm_proposal_cta),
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
                            Text(stringResource(R.string.action_edit), style = MaterialTheme.typography.titleSmall)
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
                                text = stringResource(R.string.events_mark_completed_cta),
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
