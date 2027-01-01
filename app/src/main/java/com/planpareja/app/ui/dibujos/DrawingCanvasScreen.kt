package com.planpareja.app.ui.dibujos

import android.graphics.Bitmap
import android.graphics.Paint
import android.os.Build
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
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
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.Undo
import androidx.compose.material.icons.outlined.AutoFixHigh
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Favorite
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.planpareja.app.ui.theme.PlanParejaTheme
import com.planpareja.app.ui.theme.SurfaceWhite
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream

private data class TrazoNormalizado(
    val puntos: List<Offset>, // Coordenadas normalizadas [0f..1f] respecto al lienzo 3:2
    val colorArgb: Int,
    val grosorRelativo: Float
)

private const val EXPORT_WIDTH = 720
private const val EXPORT_HEIGHT = 480

@Composable
fun DrawingCanvasScreen(
    nombrePareja: String,
    enviando: Boolean,
    onVolver: () -> Unit,
    onEnviarDibujo: (ByteArray) -> Unit
) {
    val colors = PlanParejaTheme.colors
    val scope = rememberCoroutineScope()

    val paleta = remember {
        listOf(
            Color(0xFF7357D6), // Lavanda PlanPareja
            Color(0xFFEC4899), // Rosa
            Color(0xFF231A3A), // Ciruela oscuro
            Color(0xFFE6A93B), // Dorado
            Color(0xFF10B981), // Menta
            Color(0xFFFFFFFF)  // Borrador
        )
    }
    var colorActual by remember { mutableStateOf(paleta.first()) }
    var grosorRelativo by remember { mutableFloatStateOf(0.014f) }

    val trazosGuardados = remember { mutableStateListOf<TrazoNormalizado>() }
    val puntosActivos = remember { mutableListOf<Offset>() }
    val pathActivo = remember { Path() }
    var drawTick by remember { mutableIntStateOf(0) }

    // Doble búfer offscreen (720x480) para renderizado O(1) de trazos finalizados
    val offscreenBitmap = remember {
        Bitmap.createBitmap(EXPORT_WIDTH, EXPORT_HEIGHT, Bitmap.Config.ARGB_8888).apply {
            eraseColor(android.graphics.Color.WHITE)
        }
    }
    val offscreenCanvas = remember(offscreenBitmap) { android.graphics.Canvas(offscreenBitmap) }
    var cachedImageBitmap by remember { mutableStateOf(offscreenBitmap.asImageBitmap()) }

    fun rebakearBitmap() {
        offscreenBitmap.eraseColor(android.graphics.Color.WHITE)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }
        for (trazo in trazosGuardados) {
            dibujarTrazoEnCanvasNativo(offscreenCanvas, paint, trazo)
        }
        cachedImageBitmap = offscreenBitmap.asImageBitmap()
        drawTick++
    }

    fun agregarTrazoAlBitmap(trazo: TrazoNormalizado) {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }
        dibujarTrazoEnCanvasNativo(offscreenCanvas, paint, trazo)
        cachedImageBitmap = offscreenBitmap.asImageBitmap()
        drawTick++
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .padding(horizontal = 18.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        // 1. Top bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    shape = CircleShape,
                    color = colors.softContainer,
                    border = BorderStroke(1.dp, colors.border),
                    modifier = Modifier.size(44.dp)
                ) {
                    IconButton(onClick = onVolver, enabled = !enviando) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = "Volver",
                            tint = colors.textPrimary
                        )
                    }
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = "PIZARRA EN PAREJA",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.accentAccessibleText
                    )
                    Text(
                        text = "Dibujito para $nombrePareja",
                        style = MaterialTheme.typography.titleLarge,
                        color = colors.textPrimary
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Surface(
                    shape = CircleShape,
                    color = colors.softContainer,
                    border = BorderStroke(1.dp, colors.border),
                    modifier = Modifier.size(44.dp)
                ) {
                    IconButton(
                        onClick = {
                            if (trazosGuardados.isNotEmpty()) {
                                trazosGuardados.removeAt(trazosGuardados.lastIndex)
                                rebakearBitmap()
                            }
                        },
                        enabled = !enviando && trazosGuardados.isNotEmpty()
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.Undo,
                            contentDescription = "Deshacer",
                            tint = colors.textPrimary
                        )
                    }
                }
                Surface(
                    shape = CircleShape,
                    color = colors.softContainer,
                    border = BorderStroke(1.dp, colors.border),
                    modifier = Modifier.size(44.dp)
                ) {
                    IconButton(
                        onClick = {
                            trazosGuardados.clear()
                            rebakearBitmap()
                        },
                        enabled = !enviando && trazosGuardados.isNotEmpty()
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.DeleteOutline,
                            contentDescription = "Borrar todo",
                            tint = colors.danger
                        )
                    }
                }
            }
        }

        // 2. Lienzo 3:2 centrado y cómodo para dibujar con el dedo
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                shape = RoundedCornerShape(26.dp),
                color = Color.White,
                border = BorderStroke(2.dp, colors.border),
                shadowElevation = 4.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(3f / 2f)
            ) {
                var ultimoX = remember { 0f }
                var ultimoY = remember { 0f }

                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .clipToBounds()
                        .pointerInput(colorActual, grosorRelativo) {
                            detectDragGestures(
                                onDragStart = { offset ->
                                    val w = size.width.toFloat().coerceAtLeast(1f)
                                    val h = size.height.toFloat().coerceAtLeast(1f)
                                    puntosActivos.clear()
                                    puntosActivos.add(
                                        Offset(
                                            (offset.x / w).coerceIn(0f, 1f),
                                            (offset.y / h).coerceIn(0f, 1f)
                                        )
                                    )
                                    pathActivo.reset()
                                    pathActivo.moveTo(offset.x, offset.y)
                                    ultimoX = offset.x
                                    ultimoY = offset.y
                                    drawTick++
                                },
                                onDrag = { change, _ ->
                                    change.consume()
                                    val w = size.width.toFloat().coerceAtLeast(1f)
                                    val h = size.height.toFloat().coerceAtLeast(1f)
                                    val cx = change.position.x
                                    val cy = change.position.y
                                    val midX = (ultimoX + cx) / 2f
                                    val midY = (ultimoY + cy) / 2f
                                    pathActivo.quadraticTo(ultimoX, ultimoY, midX, midY)
                                    ultimoX = cx
                                    ultimoY = cy
                                    puntosActivos.add(
                                        Offset(
                                            (cx / w).coerceIn(0f, 1f),
                                            (cy / h).coerceIn(0f, 1f)
                                        )
                                    )
                                    drawTick++
                                },
                                onDragEnd = {
                                    if (puntosActivos.isNotEmpty()) {
                                        val nuevo = TrazoNormalizado(
                                            puntos = puntosActivos.toList(),
                                            colorArgb = colorActual.toArgb(),
                                            grosorRelativo = grosorRelativo
                                        )
                                        trazosGuardados.add(nuevo)
                                        agregarTrazoAlBitmap(nuevo)
                                    }
                                    puntosActivos.clear()
                                    pathActivo.reset()
                                    drawTick++
                                },
                                onDragCancel = {
                                    puntosActivos.clear()
                                    pathActivo.reset()
                                    drawTick++
                                }
                            )
                        }
                ) {
                    // Leer drawTick aquí asegura redibujar en fase Draw sin recomponer la pantalla
                    val tick = drawTick
                    if (tick >= 0) {
                        drawImage(
                            image = cachedImageBitmap,
                            dstSize = IntSize(size.width.toInt(), size.height.toInt())
                        )
                        if (puntosActivos.isNotEmpty()) {
                            drawPath(
                                path = pathActivo,
                                color = colorActual,
                                style = Stroke(
                                    width = grosorRelativo * size.width,
                                    cap = StrokeCap.Round,
                                    join = StrokeJoin.Round
                                )
                            )
                        }
                    }
                }
            }
        }

        // 3. Controles de color, grosor y botón Enviar
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = colors.surface,
                border = BorderStroke(1.dp, colors.border),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        paleta.forEach { color ->
                            val seleccionado = color == colorActual
                            val esBorrador = color == Color.White
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(color)
                                    .border(
                                        width = if (seleccionado) 3.dp else 1.dp,
                                        color = if (seleccionado) colors.accent else colors.border,
                                        shape = CircleShape
                                    )
                                    .clickable { colorActual = color },
                                contentAlignment = Alignment.Center
                            ) {
                                if (esBorrador) {
                                    Icon(
                                        imageVector = Icons.Outlined.AutoFixHigh,
                                        contentDescription = "Borrador",
                                        tint = colors.textSecondary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Trazo:",
                            style = MaterialTheme.typography.labelLarge,
                            color = colors.textSecondary
                        )
                        listOf(
                            "Fino" to 0.008f,
                            "Medio" to 0.015f,
                            "Grueso" to 0.028f
                        ).forEach { (etiqueta, valor) ->
                            val activo = grosorRelativo == valor
                            Surface(
                                shape = CircleShape,
                                color = if (activo) colors.plumCard else colors.softContainer,
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(CircleShape)
                                    .clickable { grosorRelativo = valor }
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.padding(vertical = 8.dp)
                                ) {
                                    Text(
                                        text = etiqueta,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = if (activo) colors.onPlumText else colors.textPrimary
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Button(
                onClick = {
                    scope.launch {
                        val bytes = withContext(Dispatchers.Default) {
                            comprimirBitmapWebp(offscreenBitmap)
                        }
                        onEnviarDibujo(bytes)
                    }
                },
                enabled = !enviando && trazosGuardados.isNotEmpty(),
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(containerColor = colors.accent),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
            ) {
                if (enviando) {
                    CircularProgressIndicator(
                        color = SurfaceWhite,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Enviando dibujito…", color = SurfaceWhite)
                } else {
                    Icon(
                        imageVector = Icons.Outlined.Favorite,
                        contentDescription = null,
                        tint = SurfaceWhite,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Enviar dibujito al widget",
                        style = MaterialTheme.typography.titleSmall,
                        color = SurfaceWhite
                    )
                }
            }
        }
    }
}

private fun dibujarTrazoEnCanvasNativo(
    canvas: android.graphics.Canvas,
    paint: Paint,
    trazo: TrazoNormalizado
) {
    val pts = trazo.puntos
    if (pts.isEmpty()) return
    val w = canvas.width.toFloat()
    val h = canvas.height.toFloat()
    paint.color = trazo.colorArgb
    paint.strokeWidth = (trazo.grosorRelativo * w).coerceAtLeast(2f)

    if (pts.size == 1) {
        canvas.drawPoint(pts[0].x * w, pts[0].y * h, paint)
        return
    }

    val path = android.graphics.Path()
    var prevX = pts[0].x * w
    var prevY = pts[0].y * h
    path.moveTo(prevX, prevY)
    for (i in 1 until pts.size) {
        val cx = pts[i].x * w
        val cy = pts[i].y * h
        val midX = (prevX + cx) / 2f
        val midY = (prevY + cy) / 2f
        path.quadTo(prevX, prevY, midX, midY)
        prevX = cx
        prevY = cy
    }
    path.lineTo(prevX, prevY)
    canvas.drawPath(path, paint)
}

private fun comprimirBitmapWebp(bitmap: Bitmap): ByteArray {
    val out = ByteArrayOutputStream()
    val format = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        Bitmap.CompressFormat.WEBP_LOSSY
    } else {
        @Suppress("DEPRECATION")
        Bitmap.CompressFormat.WEBP
    }
    bitmap.compress(format, 80, out)
    return out.toByteArray()
}
