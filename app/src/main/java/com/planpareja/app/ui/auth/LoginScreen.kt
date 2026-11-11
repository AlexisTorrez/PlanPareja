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
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.planpareja.app.core.network.SupabaseProvider
import com.planpareja.app.ui.components.PlanParejaLogo
import com.planpareja.app.ui.theme.BackgroundLight
import com.planpareja.app.ui.theme.BlushPinkCard
import com.planpareja.app.ui.theme.LavenderBorder
import com.planpareja.app.ui.theme.LavenderHero
import com.planpareja.app.ui.theme.LavenderPill
import com.planpareja.app.ui.theme.PlumDark
import com.planpareja.app.ui.theme.SurfaceWhite
import com.planpareja.app.ui.theme.TextPrimary
import com.planpareja.app.ui.theme.TextSecondary
import com.planpareja.app.ui.theme.VioletPrimary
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
    val supabaseClient = SupabaseProvider.clientOrNull
    val googleAction = if (supabaseClient != null && SupabaseProvider.googleAuthConfigurado) {
        supabaseClient.composeAuth.rememberSignInWithGoogle(
            onResult = { result ->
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
            .background(BackgroundLight)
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
                style = MaterialTheme.typography.labelSmall
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Ningún plan juntos\nvuelve a quedar en el aire",
                style = MaterialTheme.typography.headlineLarge,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = "Guarden ferias, paseos y salidas que ven en redes, celebren sus aniversarios y armen su álbum compartido.",
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(28.dp))

            Card(
                shape = RoundedCornerShape(28.dp),
                colors = CardDefaults.cardColors(containerColor = LavenderHero),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    BeneficioItem(
                        icono = Icons.Outlined.FavoriteBorder,
                        titulo = "Nuestra Historia",
                        detalle = "Contador de días juntos, próximo mesaniversario y aniversario."
                    )
                    BeneficioItem(
                        icono = Icons.Outlined.CalendarMonth,
                        titulo = "Almanaque Compartido",
                        detalle = "Fechas redondeadas, costos o planes Free, ubicación en Maps y link al post."
                    )
                    BeneficioItem(
                        icono = Icons.Outlined.PhotoLibrary,
                        titulo = "Álbum de Recuerdos",
                        detalle = "Califiquen sus saliditas completadas y guarden fotos y anécdotas."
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
                        googleAction.startFlow()
                    } else {
                        onErrorLogin(
                            "Completá SUPABASE_URL, SUPABASE_PUBLISHABLE_KEY y GOOGLE_WEB_CLIENT_ID en local.properties (ver supabase/README_SUPABASE.md)."
                        )
                    }
                },
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = VioletPrimary,
                    contentColor = SurfaceWhite
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.AccountCircle,
                    contentDescription = null,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = "Continuar con Google",
                    style = MaterialTheme.typography.titleMedium.copy(color = SurfaceWhite)
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            OutlinedButton(
                onClick = onEntrarDemoConPareja,
                shape = CircleShape,
                border = BorderStroke(1.dp, LavenderBorder),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = LavenderPill,
                    contentColor = TextPrimary
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
            ) {
                Text(
                    text = "Explorar Vista Demo (Sofía & Mateo)",
                    fontWeight = FontWeight.Bold
                )
            }

            TextButton(onClick = onEntrarDemoOnboarding) {
                Text(
                    text = "Probar flujo de Crear / Unirse a Pareja",
                    color = VioletPrimary,
                    style = MaterialTheme.typography.labelLarge
                )
            }

            if (!SupabaseProvider.googleAuthConfigurado) {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = BlushPinkCard),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp)
                ) {
                    Text(
                        text = "Modo local activo: agregá tus credenciales en local.properties para conectar Google Auth + Supabase.",
                        style = MaterialTheme.typography.bodyMedium.copy(color = PlumDark),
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
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(42.dp)
                .clip(CircleShape)
                .background(SurfaceWhite),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icono,
                contentDescription = null,
                tint = VioletPrimary,
                modifier = Modifier.size(22.dp)
            )
        }
        Spacer(modifier = Modifier.width(14.dp))
        Column {
            Text(text = titulo, style = MaterialTheme.typography.titleMedium)
            Text(text = detalle, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
        }
    }
}

