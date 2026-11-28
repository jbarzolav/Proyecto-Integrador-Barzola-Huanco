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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.lifecycle.viewmodel.compose.viewModel
import com.ejemplo.publicarproducto.model.LoginResponse
import com.ejemplo.publicarproducto.viewmodel.RegistroUiState
import com.ejemplo.publicarproducto.viewmodel.RegistroViewModel
import com.ejemplo.publicarproducto.view.theme.RojoPulgaTecSuave

@Composable
fun RegistroScreen(
    onVolver: () -> Unit,
    onCuentaCreada: (LoginResponse) -> Unit = {},
    viewModel: RegistroViewModel = viewModel()
) {
    LaunchedEffect(Unit) { viewModel.reiniciar() }
    BackHandler(onBack = onVolver)
    val cargando = viewModel.uiState is RegistroUiState.Loading
    val exito = viewModel.uiState as? RegistroUiState.Success
    val completado = exito != null
    LaunchedEffect(exito) { exito?.sesion?.let(onCuentaCreada) }

    PantallaAutenticacion(
        titulo = "Crea tu cuenta",
        descripcion = "Únete y compra o vende en PulgaTec."
    ) {
        if (!completado) {
            OutlinedTextField(
                value = viewModel.nombre, onValueChange = viewModel::cambiarNombre,
                label = { Text("Nombre completo") }, singleLine = true, enabled = !cargando,
                isError = viewModel.errorNombre != null, colors = coloresCamposAutenticacion(),
                modifier = Modifier.fillMaxWidth()
            )
            viewModel.errorNombre?.let { TextoErrorAutenticacion(it) }
            OutlinedTextField(
                value = viewModel.telefono, onValueChange = viewModel::cambiarTelefono,
                label = { Text("Celular de contacto") }, singleLine = true, enabled = !cargando,
                isError = viewModel.errorTelefono != null, colors = coloresCamposAutenticacion(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                modifier = Modifier.fillMaxWidth()
            )
            Text("9 dígitos; empieza con 9.",
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.76f))
            viewModel.errorTelefono?.let { TextoErrorAutenticacion(it) }
            OutlinedTextField(
                value = viewModel.correo, onValueChange = viewModel::cambiarCorreo,
                label = { Text("Correo") }, singleLine = true, enabled = !cargando,
                isError = viewModel.errorCorreo != null, colors = coloresCamposAutenticacion(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                modifier = Modifier.fillMaxWidth()
            )
            viewModel.errorCorreo?.let { TextoErrorAutenticacion(it) }
            OutlinedTextField(
                value = viewModel.password, onValueChange = viewModel::cambiarPassword,
                label = { Text("Contraseña") }, singleLine = true, enabled = !cargando,
                isError = viewModel.errorPassword != null, colors = coloresCamposAutenticacion(),
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                modifier = Modifier.fillMaxWidth()
            )
            Text("Usa al menos 8 caracteres.",
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.76f))
            viewModel.errorPassword?.let { TextoErrorAutenticacion(it) }
            OutlinedTextField(
                value = viewModel.confirmacion, onValueChange = viewModel::cambiarConfirmacion,
                label = { Text("Confirmar contraseña") }, singleLine = true, enabled = !cargando,
                isError = viewModel.errorConfirmacion != null, colors = coloresCamposAutenticacion(),
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                modifier = Modifier.fillMaxWidth()
            )
            viewModel.errorConfirmacion?.let { TextoErrorAutenticacion(it) }
            Button(onClick = { viewModel.registrar() }, enabled = !cargando,
                modifier = Modifier.fillMaxWidth()) {
                Text(if (cargando) "Creando cuenta..." else "Crear cuenta")
            }
        }
        when (val estado = viewModel.uiState) {
            is RegistroUiState.Success -> Text(estado.mensaje, color = androidx.compose.ui.graphics.Color.White)
            is RegistroUiState.Error -> TextoErrorAutenticacion(estado.mensaje)
            else -> Unit
        }
        TextButton(onClick = onVolver, enabled = !cargando, modifier = Modifier.fillMaxWidth()) {
            Text("Volver a iniciar sesión", color = RojoPulgaTecSuave)
        }
    }
}
