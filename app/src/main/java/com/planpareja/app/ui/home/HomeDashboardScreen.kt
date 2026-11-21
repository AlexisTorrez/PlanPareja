package com.planpareja.app.ui.home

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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Bedtime
import androidx.compose.material.icons.outlined.Cake
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Celebration
import androidx.compose.material.icons.outlined.Diamond
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.planpareja.app.core.util.AniversarioCalculator
import com.planpareja.app.core.util.IntentUtils
import com.planpareja.app.domain.model.EstadoEvento
import com.planpareja.app.domain.model.Evento
import com.planpareja.app.domain.model.ParejaInfo
import com.planpareja.app.ui.components.ParejaAvataresSuperpuestos
import com.planpareja.app.ui.components.PlanParejaLogo
import com.planpareja.app.ui.components.PortadaEventoMinimalista
import com.planpareja.app.ui.theme.PlanParejaTheme
import com.planpareja.app.ui.theme.SurfaceWhite
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun HomeDashboardScreen(
    pareja: ParejaInfo,
    proximaCita: Evento?,
    esModoDemo: Boolean,
    onIrAEventos: () -> Unit,
    onIrARecuerdos: () -> Unit,
    onCrearNuevaCita: () -> Unit,
    onCompletarProximaCita: (Evento) -> Unit,
    onRegenerarCodigo: () -> Unit
) {
    val colors = PlanParejaTheme.colors
    val context = LocalContext.current
    val fechaBase = pareja.fechaAniversario ?: LocalDate.now()
    val resumen = remember(fechaBase) { AniversarioCalculator.calcular(fechaBase) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        // 1. Header estilo PlanParejaHomeDashboard.png
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    PlanParejaLogo(size = 44.dp)
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "PlanPareja",
                            style = MaterialTheme.typography.headlineMedium,
                            color = colors.textPrimary
                        )
                        if (esModoDemo) {
                            Text(
                                text = "Modo Vista Demo",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.accentAccessibleText
                            )
                        }
                    }
                }

                if (!pareja.estaCompleta) {
                    Surface(
                        shape = CircleShape,
                        color = colors.softContainer,
                        border = BorderStroke(1.dp, colors.border)
                    ) {
                        IconButton(
                            onClick = {
                                val codigo = pareja.invitacionActiva?.codigo
                                if (codigo != null) {
                                    IntentUtils.compartirCodigoPareja(context, codigo, pareja.nombre)
                                } else {
                                    onRegenerarCodigo()
                                }
                            },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Key,
                                contentDescription = "Compartir código de pareja",
                                tint = colors.accentAccessibleText
                            )
                        }
                    }
                }
            }
        }

        // 2. Tarjeta Hero "NUESTRA HISTORIA"
        item {
            Card(
                shape = RoundedCornerShape(30.dp),
                colors = CardDefaults.cardColors(containerColor = colors.heroContainer),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ParejaAvataresSuperpuestos(
                            miembros = pareja.miembros,
                            avatarSize = 58.dp
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "NUESTRA HISTORIA",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.accentAccessibleText
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = pareja.nombre,
                                style = MaterialTheme.typography.headlineMedium,
                                color = colors.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(18.dp))

                    // Sub-card interna: Total Days Together
                    Card(
                        shape = RoundedCornerShape(24.dp),
                        colors = CardDefaults.cardColors(containerColor = colors.surface),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 18.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Outlined.AutoAwesome,
                                        contentDescription = null,
                                        tint = colors.textSecondary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Días totales juntos",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = colors.textSecondary,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = resumen.totalDiasJuntos.toString(),
                                    style = MaterialTheme.typography.displayLarge,
                                    color = colors.textPrimary
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "${resumen.desdeTexto} · ${resumen.desgloseTiempoTexto}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colors.textSecondary
                                )
                            }

                            Box(
                                modifier = Modifier
                                    .size(82.dp)
                                    .clip(CircleShape)
                                    .background(colors.heroContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Icon(
                                        imageVector = Icons.Outlined.FavoriteBorder,
                                        contentDescription = null,
                                        tint = colors.textPrimary,
                                        modifier = Modifier.size(22.dp)
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = resumen.anosDecimalesTexto,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = colors.textPrimary
                                    )
                                }
                            }
                        }
                    }

                    // Banner de código activo si el segundo miembro aún no se unió
                    if (!pareja.estaCompleta) {
                        Spacer(modifier = Modifier.height(14.dp))
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = colors.pillContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                val codigo = pareja.invitacionActiva?.codigo
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (codigo != null) "Código para tu pareja: $codigo" else "Esperando a tu pareja",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = colors.textPrimary
                                    )
                                    Text(
                                        text = "Compartíselo para que se una a su espacio",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = colors.textSecondary
                                    )
                                }
                                TextButton(
                                    onClick = {
                                        if (codigo != null) {
                                            IntentUtils.compartirCodigoPareja(context, codigo, pareja.nombre)
                                        } else {
                                            onRegenerarCodigo()
                                        }
                                    }
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Share,
                                        contentDescription = null,
                                        tint = colors.accentAccessibleText,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = if (codigo != null) "Enviar" else "Generar",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = colors.accentAccessibleText
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 3. Dos tarjetas lado a lado: Mesaniversario y Aniversario
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Mesaniversario
                Card(
                    shape = RoundedCornerShape(28.dp),
                    colors = CardDefaults.cardColors(containerColor = colors.plumCard),
                    modifier = Modifier.weight(1f)
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(colors.plumCardVariant),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Bedtime,
                                contentDescription = null,
                                tint = colors.onPlumText,
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        Text(
                            text = resumen.diasParaMesaniversario.toString(),
                            style = MaterialTheme.typography.displayMedium,
                            color = colors.onPlumText
                        )

                        Text(
                            text = if (resumen.diasParaMesaniversario == 0L) {
                                "¡Hoy cumplen el Mesaniversario #${resumen.numeroMesaniversario}!"
                            } else {
                                "días para Mesaniversario #${resumen.numeroMesaniversario}"
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.onPlumMutedText,
                            minLines = 2
                        )

                        Surface(
                            shape = CircleShape,
                            color = colors.plumCardVariant
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Cake,
                                    contentDescription = null,
                                    tint = colors.onPlumText,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = resumen.fechaProximoMesaniversarioTexto,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = colors.onPlumText
                                )
                            }
                        }
                    }
                }

                // Aniversario
                Card(
                    shape = RoundedCornerShape(28.dp),
                    colors = CardDefaults.cardColors(containerColor = colors.blushCard),
                    border = BorderStroke(1.dp, colors.blushBorder),
                    modifier = Modifier.weight(1f)
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(colors.blushCircle),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Diamond,
                                contentDescription = null,
                                tint = colors.textPrimary,
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        Text(
                            text = resumen.diasParaAniversario.toString(),
                            style = MaterialTheme.typography.displayMedium,
                            color = colors.textPrimary
                        )

                        Text(
                            text = if (resumen.diasParaAniversario == 0L) {
                                "¡Hoy es su ${resumen.numeroAniversario}° Aniversario!"
                            } else {
                                "días para ${resumen.numeroAniversario}° Aniversario"
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.accentAccessibleText,
                            minLines = 2
                        )

                        Surface(
                            shape = CircleShape,
                            color = colors.surface
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Celebration,
                                    contentDescription = null,
                                    tint = colors.textPrimary,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = resumen.fechaProximoAniversarioTexto,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = colors.textPrimary
                                )
                            }
                        }
                    }
                }
            }
        }

        // 4. Sección "Próxima salidita" + "Ver todas"
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Próxima salidita",
                    style = MaterialTheme.typography.titleLarge,
                    color = colors.textPrimary
                )
                TextButton(onClick = onIrAEventos) {
                    Text(
                        text = "Ver todas",
                        style = MaterialTheme.typography.titleSmall,
                        color = colors.accentAccessibleText
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            if (proximaCita != null) {
                ProximaCitaCard(
                    evento = proximaCita,
                    onClick = onIrAEventos
                )
            } else {
                Card(
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = colors.softContainer),
                    border = BorderStroke(1.dp, colors.border),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onCrearNuevaCita)
                ) {
                    Row(
                        modifier = Modifier.padding(18.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(54.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(colors.pillContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.CalendarMonth,
                                contentDescription = null,
                                tint = colors.accentAccessibleText
                            )
                        }
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Todavía no hay saliditas agendadas",
                                style = MaterialTheme.typography.titleMedium,
                                color = colors.textPrimary
                            )
                            Text(
                                text = "Tocá para guardar el próximo plan juntos",
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.textSecondary
                            )
                        }
                    }
                }
            }
        }

        // 5. Dos botones inferiores rápidos: "+ Nueva salidita" y "Recuerdo"
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Button(
                    onClick = onCrearNuevaCita,
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.accent,
                        contentColor = SurfaceWhite
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                ) {
                    Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Nueva salidita", style = MaterialTheme.typography.titleSmall, color = SurfaceWhite)
                }

                Button(
                    onClick = {
                        if (proximaCita != null) {
                            onCompletarProximaCita(proximaCita)
                        } else {
                            onIrARecuerdos()
                        }
                    },
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.pillContainer,
                        contentColor = colors.accentAccessibleText
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                ) {
                    Icon(Icons.Outlined.PhotoCamera, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Recuerdo",
                        style = MaterialTheme.typography.titleSmall,
                        color = colors.accentAccessibleText
                    )
                }
            }
        }
    }
}

@Composable
private fun ProximaCitaCard(
    evento: Evento,
    onClick: () -> Unit
) {
    val colors = PlanParejaTheme.colors
    val formato = remember {
        DateTimeFormatter.ofPattern("EEE d MMM · HH:mm", Locale.forLanguageTag("es-AR"))
    }

    Card(
        shape = RoundedCornerShape(26.dp),
        colors = CardDefaults.cardColors(containerColor = colors.softContainer),
        border = BorderStroke(1.dp, colors.border),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            PortadaEventoMinimalista(
                portadaUrl = evento.portadaUrl,
                categoria = evento.categoria,
                iconoSize = 24.dp,
                modifier = Modifier
                    .size(72.dp)
                    .clip(RoundedCornerShape(18.dp))
            )

            Spacer(modifier = Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = CircleShape,
                        color = if (evento.estado == EstadoEvento.CONFIRMADO) colors.accent else colors.surface
                    ) {
                        Text(
                            text = evento.estado.etiqueta,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (evento.estado == EstadoEvento.CONFIRMADO) SurfaceWhite else colors.accentAccessibleText,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                    if (evento.esGratis) {
                        Surface(shape = CircleShape, color = colors.pillContainer) {
                            Text(
                                text = "Free",
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.accentAccessibleText,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = evento.titulo,
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(modifier = Modifier.height(3.dp))

                Text(
                    text = evento.fechaInicio.format(formato).replace(".", "").replaceFirstChar { it.uppercase() },
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textSecondary
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(colors.plumCard),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.ArrowForward,
                    contentDescription = "Ver saliditas",
                    tint = colors.onPlumText,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}
