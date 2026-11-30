package com.ejemplo.publicarproducto

import android.content.Intent
import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.activity.viewModels
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.view.WindowCompat
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import com.ejemplo.publicarproducto.view.navigation.PantallaRaiz
import com.ejemplo.publicarproducto.view.theme.PulgaTecTheme
import com.ejemplo.publicarproducto.viewmodel.AvisosConversacionViewModel
import com.ejemplo.publicarproducto.viewmodel.SesionViewModel

class MainActivity : ComponentActivity() {

    private val sesionViewModel: SesionViewModel by viewModels()
    private val avisosConversacionViewModel: AvisosConversacionViewModel by viewModels()
    private val permisoNotificaciones = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { }

    private var tokenRecuperacion by mutableStateOf<String?>(null)
    private var recuperando by mutableStateOf(false)

    private var registrando by mutableStateOf(false)
    private var abrirNotificaciones by mutableStateOf(false)
    private var avisoSistema by mutableStateOf<Intent?>(null)

    private fun recibirEnlace(intent: Intent?) {
        if (intent?.getBooleanExtra("abrir_notificaciones", false) == true) {
            avisoSistema = intent
            abrirNotificaciones = true
        }
        val uri = intent?.data ?: return
        if (intent.action == Intent.ACTION_VIEW && uri.scheme == "pulgatec" && uri.host == "restablecer") {
            tokenRecuperacion = uri.getQueryParameter("token") ?: ""
            recuperando = true
        }
    }

    /** El permiso se solicita al terminar las preferencias, no al abrir la app. */
    private fun solicitarPermisoNotificacionesDespuesDelOnboarding() {
        if (Build.VERSION.SDK_INT < 33 ||
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        ) return
        val preferencias = getSharedPreferences("pulgatec_notificaciones_sistema", MODE_PRIVATE)
        if (preferencias.getBoolean("permiso_solicitado_post_onboarding", false)) return
        preferencias.edit().putBoolean("permiso_solicitado_post_onboarding", true).apply()
        permisoNotificaciones.launch(Manifest.permission.POST_NOTIFICATIONS)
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
                // El amarillo del catálogo también llega a la barra del sistema,
                // como en la referencia; así no queda una franja blanca separando el encabezado.
                val colorBarraEstado = MaterialTheme.colorScheme.secondary.toArgb()
                val colorBarraNavegacion = MaterialTheme.colorScheme.surface.toArgb()
                SideEffect {
                    WindowCompat.getInsetsController(window, window.decorView)
                        .isAppearanceLightStatusBars = true
                    window.statusBarColor = colorBarraEstado
                    window.navigationBarColor = colorBarraNavegacion
                    WindowCompat.getInsetsController(window, window.decorView).isAppearanceLightNavigationBars = true
                }
                Surface(
                    // Reserva espacio para el teclado en todas las pantallas
                    // (búsqueda, filtros, formularios y chats) para que no
                    // cubra el contenido enfocado.
                    modifier = Modifier.fillMaxSize().imePadding(),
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
                        onEstadoRegistro = { activa -> registrando = activa },
                        abrirNotificaciones = abrirNotificaciones,
                        avisoSistema = avisoSistema,
                        onNotificacionesAbiertas = { abrirNotificaciones = false },
                        onPreferenciasCompletadas = ::solicitarPermisoNotificacionesDespuesDelOnboarding
                    )
                }
            }
        }
    }
}
