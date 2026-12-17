package com.rene.fotoshow.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import com.rene.fotoshow.Cola
import com.rene.fotoshow.Estilo
import com.rene.fotoshow.Globo
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

data class ColorGlobo(val fondo: Color, val texto: Color, val borde: Color)

val COLORES_GLOBO = listOf(
    ColorGlobo(Color.White, Tinta, Tinta),
    ColorGlobo(Amarillo, Tinta, Tinta),
    ColorGlobo(Rojo, Color.White, Tinta),
    ColorGlobo(Color(0xFF4CC9F0), Tinta, Tinta),
    ColorGlobo(Color(0xFFFF8FAB), Tinta, Tinta),
    ColorGlobo(Tinta, Color.White, Color.White)
)

fun colorGlobo(i: Int): ColorGlobo = COLORES_GLOBO[Math.floorMod(i, COLORES_GLOBO.size)]

/**
 * Coloca al hijo con su punto ancla (0 a 1 de su tamaño) en (x, y) píxeles
 * del contenedor, sin dejar que se salga.
 */
fun Modifier.ubicarEn(x: Float, y: Float, anclaX: Float = 0.5f, anclaY: Float = 0.5f): Modifier =
    this.layout { medible, restricciones ->
        val hijo = medible.measure(restricciones.copy(minWidth = 0, minHeight = 0))
        val ancho = if (restricciones.hasBoundedWidth) restricciones.maxWidth else hijo.width
        val alto = if (restricciones.hasBoundedHeight) restricciones.maxHeight else hijo.height
        layout(ancho, alto) {
            val px = (x - hijo.width * anclaX).roundToInt().coerceIn(0, max(0, ancho - hijo.width))
            val py = (y - hijo.height * anclaY).roundToInt().coerceIn(0, max(0, alto - hijo.height))
            hijo.place(px, py)
        }
    }

/** Un globo de cómic dibujado. base = medida de la foto (ver Marco.base). */
@Composable
fun GloboComic(
    globo: Globo,
    base: Float,
    modifier: Modifier = Modifier,
    seleccionado: Boolean = false
) {
    val densidad = LocalDensity.current
    val anchoPx = base * 0.42f * globo.tamano
    val fuentePx = base * 0.05f * globo.tamano
    val c = colorGlobo(globo.color)
    val grosor = max(2.5f, base * 0.006f)
    val relleno = when (globo.estilo) {
        Estilo.DIALOGO -> 0.15f to 0.13f
        Estilo.PENSAMIENTO -> 0.18f to 0.16f
        Estilo.GRITO -> 0.2f to 0.18f
        Estilo.CARTEL -> 0.07f to 0.05f
    }
    val estilo = globo.estilo
    val cola = globo.cola
    val semilla = globo.id
    with(densidad) {
        Box(
            modifier = modifier
                .width(anchoPx.toDp())
                .drawBehind {
                    dibujarGlobo(estilo, cola, c, semilla, grosor)
                    if (seleccionado) dibujarSeleccion()
                }
                .padding(
                    horizontal = (anchoPx * relleno.first).toDp(),
                    vertical = (anchoPx * relleno.second).toDp()
                ),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = globo.texto.uppercase(),
                color = c.texto,
                textAlign = TextAlign.Center,
                style = TextStyle(
                    fontSize = fuentePx.toSp(),
                    lineHeight = (fuentePx * 1.08f).toSp(),
                    fontWeight = FontWeight.Black
                )
            )
        }
    }
}

/** Globo que entra con un "pop" con rebote y luego se mece un poquito. */
@Composable
fun GloboAnimado(globo: Globo, base: Float, retrasoMs: Long, modifier: Modifier = Modifier) {
    val escala = remember { Animatable(0f) }
    LaunchedEffect(globo.id) {
        delay(retrasoMs)
        escala.animateTo(1f, spring(dampingRatio = 0.42f, stiffness = 280f))
    }
    val vaiven = rememberInfiniteTransition(label = "vaiven")
    val angulo by vaiven.animateFloat(
        initialValue = -2f,
        targetValue = 2f,
        animationSpec = infiniteRepeatable(tween(1500, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "angulo"
    )
    GloboComic(
        globo = globo,
        base = base,
        modifier = modifier.graphicsLayer {
            val e = escala.value
            scaleX = e
            scaleY = e
            rotationZ = angulo
        }
    )
}

// ---------- Dibujo de las formas ----------

private fun unir(a: Path, b: Path): Path = Path().apply { op(a, b, PathOperation.Union) }

private fun ovalo(rect: Rect): Path = Path().apply { addOval(rect) }

private fun colaDialogo(cola: Cola, w: Float, h: Float): Path? {
    // Dos puntos dentro del óvalo y la punta afuera.
    val (a, b, punta) = when (cola) {
        Cola.ABAJO_IZQ -> Triple(Offset(w * 0.22f, h * 0.75f), Offset(w * 0.42f, h * 0.9f), Offset(w * 0.08f, h * 1.38f))
        Cola.ABAJO_DER -> Triple(Offset(w * 0.58f, h * 0.9f), Offset(w * 0.78f, h * 0.75f), Offset(w * 0.92f, h * 1.38f))
        Cola.ARRIBA_IZQ -> Triple(Offset(w * 0.22f, h * 0.25f), Offset(w * 0.42f, h * 0.1f), Offset(w * 0.08f, -h * 0.38f))
        Cola.ARRIBA_DER -> Triple(Offset(w * 0.58f, h * 0.1f), Offset(w * 0.78f, h * 0.25f), Offset(w * 0.92f, -h * 0.38f))
        Cola.NINGUNA -> return null
    }
    return Path().apply {
        moveTo(a.x, a.y)
        lineTo(punta.x, punta.y)
        lineTo(b.x, b.y)
        close()
    }
}

private fun nube(w: Float, h: Float): Path {
    var forma = ovalo(Rect(w * 0.08f, h * 0.1f, w * 0.92f, h * 0.9f))
    val n = 12
    val radioBase = min(w, h)
    for (i in 0 until n) {
        val angulo = 2.0 * PI * i / n
        val cx = w / 2f + (cos(angulo) * w * 0.42).toFloat()
        val cy = h / 2f + (sin(angulo) * h * 0.38).toFloat()
        val r = radioBase * (if (i % 2 == 0) 0.25f else 0.2f)
        forma = unir(forma, ovalo(Rect(Offset(cx, cy), r)))
    }
    return forma
}

private fun estrella(w: Float, h: Float, semilla: Long): Path {
    val azar = Random(semilla)
    val puntas = 16
    val path = Path()
    for (i in 0 until puntas * 2) {
        val angulo = PI * i / puntas - PI / 2
        val factor = if (i % 2 == 0) 1f + azar.nextFloat() * 0.14f else 0.74f
        val x = w / 2f + (cos(angulo) * w * 0.5 * 1.16 * factor).toFloat()
        val y = h / 2f + (sin(angulo) * h * 0.5 * 1.4 * factor).toFloat()
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    path.close()
    return path
}

private fun DrawScope.dibujarGlobo(estilo: Estilo, cola: Cola, c: ColorGlobo, semilla: Long, grosor: Float) {
    val w = size.width
    val h = size.height
    val trazo = Stroke(width = grosor, join = StrokeJoin.Round)
    val forma = when (estilo) {
        Estilo.DIALOGO -> {
            val o = ovalo(Rect(0f, 0f, w, h))
            val t = colaDialogo(cola, w, h)
            if (t == null) o else unir(o, t)
        }
        Estilo.PENSAMIENTO -> nube(w, h)
        Estilo.GRITO -> estrella(w, h, semilla)
        Estilo.CARTEL -> Path().apply { addRect(Rect(0f, 0f, w, h)) }
    }
    if (estilo == Estilo.CARTEL) {
        translate(grosor * 1.8f, grosor * 1.8f) { drawPath(forma, c.borde) }
    }
    drawPath(forma, c.fondo)
    drawPath(forma, c.borde, style = trazo)

    if (estilo == Estilo.PENSAMIENTO && cola != Cola.NINGUNA) {
        val m = min(w, h)
        val pasos = listOf(Triple(1.0f, 0.12f, 0.2f), Triple(1.22f, 0.08f, 0.12f), Triple(1.4f, 0.05f, 0.06f))
        for ((dy, r, dx) in pasos) {
            val x = when (cola) {
                Cola.ABAJO_IZQ, Cola.ARRIBA_IZQ -> w * dx
                else -> w * (1f - dx)
            }
            val y = when (cola) {
                Cola.ABAJO_IZQ, Cola.ABAJO_DER -> h * dy
                else -> h * (1f - dy)
            }
            drawCircle(c.fondo, radius = m * r, center = Offset(x, y))
            drawCircle(c.borde, radius = m * r, center = Offset(x, y), style = trazo)
        }
    }
}

private fun DrawScope.dibujarSeleccion() {
    val margen = 10f
    drawRect(
        color = Amarillo,
        topLeft = Offset(-margen, -margen),
        size = Size(size.width + margen * 2, size.height + margen * 2),
        style = Stroke(width = 4f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(16f, 10f)))
    )
}
