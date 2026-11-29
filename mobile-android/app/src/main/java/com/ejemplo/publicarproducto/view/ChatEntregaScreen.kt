package com.ejemplo.publicarproducto.view

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.ejemplo.publicarproducto.viewmodel.EntregaViewModel
import com.ejemplo.publicarproducto.view.theme.FondoNeutro
import com.ejemplo.publicarproducto.view.theme.RojoPulgaTecOscuro
import com.ejemplo.publicarproducto.view.theme.RojoPulgaTecSuave

import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter

private val GrafitoChat = com.ejemplo.publicarproducto.view.theme.GrafitoPulgaTec
private val AmarilloChat = com.ejemplo.publicarproducto.view.theme.FondoTurquesaSuave
private val AmarilloChatBorde = com.ejemplo.publicarproducto.view.theme.TurquesaBordeSuave

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatEntregaScreen(
    id: Long,
    vendedor: Boolean,
    vm: EntregaViewModel,
    onCerrar: () -> Unit,
    usuarioId: Long? = null
) {
    var encuentro by rememberSaveable(id) { mutableStateOf(false) }

    val esVendedor = usuarioId?.let { vm.hilo?.vendedorId == it } ?: vendedor
    val nombreCliente = vm.hilo?.nombreComprador?.takeIf { it.isNotBlank() } ?: "Cliente"
    val nombreVendedor = vm.hilo?.nombreVendedor?.takeIf { it.isNotBlank() } ?: "Vendedor"
    val otroNombre = if (esVendedor) nombreCliente else nombreVendedor
    val rolOtro = if (esVendedor) "Cliente / Comprador" else "Vendedor"

    val lista = rememberLazyListState()
    val propuesta = remember(vm.mensajes) {
        vm.mensajes.lastOrNull { it.texto.startsWith("Punto de encuentro propuesto: ") }
    }
    LaunchedEffect(vm.mensajes.lastOrNull()?.id, propuesta?.id) {
        if (vm.mensajes.isNotEmpty()) {
            val indiceUltimoMensaje = vm.mensajes.lastIndex + if (propuesta != null) 1 else 0
            lista.animateScrollToItem(indiceUltimoMensaje)
        }
    }

    Dialog(onDismissRequest = onCerrar, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Scaffold(
            modifier = Modifier
                .fillMaxSize()
                .imePadding(),
            containerColor = FondoNeutro,
            topBar = {
                TopAppBar(
                    title = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = AmarilloChat,
                                modifier = Modifier.size(40.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = otroNombre.take(1).uppercase(),
                                        fontWeight = FontWeight.Bold,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = GrafitoChat
                                    )
                                }
                            }
                            Column {
                                Text(
                                    text = otroNombre,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "$rolOtro · Coordinación de entrega",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSecondary.copy(alpha = 0.72f)
                                )
                            }
                        }
                    },
                    navigationIcon = {
                        IconButton(onClick = onCerrar) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, "Volver al pedido")
                        }
                    },
                    actions = {
                        IconButton(
                            enabled = !vm.chatOcupado,
                            onClick = { if (vm.hilo == null) vm.abrirChat(id) else vm.leer(id) }
                        ) {
                            Icon(Icons.Default.Refresh, "Actualizar conversación")
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = AmarilloChat,
                        titleContentColor = GrafitoChat,
                        navigationIconContentColor = GrafitoChat,
                        actionIconContentColor = GrafitoChat
                    )
                )
            },
            bottomBar = {
                Surface(
                    shadowElevation = 8.dp,
                    tonalElevation = 8.dp,
                    color = FondoNeutro
                ) {
                    Column(
                        Modifier
                            .navigationBarsPadding()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        vm.errorChat?.let {
                            Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                        }

                        OutlinedButton(
                            onClick = { encuentro = true },
                            enabled = vm.hilo != null && !vm.chatOcupado,
                            modifier = Modifier.fillMaxWidth(),
                            shape = MaterialTheme.shapes.large,
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = RojoPulgaTecOscuro)
                        ) {
                            Icon(Icons.Default.LocationOn, contentDescription = null, modifier = Modifier.size(18.dp), tint = GrafitoChat)
                            Spacer(Modifier.width(6.dp))
                            Text("Proponer punto de encuentro", color = GrafitoChat)
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = vm.borrador,
                                onValueChange = { if (it.length <= 2000) vm.borrador = it },
                                placeholder = { Text("Escribe un mensaje") },
                                modifier = Modifier.weight(1f),
                                maxLines = 4,
                                shape = MaterialTheme.shapes.large,
                                enabled = vm.hilo != null && !vm.chatOcupado,
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = AmarilloChatBorde,
                                    focusedLabelColor = GrafitoChat,
                                    cursorColor = GrafitoChat
                                )
                            )
                            FilledIconButton(
                                onClick = { vm.enviar(id) },
                                enabled = vm.hilo != null && !vm.chatOcupado && vm.borrador.isNotBlank(),
                                colors = IconButtonDefaults.filledIconButtonColors(
                                    containerColor = GrafitoChat,
                                    contentColor = Color.White
                                )
                            ) {
                                Icon(Icons.AutoMirrored.Filled.Send, "Enviar mensaje")
                            }
                        }
                    }
                }
            }
        ) { padding ->
            Column(Modifier.fillMaxSize().padding(padding)) {
                if (vm.chatOcupado) LinearProgressIndicator(Modifier.fillMaxWidth(), color = GrafitoChat)

                if (vm.mensajes.isEmpty()) {
                    Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                        Column(
                            Modifier.padding(32.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = AmarilloChat,
                                modifier = Modifier.size(64.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.Default.Person, null, Modifier.size(36.dp), tint = RojoPulgaTecOscuro)
                                }
                            }
                            Text("Coordina con $otroNombre", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold,
                                color = RojoPulgaTecOscuro)
                            Text(
                                "Comparte un punto de encuentro o envía un mensaje directo para acordar la entrega del producto.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center
                            )
                            if (vm.hilo == null && !vm.chatOcupado) {
                                Button(onClick = { vm.abrirChat(id) }, colors = ButtonDefaults.buttonColors(containerColor = GrafitoChat)) {
                                    Text("Reintentar conexión")
                                }
                            }
                        }
                    }
                } else {
                    LazyColumn(
                        Modifier.weight(1f).fillMaxWidth(),
                        state = lista,
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (propuesta != null) {
                            item(key = "propuesta-encuentro-${propuesta.id}") {
                                Card(
                                    Modifier.fillMaxWidth(),
                                    colors = CardDefaults.cardColors(containerColor = AmarilloChat)
                                ) {
                                    Row(
                                        Modifier.padding(12.dp),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        verticalAlignment = Alignment.Top
                                    ) {
                                        Icon(
                                            Icons.Default.LocationOn,
                                            contentDescription = null,
                                            tint = RojoPulgaTecOscuro,
                                            modifier = Modifier.size(24.dp)
                                        )
                                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Text("Punto de encuentro propuesto", fontWeight = FontWeight.Bold, color = RojoPulgaTecOscuro)
                                            Text(
                                                propuesta.texto.removePrefix("Punto de encuentro propuesto: "),
                                                style = MaterialTheme.typography.bodyMedium
                                            )
                                            Text("Acuerden la confirmación por mensaje.", style = MaterialTheme.typography.labelSmall)
                                        }
                                    }
                                }
                            }
                        }
                        items(vm.mensajes, key = { it.id }) { mensaje ->
                            val propio = mensaje.autorId == (if (esVendedor) vm.hilo?.vendedorId else vm.hilo?.compradorId)
                            val emisor = if (propio) "Tú" else otroNombre

                            BoxWithConstraints(
                                modifier = Modifier.fillMaxWidth(),
                                contentAlignment = if (propio) Alignment.CenterEnd else Alignment.CenterStart
                            ) {
                                Surface(
                                    Modifier.widthIn(max = maxWidth * 0.84f),
                                    shape = MaterialTheme.shapes.medium,
                                color = if (propio) com.ejemplo.publicarproducto.view.theme.TurquesaTecsup else Color(0xFFFFFEFA)
                                ) {
                                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text(
                                            emisor,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = if (propio) com.ejemplo.publicarproducto.view.theme.GrafitoPulgaTec.copy(alpha = 0.8f) else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(mensaje.texto, style = MaterialTheme.typography.bodyMedium,
                                            color = if (propio) com.ejemplo.publicarproducto.view.theme.GrafitoPulgaTec else MaterialTheme.colorScheme.onSurface)
                                        Text(
                                            runCatching {
                                                Instant.parse(mensaje.fecha)
                                                    .atZone(ZoneId.systemDefault())
                                                    .format(DateTimeFormatter.ofPattern("dd/MM · HH:mm"))
                                            }.getOrDefault(""),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (propio) com.ejemplo.publicarproducto.view.theme.GrafitoPulgaTec.copy(alpha = 0.72f) else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.align(Alignment.End)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        if (encuentro) EncuentroDialog(id, vm) { encuentro = false }
    }
}

@Composable
private fun EncuentroDialog(id: Long, vm: EntregaViewModel, cerrar: () -> Unit) {
    val contexto = LocalContext.current
    var enviado by remember { mutableStateOf(false) }
    LaunchedEffect(vm.chatOcupado, vm.lugar, enviado) {
        if (enviado && !vm.chatOcupado && vm.errorChat == null && vm.lugar.isEmpty()) cerrar()
    }
    AlertDialog(
        onDismissRequest = cerrar,
        title = { Text("Punto de encuentro") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Propón un lugar y un horario de entrega. La otra persona lo recibirá directamente en el chat.")
                OutlinedTextField(
                    value = vm.lugar,
                    onValueChange = { if (it.length <= 150) vm.lugar = it },
                    label = { Text("Lugar o referencia") },
                    placeholder = { Text("Ej. Puerta principal de Tecsup") },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !vm.chatOcupado
                )
                OutlinedButton(
                    onClick = {
                        val fecha = runCatching { LocalDate.parse(vm.fecha) }.getOrDefault(LocalDate.now())
                        DatePickerDialog(contexto, { _, y, m, d -> vm.fecha = LocalDate.of(y, m + 1, d).toString() }, fecha.year, fecha.monthValue - 1, fecha.dayOfMonth).show()
                    },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !vm.chatOcupado
                ) {
                    Icon(Icons.Default.DateRange, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(vm.fecha.ifBlank { "Seleccionar fecha" })
                }
                OutlinedButton(
                    onClick = {
                        val hora = runCatching { LocalTime.parse(vm.hora) }.getOrDefault(LocalTime.now())
                        TimePickerDialog(contexto, { _, h, m -> vm.hora = LocalTime.of(h, m).format(DateTimeFormatter.ofPattern("HH:mm")) }, hora.hour, hora.minute, true).show()
                    },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !vm.chatOcupado
                ) {
                    Text(vm.hora.ifBlank { "Seleccionar hora" })
                }
                vm.errorChat?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            }
        },
        confirmButton = {
            Button(
                enabled = !vm.chatOcupado && vm.lugar.isNotBlank() && vm.fecha.isNotBlank() && vm.hora.isNotBlank(),
                onClick = { enviado = true; vm.proponerEncuentro(id) }
            ) {
                Text(if (vm.chatOcupado) "Enviando…" else "Compartir propuesta")
            }
        },
        dismissButton = {
            TextButton(onClick = cerrar) { Text("Volver") }
        }
    )
}
