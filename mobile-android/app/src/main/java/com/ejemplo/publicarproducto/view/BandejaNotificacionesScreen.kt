package com.ejemplo.publicarproducto.view

import com.ejemplo.publicarproducto.domain.*
import com.ejemplo.publicarproducto.view.components.*
import com.ejemplo.publicarproducto.viewmodel.*
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.background
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items as lazyItems
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.Icon
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.ejemplo.publicarproducto.model.NotificacionResponse
import com.ejemplo.publicarproducto.view.theme.FondoNeutro
import com.ejemplo.publicarproducto.view.theme.RojoPulgaTec
import com.ejemplo.publicarproducto.view.theme.CoralPulgaTecVivo
import com.ejemplo.publicarproducto.view.theme.RojoPulgaTecOscuro
import com.ejemplo.publicarproducto.view.theme.RojoPulgaTecSuave
import androidx.compose.ui.graphics.Color

private val TIPOS = listOf(
    null to "Todos",
    "NUEVO_MENSAJE" to "Mensajes",
    "NUEVO_ENCUENTRO" to "Coordinación",
    "CAMBIO_ESTADO_PEDIDO" to "Cambios de estado",
    "NUEVA_COMPRA" to "Nuevas compras",
    // HU 58 - Avisos de stock bajo de las publicaciones del vendedor.
    "STOCK_BAJO" to "Stock bajo"
)

private val ESTADOS = listOf(
    null to "Todas",
    "PENDIENTE" to "Sin leer",
    "LEIDA" to "Leídas"
)

private val PRESETS_FECHA = listOf(
    "todas" to "Todas",
    "hoy" to "Hoy",
    "7" to "7 días",
    "30" to "30 días"
)

/** Selector compacto de un filtro de la bandeja (HU 53). */
@Composable
private fun SelectorFiltro(
    etiqueta: String,
    opciones: List<Pair<String?, String>>,
    valor: String?,
    onCambio: (String?) -> Unit
) {
    var abierto by remember { mutableStateOf(false) }
    val actual = opciones.firstOrNull { it.first == valor }?.second ?: etiqueta
    Box {
    TextButton(onClick = { abierto = true }) {
        Text("$etiqueta: $actual")
    }
    androidx.compose.material3.DropdownMenu(expanded = abierto, onDismissRequest = { abierto = false }) {
        opciones.forEach { (opcion, texto) ->
            androidx.compose.material3.DropdownMenuItem(
                text = { Text(texto) },
                onClick = {
                    abierto = false
                    onCambio(opcion)
                }
            )
        }
    }
}
}

/**
 * HU 53/54 - Bandeja unificada de avisos con filtros combinables, paginación,
 * contador de pendientes y lectura individual o masiva.
 */
@Composable
fun BandejaNotificacionesScreen(
    onVerPedido: (Long) -> Unit,
    onVerVentas: () -> Unit,
    onVerConversacion: (Long) -> Unit,
    onVerCoordinacion: (Long) -> Unit = onVerPedido,
    onVerPublicacion: (Long) -> Unit = {},
    modifier: Modifier = Modifier
) {
    // R7 - Decisión de alcance: la bandeja usa el ViewModel de la `Activity`
    // (`viewModel()`), igual que las otras 20 pantallas. Antes tenía su propio
    // `ViewModelStore`, lo que descartaba filtros, paginación y avisos al
    // salir de la pestaña. No se comparte estado con otras pantallas: cada
    // pantalla sigue teniendo su propio ViewModel, salvo los que
    // deliberadamente comparten (la sesión y los avisos de conversación).
    val model: BandejaNotificacionesViewModel = viewModel()
    LaunchedEffect(Unit) { model.cargar() }

    Column(
        modifier.fillMaxSize().background(FondoNeutro).verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        val datos = model.bandeja
        val pendientes = datos?.pendientes ?: 0L
        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text("Notificaciones", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold,
                color = RojoPulgaTecOscuro)
            Text("Mantente al día con tu actividad", style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Card(shape = MaterialTheme.shapes.large, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondary),
            modifier = Modifier.fillMaxWidth()) {
            Row(Modifier.fillMaxWidth().padding(18.dp), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                Surface(shape = CircleShape, color = Color.White, modifier = Modifier.size(48.dp)) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Default.Notifications, contentDescription = null, tint = RojoPulgaTec)
                    }
                }
                Column(Modifier.weight(1f)) {
                    Text(if (pendientes == 0L) "Todo al día" else "Tienes avisos pendientes",
                        style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSecondary)
                    Text(if (datos == null) "Tu actividad aparecerá aquí" else "$pendientes sin leer en tu bandeja",
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSecondary.copy(alpha = 0.78f))
                }
                Text(pendientes.toString(), style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSecondary)
            }
            if (pendientes > 0) {
                TextButton(onClick = model::marcarTodas, enabled = !model.accionando,
                    colors = ButtonDefaults.textButtonColors(contentColor = com.ejemplo.publicarproducto.view.theme.TurquesaTexto),
                    modifier = Modifier.padding(start = 12.dp, end = 12.dp, bottom = 8.dp)) {
                    Text("Marcar todas como leídas")
                }
            }
        }

        // Mejora técnica Offline First: modo sin conexión, pendientes y avisos.
        IndicadorOffline(
            sinConexion = model.sinConexion,
            pendientes = model.pendientesSincronizacion,
            aviso = if (model.pendientesSincronizacion > 0) model.aviso else model.avisoSincronizacion,
            rechazo = model.rechazoSincronizacion
        )

        var filtrosAbiertos by rememberSaveable { mutableStateOf(false) }
        val activos = listOf(model.tipo != null, model.presetFecha != "todas").count { it }
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            lazyItems(ESTADOS) { (estado, titulo) ->
                FilterChip(selected = model.estado == estado, enabled = !model.cargando,
                    onClick = { model.filtrar(model.tipo, estado, model.presetFecha) }, label = { Text(titulo) },
                    shape = RoundedCornerShape(50.dp),
                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = RojoPulgaTec,
                        selectedLabelColor = com.ejemplo.publicarproducto.view.theme.GrafitoPulgaTec))
            }
        }
        OutlinedButton(
            onClick = { filtrosAbiertos = !filtrosAbiertos },
            shape = MaterialTheme.shapes.medium,
            border = BorderStroke(1.dp, RojoPulgaTec),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = RojoPulgaTecOscuro)
        ) { Text(if (activos > 0) "Más filtros ($activos)" else "Filtrar por tipo y fecha") }
        if (filtrosAbiertos && !model.cargando) {
            Card(shape = MaterialTheme.shapes.large, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
            Column(Modifier.padding(12.dp)) {
                SelectorFiltro("Tipo", TIPOS, model.tipo) { model.filtrar(it, model.estado, model.presetFecha) }
                SelectorFiltro("Fecha", PRESETS_FECHA, model.presetFecha) { model.filtrar(model.tipo, model.estado, it) }
            }
            }
        }

        model.error?.let {
            Card(shape = MaterialTheme.shapes.medium, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)) {
                Text(it, Modifier.fillMaxWidth().padding(14.dp), color = MaterialTheme.colorScheme.error)
            }
        }
        if (model.cargando) LinearProgressIndicator(modifier = Modifier.fillMaxWidth(), color = com.ejemplo.publicarproducto.view.theme.TurquesaTexto)
        if (!model.cargando && model.error == null && datos?.notificaciones?.isEmpty() == true) {
            Card(shape = MaterialTheme.shapes.large, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(Modifier.fillMaxWidth().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("No hay notificaciones", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold,
                        color = RojoPulgaTecOscuro)
                    Text("Prueba con otro filtro o vuelve más tarde.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }

        datos?.notificaciones?.forEach { aviso ->
            AvisoTarjeta(
                aviso = aviso,
                accionando = model.accionando,
                onMarcarLeida = { model.marcarLeida(aviso.idNotificacion ?: return@AvisoTarjeta) },
                onVerDetalle = {
                    when (aviso.tipo) {
                        "NUEVO_MENSAJE" -> aviso.idConversacion?.let(onVerConversacion)
                        "NUEVO_ENCUENTRO" -> aviso.idPedido?.let(onVerCoordinacion)
                        "NUEVA_COMPRA" -> onVerVentas()
                        // HU 58 - El aviso de stock bajo lleva a la publicación.
                        "STOCK_BAJO" -> aviso.productoId?.let(onVerPublicacion)
                        else -> aviso.idPedido?.let(onVerPedido)
                    }
                }
            )
        }

        if (datos != null && datos.totalElementos > 0) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(onClick = { model.irAnterior() }, enabled = !model.cargando && model.pagina > 0) {
                    Text("Anterior")
                }
                Text("${model.pagina + 1} / ${maxOf(datos.totalPaginas, 1)}", modifier = Modifier.weight(1f),
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                TextButton(
                    onClick = { model.irSiguiente() },
                    enabled = !model.cargando && datos.tieneSiguiente
                ) { Text("Siguiente") }
            }
        }
    }
}

@Composable
private fun AvisoTarjeta(
    aviso: NotificacionResponse,
    accionando: Boolean,
    onMarcarLeida: () -> Unit,
    onVerDetalle: () -> Unit
) {
    val pendiente = aviso.estado == "PENDIENTE"
    val (titulo, icono, accion) = when (aviso.tipo) {
        "NUEVO_MENSAJE" -> Triple("Mensaje", Icons.Default.Email, "Ver conversacion")
        "NUEVO_ENCUENTRO" -> Triple("Coordinación", Icons.Default.ChatBubbleOutline, "Abrir chat")
        "NUEVA_COMPRA" -> Triple("Nueva compra", Icons.Default.ShoppingCart, "Ver ventas")
        "STOCK_BAJO" -> Triple("Stock bajo", Icons.Default.Warning, "Ver producto")
        else -> Triple("Estado del pedido", Icons.Default.Info, "Ver pedido")
    }
    Column(Modifier.fillMaxWidth().padding(vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Surface(shape = RoundedCornerShape(6.dp), color = if (pendiente) RojoPulgaTecSuave else FondoNeutro,
                modifier = Modifier.size(34.dp)) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(icono, contentDescription = null, tint = RojoPulgaTec)
                }
            }
            Text(titulo, modifier = Modifier.weight(1f), style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold, color = RojoPulgaTecOscuro)
            Text(if (pendiente) "Sin leer" else "Leida", style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Medium, color = if (pendiente) com.ejemplo.publicarproducto.view.theme.TurquesaTexto else MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
            val imagen = com.ejemplo.publicarproducto.model.remote.ConfiguracionServidor.urlImagen(aviso.productoImagenUrl)
            if (imagen != null) {
                coil.compose.AsyncImage(model = imagen, contentDescription = "Producto de la compra",
                    contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                    modifier = Modifier.size(56.dp).clip(RoundedCornerShape(6.dp)))
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(resumenNotificacionVisible(aviso), fontWeight = if (pendiente) FontWeight.Medium else FontWeight.Normal,
                    color = RojoPulgaTecOscuro)
                Text(fechaHoraPedidoVisible(aviso.fecha), style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                aviso.fechaLectura?.let {
                    Text("Leida el " + fechaHoraPedidoVisible(it), style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TextButton(onClick = onVerDetalle, colors = ButtonDefaults.textButtonColors(contentColor = com.ejemplo.publicarproducto.view.theme.TurquesaTexto)) { Text(accion) }
            if (pendiente) TextButton(onClick = onMarcarLeida, enabled = !accionando,
                colors = ButtonDefaults.textButtonColors(contentColor = RojoPulgaTecOscuro)) {
                Text(if (accionando) "Marcando..." else "Marcar como leida")
            }
        }
        androidx.compose.material3.HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
    }
}
