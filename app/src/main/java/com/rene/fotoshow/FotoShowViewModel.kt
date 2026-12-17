package com.rene.fotoshow

import android.app.Application
import android.content.Intent
import android.net.Uri
import android.provider.DocumentsContract
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

sealed class Pantalla {
    data object Inicio : Pantalla()
    data class Editor(val uri: String) : Pantalla()
    data object Configuracion : Pantalla()
    data object Presentacion : Pantalla()
}

class FotoShowViewModel(app: Application) : AndroidViewModel(app) {

    private val almacen = Almacen(app)
    private val candado = Mutex()

    val fotos = mutableStateListOf<Foto>()
    var carpetas by mutableStateOf(listOf<String>())
        private set
    private var excluidas = listOf<String>()
    var ajustes by mutableStateOf(Ajustes())
        private set
    var cargado by mutableStateOf(false)
        private set
    var escaneando by mutableStateOf(false)
        private set
    var pantalla by mutableStateOf<Pantalla>(Pantalla.Inicio)

    init {
        viewModelScope.launch {
            val estado = withContext(Dispatchers.IO) { almacen.leer() }
            fotos.clear()
            fotos.addAll(estado.fotos)
            carpetas = estado.carpetas
            excluidas = estado.excluidas
            ajustes = estado.ajustes
            cargado = true
            reescanearCarpetas()
        }
    }

    private fun guardar() {
        val estado = Estado(fotos.toList(), carpetas, excluidas, ajustes)
        viewModelScope.launch(Dispatchers.IO) {
            candado.withLock {
                try {
                    almacen.escribir(estado)
                } catch (_: Exception) {
                }
            }
        }
    }

    private fun conservarPermiso(uri: Uri) {
        try {
            getApplication<Application>().contentResolver.takePersistableUriPermission(
                uri, Intent.FLAG_GRANT_READ_URI_PERMISSION
            )
        } catch (_: Exception) {
            // Algunos selectores no dan permiso permanente; la foto se ve mientras la app siga abierta.
        }
    }

    // ---------- Fotos ----------

    fun agregarFotos(uris: List<Uri>) {
        if (uris.isEmpty()) return
        val existentes = fotos.map { it.uri }.toMutableSet()
        uris.forEach { uri ->
            conservarPermiso(uri)
            val texto = uri.toString()
            if (texto !in existentes) {
                fotos.add(Foto(uri = texto))
                existentes.add(texto)
            }
        }
        guardar()
    }

    fun quitarFoto(uri: String) {
        val foto = fotos.firstOrNull { it.uri == uri } ?: return
        fotos.remove(foto)
        if (foto.carpeta != null) excluidas = excluidas + uri
        guardar()
    }

    fun quitarTodas() {
        excluidas = excluidas + fotos.filter { it.carpeta != null }.map { it.uri }
        fotos.clear()
        guardar()
    }

    fun moverFoto(uri: String, delta: Int) {
        val i = fotos.indexOfFirst { it.uri == uri }
        if (i < 0) return
        val j = (i + delta).coerceIn(0, fotos.size - 1)
        if (i == j) return
        val foto = fotos.removeAt(i)
        fotos.add(j, foto)
        guardar()
    }

    fun foto(uri: String): Foto? = fotos.firstOrNull { it.uri == uri }

    fun posicion(uri: String): Int = fotos.indexOfFirst { it.uri == uri }

    // ---------- Globos ----------

    private fun cambiarFoto(uri: String, cambio: (Foto) -> Foto) {
        val i = fotos.indexOfFirst { it.uri == uri }
        if (i < 0) return
        fotos[i] = cambio(fotos[i])
        guardar()
    }

    fun agregarGlobo(uri: String): Globo {
        val globo = Globo(
            id = nuevoId(),
            texto = ajustes.frases.firstOrNull() ?: "¡Acércate!",
            x = 0.5f,
            y = 0.25f
        )
        cambiarFoto(uri) { it.copy(globos = it.globos + globo) }
        return globo
    }

    fun actualizarGlobo(uri: String, globo: Globo) {
        cambiarFoto(uri) { f -> f.copy(globos = f.globos.map { if (it.id == globo.id) globo else it }) }
    }

    fun borrarGlobo(uri: String, id: Long) {
        cambiarFoto(uri) { f -> f.copy(globos = f.globos.filterNot { it.id == id }) }
    }

    // ---------- Ajustes ----------

    fun cambiarAjustes(cambio: (Ajustes) -> Ajustes) {
        ajustes = cambio(ajustes)
        guardar()
    }

    // ---------- Carpetas ----------

    fun agregarCarpeta(arbol: Uri) {
        try {
            getApplication<Application>().contentResolver.takePersistableUriPermission(
                arbol, Intent.FLAG_GRANT_READ_URI_PERMISSION
            )
        } catch (_: Exception) {
        }
        val texto = arbol.toString()
        if (texto !in carpetas) carpetas = carpetas + texto
        guardar()
        reescanearCarpetas()
    }

    fun quitarCarpeta(arbol: String) {
        carpetas = carpetas - arbol
        fotos.removeAll { it.carpeta == arbol }
        try {
            getApplication<Application>().contentResolver.releasePersistableUriPermission(
                Uri.parse(arbol), Intent.FLAG_GRANT_READ_URI_PERMISSION
            )
        } catch (_: Exception) {
        }
        guardar()
    }

    /** Busca fotos nuevas en las carpetas elegidas y quita las que ya no existen. */
    fun reescanearCarpetas() {
        val lista = carpetas
        if (lista.isEmpty()) return
        viewModelScope.launch {
            escaneando = true
            val encontradas = withContext(Dispatchers.IO) {
                lista.associateWith { leerImagenesDeCarpeta(it) }
            }
            for ((carpeta, uris) in encontradas) {
                if (uris == null) continue // sin permiso o carpeta borrada: no tocar nada
                val presentes = uris.toSet()
                fotos.removeAll { it.carpeta == carpeta && it.uri !in presentes }
                val yaEstan = fotos.map { it.uri }.toSet()
                uris.filter { it !in yaEstan && it !in excluidas }
                    .forEach { fotos.add(Foto(uri = it, carpeta = carpeta)) }
            }
            escaneando = false
            guardar()
        }
    }

    /** Fotos de una carpeta, de la más vieja a la más nueva. null si no se pudo leer. */
    private fun leerImagenesDeCarpeta(arbolTexto: String): List<String>? = try {
        val arbol = Uri.parse(arbolTexto)
        val idArbol = DocumentsContract.getTreeDocumentId(arbol)
        val hijos = DocumentsContract.buildChildDocumentsUriUsingTree(arbol, idArbol)
        val columnas = arrayOf(
            DocumentsContract.Document.COLUMN_DOCUMENT_ID,
            DocumentsContract.Document.COLUMN_MIME_TYPE,
            DocumentsContract.Document.COLUMN_LAST_MODIFIED
        )
        val resultado = mutableListOf<Pair<String, Long>>()
        getApplication<Application>().contentResolver.query(hijos, columnas, null, null, null)?.use { c ->
            while (c.moveToNext()) {
                val id = c.getString(0) ?: continue
                val tipo = c.getString(1) ?: ""
                val modificado = if (c.isNull(2)) 0L else c.getLong(2)
                if (tipo.startsWith("image/")) {
                    val uri = DocumentsContract.buildDocumentUriUsingTree(arbol, id)
                    resultado.add(uri.toString() to modificado)
                }
            }
        }
        resultado.sortedBy { it.second }.map { it.first }
    } catch (_: Exception) {
        null
    }

    fun nombreCarpeta(arbolTexto: String): String = try {
        val id = DocumentsContract.getTreeDocumentId(Uri.parse(arbolTexto))
        id.substringAfter(':').ifBlank { id }.substringAfterLast('/').ifBlank { "Carpeta" }
    } catch (_: Exception) {
        "Carpeta"
    }
}
