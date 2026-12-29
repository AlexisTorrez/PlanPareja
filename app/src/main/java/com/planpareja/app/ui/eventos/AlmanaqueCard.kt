package com.planpareja.app.ui.eventos

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.planpareja.app.core.util.CeldaAlmanaque
import com.planpareja.app.ui.theme.PlanParejaTheme
import com.planpareja.app.ui.theme.SurfaceWhite
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
internal fun AlmanaqueCard(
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
                        key(celda.fecha) {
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
}

@Composable
internal fun PuntoIndicador(color: Color) {
    Box(
        modifier = Modifier
            .size(5.dp)
            .clip(CircleShape)
            .background(color)
    )
}
