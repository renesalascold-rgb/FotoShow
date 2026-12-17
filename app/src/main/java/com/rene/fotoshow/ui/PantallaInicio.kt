@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)

package com.rene.fotoshow.ui

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.rene.fotoshow.Foto
import com.rene.fotoshow.FotoShowViewModel
import com.rene.fotoshow.Pantalla
import com.rene.fotoshow.TipoQr

@Composable
fun PantallaInicio(vm: FotoShowViewModel) {
    val selectorFotos = rememberLauncherForActivityResult(
        ActivityResultContracts.PickMultipleVisualMedia()
    ) { uris -> vm.agregarFotos(uris) }
    val selectorCarpeta = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocumentTree()
    ) { uri -> if (uri != null) vm.agregarCarpeta(uri) }

    val elegirFotos: () -> Unit = {
        selectorFotos.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
    }
    val elegirCarpeta: () -> Unit = { selectorCarpeta.launch(null) }
    var carpetaPorQuitar by remember { mutableStateOf<String?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("FotoShow", fontWeight = FontWeight.Black) },
                actions = {
                    IconButton(onClick = { vm.pantalla = Pantalla.Configuracion }) {
                        Icon(Icons.Filled.Settings, contentDescription = "Ajustes")
                    }
                }
            )
        },
        floatingActionButton = {
            if (vm.fotos.isNotEmpty()) {
                ExtendedFloatingActionButton(
                    onClick = { vm.pantalla = Pantalla.Presentacion },
                    icon = { Icon(Icons.Filled.PlayArrow, contentDescription = null) },
                    text = { Text("Presentar", fontWeight = FontWeight.Bold) }
                )
            }
        }
    ) { relleno ->
        when {
            !vm.cargado -> Box(Modifier.fillMaxSize().padding(relleno), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }

            vm.fotos.isEmpty() && vm.carpetas.isEmpty() -> Vacio(
                modifier = Modifier.fillMaxSize().padding(relleno),
                elegirFotos = elegirFotos,
                elegirCarpeta = elegirCarpeta
            )

            else -> LazyVerticalGrid(
                columns = GridCells.Adaptive(108.dp),
                modifier = Modifier.fillMaxSize().padding(relleno),
                contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 4.dp, bottom = 100.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Encabezado(
                        vm = vm,
                        elegirFotos = elegirFotos,
                        elegirCarpeta = elegirCarpeta,
                        pedirQuitarCarpeta = { carpetaPorQuitar = it }
                    )
                }
                items(vm.fotos, key = { it.uri }) { foto ->
                    Miniatura(foto) { vm.pantalla = Pantalla.Editor(foto.uri) }
                }
            }
        }
    }

    val porQuitar = carpetaPorQuitar
    if (porQuitar != null) {
        AlertDialog(
            onDismissRequest = { carpetaPorQuitar = null },
            title = { Text("¿Quitar la carpeta ${vm.nombreCarpeta(porQuitar)}?") },
            text = { Text("Sus fotos salen de FotoShow, pero no se borran de tu celular.") },
            confirmButton = {
                TextButton(onClick = {
                    vm.quitarCarpeta(porQuitar)
                    carpetaPorQuitar = null
                }) { Text("Quitar") }
            },
            dismissButton = {
                TextButton(onClick = { carpetaPorQuitar = null }) { Text("Cancelar") }
            }
        )
    }
}

@Composable
private fun Vacio(modifier: Modifier, elegirFotos: () -> Unit, elegirCarpeta: () -> Unit) {
    Column(
        modifier = modifier.padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text("💬📷", fontSize = 56.sp)
        Spacer(Modifier.height(16.dp))
        Text(
            "Elige las fotos que quieres mostrar",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(24.dp))
        Button(onClick = elegirFotos, modifier = Modifier.fillMaxWidth()) {
            Icon(Icons.Filled.Add, contentDescription = null)
            Text("  Elegir fotos")
        }
        Spacer(Modifier.height(8.dp))
        OutlinedButton(onClick = elegirCarpeta, modifier = Modifier.fillMaxWidth()) {
            Text("Elegir una carpeta")
        }
        Spacer(Modifier.height(12.dp))
        Text(
            "Con una carpeta, las fotos nuevas que guardes ahí se agregan solas.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun Encabezado(
    vm: FotoShowViewModel,
    elegirFotos: () -> Unit,
    elegirCarpeta: () -> Unit,
    pedirQuitarCarpeta: (String) -> Unit
) {
    Column(Modifier.fillMaxWidth().padding(bottom = 6.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Button(onClick = elegirFotos) {
                Icon(Icons.Filled.Add, contentDescription = null)
                Text(" Fotos")
            }
            OutlinedButton(onClick = elegirCarpeta) { Text("+ Carpeta") }
            if (vm.carpetas.isNotEmpty()) {
                if (vm.escaneando) {
                    CircularProgressIndicator(Modifier.size(24.dp), strokeWidth = 2.dp)
                } else {
                    IconButton(onClick = { vm.reescanearCarpetas() }) {
                        Icon(Icons.Filled.Refresh, contentDescription = "Buscar fotos nuevas")
                    }
                }
            }
        }

        if (vm.carpetas.isNotEmpty()) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                vm.carpetas.forEach { carpeta ->
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                            .padding(start = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("📁 " + vm.nombreCarpeta(carpeta), style = MaterialTheme.typography.labelLarge)
                        IconButton(onClick = { pedirQuitarCarpeta(carpeta) }, modifier = Modifier.size(36.dp)) {
                            Icon(Icons.Filled.Close, contentDescription = "Quitar carpeta", modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }

        val aj = vm.ajustes
        if (aj.qrActivo && aj.qrValor.isBlank()) {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(Modifier.padding(start = 16.dp, end = 4.dp, top = 6.dp, bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    val dato = if (aj.qrTipo == TipoQr.WHATSAPP) "tu número" else if (aj.qrTipo == TipoQr.INSTAGRAM) "tu usuario de Instagram" else "tu enlace"
                    Text(
                        "Para que salga tu QR, escribe $dato en Ajustes.",
                        modifier = Modifier.weight(1f),
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        style = MaterialTheme.typography.bodyMedium
                    )
                    TextButton(onClick = { vm.pantalla = Pantalla.Configuracion }) { Text("Ir") }
                }
            }
        }

        Text(
            if (vm.fotos.isEmpty()) "Esa carpeta todavía no tiene fotos."
            else "${vm.fotos.size} fotos · toca una para ponerle globos",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun Miniatura(foto: Foto, alTocar: () -> Unit) {
    val contexto = LocalContext.current
    Box(
        Modifier
            .aspectRatio(1f)
            .clip(RoundedCornerShape(10.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .clickable(onClick = alTocar)
    ) {
        AsyncImage(
            model = ImageRequest.Builder(contexto)
                .data(Uri.parse(foto.uri))
                .size(320)
                .crossfade(true)
                .build(),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        if (foto.globos.isNotEmpty()) {
            Text(
                "💬 ${foto.globos.size}",
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(5.dp)
                    .clip(RoundedCornerShape(50))
                    .background(Amarillo)
                    .padding(horizontal = 7.dp, vertical = 2.dp),
                color = Tinta,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}
