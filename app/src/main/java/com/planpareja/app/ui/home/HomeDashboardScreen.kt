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
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Bedtime
import androidx.compose.material.icons.outlined.Cake
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Celebration
import androidx.compose.material.icons.outlined.Diamond
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.planpareja.app.core.util.AniversarioCalculator
import com.planpareja.app.core.util.IntentUtils
import com.planpareja.app.domain.model.EstadoEvento
import com.planpareja.app.domain.model.Evento
import com.planpareja.app.domain.model.ParejaInfo
import com.planpareja.app.ui.components.ParejaAvataresSuperpuestos
import com.planpareja.app.ui.components.PlanParejaLogo
import com.planpareja.app.ui.components.PortadaEventoMinimalista
import com.planpareja.app.ui.theme.BackgroundLight
import com.planpareja.app.ui.theme.BlushPinkBorder
import com.planpareja.app.ui.theme.BlushPinkCard
import com.planpareja.app.ui.theme.BlushPinkCircle
import com.planpareja.app.ui.theme.LavenderBorder
import com.planpareja.app.ui.theme.LavenderHero
import com.planpareja.app.ui.theme.LavenderPill
import com.planpareja.app.ui.theme.LavenderSoft
import com.planpareja.app.ui.theme.PlumDark
import com.planpareja.app.ui.theme.PlumSurfaceVariant
import com.planpareja.app.ui.theme.SurfaceWhite
import com.planpareja.app.ui.theme.TextPrimary
import com.planpareja.app.ui.theme.TextSecondary
import com.planpareja.app.ui.theme.VioletPrimary
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun HomeDashboardScreen(
    pareja: ParejaInfo,
    usuarioActualId: String,
    eventos: List<Evento>,
    esModoDemo: Boolean,
    onIrAEventos: () -> Unit,
    onIrARecuerdos: () -> Unit,
    onIrAPerfil: () -> Unit,
    onCrearNuevaCita: () -> Unit,
    onCompletarProximaCita: (Evento) -> Unit,
    onRegenerarCodigo: () -> Unit
) {
    val context = LocalContext.current
    val fechaBase = pareja.fechaAniversario ?: LocalDate.now()
    val resumen = remember(fechaBase) { AniversarioCalculator.calcular(fechaBase) }

    val proximaCita = remember(eventos) {
        val hoy = LocalDate.now()
        eventos
            .filter { it.estado != EstadoEvento.COMPLETADO && it.estado != EstadoEvento.CANCELADO }
            .filter { !it.fechaFinLocal.isBefore(hoy) }
            .minByOrNull { it.fechaInicio }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(BackgroundLight),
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
                    PlanParejaLogo(size = 42.dp)
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "PlanPareja",
                            style = MaterialTheme.typography.headlineMedium
                        )
                        if (esModoDemo) {
                            Text(
                                text = "Modo Vista Demo",
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (!pareja.estaCompleta) {
                        Surface(
                            shape = CircleShape,
                            color = LavenderSoft,
                            border = BorderStroke(1.dp, LavenderBorder)
                        ) {
                            IconButton(
                                onClick = {
                                    val codigo = pareja.invitacionActiva?.codigo
                                    if (codigo != null) {
                                        IntentUtils.compartirCodigoPareja(context, codigo, pareja.nombre)
                                    } else {
                                        onRegenerarCodigo()
                                    }
                                }
                            ) {
                                Icon(Icons.Outlined.Key, contentDescription = "Código de pareja", tint = VioletPrimary)
                            }
                        }
                    }
                }
            }
        }

        // 2. Tarjeta Hero "NUESTRA HISTORIA"
        item {
            Card(
                shape = RoundedCornerShape(30.dp),
                colors = CardDefaults.cardColors(containerColor = LavenderHero),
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
                                style = MaterialTheme.typography.labelSmall
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = pareja.nombre,
                                style = MaterialTheme.typography.headlineMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(18.dp))

                    // Sub-card blanca interna: Total Days Together
                    Card(
                        shape = RoundedCornerShape(24.dp),
                        colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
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
                                        tint = TextSecondary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Días totales juntos",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = resumen.totalDiasJuntos.toString(),
                                    style = MaterialTheme.typography.displayLarge
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "${resumen.desdeTexto} · ${resumen.desgloseTiempoTexto}",
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }

                            Box(
                                modifier = Modifier
                                    .size(82.dp)
                                    .clip(CircleShape)
                                    .background(LavenderHero),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Icon(
                                        imageVector = Icons.Outlined.FavoriteBorder,
                                        contentDescription = null,
                                        tint = TextPrimary,
                                        modifier = Modifier.size(22.dp)
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = resumen.anosDecimalesTexto,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp,
                                        color = TextPrimary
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
                            color = LavenderPill,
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
                                        color = TextPrimary
                                    )
                                    Text(
                                        text = "Compartíselo para que se una a su espacio",
                                        style = MaterialTheme.typography.bodyMedium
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
                                    Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(if (codigo != null) "Enviar" else "Generar", color = VioletPrimary)
                                }
                            }
                        }
                    }
                }
            }
        }

        // 3. Dos tarjetas lado a lado: Mesaniversario (PlumDark) y Aniversario (BlushPink)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Mesaniversario
                Card(
                    shape = RoundedCornerShape(28.dp),
                    colors = CardDefaults.cardColors(containerColor = PlumDark),
                    modifier = Modifier.weight(1f)
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .background(PlumSurfaceVariant),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Bedtime,
                                contentDescription = null,
                                tint = SurfaceWhite,
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        Text(
                            text = resumen.diasParaMesaniversario.toString(),
                            fontSize = 36.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = SurfaceWhite
                        )

                        Text(
                            text = if (resumen.diasParaMesaniversario == 0L) {
                                "¡Hoy cumplen el Mesaniversario #${resumen.numeroMesaniversario}!"
                            } else {
                                "días para Mesaniversario #${resumen.numeroMesaniversario}"
                            },
                            style = MaterialTheme.typography.bodyMedium.copy(color = Color(0xFFD3CAE8)),
                            minLines = 2
                        )

                        Surface(
                            shape = CircleShape,
                            color = PlumSurfaceVariant
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Cake,
                                    contentDescription = null,
                                    tint = SurfaceWhite,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = resumen.fechaProximoMesaniversarioTexto,
                                    color = SurfaceWhite,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp
                                )
                            }
                        }
                    }
                }

                // Aniversario
                Card(
                    shape = RoundedCornerShape(28.dp),
                    colors = CardDefaults.cardColors(containerColor = BlushPinkCard),
                    border = BorderStroke(1.dp, BlushPinkBorder),
                    modifier = Modifier.weight(1f)
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .background(BlushPinkCircle),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Diamond,
                                contentDescription = null,
                                tint = PlumDark,
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        Text(
                            text = resumen.diasParaAniversario.toString(),
                            fontSize = 36.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = PlumDark
                        )

                        Text(
                            text = if (resumen.diasParaAniversario == 0L) {
                                "¡Hoy es su ${resumen.numeroAniversario}° Aniversario!"
                            } else {
                                "días para ${resumen.numeroAniversario}° Aniversario"
                            },
                            style = MaterialTheme.typography.bodyMedium.copy(color = VioletPrimary),
                            minLines = 2
                        )

                        Surface(
                            shape = CircleShape,
                            color = SurfaceWhite
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Celebration,
                                    contentDescription = null,
                                    tint = PlumDark,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = resumen.fechaProximoAniversarioTexto,
                                    color = PlumDark,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp
                                )
                            }
                        }
                    }
                }
            }
        }

        // 4. Sección "Próxima cita" + "Ver todas"
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Próxima salidita",
                    style = MaterialTheme.typography.titleLarge
                )
                Text(
                    text = "Ver todas",
                    style = MaterialTheme.typography.titleMedium.copy(color = VioletPrimary),
                    modifier = Modifier.clickable(onClick = onIrAEventos)
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            if (proximaCita != null) {
                ProximaCitaCard(
                    evento = proximaCita,
                    onClick = onIrAEventos
                )
            } else {
                Card(
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = LavenderSoft),
                    border = BorderStroke(1.dp, LavenderBorder),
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
                                .background(LavenderPill),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Outlined.CalendarMonth, contentDescription = null, tint = VioletPrimary)
                        }
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Todavía no hay saliditas agendadas", style = MaterialTheme.typography.titleMedium)
                            Text("Tocá para guardar el próximo plan juntos", style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }
        }

        // 5. Dos botones inferiores rápidos: "+ Nueva salidita" y "Subir recuerdo"
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Button(
                    onClick = onCrearNuevaCita,
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = VioletPrimary,
                        contentColor = SurfaceWhite
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                ) {
                    Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Nueva salidita", fontWeight = FontWeight.Bold)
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
                        containerColor = LavenderPill,
                        contentColor = VioletPrimary
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                ) {
                    Icon(Icons.Outlined.PhotoCamera, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Recuerdo", fontWeight = FontWeight.Bold)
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
    val formato = remember {
        DateTimeFormatter.ofPattern("EEE d MMM · HH:mm", Locale.forLanguageTag("es-AR"))
    }

    Card(
        shape = RoundedCornerShape(26.dp),
        colors = CardDefaults.cardColors(containerColor = LavenderSoft),
        border = BorderStroke(1.dp, LavenderBorder),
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
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = CircleShape,
                        color = if (evento.estado == EstadoEvento.CONFIRMADO) VioletPrimary else SurfaceWhite
                    ) {
                        Text(
                            text = evento.estado.etiqueta,
                            color = if (evento.estado == EstadoEvento.CONFIRMADO) SurfaceWhite else VioletPrimary,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                        )
                    }
                    if (evento.esGratis) {
                        Surface(shape = CircleShape, color = LavenderPill) {
                            Text(
                                text = "Free",
                                color = VioletPrimary,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 11.sp,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = evento.titulo,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(modifier = Modifier.height(3.dp))

                Text(
                    text = evento.fechaInicio.format(formato).replace(".", "").replaceFirstChar { it.uppercase() },
                    style = MaterialTheme.typography.bodyMedium
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(PlumDark),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.ArrowForward,
                    contentDescription = "Ver detalle",
                    tint = SurfaceWhite,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

