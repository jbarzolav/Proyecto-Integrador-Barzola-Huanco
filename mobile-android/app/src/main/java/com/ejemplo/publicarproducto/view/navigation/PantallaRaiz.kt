package com.ejemplo.publicarproducto.view.navigation

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import com.ejemplo.publicarproducto.view.LoginScreen
import com.ejemplo.publicarproducto.view.PantallaIntro
import com.ejemplo.publicarproducto.view.PreferenciasInicialesScreen
import com.ejemplo.publicarproducto.view.RecuperacionScreen
import com.ejemplo.publicarproducto.view.RegistroScreen
import com.ejemplo.publicarproducto.view.components.DialogoCerrarSesion
import com.ejemplo.publicarproducto.model.UsuarioRolResponse
import com.ejemplo.publicarproducto.viewmodel.AvisosConversacionViewModel
import com.ejemplo.publicarproducto.viewmodel.LogoutUiState
import com.ejemplo.publicarproducto.viewmodel.SesionViewModel

private data class RutaRaiz(val tipo: String, val usuario: UsuarioRolResponse? = null) {
    val clave: String get() = if (tipo == "app" || tipo == "preferencias") "$tipo:${usuario?.id}" else tipo
}

/**
 * Raíz de la interfaz de PulgaTec.
 *
 * Decide qué mostrar según el estado de sesión publicado por
 * [SesionViewModel]: recuperación de acceso (HU 22), validación de sesión,
 * registro (HU 26), inicio de sesión (HU 21) o la navegación principal.
 */
@Composable
fun PantallaRaiz(
    sesionViewModel: SesionViewModel,
    avisosConversacionViewModel: AvisosConversacionViewModel,
    tokenRecuperacion: String?,
    recuperando: Boolean,
    registrando: Boolean,
    onEstadoRecuperacion: (token: String?, activa: Boolean) -> Unit,
    onEstadoRegistro: (activa: Boolean) -> Unit,
    abrirNotificaciones: Boolean = false,
    onNotificacionesAbiertas: () -> Unit = {},
    onPreferenciasCompletadas: () -> Unit = {}
) {
    var mostrarDialogoLogout by remember { mutableStateOf(false) }
    var introMostrada by remember { mutableStateOf(recuperando || registrando) }
    val usuario = sesionViewModel.usuario
    val contexto = LocalContext.current
    val preferencias = remember(usuario?.id) {
        contexto.getSharedPreferences("pulgatec_preferencias", android.content.Context.MODE_PRIVATE)
    }
    val necesitaPreferencias = usuario?.rol in setOf("CLIENTE", "VENDEDOR")
    var preferenciasCompletadas by remember(usuario?.id) {
        mutableStateOf(
            usuario == null || !necesitaPreferencias ||
                preferencias.getBoolean("intereses_completados_${usuario.id}", false)
        )
    }
    LaunchedEffect(recuperando, registrando) {
        if (recuperando || registrando) introMostrada = true
    }
    val rutaActual = when {
        recuperando -> RutaRaiz("recuperacion")
        sesionViewModel.validando -> RutaRaiz("validando")
        registrando -> RutaRaiz("registro")
        usuario == null -> RutaRaiz("login")
        necesitaPreferencias && !preferenciasCompletadas -> RutaRaiz("preferencias", usuario)
        else -> RutaRaiz("app", usuario)
    }
    val estadosRaiz = rememberSaveableStateHolder()

    Column(modifier = Modifier.fillMaxSize()) {
        sesionViewModel.aviso
            ?.takeIf { it != "No tienes permiso para realizar esta acción." }
            ?.let { aviso -> Text(aviso, color = MaterialTheme.colorScheme.error) }
        Box(modifier = Modifier.weight(1f)) {
            AnimatedContent(
                targetState = usuario == null && !sesionViewModel.validando &&
                    !recuperando && !registrando && !introMostrada,
                modifier = Modifier.fillMaxSize(),
                transitionSpec = {
                    (fadeIn(tween(750)) + slideInVertically(tween(750)) { it / 18 }) togetherWith
                        fadeOut(tween(650))
                },
                label = "intro a la aplicación"
            ) { mostrarIntro ->
                if (mostrarIntro) {
                    PantallaIntro(onFinalizar = { introMostrada = true })
                } else {
                    AnimatedContent(
                        targetState = rutaActual,
                        contentKey = { it.clave },
                        modifier = Modifier.fillMaxSize(),
                        transitionSpec = {
                            (fadeIn(tween(170)) + scaleIn(initialScale = 0.99f, animationSpec = tween(190))) togetherWith
                                (fadeOut(tween(120)) + scaleOut(targetScale = 1.005f, animationSpec = tween(150)))
                        },
                        label = "cambio suave de acceso"
                    ) { ruta ->
                        estadosRaiz.SaveableStateProvider(ruta.clave) {
                    when (ruta.tipo) {
                        "recuperacion" -> RecuperacionScreen(
                            token = tokenRecuperacion,
                            onVolver = {
                                onEstadoRecuperacion(null, false)
                                sesionViewModel.volverAlLogin()
                            }
                        )

                        "validando" -> Text("Validando sesión...")

                        "registro" -> RegistroScreen(
                            onVolver = {
                                onEstadoRegistro(false)
                                sesionViewModel.volverAlLogin()
                            },
                            onCuentaCreada = {
                                onEstadoRegistro(false)
                                sesionViewModel.recargarYValidar()
                            }
                        )

                        "login" -> LoginScreen(
                            onLoginExitoso = { sesionViewModel.recargarYValidar() },
                            onRecuperarAcceso = { onEstadoRecuperacion(null, true) },
                            onCrearCuenta = { onEstadoRegistro(true) }
                        )

                        "preferencias" -> {
                            val usuarioPreferencias = requireNotNull(ruta.usuario)
                            PreferenciasInicialesScreen(
                            rol = usuarioPreferencias.rol,
                            seleccionInicial = preferencias.getStringSet("categorias_${usuarioPreferencias.id}", emptySet()).orEmpty(),
                            onContinuar = { categorias ->
                                preferencias.edit()
                                    .putStringSet("categorias_${usuarioPreferencias.id}", categorias)
                                    .putBoolean("intereses_completados_${usuarioPreferencias.id}", true)
                                    .apply()
                                // Esta selección reemplaza la bienvenida antigua de accesos rápidos.
                                contexto.getSharedPreferences("pulgatec_onboarding", android.content.Context.MODE_PRIVATE)
                                    .edit().putBoolean("completado_${usuarioPreferencias.id}", true).apply()
                                preferenciasCompletadas = true
                                onPreferenciasCompletadas()
                            }
                            )
                        }

                        else -> AppNavegacion(
                            usuario = requireNotNull(ruta.usuario),
                            sesionViewModel = sesionViewModel,
                            avisosConversacionViewModel = avisosConversacionViewModel,
                            abrirNotificaciones = abrirNotificaciones,
                            onNotificacionesAbiertas = onNotificacionesAbiertas,
                            onCerrarSesion = {
                                sesionViewModel.reiniciarEstadoLogout()
                                mostrarDialogoLogout = true
                            }
                        )
                    }
                        }
                    }
                }
            }
        }
    }

    if (mostrarDialogoLogout) {
        DialogoCerrarSesion(
            estado = sesionViewModel.logoutState,
            onConfirmar = { sesionViewModel.cerrarSesion() },
            onDismiss = {
                if (sesionViewModel.logoutState !is LogoutUiState.Loading) {
                    mostrarDialogoLogout = false
                    sesionViewModel.reiniciarEstadoLogout()
                }
            },
            onCancelar = { mostrarDialogoLogout = false }
        )
    }
}






