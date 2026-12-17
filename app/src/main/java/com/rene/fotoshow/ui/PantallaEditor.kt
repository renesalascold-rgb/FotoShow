@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)

package com.rene.fotoshow.ui

import android.content.res.Configuration
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.rene.fotoshow.Ajustes
import com.rene.fotoshow.Cola
import com.rene.fotoshow.Estilo
import com.rene.fotoshow.Foto
import com.rene.fotoshow.FotoShowViewModel
import com.rene.fotoshow.Globo
import com.rene.fotoshow.Marco
import com.rene.fotoshow.Pantalla
import com.rene.fotoshow.marcoAjustado

@Composable
fun PantallaEditor(vm: FotoShowViewModel, uri: String) {
    val foto = vm.foto(uri)
    if (foto == null) {
        LaunchedEffect(Unit) { vm.pantalla = Pantalla.Inicio }
        return
    }
    var seleccion by remember { mutableStateOf<Long?>(null) }
    var confirmarQuitar by remember { mutableStateOf(false) }
    val horizontal = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE
    val globoElegido = foto.globos.firstOrNull { it.id == seleccion }

    BackHandler {
        if (seleccion != null) seleccion = null else vm.pantalla = Pantalla.Inicio
    }

    Scaffold(
        topBar = {
            TopAppBar(
                navigationIcon = {
                    IconButton(onClick = { vm.pantalla = Pantalla.Inicio }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Atrás")
                    }
                },
                title = { Text("Foto ${vm.posicion(uri) + 1} de ${vm.fotos.size}") },
                actions = {
                    IconButton(onClick = { vm.moverFoto(uri, -1) }) {
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Mover antes")
                    }
                    IconButton(onClick = { vm.moverFoto(uri, 1) }) {
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Mover después")
                    }
                    IconButton(onClick = { confirmarQuitar = true }) {
                        Icon(Icons.Filled.Delete, contentDescription = "Quitar foto")
                    }
                }
            )
        }
    ) { relleno ->
        val area: @Composable (Modifier) -> Unit = { mod ->
            AreaFoto(
                foto = foto,
                ajustes = vm.ajustes,
                seleccion = seleccion,
                alSeleccionar = { seleccion = it },
                alMover = { vm.actualizarGlobo(uri, it) },
                modifier = mod
            )
        }
        val panel: @Composable (Modifier) -> Unit = { mod ->
            Surface(modifier = mod, color = MaterialTheme.colorScheme.surface) {
                if (globoElegido != null) {
                    PanelGlobo(
                        globo = globoElegido,
                        frases = vm.ajustes.frases.filter { it.isNotBlank() },
                        alCambiar = { vm.actualizarGlobo(uri, it) },
                        alBorrar = {
                            vm.borrarGlobo(uri, globoElegido.id)
                            seleccion = null
                        },
                        alTerminar = { seleccion = null }
                    )
                } else {
                    PanelSinSeleccion(
                        tieneGlobos = foto.globos.isNotEmpty(),
                        alAgregar = { seleccion = vm.agregarGlobo(uri).id }
                    )
                }
            }
        }
        if (horizontal) {
            Row(Modifier.padding(relleno).fillMaxSize()) {
                area(Modifier.weight(1f).fillMaxHeight())
                panel(Modifier.width(340.dp).fillMaxHeight())
            }
        } else {
            Column(Modifier.padding(relleno).fillMaxSize()) {
                area(Modifier.weight(1f).fillMaxWidth())
                panel(Modifier.fillMaxWidth().heightIn(max = 380.dp))
            }
        }
    }

    if (confirmarQuitar) {
        AlertDialog(
            onDismissRequest = { confirmarQuitar = false },
            title = { Text("¿Quitar esta foto de FotoShow?") },
            text = { Text("No se borra de tu celular, solo sale de la presentación.") },
            confirmButton = {
                TextButton(onClick = {
                    confirmarQuitar = false
                    vm.quitarFoto(uri)
                    vm.pantalla = Pantalla.Inicio
                }) { Text("Quitar") }
            },
            dismissButton = {
                TextButton(onClick = { confirmarQuitar = false }) { Text("Cancelar") }
            }
        )
    }
}

@Composable
private fun AreaFoto(
    foto: Foto,
    ajustes: Ajustes,
    seleccion: Long?,
    alSeleccionar: (Long?) -> Unit,
    alMover: (Globo) -> Unit,
    modifier: Modifier
) {
    BoxWithConstraints(modifier.background(Color.Black).clipToBounds()) {
        val ancho = constraints.maxWidth.toFloat()
        val alto = constraints.maxHeight.toFloat()
        var aspecto by remember(foto.uri) { mutableFloatStateOf(0f) }
        val marco = marcoAjustado(ancho, alto, aspecto)
        val alSeleccionarActual by rememberUpdatedState(alSeleccionar)

        AsyncImage(
            model = Uri.parse(foto.uri),
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(Unit) { detectTapGestures { alSeleccionarActual(null) } },
            onSuccess = { estado ->
                val d = estado.result.drawable
                if (d.intrinsicWidth > 0 && d.intrinsicHeight > 0) {
                    aspecto = d.intrinsicWidth.toFloat() / d.intrinsicHeight
                }
            }
        )
        if (aspecto > 0f) {
            MarcaDeAgua(ajustes, marco)
            foto.globos.forEach { g ->
                key(g.id) {
                    GloboEditable(
                        globo = g,
                        marco = marco,
                        seleccionado = g.id == seleccion,
                        alSeleccionar = alSeleccionar,
                        alMover = alMover
                    )
                }
            }
        }
    }
}

@Composable
private fun GloboEditable(
    globo: Globo,
    marco: Marco,
    seleccionado: Boolean,
    alSeleccionar: (Long?) -> Unit,
    alMover: (Globo) -> Unit
) {
    var x by remember(globo.id) { mutableFloatStateOf(globo.x) }
    var y by remember(globo.id) { mutableFloatStateOf(globo.y) }
    LaunchedEffect(globo.x, globo.y) {
        x = globo.x
        y = globo.y
    }
    val marcoActual by rememberUpdatedState(marco)
    val globoActual by rememberUpdatedState(globo)
    val alSeleccionarActual by rememberUpdatedState(alSeleccionar)
    val alMoverActual by rememberUpdatedState(alMover)

    GloboComic(
        globo = globo,
        base = marco.base,
        seleccionado = seleccionado,
        modifier = Modifier
            .ubicarEn(marco.x + x * marco.ancho, marco.y + y * marco.alto)
            .pointerInput(globo.id) {
                detectDragGestures(
                    onDragStart = { alSeleccionarActual(globoActual.id) },
                    onDragEnd = { alMoverActual(globoActual.copy(x = x, y = y)) },
                    onDragCancel = { alMoverActual(globoActual.copy(x = x, y = y)) }
                ) { cambio, arrastre ->
                    cambio.consume()
                    val m = marcoActual
                    if (m.ancho > 0f && m.alto > 0f) {
                        x = (x + arrastre.x / m.ancho).coerceIn(0f, 1f)
                        y = (y + arrastre.y / m.alto).coerceIn(0f, 1f)
                    }
                }
            }
            .pointerInput(globo.id) {
                detectTapGestures { alSeleccionarActual(globoActual.id) }
            }
    )
}

@Composable
private fun PanelSinSeleccion(tieneGlobos: Boolean, alAgregar: () -> Unit) {
    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Button(onClick = alAgregar, modifier = Modifier.fillMaxWidth()) {
            Icon(Icons.Filled.Add, contentDescription = null)
            Text("  Agregar globo")
        }
        Text(
            if (tieneGlobos) "Toca un globo para cambiarlo, o arrástralo para moverlo."
            else "Esta foto no tiene globos: en la presentación le salen las frases que van rotando.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun Titulo(texto: String) {
    Text(texto, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
}

@Composable
private fun PanelGlobo(
    globo: Globo,
    frases: List<String>,
    alCambiar: (Globo) -> Unit,
    alBorrar: () -> Unit,
    alTerminar: () -> Unit
) {
    Column(
        Modifier
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        OutlinedTextField(
            value = globo.texto,
            onValueChange = { alCambiar(globo.copy(texto = it)) },
            label = { Text("Texto del globo") },
            maxLines = 3,
            modifier = Modifier.fillMaxWidth()
        )
        if (frases.isNotEmpty()) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                frases.forEach { f ->
                    SuggestionChip(onClick = { alCambiar(globo.copy(texto = f)) }, label = { Text(f) })
                }
            }
        }

        Titulo("Estilo")
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Estilo.entries.forEach { e ->
                FilterChip(
                    selected = globo.estilo == e,
                    onClick = { alCambiar(globo.copy(estilo = e)) },
                    label = { Text(e.nombre) }
                )
            }
        }

        Titulo("Color")
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            COLORES_GLOBO.forEachIndexed { i, c ->
                val elegido = i == globo.color
                Spacer(
                    Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(c.fondo)
                        .border(
                            width = if (elegido) 3.dp else 1.dp,
                            color = if (elegido) Amarillo else Color.Gray,
                            shape = CircleShape
                        )
                        .clickable { alCambiar(globo.copy(color = i)) }
                )
            }
        }

        if (globo.estilo == Estilo.DIALOGO || globo.estilo == Estilo.PENSAMIENTO) {
            Titulo("Colita")
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Cola.entries.forEach { c ->
                    FilterChip(
                        selected = globo.cola == c,
                        onClick = { alCambiar(globo.copy(cola = c)) },
                        label = { Text(c.nombre) }
                    )
                }
            }
        }

        Titulo("Tamaño")
        Slider(
            value = globo.tamano,
            onValueChange = { alCambiar(globo.copy(tamano = it)) },
            valueRange = 0.5f..2f
        )

        Row(verticalAlignment = Alignment.CenterVertically) {
            OutlinedButton(onClick = alBorrar) {
                Icon(Icons.Filled.Delete, contentDescription = null)
                Text(" Borrar globo")
            }
            Spacer(Modifier.weight(1f))
            Button(onClick = alTerminar) { Text("Listo") }
        }
    }
}
