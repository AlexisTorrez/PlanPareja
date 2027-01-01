package com.planpareja.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Celebration
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.FlightTakeoff
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.Park
import androidx.compose.material.icons.outlined.Restaurant
import androidx.compose.material.icons.outlined.Theaters
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.planpareja.app.domain.model.CategoriaEvento
import com.planpareja.app.domain.model.UsuarioPerfil
import com.planpareja.app.ui.theme.CoverAniversarioEnd
import com.planpareja.app.ui.theme.CoverComidaEnd
import com.planpareja.app.ui.theme.CoverComidaStart
import com.planpareja.app.ui.theme.CoverMusicaStart
import com.planpareja.app.ui.theme.CoverPaseoEnd
import com.planpareja.app.ui.theme.CoverPaseoStart
import com.planpareja.app.ui.theme.CoverViajeEnd
import com.planpareja.app.ui.theme.CoverViajeStart
import com.planpareja.app.ui.theme.LogoGradientEnd
import com.planpareja.app.ui.theme.PlanParejaTheme
import com.planpareja.app.ui.theme.SurfaceWhite
import com.planpareja.app.ui.theme.VioletPrimary

@Composable
fun PlanParejaLogo(
    modifier: Modifier = Modifier,
    size: Dp = 42.dp
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(
                Brush.linearGradient(
                    colors = listOf(VioletPrimary, LogoGradientEnd)
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Outlined.FavoriteBorder,
            contentDescription = "Logo PlanPareja",
            tint = SurfaceWhite,
            modifier = Modifier.size(size * 0.54f)
        )
    }
}

@Composable
fun ParejaAvataresSuperpuestos(
    miembros: List<UsuarioPerfil>,
    avatarSize: Dp = 54.dp,
    modifier: Modifier = Modifier
) {
    val colors = PlanParejaTheme.colors
    val primero = miembros.getOrNull(0)
    val segundo = miembros.getOrNull(1)

    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
        AvatarMinimalista(
            usuario = primero,
            placeholderLetra = primero?.nombre?.firstOrNull()?.uppercase() ?: "♥",
            fondo = colors.accent,
            colorTexto = SurfaceWhite,
            size = avatarSize
        )
        AvatarMinimalista(
            usuario = segundo,
            placeholderLetra = segundo?.nombre?.firstOrNull()?.uppercase() ?: "+",
            fondo = if (segundo != null) colors.plumCard else colors.blushCircle,
            colorTexto = if (segundo != null) colors.onPlumText else colors.textPrimary,
            size = avatarSize,
            modifier = Modifier.offset(x = (-14).dp)
        )
    }
}

@Composable
fun AvatarMinimalista(
    usuario: UsuarioPerfil?,
    placeholderLetra: String,
    fondo: Color,
    colorTexto: Color,
    size: Dp,
    modifier: Modifier = Modifier
) {
    val colors = PlanParejaTheme.colors
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .border(3.dp, colors.surface, CircleShape)
            .background(fondo),
        contentAlignment = Alignment.Center
    ) {
        if (usuario != null && !usuario.avatarUrl.isNullOrBlank()) {
            AsyncImage(
                model = rememberImmutableImageRequest(usuario.avatarUrl, maxSizePx = 220),
                contentDescription = usuario.nombre,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Text(
                text = placeholderLetra,
                color = colorTexto,
                fontWeight = FontWeight.ExtraBold,
                fontSize = (size.value * 0.36f).sp
            )
        }
    }
}


@Composable
fun PortadaEventoMinimalista(
    portadaUrl: String?,
    categoria: CategoriaEvento,
    modifier: Modifier = Modifier,
    iconoSize: Dp = 40.dp
) {
    val colors = PlanParejaTheme.colors
    val coloresGradiente = if (colors.isDark) {
        when (categoria) {
            CategoriaEvento.MUSICA -> listOf(CoverMusicaStart, VioletPrimary)
            else -> listOf(colors.heroContainer, colors.pillContainer)
        }
    } else {
        when (categoria) {
            CategoriaEvento.MUSICA -> listOf(CoverMusicaStart, VioletPrimary)
            CategoriaEvento.COMIDA -> listOf(CoverComidaStart, CoverComidaEnd)
            CategoriaEvento.PASEO -> listOf(CoverPaseoStart, CoverPaseoEnd)
            CategoriaEvento.VIAJE -> listOf(CoverViajeStart, CoverViajeEnd)
            CategoriaEvento.ANIVERSARIO -> listOf(colors.blushCard, CoverAniversarioEnd)
            CategoriaEvento.CITA -> listOf(colors.heroContainer, colors.pillContainer)
        }
    }

    val esOscuro = categoria == CategoriaEvento.MUSICA || colors.isDark
    val tintIcono = if (esOscuro) SurfaceWhite else VioletPrimary

    val iconoCategoria = when (categoria) {
        CategoriaEvento.MUSICA -> Icons.Outlined.MusicNote
        CategoriaEvento.COMIDA -> Icons.Outlined.Restaurant
        CategoriaEvento.PASEO -> Icons.Outlined.Park
        CategoriaEvento.VIAJE -> Icons.Outlined.FlightTakeoff
        CategoriaEvento.ANIVERSARIO -> Icons.Outlined.Celebration
        CategoriaEvento.CITA -> Icons.Outlined.FavoriteBorder
    }

    Box(
        modifier = modifier.background(Brush.linearGradient(coloresGradiente)),
        contentAlignment = Alignment.Center
    ) {
        if (!portadaUrl.isNullOrBlank()) {
            AsyncImage(
                model = rememberImmutableImageRequest(portadaUrl, maxSizePx = 720),
                contentDescription = categoria.etiqueta,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawCircle(
                    color = tintIcono.copy(alpha = 0.08f),
                    radius = size.minDimension * 0.52f,
                    center = Offset(size.width * 0.85f, size.height * 0.2f)
                )
                drawCircle(
                    color = tintIcono.copy(alpha = 0.07f),
                    radius = size.minDimension * 0.42f,
                    center = Offset(size.width * 0.15f, size.height * 0.85f)
                )
                drawCircle(
                    color = tintIcono.copy(alpha = 0.16f),
                    radius = iconoSize.toPx() * 0.9f,
                    center = center,
                    style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
                )
            }
            Box(
                modifier = Modifier
                    .size(iconoSize * 1.55f)
                    .clip(CircleShape)
                    .background(tintIcono.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = iconoCategoria,
                    contentDescription = categoria.etiqueta,
                    tint = tintIcono,
                    modifier = Modifier.size(iconoSize)
                )
            }
        }
    }
}

@Composable
fun MinimalMovieCover(
    portadaUrl: String?,
    modifier: Modifier = Modifier,
    iconoSize: Dp = 28.dp
) {
    Box(
        modifier = modifier
            .background(
                Brush.linearGradient(
                    listOf(Color(0xFF2D1A4E), Color(0xFF4C1D95), Color(0xFF7357D6))
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        if (!portadaUrl.isNullOrBlank()) {
            AsyncImage(
                model = rememberImmutableImageRequest(portadaUrl, maxSizePx = 360),
                contentDescription = "Póster de la película",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawCircle(
                    color = Color.White.copy(alpha = 0.08f),
                    radius = size.minDimension * 0.6f,
                    center = Offset(size.width * 0.8f, size.height * 0.2f)
                )
                drawCircle(
                    color = Color.White.copy(alpha = 0.05f),
                    radius = size.minDimension * 0.45f,
                    center = Offset(size.width * 0.15f, size.height * 0.8f)
                )
            }
            Box(
                modifier = Modifier
                    .size(iconoSize * 1.6f)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.Theaters,
                    contentDescription = "Película",
                    tint = Color.White,
                    modifier = Modifier.size(iconoSize)
                )
            }
        }
    }
}


