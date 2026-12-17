package com.rene.fotoshow.ui

import android.graphics.Bitmap
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import com.rene.fotoshow.Ajustes
import com.rene.fotoshow.Esquina
import com.rene.fotoshow.Marco
import com.rene.fotoshow.TipoQr
import com.rene.fotoshow.contenidoQr
import com.rene.fotoshow.leyendaQr
import com.rene.fotoshow.usuarioInstagram
import kotlin.math.hypot
import kotlin.math.min

/** Punto donde se pega algo y qué parte de ese algo toca el punto (0 a 1). */
private data class Ancla(val x: Float, val y: Float, val ax: Float, val ay: Float)

private fun anclaEsquina(esquina: Esquina, x: Float, y: Float, ancho: Float, alto: Float, margen: Float): Ancla =
    when (esquina) {
        Esquina.ARRIBA_IZQ -> Ancla(x + margen, y + margen, 0f, 0f)
        Esquina.ARRIBA_DER -> Ancla(x + ancho - margen, y + margen, 1f, 0f)
        Esquina.ABAJO_IZQ -> Ancla(x + margen, y + alto - margen, 0f, 1f)
        Esquina.ABAJO_DER -> Ancla(x + ancho - margen, y + alto - margen, 1f, 1f)
    }

/** Marca de agua sobre la foto (en una esquina y, si se pide, repetida en diagonal). */
@Composable
fun MarcaDeAgua(ajustes: Ajustes, marco: Marco) {
    if (!ajustes.marcaActiva || ajustes.marcaTexto.isBlank()) return
    val densidad = LocalDensity.current
    val opacidad = ajustes.marcaOpacidad.coerceIn(0.1f, 1f)
    val fuente = marco.base * 0.034f
    val texto = ajustes.marcaTexto

    if (ajustes.marcaMosaico) {
        val medidor = rememberTextMeasurer()
        val estiloMosaico = with(densidad) {
            TextStyle(
                fontSize = (fuente * 1.3f).toSp(),
                fontWeight = FontWeight.Bold,
                color = Color.White.copy(alpha = opacidad * 0.3f)
            )
        }
        Canvas(Modifier.fillMaxSize()) {
            val medida = medidor.measure(texto, estiloMosaico)
            val cx = marco.x + marco.ancho / 2f
            val cy = marco.y + marco.alto / 2f
            val diagonal = hypot(marco.ancho, marco.alto)
            val pasoX = medida.size.width + fuente * 3f
            val pasoY = medida.size.height + fuente * 2.5f
            clipRect(marco.x, marco.y, marco.x + marco.ancho, marco.y + marco.alto) {
                rotate(-30f, pivot = Offset(cx, cy)) {
                    var y = cy - diagonal / 2f
                    var fila = 0
                    while (y < cy + diagonal / 2f) {
                        var x = cx - diagonal / 2f + if (fila % 2 == 0) 0f else pasoX / 2f
                        while (x < cx + diagonal / 2f) {
                            drawText(medida, topLeft = Offset(x, y))
                            x += pasoX
                        }
                        y += pasoY
                        fila++
                    }
                }
            }
        }
    }

    val ancla = anclaEsquina(ajustes.marcaEsquina, marco.x, marco.y, marco.ancho, marco.alto, marco.base * 0.025f)
    with(densidad) {
        Text(
            text = texto,
            modifier = Modifier.ubicarEn(ancla.x, ancla.y, ancla.ax, ancla.ay),
            style = TextStyle(
                color = Color.White.copy(alpha = opacidad),
                fontSize = fuente.toSp(),
                fontWeight = FontWeight.Bold,
                shadow = Shadow(Color.Black.copy(alpha = 0.7f * opacidad), Offset(2f, 2f), 6f)
            )
        )
    }
}

/** Genera la imagen del QR, o null si algo falla. */
fun generarQr(texto: String, tamano: Int = 480): ImageBitmap? = try {
    val pistas = mapOf(EncodeHintType.MARGIN to 1, EncodeHintType.CHARACTER_SET to "UTF-8")
    val matriz = QRCodeWriter().encode(texto, BarcodeFormat.QR_CODE, tamano, tamano, pistas)
    val w = matriz.width
    val h = matriz.height
    val pixeles = IntArray(w * h)
    val negro = 0xFF000000.toInt()
    val blanco = 0xFFFFFFFF.toInt()
    for (y in 0 until h) {
        for (x in 0 until w) {
            pixeles[y * w + x] = if (matriz.get(x, y)) negro else blanco
        }
    }
    Bitmap.createBitmap(pixeles, w, h, Bitmap.Config.ARGB_8888).asImageBitmap()
} catch (e: Exception) {
    null
}

/** Tarjeta blanca con el QR y la leyenda, en una esquina de la pantalla. */
@Composable
fun TarjetaQr(ajustes: Ajustes, anchoCont: Float, altoCont: Float) {
    if (!ajustes.qrActivo) return
    val contenido = contenidoQr(ajustes.qrTipo, ajustes.qrValor) ?: return
    val qr = remember(contenido) { generarQr(contenido) } ?: return
    val densidad = LocalDensity.current
    val corto = min(anchoCont, altoCont)
    val lado = corto * 0.2f
    val ancla = anclaEsquina(ajustes.qrEsquina, 0f, 0f, anchoCont, altoCont, corto * 0.03f)
    val leyenda = leyendaQr(ajustes)
    val usuario = if (ajustes.qrTipo == TipoQr.INSTAGRAM) "@" + usuarioInstagram(ajustes.qrValor) else null
    with(densidad) {
        Column(
            modifier = Modifier
                .ubicarEn(ancla.x, ancla.y, ancla.ax, ancla.ay)
                .background(Color.White, RoundedCornerShape((lado * 0.08f).toDp()))
                .padding((lado * 0.06f).toDp())
                .width(lado.toDp()),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Image(
                bitmap = qr,
                contentDescription = "Código QR",
                filterQuality = FilterQuality.None,
                modifier = Modifier.fillMaxWidth().aspectRatio(1f)
            )
            Text(
                text = leyenda,
                color = Tinta,
                textAlign = TextAlign.Center,
                style = TextStyle(
                    fontSize = (lado * 0.075f).toSp(),
                    lineHeight = (lado * 0.085f).toSp(),
                    fontWeight = FontWeight.Bold
                )
            )
            if (usuario != null) {
                Text(
                    text = usuario,
                    color = Color(0xFFC13584),
                    textAlign = TextAlign.Center,
                    style = TextStyle(
                        fontSize = (lado * 0.07f).toSp(),
                        fontWeight = FontWeight.Bold
                    )
                )
            }
        }
    }
}
