package cl.duoc.mascotas

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import cl.duoc.mascotas.repository.SettingsRepository
import cl.duoc.mascotas.ui.theme.MascotaTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val app = application as MascotaApplication
        val factory = viewModelFactory {
            initializer {
                cl.duoc.mascotas.viewmodel.ChlorineViewModel(app, app.chlorineRepository)
            }
        }
        setContent {
            val vm: cl.duoc.mascotas.viewmodel.ChlorineViewModel = viewModel(factory = factory)
            val dark by SettingsRepository(app).darkTheme.collectAsStateWithLifecycle(false)
            MascotaTheme(dark) {
                cl.duoc.mascotas.ui.screens.ChlorineScreens(vm)
            }
        }
    }
}
