package com.planpareja.app.ui.home

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Bedtime
import androidx.compose.material.icons.outlined.Brush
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import com.planpareja.app.R
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import coil3.compose.AsyncImage
import com.planpareja.app.core.util.AniversarioCalculator
import com.planpareja.app.core.util.IntentUtils
import com.planpareja.app.domain.model.DibujoPareja
import com.planpareja.app.domain.model.EstadoEvento
import com.planpareja.app.domain.model.Evento
import com.planpareja.app.domain.model.ParejaInfo
import com.planpareja.app.ui.components.ParejaAvataresSuperpuestos
import com.planpareja.app.ui.components.PlanParejaLogo
import com.planpareja.app.ui.components.PortadaEventoMinimalista
import com.planpareja.app.ui.components.rememberMutableImageRequest
import com.planpareja.app.ui.theme.PlanParejaTheme
import com.planpareja.app.ui.theme.SurfaceWhite
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun HomeDashboardScreen(
    pareja: ParejaInfo,
    usuarioActualId: String = "",
    dibujos: List<DibujoPareja> = emptyList(),
    proximaCita: Evento?,
    esModoDemo: Boolean,
    onIrAEventos: () -> Unit,
    onIrARecuerdos: () -> Unit,
    onCrearNuevaCita: () -> Unit,
    onCompletarProximaCita: (Evento) -> Unit,
    onRegenerarCodigo: () -> Unit,
    onAbrirLienzo: () -> Unit = {},
    ultimoToqueMillis: Long = 0L,
    onEnviarLatido: () -> Unit = {},
    onMostrarMensaje: (String) -> Unit = {}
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
                                text = stringResource(R.string.home_demo_badge),
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.accentAccessibleText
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
                                text = stringResource(R.string.home_our_story),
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
                                        text = stringResource(R.string.home_total_days),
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

                            BotonLatidoAmorInteractivo(
                                anosTexto = resumen.anosDecimalesTexto,
                                ultimoToqueMillis = ultimoToqueMillis,
                                onEnviarLatido = onEnviarLatido,
                                onMostrarMensaje = onMostrarMensaje
                            )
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
                    text = stringResource(R.string.home_next_date),
                    style = MaterialTheme.typography.titleLarge,
                    color = colors.textPrimary
                )
                TextButton(onClick = onIrAEventos) {
                    Text(
                        text = stringResource(R.string.action_see_all),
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

        // 6. Pizarra en pareja (preview 4x2 sincronizada con el Widget)
        item {
            val dibujoPropio = remember(dibujos, usuarioActualId) {
                dibujos.firstOrNull { it.autorId == usuarioActualId }
            }
            val dibujoPareja = remember(dibujos, usuarioActualId) {
                dibujos.firstOrNull { it.autorId != usuarioActualId }
            }
            val nombreCompanero = remember(pareja.miembros, usuarioActualId) {
                pareja.miembros.firstOrNull { it.id != usuarioActualId }?.nombre
            }

            Card(
                shape = RoundedCornerShape(26.dp),
                colors = CardDefaults.cardColors(containerColor = colors.heroContainer),
                border = BorderStroke(1.dp, colors.border),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onAbrirLienzo)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "PIZARRA EN PAREJA",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.accentAccessibleText
                            )
                            Text(
                                text = "Dibujitos para el widget",
                                style = MaterialTheme.typography.titleMedium,
                                color = colors.textPrimary
                            )
                        }
                        Surface(
                            shape = CircleShape,
                            color = colors.accent
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Brush,
                                    contentDescription = null,
                                    tint = SurfaceWhite,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Dibujar",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = SurfaceWhite
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        MiniCuadroDibujo(
                            titulo = if (!nombreCompanero.isNullOrBlank()) "De $nombreCompanero ♥" else "Lo que me dibujó ♥",
                            url = dibujoPareja?.urlFirmada,
                            versionKey = dibujoPareja?.actualizadoEn?.toInstant()?.toEpochMilli()?.toString(),
                            placeholder = "Sin dibujito aún",
                            modifier = Modifier.weight(1f)
                        )
                        MiniCuadroDibujo(
                            titulo = "Lo que le dibujé",
                            url = dibujoPropio?.urlFirmada,
                            versionKey = dibujoPropio?.actualizadoEn?.toInstant()?.toEpochMilli()?.toString(),
                            placeholder = "Tocá para dibujar",
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MiniCuadroDibujo(
    titulo: String,
    url: String?,
    versionKey: String?,
    placeholder: String,
    modifier: Modifier = Modifier
) {
    val colors = PlanParejaTheme.colors
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = colors.surface,
        border = BorderStroke(1.dp, colors.border),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(8.dp)) {
            Text(
                text = titulo,
                style = MaterialTheme.typography.labelSmall,
                color = colors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(6.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(3f / 2f)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color.White),
                contentAlignment = Alignment.Center
            ) {
                if (!url.isNullOrBlank()) {
                    AsyncImage(
                        model = rememberMutableImageRequest(url = url, versionKey = versionKey, maxSizePx = 540),
                        contentDescription = titulo,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Text(
                        text = placeholder,
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textMuted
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

@Composable
private fun BotonLatidoAmorInteractivo(
    anosTexto: String,
    ultimoToqueMillis: Long,
    onEnviarLatido: () -> Unit,
    onMostrarMensaje: (String) -> Unit
) {
    val colors = PlanParejaTheme.colors
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val scaleAnim = remember { Animatable(1f) }

    val cooldownMs = com.planpareja.app.domain.repository.LatidosRepository.COOLDOWN_TOQUE_AMOR_MS
    var ahora by remember { mutableStateOf(System.currentTimeMillis()) }

    LaunchedEffect(ultimoToqueMillis) {
        ahora = System.currentTimeMillis()
        while (ultimoToqueMillis > 0L && (ahora - ultimoToqueMillis) < cooldownMs) {
            delay(1000L)
            ahora = System.currentTimeMillis()
        }
    }

    val transcurrido = (ahora - ultimoToqueMillis).coerceAtLeast(0L)
    val enCooldown = ultimoToqueMillis > 0L && transcurrido < cooldownMs
    val progreso = if (enCooldown) (transcurrido.toFloat() / cooldownMs.toFloat()).coerceIn(0f, 1f) else 1f
    val segRestantes = if (enCooldown) ((cooldownMs - transcurrido + 999L) / 1000L).coerceAtLeast(1) else 0L

    Box(
        modifier = Modifier
            .size(86.dp)
            .scale(scaleAnim.value)
            .clip(CircleShape)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) {
                if (enCooldown) {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onMostrarMensaje("Recargando latido de amor... faltan $segRestantes seg ⏳")
                } else {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    scope.launch {
                        scaleAnim.animateTo(1.3f, tween(110))
                        scaleAnim.animateTo(1f, spring(dampingRatio = 0.45f))
                    }
                    onEnviarLatido()
                }
            },
        contentAlignment = Alignment.Center
    ) {
        // Aro circular de recarga progresiva (Canvas)
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokeWidth = 3.5.dp.toPx()
            val padding = strokeWidth / 2f
            val arcSize = Size(size.width - strokeWidth, size.height - strokeWidth)
            val topLeft = Offset(padding, padding)

            // Pista de fondo
            drawArc(
                color = colors.pillContainer,
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokeWidth)
            )

            // Progreso de recarga (de 0° a 360° en 1 minuto)
            val colorProgreso = if (enCooldown) colors.accent else Color(0xFFE11D48)
            drawArc(
                color = colorProgreso,
                startAngle = -90f,
                sweepAngle = 360f * progreso,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
            )
        }

        // Contenido interno del círculo
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(6.dp)
        ) {
            Icon(
                imageVector = if (enCooldown) Icons.Outlined.FavoriteBorder else Icons.Filled.Favorite,
                contentDescription = if (enCooldown) "Recargando latido" else "Enviar latido de amor",
                tint = if (enCooldown) colors.textSecondary else Color(0xFFE11D48),
                modifier = Modifier.size(24.dp)
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = anosTexto,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = colors.textPrimary
            )
            if (enCooldown) {
                Text(
                    text = "${segRestantes}s",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = colors.accentAccessibleText,
                    fontSize = 10.sp
                )
            }
        }
    }
}

