package com.rene.fotoshow

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import com.rene.fotoshow.ui.PantallaAjustes
import com.rene.fotoshow.ui.PantallaEditor
import com.rene.fotoshow.ui.PantallaInicio
import com.rene.fotoshow.ui.PantallaPresentacion
import com.rene.fotoshow.ui.TemaFotoShow

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )
        setContent {
            TemaFotoShow {
                val vm: FotoShowViewModel = viewModel()
                Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    when (val p = vm.pantalla) {
                        Pantalla.Inicio -> PantallaInicio(vm)
                        is Pantalla.Editor -> PantallaEditor(vm, p.uri)
                        Pantalla.Configuracion -> PantallaAjustes(vm)
                        Pantalla.Presentacion -> PantallaPresentacion(vm)
                    }
                }
            }
        }
    }
}
