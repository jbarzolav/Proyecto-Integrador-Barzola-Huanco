package com.ejemplo.publicarproducto

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.activity.viewModels
import androidx.core.view.WindowCompat
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.Modifier
import com.ejemplo.publicarproducto.view.navigation.PantallaRaiz
import com.ejemplo.publicarproducto.view.theme.PulgaTecTheme
import com.ejemplo.publicarproducto.viewmodel.AvisosConversacionViewModel
import com.ejemplo.publicarproducto.viewmodel.SesionViewModel

class MainActivity : ComponentActivity() {

    private val sesionViewModel: SesionViewModel by viewModels()
    private val avisosConversacionViewModel: AvisosConversacionViewModel by viewModels()

    private var tokenRecuperacion by mutableStateOf<String?>(null)
    private var recuperando by mutableStateOf(false)

    private var registrando by mutableStateOf(false)

    private fun recibirEnlace(intent: Intent?) {
        val uri = intent?.data ?: return
        if (intent.action == Intent.ACTION_VIEW && uri.scheme == "pulgatec" && uri.host == "restablecer") {
            tokenRecuperacion = uri.getQueryParameter("token") ?: ""
            recuperando = true
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        recibirEnlace(intent)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        recibirEnlace(intent)
        sesionViewModel.recargarYValidar()
        setContent {
            PulgaTecTheme {
                val sesionActiva = sesionViewModel.usuario != null
                SideEffect {
                    WindowCompat.getInsetsController(window, window.decorView)
                        .isAppearanceLightStatusBars = sesionActiva
                }
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    PantallaRaiz(
                        sesionViewModel = sesionViewModel,
                        avisosConversacionViewModel = avisosConversacionViewModel,
                        tokenRecuperacion = tokenRecuperacion,
                        recuperando = recuperando,
                        registrando = registrando,
                        onEstadoRecuperacion = { token, activa ->
                            tokenRecuperacion = token
                            recuperando = activa
                        },
                        onEstadoRegistro = { activa -> registrando = activa }
                    )
                }
            }
        }
    }
}




