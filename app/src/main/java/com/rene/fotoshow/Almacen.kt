package com.rene.fotoshow

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/** Todo lo que se guarda en el celular. */
data class Estado(
    val fotos: List<Foto> = emptyList(),
    val carpetas: List<String> = emptyList(),
    val excluidas: List<String> = emptyList(),
    val ajustes: Ajustes = Ajustes()
)

/** Guarda y lee el estado en un archivo JSON dentro de la app. */
class Almacen(context: Context) {
    private val archivo = File(context.filesDir, "fotoshow.json")

    fun leer(): Estado = try {
        if (!archivo.exists()) Estado() else estadoDeJson(JSONObject(archivo.readText()))
    } catch (e: Exception) {
        Estado()
    }

    fun escribir(estado: Estado) {
        val temporal = File(archivo.parentFile, "fotoshow.json.tmp")
        temporal.writeText(estadoAJson(estado).toString())
        if (!temporal.renameTo(archivo)) {
            archivo.writeText(temporal.readText())
            temporal.delete()
        }
    }
}

private inline fun <reified T : Enum<T>> enumDe(texto: String?, porDefecto: T): T =
    if (texto == null) porDefecto
    else enumValues<T>().firstOrNull { it.name == texto } ?: porDefecto

private fun listaDeTexto(arreglo: JSONArray?): List<String> {
    if (arreglo == null) return emptyList()
    return (0 until arreglo.length()).map { arreglo.optString(it) }
}

fun estadoAJson(e: Estado): JSONObject = JSONObject().apply {
    put("version", 1)
    put("fotos", JSONArray().apply { e.fotos.forEach { put(fotoAJson(it)) } })
    put("carpetas", JSONArray(e.carpetas))
    put("excluidas", JSONArray(e.excluidas))
    put("ajustes", ajustesAJson(e.ajustes))
}

fun estadoDeJson(o: JSONObject): Estado {
    val fotosJson = o.optJSONArray("fotos") ?: JSONArray()
    val fotos = (0 until fotosJson.length()).mapNotNull { i ->
        fotosJson.optJSONObject(i)?.let { fotoDeJson(it) }
    }
    return Estado(
        fotos = fotos,
        carpetas = listaDeTexto(o.optJSONArray("carpetas")),
        excluidas = listaDeTexto(o.optJSONArray("excluidas")),
        ajustes = o.optJSONObject("ajustes")?.let { ajustesDeJson(it) } ?: Ajustes()
    )
}

private fun fotoAJson(f: Foto): JSONObject = JSONObject().apply {
    put("uri", f.uri)
    if (f.carpeta != null) put("carpeta", f.carpeta)
    put("globos", JSONArray().apply { f.globos.forEach { put(globoAJson(it)) } })
}

private fun fotoDeJson(o: JSONObject): Foto? {
    val uri = o.optString("uri", "")
    if (uri.isEmpty()) return null
    val globosJson = o.optJSONArray("globos") ?: JSONArray()
    val globos = (0 until globosJson.length()).mapNotNull { i ->
        globosJson.optJSONObject(i)?.let { globoDeJson(it) }
    }
    val carpeta = if (o.has("carpeta")) o.optString("carpeta") else null
    return Foto(uri = uri, carpeta = carpeta, globos = globos)
}

private fun globoAJson(g: Globo): JSONObject = JSONObject().apply {
    put("id", g.id)
    put("texto", g.texto)
    put("estilo", g.estilo.name)
    put("color", g.color)
    put("cola", g.cola.name)
    put("x", g.x.toDouble())
    put("y", g.y.toDouble())
    put("tamano", g.tamano.toDouble())
}

private fun globoDeJson(o: JSONObject): Globo = Globo(
    id = o.optLong("id", nuevoId()),
    texto = o.optString("texto", ""),
    estilo = enumDe(o.optString("estilo"), Estilo.DIALOGO),
    color = o.optInt("color", 0),
    cola = enumDe(o.optString("cola"), Cola.ABAJO_IZQ),
    x = o.optDouble("x", 0.5).toFloat(),
    y = o.optDouble("y", 0.5).toFloat(),
    tamano = o.optDouble("tamano", 1.0).toFloat()
)

private fun ajustesAJson(a: Ajustes): JSONObject = JSONObject().apply {
    put("segundos", a.segundos)
    put("transicion", a.transicion.name)
    put("kenBurns", a.kenBurns)
    put("aleatorio", a.aleatorio)
    put("girarSiempre", a.girarSiempre)
    put("modoFrases", a.modoFrases.name)
    put("frasesCada", a.frasesCada)
    put("frases", JSONArray(a.frases))
    put("marcaActiva", a.marcaActiva)
    put("marcaTexto", a.marcaTexto)
    put("marcaEsquina", a.marcaEsquina.name)
    put("marcaOpacidad", a.marcaOpacidad.toDouble())
    put("marcaMosaico", a.marcaMosaico)
    put("qrActivo", a.qrActivo)
    put("qrTipo", a.qrTipo.name)
    put("qrValor", a.qrValor)
    put("qrLeyenda", a.qrLeyenda)
    put("qrEsquina", a.qrEsquina.name)
}

private fun ajustesDeJson(o: JSONObject): Ajustes {
    val d = Ajustes()
    return Ajustes(
        segundos = o.optInt("segundos", d.segundos),
        transicion = enumDe(o.optString("transicion"), d.transicion),
        kenBurns = o.optBoolean("kenBurns", d.kenBurns),
        aleatorio = o.optBoolean("aleatorio", d.aleatorio),
        girarSiempre = o.optBoolean("girarSiempre", d.girarSiempre),
        modoFrases = enumDe(o.optString("modoFrases"), d.modoFrases),
        frasesCada = o.optInt("frasesCada", d.frasesCada),
        frases = if (o.has("frases")) listaDeTexto(o.optJSONArray("frases")) else d.frases,
        marcaActiva = o.optBoolean("marcaActiva", d.marcaActiva),
        marcaTexto = o.optString("marcaTexto", d.marcaTexto),
        marcaEsquina = enumDe(o.optString("marcaEsquina"), d.marcaEsquina),
        marcaOpacidad = o.optDouble("marcaOpacidad", d.marcaOpacidad.toDouble()).toFloat(),
        marcaMosaico = o.optBoolean("marcaMosaico", d.marcaMosaico),
        qrActivo = o.optBoolean("qrActivo", d.qrActivo),
        qrTipo = enumDe(o.optString("qrTipo"), d.qrTipo),
        qrValor = o.optString("qrValor", d.qrValor),
        qrLeyenda = o.optString("qrLeyenda", d.qrLeyenda),
        qrEsquina = enumDe(o.optString("qrEsquina"), d.qrEsquina)
    )
}
