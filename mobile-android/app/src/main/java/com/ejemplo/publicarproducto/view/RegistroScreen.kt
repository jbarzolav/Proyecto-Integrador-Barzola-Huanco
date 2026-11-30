package com.ejemplo.publicarproducto.view

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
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

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Checkbox(
                    checked = viewModel.quieroVender,
                    onCheckedChange = viewModel::cambiarQuieroVender,
                    enabled = !cargando,
                    colors = CheckboxDefaults.colors(
                        checkedColor = MaterialTheme.colorScheme.primary,
                        uncheckedColor = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                )
                androidx.compose.foundation.layout.Column(
                    modifier = Modifier.weight(1f).padding(vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text("También quiero vender", style = MaterialTheme.typography.titleSmall)
                    Text(
                        "Usa esta misma cuenta para comprar y publicar productos.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (viewModel.quieroVender) {
                Text("Configura tu perfil de vendedor", style = MaterialTheme.typography.titleMedium)
                Text(
                    "Podrás comprar y vender sin cerrar sesión ni abrir otra cuenta.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = viewModel.nombreComercial,
                    onValueChange = viewModel::cambiarNombreComercial,
                    label = { Text("Nombre de tu tienda") }, singleLine = true, enabled = !cargando,
                    isError = viewModel.errorNombreComercial != null, colors = coloresCamposAutenticacion(),
                    modifier = Modifier.fillMaxWidth()
                )
                viewModel.errorNombreComercial?.let { TextoErrorAutenticacion(it) }
                OutlinedTextField(
                    value = viewModel.descripcionVendedor,
                    onValueChange = viewModel::cambiarDescripcionVendedor,
                    label = { Text("¿Qué venderás?") }, enabled = !cargando, minLines = 2, maxLines = 4,
                    isError = viewModel.errorDescripcionVendedor != null, colors = coloresCamposAutenticacion(),
                    modifier = Modifier.fillMaxWidth()
                )
                viewModel.errorDescripcionVendedor?.let { TextoErrorAutenticacion(it) }
                OutlinedTextField(
                    value = viewModel.numeroYape,
                    onValueChange = viewModel::cambiarNumeroYape,
                    label = { Text("Número para recibir pagos por Yape") }, singleLine = true, enabled = !cargando,
                    isError = viewModel.errorNumeroYape != null, colors = coloresCamposAutenticacion(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    "Puede ser el mismo celular de contacto. Se mostrará al comprador al pagar.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                viewModel.errorNumeroYape?.let { TextoErrorAutenticacion(it) }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(
                        checked = viewModel.confirmarNumeroYape,
                        onCheckedChange = viewModel::cambiarConfirmacionYape,
                        enabled = !cargando,
                        colors = CheckboxDefaults.colors(checkedColor = MaterialTheme.colorScheme.primary)
                    )
                    Text(
                        "Confirmo que este número está afiliado a Yape y puede recibir pagos.",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                viewModel.errorConfirmarNumeroYape?.let { TextoErrorAutenticacion(it) }
                Text(
                    "La afiliación a Yape no se verifica automáticamente.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(2.dp))
            }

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
            Text("Volver a iniciar sesión", color = com.ejemplo.publicarproducto.view.theme.TurquesaTexto)
        }
    }
}
