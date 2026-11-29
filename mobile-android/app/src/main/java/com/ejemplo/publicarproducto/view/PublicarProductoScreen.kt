package com.ejemplo.publicarproducto.view

import com.ejemplo.publicarproducto.domain.*
import com.ejemplo.publicarproducto.view.components.*
import com.ejemplo.publicarproducto.viewmodel.*
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.result.PickVisualMediaRequest
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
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
import coil.compose.AsyncImage
import com.ejemplo.publicarproducto.view.theme.AzulNocheTecsup
import com.ejemplo.publicarproducto.view.theme.AzulProfundoTecsup
import com.ejemplo.publicarproducto.view.theme.FondoNeutro
import com.ejemplo.publicarproducto.view.theme.FondoTurquesaSuave
import com.ejemplo.publicarproducto.view.theme.GrisBorde
import com.ejemplo.publicarproducto.view.theme.GrisTexto
import com.ejemplo.publicarproducto.view.theme.TextoPrincipal
import com.ejemplo.publicarproducto.view.theme.VerdeExito

private val ESTADOS = listOf(
    "DISPONIBLE",
    "AGOTADO",
    "INACTIVO"
)

private val PublicarAccion = com.ejemplo.publicarproducto.view.theme.TurquesaTecsup
private val PublicarGrafito = TextoPrincipal
private val PublicarGris = GrisTexto
private val PublicarBorde = GrisBorde

@Composable
private fun coloresCamposPublicacion() = OutlinedTextFieldDefaults.colors(
    focusedTextColor = PublicarGrafito,
    unfocusedTextColor = PublicarGrafito,
    focusedBorderColor = AzulProfundoTecsup,
    unfocusedBorderColor = PublicarBorde,
    focusedLabelColor = AzulProfundoTecsup,
    unfocusedLabelColor = PublicarGris,
    cursorColor = AzulProfundoTecsup,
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
    val selectorImagen = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(PublicarProductoViewModel.MAX_IMAGENES)
    ) { uri ->
        viewModel.agregarImagenes(uri)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(FondoNeutro)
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
            enabled = !viewModel.publicacionPendiente,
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
            enabled = !viewModel.publicacionPendiente,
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
                enabled = !viewModel.publicacionPendiente,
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
                enabled = !viewModel.publicacionPendiente,
                modifier = Modifier.weight(1f),
                colors = coloresCamposPublicacion()
            )
        }

        CategoriaDropdown(
            seleccionado = viewModel.categoria,
            onSeleccionado = viewModel::onCategoriaChange,
            error = viewModel.erroresCampo["categoria"],
            enabled = !viewModel.publicacionPendiente
        )

        EstadoDropdown(
            seleccionado = viewModel.estado,
            onSeleccionado = viewModel::onEstadoChange,
            enabled = !viewModel.publicacionPendiente
        )

        Spacer(modifier = Modifier.height(4.dp))
        FotosProductoSection(
            fotos = viewModel.imagenesUri,
            cantidadSubida = viewModel.cantidadFotosSubidas(),
            progresoSubida = viewModel.progresoSubida,
            pendiente = viewModel.publicacionPendiente,
            puedeAgregar = viewModel.hayEspacioParaImagenes(),
            puedeQuitar = viewModel::imagenPuedeQuitarse,
            onAgregar = {
                selectorImagen.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
            },
            onQuitar = viewModel::quitarImagen
        )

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
                colors = ButtonDefaults.buttonColors(containerColor = PublicarAccion, contentColor = com.ejemplo.publicarproducto.view.theme.GrafitoPulgaTec)
            ) {
                Text(
                    if (viewModel.uiState == PublicarUiState.Loading) {
                        if (viewModel.publicacionPendiente) "Subiendo fotos…" else "Creando publicación…"
                    } else if (viewModel.publicacionPendiente) {
                        "Completar publicación"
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
                enabled = viewModel.uiState != PublicarUiState.Loading && !viewModel.publicacionPendiente,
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

                    Text(if (viewModel.publicacionPendiente) {
                        "Subiendo foto ${viewModel.progresoSubida} de ${viewModel.imagenesUri.size}…"
                    } else "Creando publicación…")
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

@Composable
private fun FotosProductoSection(
    fotos: List<String>,
    cantidadSubida: Int,
    progresoSubida: Int,
    pendiente: Boolean,
    puedeAgregar: Boolean,
    puedeQuitar: (String) -> Boolean,
    onAgregar: () -> Unit,
    onQuitar: (String) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically) {
            Text("Fotos del producto", fontWeight = FontWeight.SemiBold, color = PublicarGrafito)
            Text("${fotos.size}/${PublicarProductoViewModel.MAX_IMAGENES}",
                style = MaterialTheme.typography.labelMedium, color = PublicarGris)
        }

        if (fotos.isEmpty()) {
            FotoAgregar(Modifier.fillMaxWidth().height(112.dp), "Añadir fotos", onAgregar)
        } else {
            val totalCeldas = fotos.size + if (puedeAgregar) 1 else 0
            for (inicio in 0 until totalCeldas step 4) {
                val fin = minOf(inicio + 4, totalCeldas)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    for (indice in inicio until fin) {
                        val celda = Modifier.weight(1f).aspectRatio(1f)
                        if (indice < fotos.size) {
                            val foto = fotos[indice]
                            Box(celda.clip(RoundedCornerShape(4.dp))) {
                                AsyncImage(
                                    model = Uri.parse(foto),
                                    contentDescription = if (indice == 0) "Foto principal del producto" else "Foto ${indice + 1} del producto",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                                if (puedeQuitar(foto)) {
                                    IconButton(
                                        onClick = { onQuitar(foto) },
                                        modifier = Modifier.align(Alignment.TopEnd).padding(3.dp).size(26.dp)
                                            .clip(CircleShape).background(com.ejemplo.publicarproducto.view.theme.TurquesaTecsup)
                                    ) {
                                        Icon(Icons.Default.Close, contentDescription = "Quitar foto",
                                            tint = com.ejemplo.publicarproducto.view.theme.GrafitoPulgaTec, modifier = Modifier.size(15.dp))
                                    }
                                } else {
                                    Text("✓", color = com.ejemplo.publicarproducto.view.theme.GrafitoPulgaTec, fontWeight = FontWeight.Bold,
                                        modifier = Modifier.align(Alignment.TopEnd).padding(4.dp)
                                            .clip(CircleShape).background(com.ejemplo.publicarproducto.view.theme.TurquesaTecsup).padding(horizontal = 6.dp, vertical = 2.dp))
                                }
                                if (indice == 0) {
                                    Text("Principal", color = com.ejemplo.publicarproducto.view.theme.GrafitoPulgaTec, style = MaterialTheme.typography.labelSmall,
                                        modifier = Modifier.align(Alignment.BottomStart).fillMaxWidth()
                                            .background(com.ejemplo.publicarproducto.view.theme.TurquesaTecsup.copy(alpha = 0.92f)).padding(horizontal = 5.dp, vertical = 2.dp))
                                }
                            }
                        } else {
                            FotoAgregar(celda.aspectRatio(1f), "Añadir", onAgregar)
                        }
                    }
                    repeat(4 - (fin - inicio)) { Spacer(Modifier.weight(1f)) }
                }
            }
        }

        Text(
            if (pendiente) "${cantidadSubida} de ${fotos.size} fotos guardadas. Puedes reintentar para completar la galería."
            else "La primera foto será la portada. Puedes elegir hasta 5 fotos.",
            style = MaterialTheme.typography.bodySmall,
            color = PublicarGris
        )
        if (pendiente && progresoSubida > cantidadSubida) {
            Text("Subiendo foto $progresoSubida de ${fotos.size}…",
                style = MaterialTheme.typography.labelMedium, color = AzulProfundoTecsup)
        }
    }
}

@Composable
private fun FotoAgregar(modifier: Modifier, texto: String, onClick: () -> Unit) {
    Column(
        modifier = modifier.clip(RoundedCornerShape(4.dp)).background(FondoTurquesaSuave)
            .border(1.dp, PublicarBorde, RoundedCornerShape(4.dp)).clickable(onClick = onClick)
            .padding(6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(Icons.Default.Add, contentDescription = null, tint = AzulProfundoTecsup)
        Text(texto, color = AzulNocheTecsup, style = MaterialTheme.typography.labelSmall,
            textAlign = TextAlign.Center, maxLines = 1)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CategoriaDropdown(
    seleccionado: String,
    onSeleccionado: (String) -> Unit,
    error: String?,
    enabled: Boolean = true
) {
    val categorias = listOf(
        "Accesorios", "Audio y video", "Celulares y tablets", "Componentes de PC",
        "Computadoras", "Electrónica", "Otros", "Periféricos"
    )
    var expandido by remember { mutableStateOf(false) }
    ExposedDropdownMenuBox(
        expanded = expandido,
        onExpandedChange = { if (enabled) expandido = it }
    ) {
        OutlinedTextField(
            value = seleccionado,
            onValueChange = {},
            readOnly = true,
            enabled = enabled,
            label = { Text("Categoría *") },
            placeholder = { Text("Selecciona una categoría") },
            isError = error != null,
            supportingText = { error?.let { Text(it) } },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expandido) },
            modifier = Modifier.fillMaxWidth().menuAnchor(),
            colors = coloresCamposPublicacion()
        )
        ExposedDropdownMenu(expanded = expandido && enabled, onDismissRequest = { expandido = false }) {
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
    onSeleccionado: (String) -> Unit,
    enabled: Boolean = true
) {
    var expandido by remember {
        mutableStateOf(false)
    }

    ExposedDropdownMenuBox(
        expanded = expandido,
        onExpandedChange = {
            if (enabled) expandido = it
        }
    ) {
        OutlinedTextField(
            value = seleccionado,
            onValueChange = {},
            readOnly = true,
            enabled = enabled,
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
            expanded = expandido && enabled,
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
