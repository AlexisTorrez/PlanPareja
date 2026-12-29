package com.planpareja.app.ui.auth

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.planpareja.app.R
import com.planpareja.app.core.network.SupabaseProvider
import com.planpareja.app.ui.components.PlanParejaLogo
import com.planpareja.app.ui.theme.PlanParejaTheme
import com.planpareja.app.ui.theme.SurfaceWhite
import io.github.jan.supabase.compose.auth.composable.NativeSignInResult
import io.github.jan.supabase.compose.auth.composable.rememberSignInWithGoogle
import io.github.jan.supabase.compose.auth.composeAuth

@Composable
fun LoginScreen(
    onLoginExitoso: () -> Unit,
    onErrorLogin: (String) -> Unit,
    onEntrarDemoConPareja: () -> Unit,
    onEntrarDemoOnboarding: () -> Unit
) {
    val colors = PlanParejaTheme.colors
    var iniciandoConGoogle by remember { mutableStateOf(false) }

    val supabaseClient = SupabaseProvider.clientOrNull
    val googleAction = if (supabaseClient != null && SupabaseProvider.googleAuthConfigurado) {
        supabaseClient.composeAuth.rememberSignInWithGoogle(
            onResult = { result ->
                iniciandoConGoogle = false
                when (result) {
                    is NativeSignInResult.Success -> onLoginExitoso()
                    is NativeSignInResult.ClosedByUser -> Unit
                    is NativeSignInResult.NetworkError -> {
                        onErrorLogin("Error de red al conectar con Google")
                    }
                    is NativeSignInResult.Error -> {
                        onErrorLogin(result.message)
                    }
                }
            }
        )
    } else {
        null
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 36.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Spacer(modifier = Modifier.height(8.dp))

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            PlanParejaLogo(size = 76.dp)
            Spacer(modifier = Modifier.height(18.dp))
            Text(
                text = "PLANPAREJA",
                style = MaterialTheme.typography.labelSmall,
                color = colors.accentAccessibleText
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = stringResource(R.string.login_headline),
                style = MaterialTheme.typography.headlineLarge,
                color = colors.textPrimary,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = stringResource(R.string.login_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textSecondary,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(28.dp))

            Card(
                shape = RoundedCornerShape(28.dp),
                colors = CardDefaults.cardColors(containerColor = colors.heroContainer),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    BeneficioItem(
                        icono = Icons.Outlined.FavoriteBorder,
                        titulo = stringResource(R.string.login_benefit_1_title),
                        detalle = stringResource(R.string.login_benefit_1_desc)
                    )
                    BeneficioItem(
                        icono = Icons.Outlined.CalendarMonth,
                        titulo = stringResource(R.string.login_benefit_2_title),
                        detalle = stringResource(R.string.login_benefit_2_desc)
                    )
                    BeneficioItem(
                        icono = Icons.Outlined.PhotoLibrary,
                        titulo = stringResource(R.string.login_benefit_3_title),
                        detalle = stringResource(R.string.login_benefit_3_desc)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(28.dp))

        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Button(
                onClick = {
                    if (googleAction != null) {
                        iniciandoConGoogle = true
                        googleAction.startFlow()
                    } else {
                        onErrorLogin(
                            "Completá SUPABASE_URL, SUPABASE_PUBLISHABLE_KEY y GOOGLE_WEB_CLIENT_ID en local.properties (ver supabase/README_SUPABASE.md)."
                        )
                    }
                },
                enabled = !iniciandoConGoogle,
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.accent,
                    contentColor = SurfaceWhite,
                    disabledContainerColor = colors.accent.copy(alpha = 0.65f),
                    disabledContentColor = SurfaceWhite
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
            ) {
                if (iniciandoConGoogle) {
                    CircularProgressIndicator(
                        color = SurfaceWhite,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "Conectando con Google...",
                        style = MaterialTheme.typography.titleMedium,
                        color = SurfaceWhite
                    )
                } else {
                    Icon(
                        imageVector = Icons.Outlined.AccountCircle,
                        contentDescription = null,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "Continuar con Google",
                        style = MaterialTheme.typography.titleMedium,
                        color = SurfaceWhite
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            OutlinedButton(
                onClick = onEntrarDemoConPareja,
                enabled = !iniciandoConGoogle,
                shape = CircleShape,
                border = BorderStroke(1.dp, colors.border),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = colors.pillContainer,
                    contentColor = colors.textPrimary
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
            ) {
                Text(
                    text = stringResource(R.string.login_demo_couple),
                    style = MaterialTheme.typography.titleSmall
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            TextButton(
                onClick = onEntrarDemoOnboarding,
                enabled = !iniciandoConGoogle
            ) {
                Text(
                    text = "Probar flujo de Crear / Unirse a Pareja",
                    color = colors.accentAccessibleText,
                    style = MaterialTheme.typography.labelLarge
                )
            }

            if (!SupabaseProvider.googleAuthConfigurado) {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = colors.blushCard),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp)
                ) {
                    Text(
                        text = "Modo local activo: agregá tus credenciales en local.properties para conectar Google Auth + Supabase.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textPrimary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun BeneficioItem(
    icono: ImageVector,
    titulo: String,
    detalle: String
) {
    val colors = PlanParejaTheme.colors
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(colors.surface),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icono,
                contentDescription = null,
                tint = colors.accentAccessibleText,
                modifier = Modifier.size(22.dp)
            )
        }
        Spacer(modifier = Modifier.width(14.dp))
        Column {
            Text(
                text = titulo,
                style = MaterialTheme.typography.titleMedium,
                color = colors.textPrimary
            )
            Text(
                text = detalle,
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textSecondary
            )
        }
    }
}
