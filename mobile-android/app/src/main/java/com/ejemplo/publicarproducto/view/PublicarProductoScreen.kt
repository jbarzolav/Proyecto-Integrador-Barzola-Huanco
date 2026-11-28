package com.ejemplo.publicarproducto.view

import com.ejemplo.publicarproducto.domain.*
import com.ejemplo.publicarproducto.view.components.*
import com.ejemplo.publicarproducto.viewmodel.*
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.rememberAsyncImagePainter
import com.ejemplo.publicarproducto.view.theme.VerdeExito

private val ESTADOS = listOf(
    "DISPONIBLE",
    "AGOTADO",
    "INACTIVO"
)

private val PublicarAmarillo = Color(0xFF07558A)
private val PublicarGrafito = Color(0xFF292B30)
private val PublicarGris = Color(0xFF737373)
private val PublicarBorde = Color(0xFFD8D8D8)

@Composable
private fun coloresCamposPublicacion() = OutlinedTextFieldDefaults.colors(
    focusedTextColor = PublicarGrafito,
    unfocusedTextColor = PublicarGrafito,
    focusedBorderColor = PublicarGrafito,
    unfocusedBorderColor = PublicarBorde,
    focusedLabelColor = PublicarGrafito,
    unfocusedLabelColor = PublicarGris,
    cursorColor = PublicarGrafito,
    focusedContainerColor = Color.White,
    unfocusedContainerColor = Color.White
)

@Composable
fun PublicarProductoScreen(
    onVolver: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: PublicarProductoViewModel = viewModel()
) {
    // HU02 - La URI vive en el ViewModel para no perderse al rotar la pantalla
    val imagenUri = viewModel.imagenUri?.let(Uri::parse)

    val selectorImagen = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            viewModel.onImagenChange(uri)
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color.White)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onVolver) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Volver"
                )
            }
            Column(modifier = Modifier.padding(start = 8.dp)) {
                Text("Publicar producto", fontWeight = FontWeight.Bold, color = PublicarGrafito, style = MaterialTheme.typography.titleLarge)
                Text("Completa los datos de tu publicación", color = PublicarGris, style = MaterialTheme.typography.bodySmall)
            }
        }

        Text("Información del producto", fontWeight = FontWeight.SemiBold, color = PublicarGrafito)

        OutlinedTextField(
            value = viewModel.nombre,
            onValueChange = viewModel::onNombreChange,
            label = {
                Text("Nombre *")
            },
            isError = viewModel.erroresCampo.containsKey("nombre"),
            supportingText = {
                viewModel.erroresCampo["nombre"]?.let {
                    Text(it)
                }
            },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
            colors = coloresCamposPublicacion()
        )

        OutlinedTextField(
            value = viewModel.descripcion,
            onValueChange = viewModel::onDescripcionChange,
            label = {
                Text("Descripción *")
            },
            isError = viewModel.erroresCampo.containsKey("descripcion"),
            supportingText = {
                viewModel.erroresCampo["descripcion"]?.let {
                    Text(it)
                }
            },
            minLines = 3,
            modifier = Modifier.fillMaxWidth(),
            colors = coloresCamposPublicacion()
        )

        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = viewModel.precio,
                onValueChange = viewModel::onPrecioChange,
                label = {
                    Text("Precio (S/) *")
                },
                isError = viewModel.erroresCampo.containsKey("precio"),
                supportingText = {
                    viewModel.erroresCampo["precio"]?.let {
                        Text(it)
                    }
                },
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Decimal
                ),
                singleLine = true,
                modifier = Modifier.weight(1f),
                colors = coloresCamposPublicacion()
            )

            OutlinedTextField(
                value = viewModel.stock,
                onValueChange = viewModel::onStockChange,
                label = {
                    Text("Stock *")
                },
                isError = viewModel.erroresCampo.containsKey("stock"),
                supportingText = {
                    viewModel.erroresCampo["stock"]?.let {
                        Text(it)
                    }
                },
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Number
                ),
                singleLine = true,
                modifier = Modifier.weight(1f),
                colors = coloresCamposPublicacion()
            )
        }

        CategoriaDropdown(
            seleccionado = viewModel.categoria,
            onSeleccionado = viewModel::onCategoriaChange,
            error = viewModel.erroresCampo["categoria"]
        )

        EstadoDropdown(
            seleccionado = viewModel.estado,
            onSeleccionado = viewModel::onEstadoChange
        )

        Spacer(modifier = Modifier.height(4.dp))
        Text("Foto del producto", fontWeight = FontWeight.SemiBold, color = PublicarGrafito)
        if (imagenUri == null) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(156.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color(0xFFE4F5F8))
                    .border(1.dp, PublicarBorde, RoundedCornerShape(14.dp))
                    .clickable { selectorImagen.launch("image/*") }
                    .padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text("＋", fontSize = 34.sp, color = PublicarGrafito, lineHeight = 38.sp)
                Text("Añade una foto", fontWeight = FontWeight.SemiBold, color = PublicarGrafito)
                Text("Elige una imagen clara de tu producto", color = PublicarGris, style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center)
            }
        } else {
            Image(
                painter = rememberAsyncImagePainter(imagenUri),
                contentDescription = "Vista previa del producto",
                modifier = Modifier
                    .fillMaxWidth()
                    .height(200.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color(0xFFF5F5F5)),
                contentScale = ContentScale.Crop
            )
            OutlinedButton(
                onClick = { selectorImagen.launch("image/*") },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = PublicarGrafito)
            ) { Text("Cambiar imagen") }
            OutlinedButton(
                onClick = viewModel::quitarImagen,
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = PublicarGris)
            ) { Text("Quitar imagen") }
        }

        if (viewModel.erroresCampo.containsKey("imagen")) {
            Text(
                text = viewModel.erroresCampo["imagen"] ?: "",
                color = MaterialTheme.colorScheme.error
            )
        }

        Spacer(
            modifier = Modifier.height(4.dp)
        )

        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Button(
                onClick = viewModel::publicar,
                enabled = viewModel.uiState != PublicarUiState.Loading,
                modifier = Modifier.weight(1f),
                colors = ButtonDefaults.buttonColors(containerColor = PublicarAmarillo, contentColor = Color.White)
            ) {
                Text(
                    if (viewModel.uiState == PublicarUiState.Loading) {
                        "Publicando…"
                    } else {
                        "Publicar"
                    }
                )
            }

            OutlinedButton(
                onClick = {
                    viewModel.cancelar()
                    onVolver()
                },
                enabled = viewModel.uiState != PublicarUiState.Loading,
                modifier = Modifier.weight(1f),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = PublicarGrafito)
            ) {
                Text("Cancelar")
            }
        }

        when (val state = viewModel.uiState) {
            is PublicarUiState.Loading -> {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.height(24.dp)
                    )

                    Text("Enviando al backend…")
                }
            }

            is PublicarUiState.Success -> {
                Text(
                    text = state.mensaje,
                    color = VerdeExito,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(8.dp)
                )
            }

            is PublicarUiState.Error -> {
                Text(
                    text = state.mensaje,
                    color = MaterialTheme.colorScheme.error,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(8.dp)
                )
            }

            PublicarUiState.Idle -> Unit
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CategoriaDropdown(
    seleccionado: String,
    onSeleccionado: (String) -> Unit,
    error: String?
) {
    val categorias = listOf(
        "Accesorios", "Audio y video", "Celulares y tablets", "Componentes de PC",
        "Computadoras", "Electrónica", "Otros", "Periféricos"
    )
    var expandido by remember { mutableStateOf(false) }
    ExposedDropdownMenuBox(
        expanded = expandido,
        onExpandedChange = { expandido = it }
    ) {
        OutlinedTextField(
            value = seleccionado,
            onValueChange = {},
            readOnly = true,
            label = { Text("Categoría *") },
            placeholder = { Text("Selecciona una categoría") },
            isError = error != null,
            supportingText = { error?.let { Text(it) } },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expandido) },
            modifier = Modifier.fillMaxWidth().menuAnchor(),
            colors = coloresCamposPublicacion()
        )
        ExposedDropdownMenu(expanded = expandido, onDismissRequest = { expandido = false }) {
            categorias.forEach { categoria ->
                DropdownMenuItem(
                    text = { Text(categoria) },
                    onClick = {
                        onSeleccionado(categoria)
                        expandido = false
                    }
                )
            }
        }
    }
}

// Reutilizado por EditarProductoScreen (HU 03)
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EstadoDropdown(
    seleccionado: String,
    onSeleccionado: (String) -> Unit
) {
    var expandido by remember {
        mutableStateOf(false)
    }

    ExposedDropdownMenuBox(
        expanded = expandido,
        onExpandedChange = {
            expandido = it
        }
    ) {
        OutlinedTextField(
            value = seleccionado,
            onValueChange = {},
            readOnly = true,
            label = {
                Text("Estado")
            },
            trailingIcon = {
                ExposedDropdownMenuDefaults.TrailingIcon(
                    expanded = expandido
                )
            },
            modifier = Modifier
                .fillMaxWidth()
                .menuAnchor(),
            colors = coloresCamposPublicacion()
        )

        ExposedDropdownMenu(
            expanded = expandido,
            onDismissRequest = {
                expandido = false
            }
        ) {
            ESTADOS.forEach { opcion ->
                DropdownMenuItem(
                    text = {
                        Text(opcion)
                    },
                    onClick = {
                        onSeleccionado(opcion)
                        expandido = false
                    }
                )
            }
        }
    }
}
