package com.ejemplo.publicarproducto.view

import com.ejemplo.publicarproducto.domain.*
import com.ejemplo.publicarproducto.view.components.*
import com.ejemplo.publicarproducto.viewmodel.*
import com.ejemplo.publicarproducto.view.navigation.IndicesNavegacion
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.automirrored.outlined.FactCheck
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.automirrored.outlined.HelpOutline
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.ShoppingBag
import androidx.compose.material.icons.outlined.NotificationsNone
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.ManageAccounts
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.TextButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import coil.compose.AsyncImage
import com.ejemplo.publicarproducto.model.PerfilUsuarioResponse
import com.ejemplo.publicarproducto.model.PerfilVendedorResponse
import com.ejemplo.publicarproducto.model.remote.ConfiguracionServidor
import com.ejemplo.publicarproducto.viewmodel.YapeVendedorViewModel

/**
 * HU 27 - Pantalla "Mi perfil" (Android, Jetpack Compose).
 *
 * HU 28 - Muestra los datos personales y permite entrar en modo edición
 * (nombre, correo, teléfono) con validación local, Guardar/Cancelary
 * refresco con la respuesta del backend.
 *
 * HU 29 - Si la sesión es VENDEDOR, agrega la sección "Información del
 * vendedor" con carga, edición y guardado del perfil comercial.
 */
@Composable
fun PerfilScreen(
    modifier: Modifier = Modifier,
    onNavegarA: (Int) -> Unit = {},
    onCerrarSesion: () -> Unit = {},
    onAbrirGuia: () -> Unit = {},
    onPublicar: () -> Unit = {},
    onVendedorActivado: () -> Unit = {}
) {
    var mostrarInfoVendedor by rememberSaveable { mutableStateOf(false) }
    var mostrarNumeroYape by rememberSaveable { mutableStateOf(false) }
    var mostrarActivacionVendedor by rememberSaveable { mutableStateOf(false) }
    val viewModel = androidx.lifecycle.viewmodel.compose.viewModel<PerfilViewModel>()
    val selectorFoto = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) {
        viewModel.seleccionarFoto(it)
    }
    LaunchedEffect(Unit) { viewModel.cargarPerfil() }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color.White)
            .verticalScroll(rememberScrollState())
            .animateContentSize(animationSpec = tween(200))
    ) {
        when (val estado = viewModel.estado) {
            PerfilUiState.Cargando -> {
                Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = PerfilGrafito)
                }
            }

            is PerfilUiState.Exito -> {
                if (viewModel.editando) {
                    Column(Modifier.fillMaxWidth().padding(16.dp)) {
                        FormularioEdicionPerfil(viewModel)
                    }
                } else {
                    PerfilContenido(
                        perfil = estado.perfil,
                        fotoLocalUri = viewModel.fotoLocalUri,
                        onEditar = viewModel::iniciarEdicion
                    )

                    viewModel.avisoEdicion?.let { mensaje ->
                        Text(
                            mensaje,
                            color = PerfilGrafito,
                            modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.End
                    ) {
                        TextButton(
                            onClick = { selectorFoto.launch("image/*") },
                            enabled = !viewModel.subiendoFoto
                        ) {
                            Text(if (viewModel.fotoLocalUri == null) "Cambiar foto" else "Elegir otra foto")
                        }
                    }

                    if (viewModel.fotoLocalUri != null) {
                        Button(
                            onClick = { viewModel.subirFoto() },
                            enabled = !viewModel.subiendoFoto,
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = com.ejemplo.publicarproducto.view.theme.TurquesaTecsup, contentColor = com.ejemplo.publicarproducto.view.theme.GrafitoPulgaTec)
                        ) {
                            Text(if (viewModel.subiendoFoto) "Guardando foto..." else "Actualizar foto")
                        }
                    }
                    if (viewModel.subiendoFoto) {
                        CircularProgressIndicator(
                            modifier = Modifier.padding(16.dp),
                            color = PerfilGrafito
                        )
                    }
                    viewModel.avisoFoto?.let { mensaje ->
                        Text(
                            mensaje,
                            modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp),
                            color = if (mensaje.startsWith("Foto de perfil")) PerfilGrafito
                            else MaterialTheme.colorScheme.error
                        )
                    }

                    // Atajos equivalentes a Inicio y Ayuda de la referencia.
                    OpcionFila(Icons.Outlined.Home, "Inicio") {
                        onNavegarA(IndicesNavegacion.INICIO)
                    }
                    OpcionFila(Icons.AutoMirrored.Outlined.HelpOutline, "Ayuda") {
                        onAbrirGuia()
                    }
                    SeparadorPerfil()

                    SeccionPerfil("Mi actividad") {
                        OpcionFila(Icons.Outlined.ShoppingBag, "Mis compras") {
                            onNavegarA(IndicesNavegacion.PEDIDOS)
                        }
                        OpcionFila(Icons.Outlined.NotificationsNone, "Notificaciones") {
                            onNavegarA(IndicesNavegacion.NOTIFICACIONES)
                        }
                        OpcionFila(Icons.Outlined.ChatBubbleOutline, "Consultas") {
                            onNavegarA(IndicesNavegacion.CONSULTAS)
                        }
                        OpcionFila(Icons.Outlined.ChatBubbleOutline, "Coordinación de entrega") {
                            onNavegarA(IndicesNavegacion.COORDINACION)
                        }
                        if (estado.perfil.rol == "VENDEDOR") {
                            OpcionFila(Icons.Outlined.Inventory2, "Mis productos") {
                                onNavegarA(IndicesNavegacion.PRODUCTOS)
                            }
                        }
                    }

                    SeparadorPerfil()
                    SeccionPerfil("Descubre") {
                        OpcionFila(Icons.AutoMirrored.Outlined.MenuBook, "Guía rápida") {
                            onAbrirGuia()
                        }
                    }

                    if (estado.perfil.rol == "CLIENTE") {
                        SeparadorPerfil()
                        SeccionPerfil("Vende en PulgaTec") {
                            OpcionFila(
                                Icons.Outlined.Storefront,
                                if (mostrarActivacionVendedor) "Ocultar formulario" else "Activa tu tienda",
                                chevron = true
                            ) {
                                if (!mostrarActivacionVendedor) {
                                    viewModel.iniciarActivacionVendedor(estado.perfil)
                                }
                                mostrarActivacionVendedor = !mostrarActivacionVendedor
                            }
                            AnimatedVisibility(
                                visible = mostrarActivacionVendedor,
                                enter = expandVertically(tween(190)) + fadeIn(tween(150)),
                                exit = shrinkVertically(tween(160)) + fadeOut(tween(110))
                            ) {
                                Column(Modifier.padding(horizontal = 20.dp, vertical = 8.dp)) {
                                    FormularioActivacionVendedor(viewModel, onVendedorActivado)
                                }
                            }
                        }
                    }

                    if (estado.perfil.rol == "VENDEDOR") {
                        SeparadorPerfil()
                        SeccionPerfil("Mi negocio") {
                            OpcionFila(Icons.Filled.Add, "Publicar producto") {
                                onPublicar()
                            }
                            OpcionFila(Icons.Outlined.Storefront, "Ventas") {
                                onNavegarA(IndicesNavegacion.VENTAS)
                            }
                            OpcionFila(Icons.Outlined.BarChart, "Métricas") {
                                onNavegarA(IndicesNavegacion.METRICAS)
                            }
                            OpcionFila(Icons.Outlined.WarningAmber, "Umbrales de stock") {
                                onNavegarA(IndicesNavegacion.UMBRALES)
                            }
                            OpcionFila(
                                Icons.Outlined.Storefront,
                                if (mostrarInfoVendedor) "Ocultar información comercial" else "Información comercial",
                                chevron = true
                            ) {
                                mostrarInfoVendedor = !mostrarInfoVendedor
                            }
                            AnimatedVisibility(
                                visible = mostrarInfoVendedor || viewModel.editandoVendedor,
                                enter = expandVertically(tween(190)) + fadeIn(tween(150)),
                                exit = shrinkVertically(tween(160)) + fadeOut(tween(110))
                            ) {
                                Column(Modifier.padding(horizontal = 20.dp, vertical = 8.dp)) {
                                    SeccionVendedor(viewModel)
                                }
                            }
                            OpcionFila(
                                Icons.Outlined.AccountBalanceWallet,
                                if (mostrarNumeroYape) "Ocultar configuración de Yape" else "Configurar número de Yape",
                                chevron = true
                            ) {
                                mostrarNumeroYape = !mostrarNumeroYape
                            }
                            AnimatedVisibility(
                                visible = mostrarNumeroYape,
                                enter = expandVertically(tween(190)) + fadeIn(tween(150)),
                                exit = shrinkVertically(tween(160)) + fadeOut(tween(110))
                            ) {
                                Column(Modifier.padding(horizontal = 20.dp, vertical = 8.dp)) {
                                    SeccionNumeroYape(estado.perfil.id)
                                }
                            }
                        }
                    }

                    if (estado.perfil.rol == "ADMINISTRADOR") {
                        SeparadorPerfil()
                        SeccionPerfil("Administración") {
                            OpcionFila(Icons.Outlined.ManageAccounts, "Cuentas y roles") {
                                onNavegarA(IndicesNavegacion.ROLES)
                            }
                            OpcionFila(Icons.AutoMirrored.Outlined.FactCheck, "Auditoría") {
                                onNavegarA(IndicesNavegacion.AUDITORIA)
                            }
                        }
                    }

                    SeparadorPerfil()
                    OpcionFila(
                        Icons.AutoMirrored.Outlined.Logout,
                        "Cerrar sesión",
                        labelColor = MaterialTheme.colorScheme.error,
                        modifier = Modifier.padding(bottom = 12.dp),
                        onClick = onCerrarSesion
                    )
                }
            }

            is PerfilUiState.Error -> {
                Column(Modifier.fillMaxWidth().padding(20.dp)) {
                    Text(
                        estado.mensaje,
                        color = MaterialTheme.colorScheme.error,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(Modifier.height(12.dp))
                    Button(
                        onClick = { viewModel.cargarPerfil() },
                        colors = ButtonDefaults.buttonColors(containerColor = com.ejemplo.publicarproducto.view.theme.TurquesaTecsup, contentColor = com.ejemplo.publicarproducto.view.theme.GrafitoPulgaTec)
                    ) {
                        Text("Reintentar")
                    }
                }
            }
        }
    }
}

@Composable
private fun SeccionNumeroYape(usuarioId: Long) {
    val yape = androidx.lifecycle.viewmodel.compose.viewModel<YapeVendedorViewModel>(key = "numero-yape-$usuarioId")
    LaunchedEffect(usuarioId) { yape.cargar() }
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Número para recibir Yape", style = MaterialTheme.typography.titleMedium)
            Text("Configura el número que verá el comprador antes de pagar. Es independiente de tu teléfono de contacto.",
                style = MaterialTheme.typography.bodySmall)
            OutlinedTextField(
                value = yape.numero,
                onValueChange = yape::cambiarNumero,
                label = { Text("Número Yape (9 dígitos)") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                enabled = !yape.ocupado,
                modifier = Modifier.fillMaxWidth()
            )
            Button(onClick = yape::guardar, enabled = !yape.ocupado && yape.numero.length == 9) {
                Text("Guardar número Yape")
            }
            yape.aviso?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
        }
    }
}

private val PerfilAmarillo = com.ejemplo.publicarproducto.view.theme.TurquesaTecsup
private val PerfilGrafito = com.ejemplo.publicarproducto.view.theme.GrafitoPulgaTec
private val PerfilGrisSeccion = com.ejemplo.publicarproducto.view.theme.GrisTextoAccesible
private val PerfilSeparador = Color(0xFFE2E2E2)

@Composable
private fun PerfilContenido(
    perfil: PerfilUsuarioResponse,
    fotoLocalUri: Uri?,
    onEditar: () -> Unit
) {
    val nombre = perfil.nombre?.takeIf { it.isNotBlank() } ?: "Mi cuenta"
    val inicial = nombre.firstOrNull()?.uppercaseChar() ?: 'U'

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.secondary)
            .padding(horizontal = 24.dp, vertical = 24.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(76.dp)
                    .clip(CircleShape)
                    .background(Color.White),
                contentAlignment = Alignment.Center
            ) {
                val fotoGuardada = ConfiguracionServidor.urlImagen(perfil.fotoUrl)
                val modeloFoto: Any? = fotoLocalUri ?: fotoGuardada
                if (modeloFoto != null) {
                    AsyncImage(
                        model = modeloFoto,
                        contentDescription = "Foto de perfil",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize().padding(2.dp).clip(CircleShape)
                    )
                } else {
                    Text(
                        inicial.toString(),
                        color = PerfilGrafito,
                        fontSize = 28.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    nombre,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 21.sp,
                    color = PerfilGrafito,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                TextButton(
                    onClick = onEditar,
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp)
                ) {
                    Text(
                        "Mi perfil  ›",
                        color = PerfilGrafito,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Normal
                    )
                }
            }
        }
    }
}

@Composable
private fun SeccionPerfil(titulo: String, contenido: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxWidth()) {
        Text(
            titulo,
            modifier = Modifier.padding(start = 22.dp, end = 16.dp, top = 18.dp, bottom = 10.dp),
            color = PerfilGrisSeccion,
            fontSize = 16.sp,
            fontWeight = FontWeight.SemiBold
        )
        Column(content = contenido)
    }
}

@Composable
private fun SeparadorPerfil() {
    HorizontalDivider(
        modifier = Modifier.padding(top = 8.dp),
        color = PerfilSeparador,
        thickness = 1.dp
    )
}

@Composable
private fun FormularioActivacionVendedor(
    viewModel: PerfilViewModel,
    onVendedorActivado: () -> Unit
) {
    val activando = viewModel.activandoVendedor
    Text(
        "Completa los datos de tu tienda. Tu cuenta actual también conservará las compras.",
        color = PerfilGrisSeccion,
        fontSize = 14.sp
    )
    Spacer(Modifier.height(12.dp))
    OutlinedTextField(
        value = viewModel.nombreComercial,
        onValueChange = viewModel::cambiarNombreComercial,
        label = { Text("Nombre de la tienda") },
        singleLine = true,
        enabled = !activando,
        isError = viewModel.errorNombreComercial != null,
        modifier = Modifier.fillMaxWidth()
    )
    viewModel.errorNombreComercial?.let { Text(it, color = MaterialTheme.colorScheme.error) }
    Spacer(Modifier.height(10.dp))
    OutlinedTextField(
        value = viewModel.descripcion,
        onValueChange = viewModel::cambiarDescripcion,
        label = { Text("¿Qué venderás?") },
        minLines = 2,
        maxLines = 4,
        enabled = !activando,
        isError = viewModel.errorDescripcion != null,
        modifier = Modifier.fillMaxWidth()
    )
    viewModel.errorDescripcion?.let { Text(it, color = MaterialTheme.colorScheme.error) }
    Spacer(Modifier.height(10.dp))
    OutlinedTextField(
        value = viewModel.telefonoActivacion,
        onValueChange = viewModel::cambiarTelefonoActivacion,
        label = { Text("Celular de contacto") },
        singleLine = true,
        enabled = !activando,
        isError = viewModel.errorTelefonoActivacion != null,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
        modifier = Modifier.fillMaxWidth()
    )
    viewModel.errorTelefonoActivacion?.let { Text(it, color = MaterialTheme.colorScheme.error) }
    Spacer(Modifier.height(10.dp))
    OutlinedTextField(
        value = viewModel.numeroYapeActivacion,
        onValueChange = viewModel::cambiarNumeroYapeActivacion,
        label = { Text("Número afiliado a Yape") },
        singleLine = true,
        enabled = !activando,
        isError = viewModel.errorYapeActivacion != null,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
        modifier = Modifier.fillMaxWidth()
    )
    viewModel.errorYapeActivacion?.let { Text(it, color = MaterialTheme.colorScheme.error) }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Checkbox(
            checked = viewModel.confirmarYapeActivacion,
            onCheckedChange = viewModel::cambiarConfirmacionYape,
            enabled = !activando
        )
        Text("Confirmo que este número puede recibir pagos por Yape.", fontSize = 13.sp)
    }
    viewModel.errorConfirmacionYape?.let { Text(it, color = MaterialTheme.colorScheme.error) }
    viewModel.avisoVendedor?.let { mensaje ->
        Spacer(Modifier.height(6.dp))
        Text(mensaje, color = MaterialTheme.colorScheme.error, fontSize = 13.sp)
    }
    Spacer(Modifier.height(8.dp))
    Button(
        onClick = { viewModel.activarVendedor(onVendedorActivado) },
        enabled = !activando,
        modifier = Modifier.fillMaxWidth(),
        colors = ButtonDefaults.buttonColors(containerColor = PerfilAmarillo, contentColor = com.ejemplo.publicarproducto.view.theme.GrafitoPulgaTec)
    ) {
        Text(if (activando) "Activando tienda…" else "Activar ventas", fontWeight = FontWeight.SemiBold)
    }
}

/**
 * HU 28 - Formulario de edición de los campos personales habilitados.
 * El rol, los permisos y la contraseña no se muestran como editables.
 */
@Composable
private fun FormularioEdicionPerfil(viewModel: PerfilViewModel) {
    val guardando = viewModel.guardando
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color.White)
            .padding(vertical = 8.dp)
    ) {
            Text(text = "Editar datos personales", fontWeight = FontWeight.Bold, fontSize = 20.sp, color = PerfilGrafito)
            Spacer(modifier = Modifier.height(4.dp))
            Text(text = "Mantén tu información actualizada", fontSize = 14.sp, color = PerfilGrisSeccion)
            Spacer(modifier = Modifier.height(20.dp))

            OutlinedTextField(
                value = viewModel.nombre,
                onValueChange = viewModel::cambiarNombre,
                label = { Text("Nombre") },
                singleLine = true,
                enabled = !guardando,
                isError = viewModel.errorNombre != null,
                modifier = Modifier.fillMaxWidth(),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = PerfilGrafito,
                    focusedLabelColor = PerfilGrafito,
                    cursorColor = PerfilGrafito
                )
            )
            viewModel.errorNombre?.let { Text(it, color = MaterialTheme.colorScheme.error) }

            Spacer(modifier = Modifier.height(12.dp))

            OutlinedTextField(
                value = viewModel.correo,
                onValueChange = viewModel::cambiarCorreo,
                label = { Text("Correo electrónico") },
                singleLine = true,
                enabled = !guardando,
                isError = viewModel.errorCorreo != null,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                modifier = Modifier.fillMaxWidth(),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = PerfilGrafito,
                    focusedLabelColor = PerfilGrafito,
                    cursorColor = PerfilGrafito
                )
            )
            viewModel.errorCorreo?.let { Text(it, color = MaterialTheme.colorScheme.error) }

            Spacer(modifier = Modifier.height(12.dp))

            OutlinedTextField(
                value = viewModel.telefono,
                onValueChange = viewModel::cambiarTelefono,
                label = { Text("Teléfono (opcional)") },
                singleLine = true,
                enabled = !guardando,
                isError = viewModel.errorTelefono != null,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                modifier = Modifier.fillMaxWidth(),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = PerfilGrafito,
                    focusedLabelColor = PerfilGrafito,
                    cursorColor = PerfilGrafito
                )
            )
            viewModel.errorTelefono?.let { Text(it, color = MaterialTheme.colorScheme.error) }

            viewModel.avisoEdicion?.let { mensaje ->
                Spacer(modifier = Modifier.height(8.dp))
                Text(text = mensaje, color = MaterialTheme.colorScheme.error)
            }

            Spacer(modifier = Modifier.height(24.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Button(
                    onClick = { viewModel.guardarCambios() },
                    enabled = !guardando,
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = PerfilAmarillo,
                        contentColor = com.ejemplo.publicarproducto.view.theme.GrafitoPulgaTec,
                        disabledContainerColor = com.ejemplo.publicarproducto.view.theme.FondoTurquesaSuave,
                        disabledContentColor = PerfilGrafito
                    )
                ) {
                    Text(if (guardando) "Guardando..." else "Guardar")
                }
                OutlinedButton(
                    onClick = { viewModel.cancelarEdicion() },
                    enabled = !guardando,
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = com.ejemplo.publicarproducto.view.theme.GrafitoPulgaTec)
                ) {
                    Text("Cancelar")
                }
    }
    }
}

/**
 * HU 29 - Sección "Información del vendedor" (solo rol VENDEDOR).
 * Carga el perfil comercial, permite completarlo/editarlo y guardarlo.
 */
@Composable
private fun SeccionVendedor(viewModel: PerfilViewModel) {
    Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(text = "Información del vendedor", fontWeight = FontWeight.Bold, fontSize = 16.sp)
            Spacer(modifier = Modifier.height(8.dp))

            when {
                viewModel.cargandoVendedor -> {
                    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }

                viewModel.editandoVendedor -> {
                    FormularioVendedor(viewModel)
                }

                else -> {
                    val perfil = viewModel.perfilVendedor
                    val sinCompletar = perfil?.nombreComercial.isNullOrBlank()
                    if (sinCompletar) {
                        Text(
                            text = "Aún no has completado tu información comercial. " +
                                "Complétala para generar más confianza en tus clientes.",
                            color = com.ejemplo.publicarproducto.view.theme.GrisTextoAccesible,
                            fontSize = 13.sp
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                    }
                    DatosFila("Nombre comercial", perfil?.nombreComercial?.takeIf { it.isNotBlank() } ?: "Sin completar")
                    DatosFila("Descripción", perfil?.descripcion?.takeIf { it.isNotBlank() } ?: "Sin completar")
                    DatosFila("Teléfono de contacto", perfil?.telefonoContacto?.takeIf { it.isNotBlank() } ?: "Sin completar")
                    Text("El teléfono de contacto se cambia en tus datos personales; tu número Yape se configura aparte.",
                        style = MaterialTheme.typography.bodySmall)

                    viewModel.avisoVendedor?.let { mensaje ->
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(text = mensaje, color = MaterialTheme.colorScheme.primary, fontSize = 13.sp)
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedButton(onClick = { viewModel.iniciarEdicionVendedor() }) {
                        Text(if (sinCompletar) "Completar información" else "Editar información")
                    }
                }
            }
        }
    }
}

@Composable
private fun FormularioVendedor(viewModel: PerfilViewModel) {
    val guardando = viewModel.guardandoVendedor

    OutlinedTextField(
        value = viewModel.nombreComercial,
        onValueChange = viewModel::cambiarNombreComercial,
        label = { Text("Nombre comercial") },
        singleLine = true,
        enabled = !guardando,
        isError = viewModel.errorNombreComercial != null,
        modifier = Modifier.fillMaxWidth()
    )
    viewModel.errorNombreComercial?.let { Text(it, color = MaterialTheme.colorScheme.error) }

    Spacer(modifier = Modifier.height(12.dp))

    OutlinedTextField(
        value = viewModel.descripcion,
        onValueChange = viewModel::cambiarDescripcion,
        label = { Text("Descripción") },
        enabled = !guardando,
        isError = viewModel.errorDescripcion != null,
        minLines = 3,
        modifier = Modifier.fillMaxWidth()
    )
    viewModel.errorDescripcion?.let { Text(it, color = MaterialTheme.colorScheme.error) }

    Spacer(modifier = Modifier.height(12.dp))

    viewModel.avisoVendedor?.let { mensaje ->
        Spacer(modifier = Modifier.height(8.dp))
        Text(text = mensaje, color = MaterialTheme.colorScheme.error)
    }

    Spacer(modifier = Modifier.height(16.dp))
    Row {
        Button(
            onClick = { viewModel.guardarPerfilVendedor() },
            enabled = !guardando,
            modifier = Modifier.weight(1f)
        ) {
            Text(if (guardando) "Guardando..." else "Guardar")
        }
        Spacer(modifier = Modifier.size(12.dp))
        Button(
            onClick = { viewModel.cancelarEdicionVendedor() },
            enabled = !guardando,
            modifier = Modifier.weight(1f)
        ) {
            Text("Cancelar")
        }
    }
}

@Composable
private fun DatosFila(etiqueta: String, valor: String) {
    Column(modifier = Modifier.padding(vertical = 5.dp)) {
        Text(text = etiqueta, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(text = valor, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
    }
}

/**
 * Fila de acceso desde "Mi perfil" a una pantalla que antes estaba en la
 * barra inferior o en la zona del vendedor (Ventas, Métricas,
 * Umbrales). Solo presenta el enlace: quién navega es AppNavegacion.
 */
@Composable
private fun OpcionFila(
    icono: ImageVector,
    titulo: String,
    modifier: Modifier = Modifier,
    chevron: Boolean = false,
    labelColor: Color = Color(0xFF454545),
    onClick: () -> Unit
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(62.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 22.dp),
        horizontalArrangement = Arrangement.spacedBy(24.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icono,
            contentDescription = null,
            tint = labelColor,
            modifier = Modifier.size(27.dp)
        )
        Text(
            titulo,
            modifier = Modifier.weight(1f),
            color = labelColor,
            fontSize = 16.sp,
            fontWeight = FontWeight.Normal,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        if (chevron) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = PerfilGrisSeccion
            )
        }
    }
}
