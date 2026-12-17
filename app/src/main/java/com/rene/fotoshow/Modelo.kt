package com.rene.fotoshow

import kotlin.math.max
import kotlin.random.Random

// ---------- Datos ----------

enum class Estilo(val nombre: String) {
    DIALOGO("Diálogo"),
    GRITO("Grito"),
    PENSAMIENTO("Pensamiento"),
    CARTEL("Cartel")
}

enum class Cola(val nombre: String) {
    ABAJO_IZQ("↙"),
    ABAJO_DER("↘"),
    ARRIBA_IZQ("↖"),
    ARRIBA_DER("↗"),
    NINGUNA("Sin")
}

enum class Transicion(val nombre: String) {
    AL_AZAR("Al azar"),
    FUNDIDO("Fundido"),
    DESLIZAR("Deslizar"),
    ZOOM("Zoom")
}

/** Transición concreta que se usa en un cambio de foto. */
enum class TipoTransicion { FUNDIDO, DESLIZAR, ZOOM }

enum class ModoFrases(val nombre: String) {
    SIN_GLOBO("Solo en fotos sin globo"),
    SIEMPRE("En todas las fotos"),
    NUNCA("Nunca")
}

enum class Esquina(val nombre: String) {
    ARRIBA_IZQ("↖ Arriba izq."),
    ARRIBA_DER("↗ Arriba der."),
    ABAJO_IZQ("↙ Abajo izq."),
    ABAJO_DER("↘ Abajo der.")
}

enum class TipoQr(val nombre: String) {
    INSTAGRAM("Instagram"),
    WHATSAPP("WhatsApp"),
    ENLACE("Otro enlace")
}

/** Un globo de cómic. x, y = centro del globo dentro de la foto (0 a 1). */
data class Globo(
    val id: Long,
    val texto: String,
    val estilo: Estilo = Estilo.DIALOGO,
    val color: Int = 0,
    val cola: Cola = Cola.ABAJO_IZQ,
    val x: Float = 0.5f,
    val y: Float = 0.5f,
    val tamano: Float = 1f
)

/** Una foto de la lista. carpeta = carpeta de donde vino (si se agregó por carpeta). */
data class Foto(
    val uri: String,
    val carpeta: String? = null,
    val globos: List<Globo> = emptyList()
)

val FRASES_INICIALES = listOf(
    "¡Acércate!",
    "¡Llévate tu foto de recuerdo!",
    "¡Mira cómo quedan!",
    "¡Pregunta sin compromiso!",
    "¡Tómate una foto aquí!"
)

data class Ajustes(
    // Presentación
    val segundos: Int = 5,
    val transicion: Transicion = Transicion.AL_AZAR,
    val kenBurns: Boolean = true,
    val aleatorio: Boolean = false,
    val girarSiempre: Boolean = true,
    // Frases que van rotando
    val modoFrases: ModoFrases = ModoFrases.SIN_GLOBO,
    val frasesCada: Int = 3,
    val frases: List<String> = FRASES_INICIALES,
    // Marca de agua
    val marcaActiva: Boolean = true,
    val marcaTexto: String = "Rene.iso",
    val marcaEsquina: Esquina = Esquina.ABAJO_DER,
    val marcaOpacidad: Float = 0.6f,
    val marcaMosaico: Boolean = false,
    // QR
    val qrActivo: Boolean = true,
    val qrTipo: TipoQr = TipoQr.INSTAGRAM,
    val qrValor: String = "",
    val qrLeyenda: String = "",
    val qrEsquina: Esquina = Esquina.ABAJO_IZQ
)

// ---------- Lógica pura (se prueba en los tests) ----------

/** Rectángulo simple en píxeles. */
data class Marco(val x: Float, val y: Float, val ancho: Float, val alto: Float) {
    /** Medida base para escalar globos y textos: igual en el editor y en la presentación. */
    val base: Float get() = kotlin.math.sqrt(max(ancho, 1f) * max(alto, 1f))
}

/** Dónde queda la foto (ajustada sin recortar) dentro de un contenedor. */
fun marcoAjustado(contAncho: Float, contAlto: Float, aspecto: Float): Marco {
    if (aspecto <= 0f || contAncho <= 0f || contAlto <= 0f) return Marco(0f, 0f, contAncho, contAlto)
    val aspectoCont = contAncho / contAlto
    return if (aspecto > aspectoCont) {
        val alto = contAncho / aspecto
        Marco(0f, (contAlto - alto) / 2f, contAncho, alto)
    } else {
        val ancho = contAlto * aspecto
        Marco((contAncho - ancho) / 2f, 0f, ancho, contAlto)
    }
}

/** Texto que lleva el QR, o null si falta el dato. */
fun contenidoQr(tipo: TipoQr, valor: String): String? {
    val v = valor.trim()
    if (v.isEmpty()) return null
    return when (tipo) {
        TipoQr.INSTAGRAM -> {
            val usuario = usuarioInstagram(v)
            if (usuario.isEmpty()) null else "https://instagram.com/$usuario"
        }
        TipoQr.WHATSAPP -> {
            val digitos = v.filter { it.isDigit() }
            when {
                digitos.length < 10 -> null
                digitos.length == 10 -> "https://wa.me/52$digitos"
                else -> "https://wa.me/$digitos"
            }
        }
        TipoQr.ENLACE -> if (v.startsWith("http://") || v.startsWith("https://")) v else "https://$v"
    }
}

/** Saca el usuario de "@rene.iso", "rene.iso" o "https://instagram.com/rene.iso/?igsh=…". */
fun usuarioInstagram(valor: String): String =
    valor.trim()
        .substringAfter("instagram.com/")
        .substringBefore('?')
        .trim('/', ' ')
        .removePrefix("@")

fun leyendaQr(ajustes: Ajustes): String =
    ajustes.qrLeyenda.ifBlank {
        when (ajustes.qrTipo) {
            TipoQr.INSTAGRAM -> "Sígueme en Instagram"
            TipoQr.WHATSAPP -> "Escríbeme por WhatsApp"
            TipoQr.ENLACE -> "Escanéame"
        }
    }

/** Orden en que se muestran las fotos. */
fun crearOrden(cantidad: Int, aleatorio: Boolean, azar: Random = Random.Default): List<Int> {
    val lista = (0 until cantidad).toList()
    return if (aleatorio) lista.shuffled(azar) else lista
}

fun elegirTransicion(transicion: Transicion, azar: Random = Random.Default): TipoTransicion =
    when (transicion) {
        Transicion.AL_AZAR -> TipoTransicion.entries[azar.nextInt(TipoTransicion.entries.size)]
        Transicion.FUNDIDO -> TipoTransicion.FUNDIDO
        Transicion.DESLIZAR -> TipoTransicion.DESLIZAR
        Transicion.ZOOM -> TipoTransicion.ZOOM
    }

private data class Plantilla(val estilo: Estilo, val color: Int, val cola: Cola, val x: Float, val y: Float)

private val PLANTILLAS_FRASE = listOf(
    Plantilla(Estilo.GRITO, 1, Cola.NINGUNA, 0.5f, 0.84f),
    Plantilla(Estilo.DIALOGO, 0, Cola.ABAJO_DER, 0.3f, 0.18f),
    Plantilla(Estilo.CARTEL, 1, Cola.NINGUNA, 0.5f, 0.12f),
    Plantilla(Estilo.DIALOGO, 3, Cola.ABAJO_IZQ, 0.7f, 0.2f),
    Plantilla(Estilo.GRITO, 2, Cola.NINGUNA, 0.5f, 0.86f)
)

/** Globo para la frase número n de las que van rotando (cambia de estilo y lugar). */
fun globoParaFrase(frase: String, n: Int): Globo {
    val p = PLANTILLAS_FRASE[Math.floorMod(n, PLANTILLAS_FRASE.size)]
    return Globo(
        id = -1L - n,
        texto = frase,
        estilo = p.estilo,
        color = p.color,
        cola = p.cola,
        x = p.x,
        y = p.y,
        tamano = 1.1f
    )
}

fun nuevoId(): Long = System.currentTimeMillis() * 1000 + Random.nextInt(1000)
