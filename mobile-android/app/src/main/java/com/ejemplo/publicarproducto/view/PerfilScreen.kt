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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.TextButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
    onAbrirGuia: () -> Unit = {}
) {
    var mostrarInfoVendedor by rememberSaveable { mutableStateOf(false) }
    var mostrarNumeroYape by rememberSaveable { mutableStateOf(false) }
    val viewModel = androidx.lifecycle.viewmodel.compose.viewModel<PerfilViewModel>()
    val selectorFoto = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) {
        viewModel.seleccionarFoto(it)
    }
    LaunchedEffect(Unit) { viewModel.cargarPerfil() }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .animateContentSize(animationSpec = tween(200))
            .padding(16.dp)
    ) {
        when (val estado = viewModel.estado) {
            PerfilUiState.Cargando -> {
                Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }
            is PerfilUiState.Exito -> {
                if (viewModel.editando) {
                    FormularioEdicionPerfil(viewModel)
                } else {
                    PerfilContenido(estado.perfil, viewModel.fotoLocalUri)
                    viewModel.avisoEdicion?.let { mensaje ->
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(text = mensaje, color = MaterialTheme.colorScheme.primary)
                    }
                }

                // HU 30 - selección, vista previa y guardado de la foto personal.
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (!viewModel.editando) {
                        OutlinedButton(onClick = { viewModel.iniciarEdicion() }, modifier = Modifier.weight(1f)) {
                            Text("Editar datos")
                        }
                    }
                    TextButton(
                        onClick = { selectorFoto.launch("image/*") },
                        enabled = !viewModel.subiendoFoto,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(if (viewModel.fotoLocalUri == null) "Elegir foto" else "Cambiar foto")
                    }
                }
                if (viewModel.fotoLocalUri != null) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Button(onClick = { viewModel.subirFoto() }, enabled = !viewModel.subiendoFoto) {
                        Text(if (viewModel.subiendoFoto) "Guardando foto..." else "Actualizar foto")
                    }
                }
                if (viewModel.subiendoFoto) {
                    Spacer(modifier = Modifier.height(8.dp))
                    CircularProgressIndicator()
                }
                viewModel.avisoFoto?.let { mensaje ->
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = mensaje,
                        color = if (mensaje.startsWith("Foto de perfil")) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.error
                    )
                }

                // El acceso “Más” organiza la cuenta y las tareas frecuentes por grupo.
                Spacer(modifier = Modifier.height(16.dp))
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                        Text("Mi actividad", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                        OpcionFila("Mis compras", "Revisa el estado de tus pedidos") {
                            onNavegarA(IndicesNavegacion.PEDIDOS)
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        OpcionFila("Notificaciones", "Novedades de compras, ventas y mensajes") {
                            onNavegarA(IndicesNavegacion.NOTIFICACIONES)
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        OpcionFila("Consultas", "Habla con compradores y vendedores") {
                            onNavegarA(IndicesNavegacion.CONSULTAS)
                        }
                        if (estado.perfil.rol == "VENDEDOR") {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            OpcionFila("Mis productos", "Administra tus publicaciones") {
                                onNavegarA(IndicesNavegacion.PRODUCTOS)
                            }
                        }
                        if (estado.perfil.rol == "ADMINISTRADOR") {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            OpcionFila("Cuentas y roles", "Gestiona los accesos") {
                                onNavegarA(IndicesNavegacion.ROLES)
                            }
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            OpcionFila("Auditoría", "Consulta la actividad administrativa") {
                                onNavegarA(IndicesNavegacion.AUDITORIA)
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                        Text(text = "Mi cuenta", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                        OpcionFila(
                            titulo = "Plan Premium",
                            detalle = "Beneficios y mejoras para tu cuenta",
                            onClick = { onNavegarA(IndicesNavegacion.PREMIUM) }
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        OpcionFila(
                            titulo = "Guía rápida",
                            detalle = "Vuelve a ver cómo usar PulgaTec",
                            onClick = onAbrirGuia
                        )
                    }
                }

                // HU 29 - la sección del vendedor solo aplica a ese rol.
                if (estado.perfil.rol == "VENDEDOR") {
                    Spacer(modifier = Modifier.height(16.dp))
                    Text("Mi negocio", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(8.dp))
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) {
                            OpcionFila("Ventas", "Pedidos recibidos") { onNavegarA(IndicesNavegacion.VENTAS) }
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            OpcionFila("Métricas", "Ingresos y resultados") { onNavegarA(IndicesNavegacion.METRICAS) }
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            OpcionFila("Umbrales de stock", "Gestiona tus alertas") { onNavegarA(IndicesNavegacion.UMBRALES) }
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = { mostrarInfoVendedor = !mostrarInfoVendedor },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(if (mostrarInfoVendedor) "Ocultar información comercial" else "Información comercial")
                    }
                    AnimatedVisibility(
                        visible = mostrarInfoVendedor || viewModel.editandoVendedor,
                        enter = expandVertically(tween(190)) + fadeIn(tween(150)),
                        exit = shrinkVertically(tween(160)) + fadeOut(tween(110))
                    ) {
                        Column(Modifier.padding(top = 8.dp)) { SeccionVendedor(viewModel) }
                    }
                    OutlinedButton(
                        onClick = { mostrarNumeroYape = !mostrarNumeroYape },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(if (mostrarNumeroYape) "Ocultar configuración de Yape" else "Configurar número de Yape")
                    }
                    AnimatedVisibility(
                        visible = mostrarNumeroYape,
                        enter = expandVertically(tween(190)) + fadeIn(tween(150)),
                        exit = shrinkVertically(tween(160)) + fadeOut(tween(110))
                    ) {
                        Column(Modifier.padding(top = 8.dp)) { SeccionNumeroYape(estado.perfil.id) }
                    }
                }

            }
            is PerfilUiState.Error -> {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFFFFF1F1))
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = estado.mensaje,
                            color = Color(0xFF991B1B),
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Button(onClick = { viewModel.cargarPerfil() }) {
                            Text("Reintentar")
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Rediseño: cerrar sesión vive al final de "Mi perfil" (antes era
        // una fila en la barra superior de PantallaRaiz).
        Spacer(modifier = Modifier.height(12.dp))
        OutlinedButton(
            onClick = onCerrarSesion,
            modifier = Modifier.fillMaxWidth(),
            enabled = !viewModel.editando,
            colors = ButtonDefaults.outlinedButtonColors(
                contentColor = MaterialTheme.colorScheme.error
            )
        ) {
            Text("Cerrar sesión")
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

@Composable
private fun PerfilContenido(perfil: PerfilUsuarioResponse, fotoLocalUri: Uri?) {
    val nombre = perfil.nombre?.takeIf { it.isNotBlank() } ?: "Mi cuenta"
    val inicial = nombre.firstOrNull()?.uppercaseChar() ?: 'U'
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondary)
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Box(
                    modifier = Modifier
                        .size(78.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.tertiary),
                    contentAlignment = Alignment.Center
                ) {
                    val fotoGuardada = ConfiguracionServidor.urlImagen(perfil.fotoUrl)
                    val modeloFoto: Any? = fotoLocalUri ?: fotoGuardada
                    if (modeloFoto != null) {
                        AsyncImage(
                            model = modeloFoto,
                            contentDescription = "Foto de perfil",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize().padding(3.dp).clip(CircleShape)
                        )
                    } else {
                        Text(text = inicial.toString(), color = Color.White, fontSize = 28.sp, fontWeight = FontWeight.Bold)
                    }
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Text(
                        text = nombre,
                        fontWeight = FontWeight.Bold,
                        fontSize = 21.sp,
                        color = MaterialTheme.colorScheme.onSecondary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        if (perfil.rol == "VENDEDOR") "VENDEDOR" else "CLIENTE",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.tertiary
                    )
                }
            }
            Spacer(modifier = Modifier.height(18.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.onSecondary.copy(alpha = 0.2f))
            Spacer(modifier = Modifier.height(12.dp))
            Text(perfil.correo, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSecondary)
            Text(
                perfil.telefono?.takeIf { it.isNotBlank() } ?: "Sin teléfono registrado",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSecondary.copy(alpha = 0.72f)
            )
        }
    }
}

/**
 * HU 28 - Formulario de edición de los campos personales habilitados.
 * El rol, los permisos y la contraseña no se muestran como editables.
 */
@Composable
private fun FormularioEdicionPerfil(viewModel: PerfilViewModel) {
    val guardando = viewModel.guardando
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(text = "Editar datos personales", fontWeight = FontWeight.Bold, fontSize = 16.sp)
            Spacer(modifier = Modifier.height(12.dp))

            OutlinedTextField(
                value = viewModel.nombre,
                onValueChange = viewModel::cambiarNombre,
                label = { Text("Nombre") },
                singleLine = true,
                enabled = !guardando,
                isError = viewModel.errorNombre != null,
                modifier = Modifier.fillMaxWidth()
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
                modifier = Modifier.fillMaxWidth()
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
                modifier = Modifier.fillMaxWidth()
            )
            viewModel.errorTelefono?.let { Text(it, color = MaterialTheme.colorScheme.error) }

            viewModel.avisoEdicion?.let { mensaje ->
                Spacer(modifier = Modifier.height(8.dp))
                Text(text = mensaje, color = MaterialTheme.colorScheme.error)
            }

            Spacer(modifier = Modifier.height(16.dp))
            Row {
                Button(
                    onClick = { viewModel.guardarCambios() },
                    enabled = !guardando,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(if (guardando) "Guardando..." else "Guardar")
                }
                Spacer(modifier = Modifier.size(12.dp))
                Button(
                    onClick = { viewModel.cancelarEdicion() },
                    enabled = !guardando,
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Cancelar")
                }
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
                            color = Color.Gray,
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
 * barra inferior (Premium) o en la zona del vendedor (Ventas, Métricas,
 * Umbrales). Solo presenta el enlace: quién navega es AppNavegacion.
 */
@Composable
private fun OpcionFila(titulo: String, detalle: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = titulo, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
            Text(text = detalle, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
        }
        Icon(
            imageVector = Icons.Default.KeyboardArrowRight,
            contentDescription = null,
            tint = Color.Gray
        )
    }
}
