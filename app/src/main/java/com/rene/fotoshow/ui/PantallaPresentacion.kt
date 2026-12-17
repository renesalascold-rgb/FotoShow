package com.rene.fotoshow.ui

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.ActivityInfo
import android.net.Uri
import android.os.SystemClock
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import coil.compose.AsyncImage
import coil.imageLoader
import coil.request.ImageRequest
import com.rene.fotoshow.Ajustes
import com.rene.fotoshow.Foto
import com.rene.fotoshow.FotoShowViewModel
import com.rene.fotoshow.Marco
import com.rene.fotoshow.ModoFrases
import com.rene.fotoshow.Pantalla
import com.rene.fotoshow.TipoTransicion
import com.rene.fotoshow.crearOrden
import com.rene.fotoshow.elegirTransicion
import com.rene.fotoshow.globoParaFrase
import com.rene.fotoshow.marcoAjustado
import kotlinx.coroutines.delay
import kotlin.random.Random

/** Lo que identifica a cada cambio de foto. */
private data class Diapo(val paso: Int, val indice: Int, val tipo: TipoTransicion, val dir: Int)

@Composable
fun PantallaPresentacion(vm: FotoShowViewModel) {
    val fotos = remember { vm.fotos.toList() }
    val aj = vm.ajustes
    if (fotos.isEmpty()) {
        LaunchedEffect(Unit) { vm.pantalla = Pantalla.Inicio }
        return
    }

    val contexto = LocalContext.current
    val actividad = remember(contexto) { contexto.buscarActividad() }

    // Pantalla completa, pantalla siempre encendida y giro automático.
    DisposableEffect(actividad, aj.girarSiempre) {
        val ventana = actividad?.window
        val control = ventana?.let { WindowCompat.getInsetsController(it, it.decorView) }
        control?.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        control?.hide(WindowInsetsCompat.Type.systemBars())
        ventana?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        actividad?.requestedOrientation =
            if (aj.girarSiempre) ActivityInfo.SCREEN_ORIENTATION_FULL_SENSOR
            else ActivityInfo.SCREEN_ORIENTATION_FULL_USER
        onDispose {
            control?.show(WindowInsetsCompat.Type.systemBars())
            ventana?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            actividad?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        }
    }

    var orden by remember { mutableStateOf(crearOrden(fotos.size, aj.aleatorio)) }
    var pos by remember { mutableIntStateOf(0) }
    var paso by remember { mutableIntStateOf(0) }
    var direccion by remember { mutableIntStateOf(1) }
    var tipo by remember { mutableStateOf(elegirTransicion(aj.transicion)) }
    var pausado by remember { mutableStateOf(false) }
    var ultimoAtras by remember { mutableLongStateOf(0L) }
    var avisoSalir by remember { mutableStateOf(false) }

    val avanzar: (Int) -> Unit = { d ->
        direccion = d
        tipo = elegirTransicion(aj.transicion)
        var n = pos + d
        if (n >= orden.size) {
            n = 0
            if (aj.aleatorio && orden.size > 2) {
                // Revolver otra vez sin repetir la última foto al empezar.
                val ultima = orden.last()
                var nuevo = crearOrden(orden.size, true)
                if (nuevo.first() == ultima) nuevo = nuevo.drop(1) + ultima
                orden = nuevo
            }
        }
        if (n < 0) n = orden.size - 1
        pos = n
        paso += 1
    }
    val avanzarActual by rememberUpdatedState(avanzar)

    // Temporizador: cada foto dura lo que diga Ajustes (más lo que tarda la transición).
    LaunchedEffect(paso, pausado) {
        if (!pausado) {
            delay(aj.segundos * 1000L + 900L)
            avanzarActual(1)
        }
    }

    // Precargar la siguiente foto para que no tarde en aparecer.
    LaunchedEffect(paso) {
        val siguiente = orden.getOrNull((pos + 1) % orden.size) ?: return@LaunchedEffect
        val metricas = contexto.resources.displayMetrics
        val pedido = ImageRequest.Builder(contexto)
            .data(Uri.parse(fotos[siguiente].uri))
            .size(metricas.widthPixels, metricas.heightPixels)
            .build()
        contexto.imageLoader.enqueue(pedido)
    }

    BackHandler {
        val ahora = SystemClock.uptimeMillis()
        if (ahora - ultimoAtras < 2000L) {
            vm.pantalla = Pantalla.Inicio
        } else {
            ultimoAtras = ahora
            avisoSalir = true
        }
    }
    LaunchedEffect(avisoSalir) {
        if (avisoSalir) {
            delay(2000L)
            avisoSalir = false
        }
    }

    val actual = Diapo(paso, orden[pos.coerceIn(0, orden.size - 1)], tipo, direccion)

    BoxWithConstraints(
        Modifier
            .fillMaxSize()
            .background(Color.Black)
            .pointerInput(Unit) {
                detectTapGestures(onTap = { pausado = !pausado })
            }
            .pointerInput(Unit) {
                var acumulado = 0f
                detectHorizontalDragGestures(
                    onDragStart = { acumulado = 0f },
                    onDragEnd = {
                        if (acumulado < -80f) avanzarActual(1)
                        else if (acumulado > 80f) avanzarActual(-1)
                    }
                ) { cambio, dx ->
                    cambio.consume()
                    acumulado += dx
                }
            }
    ) {
        val ancho = constraints.maxWidth.toFloat()
        val alto = constraints.maxHeight.toFloat()

        AnimatedContent(
            targetState = actual,
            modifier = Modifier.fillMaxSize(),
            transitionSpec = { especificacion(targetState.tipo, targetState.dir) },
            contentKey = { it.paso },
            label = "diapositiva"
        ) { d ->
            Diapositiva(foto = fotos[d.indice], ajustes = aj, frasesInicio = d.paso)
        }

        // El QR se queda fijo en su esquina mientras cambian las fotos.
        TarjetaQr(aj, ancho, alto)

        if (pausado) {
            Aviso("⏸  En pausa · toca para seguir", Modifier.align(Alignment.TopCenter))
        }
        if (avisoSalir) {
            Aviso("Presiona atrás otra vez para salir", Modifier.align(Alignment.BottomCenter))
        }
    }
}

private fun especificacion(tipo: TipoTransicion, dir: Int): ContentTransform = when (tipo) {
    TipoTransicion.FUNDIDO ->
        fadeIn(tween(900)) togetherWith fadeOut(tween(900))

    TipoTransicion.DESLIZAR ->
        (slideInHorizontally(tween(700)) { ancho -> ancho * dir } + fadeIn(tween(400))) togetherWith
            (slideOutHorizontally(tween(700)) { ancho -> -ancho * dir } + fadeOut(tween(700)))

    TipoTransicion.ZOOM ->
        (scaleIn(tween(800), initialScale = 1.3f) + fadeIn(tween(800))) togetherWith
            (scaleOut(tween(800), targetScale = 0.8f) + fadeOut(tween(800)))
}

/** Movimiento lento de la foto mientras está en pantalla. */
private class PlanZoom(val acercar: Boolean, val dx: Float, val dy: Float) {
    companion object {
        fun alAzar(): PlanZoom = PlanZoom(
            acercar = Random.nextBoolean(),
            dx = (Random.nextFloat() - 0.5f) * 0.06f,
            dy = (Random.nextFloat() - 0.5f) * 0.06f
        )
    }
}

@Composable
private fun Diapositiva(foto: Foto, ajustes: Ajustes, frasesInicio: Int) {
    val contexto = LocalContext.current
    val uri = remember(foto.uri) { Uri.parse(foto.uri) }
    BoxWithConstraints(
        Modifier
            .fillMaxSize()
            .background(Color.Black)
            .clipToBounds()
    ) {
        val ancho = constraints.maxWidth.toFloat()
        val alto = constraints.maxHeight.toFloat()
        var aspecto by remember { mutableFloatStateOf(0f) }
        val marco = marcoAjustado(ancho, alto, aspecto)

        val movimiento = remember { Animatable(0f) }
        val plan = remember { PlanZoom.alAzar() }
        val conZoom = ajustes.kenBurns
        LaunchedEffect(Unit) {
            if (conZoom) {
                movimiento.animateTo(1f, tween(ajustes.segundos * 1000 + 1800, easing = LinearEasing))
            }
        }

        // Fondo: la misma foto, grande y difuminada, para no dejar franjas negras.
        AsyncImage(
            model = ImageRequest.Builder(contexto).data(uri).size(200).build(),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = 1.15f
                    scaleY = 1.15f
                    alpha = 0.45f
                }
                .blur(28.dp)
        )

        AsyncImage(
            model = uri,
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    if (conZoom) {
                        val v = movimiento.value
                        val escala = if (plan.acercar) 1f + 0.12f * v else 1.12f - 0.12f * v
                        val avance = if (plan.acercar) v else 1f - v
                        scaleX = escala
                        scaleY = escala
                        translationX = plan.dx * size.width * avance
                        translationY = plan.dy * size.height * avance
                    }
                },
            onSuccess = { estado ->
                val d = estado.result.drawable
                if (d.intrinsicWidth > 0 && d.intrinsicHeight > 0) {
                    aspecto = d.intrinsicWidth.toFloat() / d.intrinsicHeight
                }
            }
        )

        if (aspecto > 0f) {
            MarcaDeAgua(ajustes, marco)

            foto.globos.forEachIndexed { i, g ->
                key(g.id) {
                    GloboAnimado(
                        globo = g,
                        base = marco.base,
                        retrasoMs = 500L + i * 300L,
                        modifier = Modifier.ubicarEn(marco.x + g.x * marco.ancho, marco.y + g.y * marco.alto)
                    )
                }
            }

            val frases = ajustes.frases.filter { it.isNotBlank() }
            val mostrarFrases = frases.isNotEmpty() && when (ajustes.modoFrases) {
                ModoFrases.SIN_GLOBO -> foto.globos.isEmpty()
                ModoFrases.SIEMPRE -> true
                ModoFrases.NUNCA -> false
            }
            if (mostrarFrases) {
                FrasesRotativas(
                    frases = frases,
                    inicio = frasesInicio,
                    cadaSegundos = ajustes.frasesCada,
                    marco = marco,
                    retrasoMs = 500L + foto.globos.size * 300L
                )
            }
        }
    }
}

@Composable
private fun FrasesRotativas(
    frases: List<String>,
    inicio: Int,
    cadaSegundos: Int,
    marco: Marco,
    retrasoMs: Long
) {
    var k by remember { mutableIntStateOf(0) }
    LaunchedEffect(Unit) {
        delay(retrasoMs)
        while (true) {
            delay(cadaSegundos.coerceAtLeast(1) * 1000L)
            k += 1
        }
    }
    val n = inicio + k
    val globo = globoParaFrase(frases[Math.floorMod(n, frases.size)], n)
    key(n) {
        GloboAnimado(
            globo = globo,
            base = marco.base,
            retrasoMs = if (k == 0) retrasoMs else 0L,
            modifier = Modifier.ubicarEn(marco.x + globo.x * marco.ancho, marco.y + globo.y * marco.alto)
        )
    }
}

@Composable
private fun Aviso(texto: String, modifier: Modifier) {
    Text(
        texto,
        color = Color.White,
        modifier = modifier
            .padding(24.dp)
            .background(Color.Black.copy(alpha = 0.65f), RoundedCornerShape(50))
            .padding(horizontal = 16.dp, vertical = 8.dp)
    )
}

fun Context.buscarActividad(): Activity? {
    var c: Context? = this
    while (c is ContextWrapper) {
        if (c is Activity) return c
        c = c.baseContext
    }
    return null
}
