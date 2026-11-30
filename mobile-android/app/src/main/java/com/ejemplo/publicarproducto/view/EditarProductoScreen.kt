package com.ejemplo.publicarproducto.view

import com.ejemplo.publicarproducto.domain.*
import com.ejemplo.publicarproducto.view.components.*
import com.ejemplo.publicarproducto.viewmodel.*
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.background
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.foundation.BorderStroke
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.ejemplo.publicarproducto.view.theme.VerdeExito

/**
 * HU 03 - Editar la información de mis productos.
 * HU 04 - Retirar publicación con diálogo de confirmación (baja lógica).
 * Rediseño: el producto llega precargado desde "Mis productos"
 * (sin digitar el ID) y la pantalla tiene botón "Volver".
 */
@Composable
fun EditarProductoScreen(
    productoId: Long?,
    onVolver: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: EditarProductoViewModel = viewModel()
) {
    val resolver = androidx.compose.ui.platform.LocalContext.current.contentResolver
    val selectorFoto = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.GetContent()
    ) { uri -> if (uri != null && productoId != null) viewModel.agregarFoto(productoId, uri, resolver) }
    LaunchedEffect(productoId) {
        productoId?.let {
            viewModel.onIdChange(it.toString())
            viewModel.cargarProducto()
        }
    }

    Column(modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface)) {
        Row(
            modifier = Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.secondary)
                .padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onVolver) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Volver",
                    tint = MaterialTheme.colorScheme.onSecondary
                )
            }

            Text(
                text = "Editar publicación",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSecondary
            )
        }

        Column(
        modifier = Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {

        if (productoId == null) {
            Text(
                text = "Selecciona un producto desde \"Mis productos\" para editarla.",
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        // --------------------------------------------------------------
        // Formulario (solo si hay producto cargado)
        // --------------------------------------------------------------
        if (viewModel.producto != null) {
            val producto = viewModel.producto!!
            val fotos = producto.imagenes.orEmpty().ifEmpty { listOfNotNull(producto.imagenUrl?.takeIf { it.isNotBlank() }) }
            androidx.compose.material3.OutlinedButton(
                enabled = producto.id == productoId && fotos.size < 5 && !viewModel.estaRetirado && viewModel.uiState != EditarUiState.Loading,
                onClick = { selectorFoto.launch("image/*") }
            ) { Text("Agregar foto (" + fotos.size + "/5)") }


            Text(
                text = if (viewModel.estaRetirado) {
                    "Estado actual: RETIRADO (publicación retirada)"
                } else {
                    "Estado actual: ${viewModel.estado}"
                },
                fontWeight = FontWeight.SemiBold,
                color = if (viewModel.estaRetirado) MaterialTheme.colorScheme.error else VerdeExito,
                modifier = Modifier.padding(bottom = 2.dp)
            )

            OutlinedTextField(
                value = viewModel.nombre,
                onValueChange = viewModel::onNombreChange,
                label = { Text("Nombre *") },
                isError = viewModel.erroresCampo.containsKey("nombre"),
                supportingText = {
                    viewModel.erroresCampo["nombre"]?.let { Text(it) }
                },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = viewModel.descripcion,
                onValueChange = viewModel::onDescripcionChange,
                label = { Text("Descripción *") },
                isError = viewModel.erroresCampo.containsKey("descripcion"),
                supportingText = {
                    viewModel.erroresCampo["descripcion"]?.let { Text(it) }
                },
                minLines = 3,
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = viewModel.precio,
                    onValueChange = viewModel::onPrecioChange,
                    label = { Text("Precio (S/) *") },
                    isError = viewModel.erroresCampo.containsKey("precio"),
                    supportingText = {
                        viewModel.erroresCampo["precio"]?.let { Text(it) }
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )

                OutlinedTextField(
                    value = viewModel.stock,
                    onValueChange = viewModel::onStockChange,
                    label = { Text("Stock *") },
                    isError = viewModel.erroresCampo.containsKey("stock"),
                    supportingText = {
                        viewModel.erroresCampo["stock"]?.let { Text(it) }
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }

            OutlinedTextField(
                value = viewModel.categoria,
                onValueChange = viewModel::onCategoriaChange,
                label = { Text("Categoría *") },
                isError = viewModel.erroresCampo.containsKey("categoria"),
                supportingText = {
                    viewModel.erroresCampo["categoria"]?.let { Text(it) }
                },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            EstadoDropdown(
                seleccionado = viewModel.estado,
                onSeleccionado = viewModel::onEstadoChange
            )

            Spacer(modifier = Modifier.height(4.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Button(
                    onClick = viewModel::guardar,
                    enabled = viewModel.uiState != EditarUiState.Loading,
                    modifier = Modifier.weight(1f).height(46.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                ) {
                    Text(
                        if (viewModel.uiState == EditarUiState.Loading) {
                            "Guardando…"
                        } else {
                            "Guardar cambios"
                        }
                    )
                }

                TextButton(
                    onClick = viewModel::limpiar,
                    enabled = viewModel.uiState != EditarUiState.Loading,
                    modifier = Modifier.weight(1f).height(46.dp),
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.onSurfaceVariant)
                ) {
                    Text("Limpiar")
                }
            }

            // HU 04 - Retirar publicación
            OutlinedButton(
                onClick = viewModel::pedirConfirmacionRetiro,
                enabled = viewModel.uiState != EditarUiState.Loading && !viewModel.estaRetirado,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.35f)),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                modifier = Modifier.fillMaxWidth().height(44.dp),
                shape = MaterialTheme.shapes.medium
            ) {
                Text(
                    if (viewModel.estaRetirado) "Ya retirado" else "Retirar publicación"
                )
            }
        }

        // --------------------------------------------------------------
        // Retroalimentación
        // --------------------------------------------------------------
        when (val state = viewModel.uiState) {
            is EditarUiState.Loading -> {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.height(24.dp)
                    )

                    Text("Consultando al backend…")
                }
            }

            is EditarUiState.Success -> {
                Text(
                    text = state.mensaje,
                    color = VerdeExito,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(8.dp)
                )
            }

            is EditarUiState.Error -> {
                Text(
                    text = state.mensaje,
                    color = MaterialTheme.colorScheme.error,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(8.dp)
                )
            }

            EditarUiState.Idle -> Unit
        }
    }
    }

    // --------------------------------------------------------------
    // HU 04 - Diálogo de confirmación antes de retirar
    // --------------------------------------------------------------
    if (viewModel.mostrarDialogoRetiro) {
        AlertDialog(
            onDismissRequest = viewModel::cancelarRetiro,
            title = {
                Text("¿Retirar esta publicación?")
            },
            text = {
                Text(
                    "La publicación de ${viewModel.nombre} dejará de aparecer en el catálogo. " +
                            "Podrás volver a publicarla más adelante."
                )
            },
            confirmButton = {
                TextButton(onClick = viewModel::retirar) {
                    Text(
                        "Sí, retirar",
                        color = MaterialTheme.colorScheme.error,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = viewModel::cancelarRetiro) {
                    Text("Cancelar")
                }
            }
        )
    }
}
