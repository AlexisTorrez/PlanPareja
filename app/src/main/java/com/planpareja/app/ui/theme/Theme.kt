package com.planpareja.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

private val BananiColorScheme = lightColorScheme(
    primary = VioletPrimary,
    onPrimary = SurfaceWhite,
    primaryContainer = LavenderPill,
    onPrimaryContainer = TextPrimary,
    secondary = PlumDark,
    onSecondary = SurfaceWhite,
    secondaryContainer = LavenderSoft,
    onSecondaryContainer = TextPrimary,
    tertiary = BlushPinkCircle,
    onTertiary = TextPrimary,
    background = BackgroundLight,
    onBackground = TextPrimary,
    surface = SurfaceWhite,
    onSurface = TextPrimary,
    surfaceVariant = LavenderSoft,
    onSurfaceVariant = TextSecondary,
    outline = LavenderBorder
)

@Composable
fun PlanParejaTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = BananiColorScheme,
        typography = PlanParejaTypography,
        content = content
    )
}

