package com.ejemplo.publicarproducto.view

import com.ejemplo.publicarproducto.view.theme.CiruelaSuperficie
import com.ejemplo.publicarproducto.view.theme.RojoPulgaTecSuave
import com.ejemplo.publicarproducto.viewmodel.LoginUiState
import com.ejemplo.publicarproducto.viewmodel.LoginViewModel
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.TextButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Lock
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel

private val SuperficieLogin = CiruelaSuperficie
private val TextoLogin = com.ejemplo.publicarproducto.view.theme.TextoPrincipal
private val AzulLogin = com.ejemplo.publicarproducto.view.theme.TurquesaTecsup
private val FormaPanelLogin = GenericShape { size, _ ->
    val bajada = size.height * 0.065f
    val radioInferior = minOf(size.width, size.height) * 0.075f
    moveTo(0f, 0f)
    cubicTo(size.width * 0.16f, 0f, size.width * 0.18f, bajada, size.width * 0.5f, bajada)
    cubicTo(size.width * 0.82f, bajada, size.width * 0.84f, 0f, size.width, 0f)
    lineTo(size.width, size.height - radioInferior)
    quadraticTo(size.width, size.height, size.width - radioInferior, size.height)
    lineTo(radioInferior, size.height)
    quadraticTo(0f, size.height, 0f, size.height - radioInferior)
    close()
}

/** Bienvenida de marca a pantalla completa con formulario claro y accesible. */
@Composable
fun LoginScreen(
    onLoginExitoso: () -> Unit,
    onRecuperarAcceso: () -> Unit = {},
    onCrearCuenta: () -> Unit = {},
    modifier: Modifier = Modifier,
    viewModel: LoginViewModel = viewModel()
) {
    LaunchedEffect(viewModel.uiState) {
        val estado = viewModel.uiState
        if (estado is LoginUiState.Success) {
            viewModel.consumirExito()
            onLoginExitoso()
        }
    }

    val cargando = viewModel.uiState is LoginUiState.Loading
    val errorGeneral = (viewModel.uiState as? LoginUiState.Error)?.mensaje
    val entradaCabecera = remember { Animatable(0f) }
    val entradaFormulario = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        entradaCabecera.animateTo(1f, tween(620, easing = FastOutSlowInEasing))
        entradaFormulario.animateTo(1f, spring(dampingRatio = 0.82f, stiffness = 190f))
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize().windowInsetsPadding(WindowInsets.statusBars)) {
        val altoPantalla = maxHeight
        val fondoPulga = Brush.verticalGradient(
            colorStops = arrayOf(
                0f to com.ejemplo.publicarproducto.view.theme.TurquesaGradienteInicio,
                0.48f to com.ejemplo.publicarproducto.view.theme.TurquesaTecsup,
                1f to com.ejemplo.publicarproducto.view.theme.FondoTurquesaSuave
            )
        )
        Box(Modifier.fillMaxSize().background(fondoPulga))
        if (maxWidth >= 700.dp) {
            Row(
                modifier = Modifier.fillMaxSize().padding(horizontal = 48.dp, vertical = 32.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(36.dp)
            ) {
                HeroPulgaTec(
                    Modifier.weight(1f).graphicsLayer {
                        alpha = entradaCabecera.value
                        scaleX = 0.92f + entradaCabecera.value * 0.08f
                        scaleY = 0.92f + entradaCabecera.value * 0.08f
                    },
                    horizontal = false
                )
                FormularioLogin(
                    viewModel, cargando, errorGeneral, onRecuperarAcceso, onCrearCuenta,
                    Modifier.weight(1f).graphicsLayer {
                        alpha = entradaFormulario.value
                        translationY = (1f - entradaFormulario.value) * 28f
                    }
                )
            }
        } else {
            Box(modifier = Modifier.fillMaxSize()) {
                HeroPulgaTec(
                    modifier = Modifier.align(Alignment.TopCenter).fillMaxWidth()
                        .height((altoPantalla * 0.43f).coerceIn(280.dp, 352.dp))
                        .padding(horizontal = 24.dp, vertical = 8.dp).graphicsLayer {
                            alpha = entradaCabecera.value
                            scaleX = 0.97f + entradaCabecera.value * 0.03f
                            scaleY = 0.97f + entradaCabecera.value * 0.03f
                        },
                    horizontal = true,
                    imagenAlto = (altoPantalla * 0.29f).coerceIn(184.dp, 238.dp)
                )
                FormularioLogin(
                    viewModel, cargando, errorGeneral, onRecuperarAcceso, onCrearCuenta,
                    Modifier.align(Alignment.BottomCenter).fillMaxWidth()
                        .height((altoPantalla * 0.65f).coerceIn(450.dp, 560.dp))
                        .graphicsLayer {
                            alpha = entradaFormulario.value
                            translationY = (1f - entradaFormulario.value) * 28f
                        },
                    panelCurvo = true
                )
            }
        }
    }
}

@Composable
private fun HeroPulgaTec(
    modifier: Modifier = Modifier,
    horizontal: Boolean,
    imagenAlto: androidx.compose.ui.unit.Dp = 300.dp
) {
    val progreso = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        progreso.animateTo(1f, tween(1500, easing = FastOutSlowInEasing))
    }
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(
                    "PULGATEC",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = AzulLogin
                )
                Spacer(Modifier.height(5.dp))
                Text(
                    "Compra. Vende. Conecta.",
                    style = if (horizontal) MaterialTheme.typography.headlineMedium else MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = com.ejemplo.publicarproducto.view.theme.GrafitoPulgaTec
                )
                Text(
                    "Todo lo que buscas, cerca de ti.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = com.ejemplo.publicarproducto.view.theme.GrafitoPulgaTec
                )
            }
        }
        Image(
            painter = painterResource(com.ejemplo.publicarproducto.R.drawable.login_comunidad),
            contentDescription = "Una compradora y un vendedor intercambian un paquete en PulgaTec",
            contentScale = ContentScale.Fit,
            modifier = Modifier.fillMaxWidth().height(imagenAlto).graphicsLayer {
                val t = progreso.value
                val inv = 1f - t
                // Entrada compartida en arco: el intercambio aterriza centrado bajo el nombre.
                translationX = (inv * inv * 0.12f) * size.width
                translationY = (inv * inv * 0.12f - 2f * inv * t * 0.035f) * size.height
                val escala = 0.92f + 0.08f * t
                scaleX = escala
                scaleY = escala
                rotationZ = inv * 1.8f
                alpha = (t / 0.2f).coerceIn(0f, 1f)
            }
        )
    }
}

@Composable
private fun FormularioLogin(
    viewModel: LoginViewModel,
    cargando: Boolean,
    errorGeneral: String?,
    onRecuperarAcceso: () -> Unit,
    onCrearCuenta: () -> Unit,
    modifier: Modifier = Modifier,
    panelCurvo: Boolean = false
) {
    Card(
        modifier = modifier,
        shape = if (panelCurvo) FormaPanelLogin else MaterialTheme.shapes.large,
        border = if (panelCurvo) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = if (panelCurvo) 10.dp else 1.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White, contentColor = TextoLogin)
    ) {
        Column(
            modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = if (panelCurvo) 44.dp else 22.dp),
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                "Te damos la bienvenida",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = TextoLogin
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                "Ingresa a tu cuenta de PulgaTec",
                style = MaterialTheme.typography.bodySmall,
                color = Color(0xFF68717E)
            )
            Spacer(modifier = Modifier.height(15.dp))
            OutlinedTextField(
                value = viewModel.correo,
                onValueChange = viewModel::cambiarCorreo,
                label = { Text("Correo") },
                leadingIcon = { Icon(Icons.Filled.Email, contentDescription = null, tint = AzulLogin) },
                singleLine = true,
                isError = viewModel.errorCorreo != null,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                colors = coloresCampoLogin(),
                modifier = Modifier.fillMaxWidth()
            )
            viewModel.errorCorreo?.let { mensaje ->
                Text(mensaje, color = com.ejemplo.publicarproducto.view.theme.TurquesaTexto,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(start = 16.dp, top = 4.dp))
            }
            Spacer(modifier = Modifier.height(12.dp))
            OutlinedTextField(
                value = viewModel.password,
                onValueChange = viewModel::cambiarPassword,
                label = { Text("Contraseña") },
                leadingIcon = { Icon(Icons.Filled.Lock, contentDescription = null, tint = AzulLogin) },
                singleLine = true,
                isError = viewModel.errorPassword != null,
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                colors = coloresCampoLogin(),
                modifier = Modifier.fillMaxWidth()
            )
            viewModel.errorPassword?.let { mensaje ->
                Text(mensaje, color = com.ejemplo.publicarproducto.view.theme.TurquesaTexto,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(start = 16.dp, top = 4.dp))
            }
            TextButton(
                onClick = onRecuperarAcceso,
                enabled = !cargando,
                modifier = Modifier.align(Alignment.End)
            ) {
                Text("¿Olvidaste tu contraseña?", color = AzulLogin, style = MaterialTheme.typography.labelLarge)
            }
            Spacer(modifier = Modifier.height(4.dp))
            Button(
                onClick = { viewModel.iniciarSesion() },
                enabled = !cargando,
                modifier = Modifier.fillMaxWidth().height(52.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = AzulLogin,
                    contentColor = com.ejemplo.publicarproducto.view.theme.GrafitoPulgaTec,
                    disabledContainerColor = com.ejemplo.publicarproducto.view.theme.TurquesaBordeSuave,
                    disabledContentColor = com.ejemplo.publicarproducto.view.theme.GrisTextoAccesible
                )
            ) {
                Text(if (cargando) "Iniciando sesión..." else "Iniciar sesión", fontWeight = FontWeight.SemiBold)
            }
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("¿Aún no tienes cuenta?", color = Color(0xFF68717E), style = MaterialTheme.typography.bodyMedium)
                TextButton(onClick = onCrearCuenta, enabled = !cargando) {
                    Text("Crear cuenta", color = AzulLogin, fontWeight = FontWeight.SemiBold)
                }
            }
            if (errorGeneral != null) {
                Spacer(modifier = Modifier.height(16.dp))
                Text(errorGeneral, color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

@Composable
private fun coloresCampoLogin() = OutlinedTextFieldDefaults.colors(
    focusedTextColor = TextoLogin,
    unfocusedTextColor = TextoLogin,
    focusedBorderColor = AzulLogin,
    unfocusedBorderColor = Color(0xFFD8E0E5),
    focusedLabelColor = AzulLogin,
    unfocusedLabelColor = Color(0xFF68717E),
    cursorColor = AzulLogin,
    focusedContainerColor = com.ejemplo.publicarproducto.view.theme.FondoNeutro,
    unfocusedContainerColor = com.ejemplo.publicarproducto.view.theme.FondoNeutro
)
