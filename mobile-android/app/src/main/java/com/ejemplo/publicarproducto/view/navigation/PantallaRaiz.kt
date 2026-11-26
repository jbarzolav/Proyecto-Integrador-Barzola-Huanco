package com.ejemplo.publicarproducto.view.navigation

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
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
import androidx.compose.ui.Modifier
import com.ejemplo.publicarproducto.view.LoginScreen
import com.ejemplo.publicarproducto.view.PantallaIntro
import com.ejemplo.publicarproducto.view.RecuperacionScreen
import com.ejemplo.publicarproducto.view.RegistroScreen
import com.ejemplo.publicarproducto.view.components.DialogoCerrarSesion
import com.ejemplo.publicarproducto.viewmodel.AvisosConversacionViewModel
import com.ejemplo.publicarproducto.viewmodel.LogoutUiState
import com.ejemplo.publicarproducto.viewmodel.SesionViewModel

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
    onEstadoRegistro: (activa: Boolean) -> Unit
) {
    var mostrarDialogoLogout by remember { mutableStateOf(false) }
    var introMostrada by remember { mutableStateOf(recuperando || registrando) }
    val usuario = sesionViewModel.usuario
    LaunchedEffect(recuperando, registrando) {
        if (recuperando || registrando) introMostrada = true
    }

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
                    when {
                        recuperando -> RecuperacionScreen(
                            token = tokenRecuperacion,
                            onVolver = {
                                onEstadoRecuperacion(null, false)
                                sesionViewModel.volverAlLogin()
                            }
                        )

                        sesionViewModel.validando -> Text("Validando sesión...")

                        registrando -> RegistroScreen(
                            onVolver = {
                                onEstadoRegistro(false)
                                sesionViewModel.volverAlLogin()
                            },
                            onCuentaCreada = {
                                onEstadoRegistro(false)
                                sesionViewModel.recargarYValidar()
                            }
                        )

                        usuario == null -> LoginScreen(
                            onLoginExitoso = { sesionViewModel.recargarYValidar() },
                            onRecuperarAcceso = { onEstadoRecuperacion(null, true) },
                            onCrearCuenta = { onEstadoRegistro(true) }
                        )

                        else -> AppNavegacion(
                            usuario = usuario,
                            sesionViewModel = sesionViewModel,
                            avisosConversacionViewModel = avisosConversacionViewModel,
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






