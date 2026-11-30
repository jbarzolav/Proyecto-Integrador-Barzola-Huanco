package com.ejemplo.publicarproducto.view

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.lifecycle.viewmodel.compose.viewModel
import com.ejemplo.publicarproducto.view.theme.RojoPulgaTecSuave
import com.ejemplo.publicarproducto.viewmodel.PasoRecuperacion
import com.ejemplo.publicarproducto.viewmodel.RecuperacionUiState
import com.ejemplo.publicarproducto.viewmodel.RecuperacionViewModel

@Composable
fun RecuperacionScreen(
    token: String?,
    onVolver: () -> Unit,
    viewModel: RecuperacionViewModel = viewModel()
) {
    LaunchedEffect(token) {
        viewModel.reiniciar()
        if (token != null) viewModel.validarEnlace(token)
    }
    BackHandler(onBack = onVolver)
    val cargando = viewModel.uiState is RecuperacionUiState.Loading
    val completado = viewModel.uiState is RecuperacionUiState.Success
    val titulo = when (viewModel.paso) {
        PasoRecuperacion.CORREO -> "Recupera tu cuenta"
        PasoRecuperacion.CODIGO -> "Verifica tu correo"
        PasoRecuperacion.CONTRASENA -> "Crea una nueva contraseña"
    }
    val descripcion = when (viewModel.paso) {
        PasoRecuperacion.CORREO -> "Te enviaremos un código temporal para recuperar el acceso."
        PasoRecuperacion.CODIGO -> "Escribe el código de verificación que enviamos a tu correo."
        PasoRecuperacion.CONTRASENA ->
            if (viewModel.codigoVerificado) "El código está verificado. Define tu nueva contraseña."
            else "Escribe el código de verificación que enviamos a tu correo."
    }

    PantallaAutenticacion(titulo, descripcion) {
        if (!completado) {
            when (viewModel.paso) {
                PasoRecuperacion.CORREO -> {
                    OutlinedTextField(
                        value = viewModel.correo, onValueChange = viewModel::cambiarCorreo,
                        label = { Text("Correo") }, singleLine = true, enabled = !cargando,
                        placeholder = { Text("tucorreo@ejemplo.com") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                        isError = viewModel.errores.containsKey("correo"),
                        colors = coloresCamposAutenticacion(),
                        modifier = Modifier.fillMaxWidth()
                    )
                    viewModel.errores["correo"]?.let { TextoErrorAutenticacion(it) }
                    Button(onClick = viewModel::solicitarCodigo, enabled = !cargando,
                        modifier = Modifier.fillMaxWidth()) {
                        Text(if (cargando) "Enviando..." else "Solicitar código")
                    }
                }
                PasoRecuperacion.CODIGO -> {
                    OutlinedTextField(
                        value = viewModel.codigo, onValueChange = viewModel::cambiarCodigo,
                        label = { Text("Código de verificación") }, singleLine = true, enabled = !cargando,
                        placeholder = { Text("123456") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        isError = viewModel.errores.containsKey("codigo"),
                        colors = coloresCamposAutenticacion(),
                        modifier = Modifier.fillMaxWidth()
                    )
                    viewModel.errores["codigo"]?.let { TextoErrorAutenticacion(it) }
                    Button(onClick = viewModel::verificarCodigo, enabled = !cargando,
                        modifier = Modifier.fillMaxWidth()) {
                        Text(if (cargando) "Verificando..." else "Verificar código")
                    }
                }
                PasoRecuperacion.CONTRASENA -> {
                    Text("Código verificado: ${viewModel.codigo.trim()}",
                        color = androidx.compose.ui.graphics.Color.White, fontWeight = FontWeight.Bold)
                    OutlinedTextField(
                        value = viewModel.password, onValueChange = viewModel::cambiarPassword,
                        label = { Text("Nueva contraseña") }, singleLine = true, enabled = !cargando,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        isError = viewModel.errores.containsKey("password"),
                        colors = coloresCamposAutenticacion(),
                        modifier = Modifier.fillMaxWidth()
                    )
                    viewModel.errores["password"]?.let { TextoErrorAutenticacion(it) }
                    OutlinedTextField(
                        value = viewModel.confirmacion, onValueChange = viewModel::cambiarConfirmacion,
                        label = { Text("Confirmar contraseña") }, singleLine = true, enabled = !cargando,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        isError = viewModel.errores.containsKey("confirmacion"),
                        colors = coloresCamposAutenticacion(),
                        modifier = Modifier.fillMaxWidth()
                    )
                    viewModel.errores["confirmacion"]?.let { TextoErrorAutenticacion(it) }
                    Button(onClick = viewModel::guardarPassword, enabled = !cargando,
                        modifier = Modifier.fillMaxWidth()) {
                        Text(if (cargando) "Guardando..." else "Guardar contraseña")
                    }
                    TextButton(onClick = viewModel::usarOtroCodigo, enabled = !cargando) {
                        Text("Usar otro código", color = com.ejemplo.publicarproducto.view.theme.TurquesaTexto)
                    }
                }
            }
        }
        when (val estado = viewModel.uiState) {
            is RecuperacionUiState.Success ->
                Text(estado.mensaje, color = androidx.compose.ui.graphics.Color.White)
            is RecuperacionUiState.Error -> TextoErrorAutenticacion(estado.mensaje)
            else -> Unit
        }
        if (viewModel.paso == PasoRecuperacion.CORREO && completado) {
            Button(onClick = viewModel::irAlCodigo, enabled = !cargando,
                modifier = Modifier.fillMaxWidth()) { Text("Ingresar el código") }
        }
        TextButton(onClick = onVolver, enabled = !cargando, modifier = Modifier.fillMaxWidth()) {
            Text("Volver a iniciar sesión", color = com.ejemplo.publicarproducto.view.theme.TurquesaTexto)
        }
        if (viewModel.paso != PasoRecuperacion.CORREO && !completado) {
            TextButton(onClick = viewModel::volverAlCorreo, enabled = !cargando,
                modifier = Modifier.fillMaxWidth()) {
                Text("Solicitar un nuevo código", color = com.ejemplo.publicarproducto.view.theme.TurquesaTexto)
            }
        }
    }
}
