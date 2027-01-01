package com.planpareja.app.ui.widget

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.ContentScale
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxHeight
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.planpareja.app.MainActivity

class DibujosGlanceWidget : GlanceAppWidget() {

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val bitmapPareja = WidgetDibujosStorage.cargarBitmapSeguro(WidgetDibujosStorage.archivoPareja(context))
        val bitmapPropio = WidgetDibujosStorage.cargarBitmapSeguro(WidgetDibujosStorage.archivoPropio(context))
        val nombrePareja = WidgetDibujosStorage.obtenerNombrePareja(context)

        val intentLienzo = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_ABRIR_LIENZO, true)
        }

        provideContent {
            ContenidoWidgetDibujos(
                bitmapPareja = bitmapPareja,
                bitmapPropio = bitmapPropio,
                nombrePareja = nombrePareja,
                intentLienzo = intentLienzo
            )
        }
    }

    companion object {
        const val EXTRA_ABRIR_LIENZO = "extra_abrir_lienzo_dibujo"
    }
}

@Composable
private fun ContenidoWidgetDibujos(
    bitmapPareja: Bitmap?,
    bitmapPropio: Bitmap?,
    nombrePareja: String?,
    intentLienzo: Intent
) {
    val fondoLavanda = Color(0xFFF1EBFD)
    val superficieBlanca = Color(0xFFFFFFFF)
    val acentoVioleta = Color(0xFF5D41BF)
    val textoPrimario = Color(0xFF231A3A)
    val textoSecundario = Color(0xFF62587B)

    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .cornerRadius(22.dp)
            .background(fondoLavanda)
            .clickable(actionStartActivity(intentLienzo))
            .padding(10.dp)
    ) {
        Row(
            modifier = GlanceModifier.fillMaxWidth().padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "PlanPareja · Dibujitos",
                style = TextStyle(
                    color = ColorProvider(acentoVioleta),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                ),
                modifier = GlanceModifier.defaultWeight()
            )
            Text(
                text = "✏️ Tocar para dibujar",
                style = TextStyle(
                    color = ColorProvider(textoSecundario),
                    fontSize = 11.sp
                )
            )
        }

        Spacer(modifier = GlanceModifier.height(6.dp))

        Row(
            modifier = GlanceModifier.fillMaxSize(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val tituloRecibido = if (!nombrePareja.isNullOrBlank()) {
                "De $nombrePareja ♥"
            } else {
                "Lo que me dibujó ♥"
            }

            TarjetaDibujoWidget(
                titulo = tituloRecibido,
                bitmap = bitmapPareja,
                placeholder = "Sin dibujito aún",
                superficie = superficieBlanca,
                colorTitulo = textoPrimario,
                colorPlaceholder = textoSecundario,
                modifier = GlanceModifier.defaultWeight().fillMaxHeight()
            )

            Spacer(modifier = GlanceModifier.width(8.dp))

            TarjetaDibujoWidget(
                titulo = "Lo que le dibujé",
                bitmap = bitmapPropio,
                placeholder = "Tocá para dibujar",
                superficie = superficieBlanca,
                colorTitulo = textoPrimario,
                colorPlaceholder = textoSecundario,
                modifier = GlanceModifier.defaultWeight().fillMaxHeight()
            )
        }
    }
}

@Composable
private fun TarjetaDibujoWidget(
    titulo: String,
    bitmap: Bitmap?,
    placeholder: String,
    superficie: Color,
    colorTitulo: Color,
    colorPlaceholder: Color,
    modifier: GlanceModifier = GlanceModifier
) {
    Column(
        modifier = modifier
            .cornerRadius(16.dp)
            .background(superficie)
            .padding(6.dp)
    ) {
        Text(
            text = titulo,
            maxLines = 1,
            style = TextStyle(
                color = ColorProvider(colorTitulo),
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium
            )
        )
        Spacer(modifier = GlanceModifier.height(4.dp))
        Box(
            modifier = GlanceModifier
                .fillMaxSize()
                .cornerRadius(10.dp)
                .background(superficie),
            contentAlignment = Alignment.Center
        ) {
            if (bitmap != null) {
                Image(
                    provider = ImageProvider(bitmap),
                    contentDescription = titulo,
                    contentScale = ContentScale.Fit,
                    modifier = GlanceModifier.fillMaxSize()
                )
            } else {
                Text(
                    text = placeholder,
                    style = TextStyle(
                        color = ColorProvider(colorPlaceholder),
                        fontSize = 11.sp
                    )
                )
            }
        }
    }
}
