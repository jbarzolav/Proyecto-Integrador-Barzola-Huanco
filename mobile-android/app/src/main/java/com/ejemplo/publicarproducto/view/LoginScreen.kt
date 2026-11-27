package com.ejemplo.publicarproducto.view

import com.ejemplo.publicarproducto.view.components.MascotaBienvenida
import com.ejemplo.publicarproducto.view.theme.CiruelaSuperficie
import com.ejemplo.publicarproducto.view.theme.CoralPulgaTecVivo
import com.ejemplo.publicarproducto.view.theme.RojoPulgaTec
import com.ejemplo.publicarproducto.view.theme.RojoPulgaTecOscuro
import com.ejemplo.publicarproducto.view.theme.RojoPulgaTecSuave
import com.ejemplo.publicarproducto.view.theme.TextoSobreCiruela
import com.ejemplo.publicarproducto.viewmodel.LoginUiState
import com.ejemplo.publicarproducto.viewmodel.LoginViewModel
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.TextButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel

private val FondoLogin = RojoPulgaTecOscuro
private val SuperficieLogin = CiruelaSuperficie
private val TextoLogin = TextoSobreCiruela

/** Login ciruela/coral con entrada animada y mascota que permanece al costado. */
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

    BoxWithConstraints(
        modifier = modifier.fillMaxSize().background(FondoLogin)
    ) {
        if (maxWidth >= 700.dp) {
            Row(
                modifier = Modifier.fillMaxSize().padding(horizontal = 48.dp, vertical = 32.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(36.dp)
            ) {
                BienvenidaConMascota(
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
            Column(
                modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())
                    .padding(horizontal = 22.dp, vertical = 22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                BienvenidaConMascota(
                    Modifier.fillMaxWidth().graphicsLayer {
                        alpha = entradaCabecera.value
                        scaleX = 0.92f + entradaCabecera.value * 0.08f
                        scaleY = 0.92f + entradaCabecera.value * 0.08f
                    },
                    horizontal = true
                )
                Spacer(modifier = Modifier.height(12.dp))
                FormularioLogin(
                    viewModel, cargando, errorGeneral, onRecuperarAcceso, onCrearCuenta,
                    Modifier.fillMaxWidth().graphicsLayer {
                        alpha = entradaFormulario.value
                        translationY = (1f - entradaFormulario.value) * 28f
                    }
                )
            }
        }
    }
}

@Composable
private fun BienvenidaConMascota(modifier: Modifier = Modifier, horizontal: Boolean) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                "PULGATEC",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.ExtraBold,
                color = CoralPulgaTecVivo
            )
            Spacer(modifier = Modifier.height(7.dp))
            Text(
                "¡Hola! Te damos la bienvenida",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = TextoLogin
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                "Compra y vende sin complicarte.",
                style = MaterialTheme.typography.bodyLarge,
                color = TextoLogin.copy(alpha = 0.76f)
            )
        }
        Spacer(modifier = Modifier.width(if (horizontal) 0.dp else 18.dp))
        MascotaBienvenida(alto = if (horizontal) 150.dp else 214.dp)
    }
}

@Composable
private fun FormularioLogin(
    viewModel: LoginViewModel,
    cargando: Boolean,
    errorGeneral: String?,
    onRecuperarAcceso: () -> Unit,
    onCrearCuenta: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = MaterialTheme.shapes.extraLarge,
        colors = CardDefaults.cardColors(containerColor = SuperficieLogin, contentColor = TextoLogin)
    ) {
        Column(modifier = Modifier.padding(22.dp)) {
            Text(
                "Iniciar sesión",
                style = MaterialTheme.typography.titleLarge,
                color = TextoLogin
            )
            Spacer(modifier = Modifier.height(5.dp))
            Text(
                "Ingresa para continuar en PulgaTec",
                style = MaterialTheme.typography.bodyMedium,
                color = TextoLogin.copy(alpha = 0.72f)
            )
            Spacer(modifier = Modifier.height(18.dp))
            OutlinedTextField(
                value = viewModel.correo,
                onValueChange = viewModel::cambiarCorreo,
                label = { Text("Correo") },
                singleLine = true,
                isError = viewModel.errorCorreo != null,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                colors = coloresCampoLogin(),
                modifier = Modifier.fillMaxWidth()
            )
            viewModel.errorCorreo?.let { mensaje ->
                Text(mensaje, color = RojoPulgaTecSuave,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(start = 16.dp, top = 4.dp))
            }
            Spacer(modifier = Modifier.height(12.dp))
            OutlinedTextField(
                value = viewModel.password,
                onValueChange = viewModel::cambiarPassword,
                label = { Text("Contraseña") },
                singleLine = true,
                isError = viewModel.errorPassword != null,
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                colors = coloresCampoLogin(),
                modifier = Modifier.fillMaxWidth()
            )
            viewModel.errorPassword?.let { mensaje ->
                Text(mensaje, color = RojoPulgaTecSuave,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(start = 16.dp, top = 4.dp))
            }
            Spacer(modifier = Modifier.height(20.dp))
            Button(
                onClick = { viewModel.iniciarSesion() },
                enabled = !cargando,
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.large,
                colors = ButtonDefaults.buttonColors(
                    containerColor = RojoPulgaTecSuave,
                    contentColor = RojoPulgaTecOscuro,
                    disabledContainerColor = RojoPulgaTecSuave.copy(alpha = 0.55f),
                    disabledContentColor = RojoPulgaTecOscuro.copy(alpha = 0.65f)
                )
            ) {
                Text(if (cargando) "Iniciando sesión..." else "Iniciar sesión")
            }
            TextButton(onClick = onRecuperarAcceso, enabled = !cargando) {
                Text("Olvidé mi contraseña", color = RojoPulgaTecSuave)
            }
            TextButton(onClick = onCrearCuenta, enabled = !cargando) {
                Text("Crear cuenta", color = RojoPulgaTecSuave)
            }
            if (errorGeneral != null) {
                Spacer(modifier = Modifier.height(16.dp))
                Text(errorGeneral, color = RojoPulgaTecSuave,
                    style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

@Composable
private fun coloresCampoLogin() = OutlinedTextFieldDefaults.colors(
    focusedTextColor = TextoLogin,
    unfocusedTextColor = TextoLogin,
    focusedBorderColor = CoralPulgaTecVivo,
    unfocusedBorderColor = TextoLogin.copy(alpha = 0.48f),
    focusedLabelColor = RojoPulgaTecSuave,
    unfocusedLabelColor = TextoLogin.copy(alpha = 0.78f),
    cursorColor = CoralPulgaTecVivo,
    focusedContainerColor = Color.Transparent,
    unfocusedContainerColor = Color.Transparent
)

