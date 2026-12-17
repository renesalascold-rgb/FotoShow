@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)

package com.rene.fotoshow.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.rene.fotoshow.Ajustes
import com.rene.fotoshow.Esquina
import com.rene.fotoshow.FotoShowViewModel
import com.rene.fotoshow.ModoFrases
import com.rene.fotoshow.Pantalla
import com.rene.fotoshow.TipoQr
import com.rene.fotoshow.Transicion
import com.rene.fotoshow.contenidoQr
import com.rene.fotoshow.leyendaQr
import kotlin.math.roundToInt

@Composable
fun PantallaAjustes(vm: FotoShowViewModel) {
    val a = vm.ajustes
    val cambiar: ((Ajustes) -> Ajustes) -> Unit = { vm.cambiarAjustes(it) }
    var confirmarVaciar by remember { mutableStateOf(false) }

    BackHandler { vm.pantalla = Pantalla.Inicio }

    Scaffold(
        topBar = {
            TopAppBar(
                navigationIcon = {
                    IconButton(onClick = { vm.pantalla = Pantalla.Inicio }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Atrás")
                    }
                },
                title = { Text("Ajustes") }
            )
        }
    ) { relleno ->
        Column(
            Modifier
                .padding(relleno)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // ---------- Presentación ----------
            Seccion("Presentación")
            Text("Segundos por foto: ${a.segundos}")
            Slider(
                value = a.segundos.toFloat(),
                onValueChange = { v -> cambiar { it.copy(segundos = v.roundToInt()) } },
                valueRange = 2f..15f,
                steps = 12
            )
            Etiqueta("Cómo cambian las fotos")
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Transicion.entries.forEach { t ->
                    FilterChip(
                        selected = a.transicion == t,
                        onClick = { cambiar { it.copy(transicion = t) } },
                        label = { Text(t.nombre) }
                    )
                }
            }
            Interruptor("Zoom lento sobre cada foto", a.kenBurns) { v -> cambiar { it.copy(kenBurns = v) } }
            Interruptor("Fotos en orden al azar", a.aleatorio) { v -> cambiar { it.copy(aleatorio = v) } }
            Interruptor(
                "Girar con el celular aunque tenga bloqueada la rotación",
                a.girarSiempre
            ) { v -> cambiar { it.copy(girarSiempre = v) } }

            // ---------- Frases ----------
            Seccion("Frases que van rotando")
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                ModoFrases.entries.forEach { m ->
                    FilterChip(
                        selected = a.modoFrases == m,
                        onClick = { cambiar { it.copy(modoFrases = m) } },
                        label = { Text(m.nombre) }
                    )
                }
            }
            Text("Cambian cada ${a.frasesCada} segundos")
            Slider(
                value = a.frasesCada.toFloat(),
                onValueChange = { v -> cambiar { it.copy(frasesCada = v.roundToInt()) } },
                valueRange = 2f..8f,
                steps = 5
            )
            a.frases.forEachIndexed { i, frase ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = frase,
                        onValueChange = { t ->
                            cambiar { aj ->
                                if (i < aj.frases.size) aj.copy(frases = aj.frases.toMutableList().also { it[i] = t }) else aj
                            }
                        },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = {
                        cambiar { aj -> aj.copy(frases = aj.frases.filterIndexed { j, _ -> j != i }) }
                    }) {
                        Icon(Icons.Filled.Delete, contentDescription = "Borrar frase")
                    }
                }
            }
            TextButton(onClick = { cambiar { it.copy(frases = it.frases + "") } }) {
                Icon(Icons.Filled.Add, contentDescription = null)
                Text(" Agregar frase")
            }

            // ---------- Marca de agua ----------
            Seccion("Marca de agua")
            Interruptor("Mostrar marca de agua", a.marcaActiva) { v -> cambiar { it.copy(marcaActiva = v) } }
            OutlinedTextField(
                value = a.marcaTexto,
                onValueChange = { t -> cambiar { it.copy(marcaTexto = t) } },
                label = { Text("Texto") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Etiqueta("Esquina")
            ElegirEsquina(a.marcaEsquina) { e -> cambiar { it.copy(marcaEsquina = e) } }
            Text("Qué tan visible: ${(a.marcaOpacidad * 100).roundToInt()} %")
            Slider(
                value = a.marcaOpacidad,
                onValueChange = { v -> cambiar { it.copy(marcaOpacidad = v) } },
                valueRange = 0.15f..1f
            )
            Interruptor(
                "Repetirla en diagonal sobre toda la foto (para que no la usen con captura)",
                a.marcaMosaico
            ) { v -> cambiar { it.copy(marcaMosaico = v) } }

            // ---------- QR ----------
            Seccion("Código QR")
            Interruptor("Mostrar QR en la presentación", a.qrActivo) { v -> cambiar { it.copy(qrActivo = v) } }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                TipoQr.entries.forEach { t ->
                    FilterChip(
                        selected = a.qrTipo == t,
                        onClick = { cambiar { it.copy(qrTipo = t) } },
                        label = { Text(t.nombre) }
                    )
                }
            }
            OutlinedTextField(
                value = a.qrValor,
                onValueChange = { t -> cambiar { it.copy(qrValor = t) } },
                label = {
                    Text(
                        when (a.qrTipo) {
                            TipoQr.INSTAGRAM -> "Tu usuario de Instagram"
                            TipoQr.WHATSAPP -> "Tu número de WhatsApp (10 dígitos)"
                            TipoQr.ENLACE -> "Enlace"
                        }
                    )
                },
                placeholder = {
                    Text(
                        when (a.qrTipo) {
                            TipoQr.INSTAGRAM -> "@usuario"
                            TipoQr.WHATSAPP -> "55 1234 5678"
                            TipoQr.ENLACE -> "ejemplo.com"
                        }
                    )
                },
                keyboardOptions = KeyboardOptions(
                    keyboardType = when (a.qrTipo) {
                        TipoQr.WHATSAPP -> KeyboardType.Phone
                        TipoQr.ENLACE -> KeyboardType.Uri
                        TipoQr.INSTAGRAM -> KeyboardType.Ascii
                    }
                ),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = a.qrLeyenda,
                onValueChange = { t -> cambiar { it.copy(qrLeyenda = t) } },
                label = { Text("Texto abajo del QR") },
                placeholder = { Text(leyendaQr(a.copy(qrLeyenda = ""))) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Etiqueta("Esquina")
            ElegirEsquina(a.qrEsquina) { e -> cambiar { it.copy(qrEsquina = e) } }

            val contenido = contenidoQr(a.qrTipo, a.qrValor)
            if (contenido != null) {
                val imagen = remember(contenido) { generarQr(contenido) }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    if (imagen != null) {
                        Image(
                            bitmap = imagen,
                            contentDescription = "Vista previa del QR",
                            filterQuality = FilterQuality.None,
                            modifier = Modifier
                                .size(120.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color.White)
                        )
                    }
                    Text(
                        "Lleva a:\n$contenido",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                Text(
                    "Escribe el dato de arriba para que salga el QR.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.secondary
                )
            }

            // ---------- Lista ----------
            Seccion("Lista de fotos")
            OutlinedButton(onClick = { confirmarVaciar = true }, enabled = vm.fotos.isNotEmpty()) {
                Text("Quitar todas las fotos de la lista")
            }
            Text(
                "No se borran de tu celular, solo salen de FotoShow.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(32.dp))
        }
    }

    if (confirmarVaciar) {
        AlertDialog(
            onDismissRequest = { confirmarVaciar = false },
            title = { Text("¿Quitar todas las fotos?") },
            text = { Text("Se quitan de FotoShow junto con sus globos. Tus fotos siguen en el celular.") },
            confirmButton = {
                TextButton(onClick = {
                    vm.quitarTodas()
                    confirmarVaciar = false
                }) { Text("Quitar todas") }
            },
            dismissButton = {
                TextButton(onClick = { confirmarVaciar = false }) { Text("Cancelar") }
            }
        )
    }
}

@Composable
private fun Seccion(titulo: String) {
    Column {
        Spacer(Modifier.height(10.dp))
        HorizontalDivider()
        Spacer(Modifier.height(10.dp))
        Text(
            titulo,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Black,
            color = MaterialTheme.colorScheme.primary
        )
    }
}

@Composable
private fun Etiqueta(texto: String) {
    Text(texto, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

@Composable
private fun Interruptor(texto: String, valor: Boolean, alCambiar: (Boolean) -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable { alCambiar(!valor) }
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(texto, modifier = Modifier.weight(1f).padding(end = 12.dp))
        Switch(checked = valor, onCheckedChange = alCambiar)
    }
}

@Composable
private fun ElegirEsquina(actual: Esquina, alElegir: (Esquina) -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Esquina.entries.forEach { e ->
            FilterChip(selected = actual == e, onClick = { alElegir(e) }, label = { Text(e.nombre) })
        }
    }
}
