package com.ejemplo.publicarproducto.view

import com.ejemplo.publicarproducto.domain.*
import com.ejemplo.publicarproducto.view.components.*
import com.ejemplo.publicarproducto.viewmodel.*
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.HorizontalDivider
import androidx.compose.ui.graphics.Color
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.ejemplo.publicarproducto.model.UmbralStockResponse
import com.ejemplo.publicarproducto.model.remote.ConfiguracionServidor
import com.ejemplo.publicarproducto.view.theme.FondoNeutro
import com.ejemplo.publicarproducto.view.theme.RojoPulgaTecOscuro
import com.ejemplo.publicarproducto.view.theme.AmbarFondo
import com.ejemplo.publicarproducto.view.theme.AmbarTexto
import com.ejemplo.publicarproducto.view.theme.VerdeExito
import com.ejemplo.publicarproducto.view.theme.GrisTexto
import coil.compose.AsyncImage

/**
 * HU 58 - Panel de umbrales de stock y avisos de stock bajo del vendedor.
 *
 * El aviso se emite SOLO en el cruce descendente del umbral y se rearma tras
 * una reposición. Si se configura un umbral que el stock actual ya alcanzó,
 * el backend emite el aviso inicial y el panel muestra el estado "Stock bajo".
 */
@Composable
fun UmbralesStockScreen(
    modifier: Modifier = Modifier,
    viewModel: UmbralesStockViewModel = viewModel(),
    onEditarPublicacion: (Long) -> Unit = {},
    onVerPublicacion: (Long) -> Unit = {}
) {
    LaunchedEffect(Unit) { viewModel.cargar() }

    Column(
        modifier.fillMaxSize().background(FondoNeutro).verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text("Inventario", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = RojoPulgaTecOscuro)
            Text("Controla el stock de tus publicaciones", style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
        }

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.secondary
        ) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Surface(shape = CircleShape, color = Color.White, modifier = Modifier.size(46.dp)) {
                androidx.compose.foundation.layout.Box(contentAlignment = Alignment.Center) {
                        androidx.compose.material3.Icon(Icons.Default.Inventory2, contentDescription = null, tint = com.ejemplo.publicarproducto.view.theme.GrafitoPulgaTec)
                    }
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text("Umbrales de stock", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSecondary)
                    Text("Te avisamos antes de que se agote.",
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSecondary.copy(alpha = 0.78f))
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(viewModel.publicaciones.count { it.stockBajo == true }.toString(),
                        style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSecondary)
                    Text("bajos", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSecondary.copy(alpha = 0.75f))
                }
            }
        }

        IndicadorOffline(
            sinConexion = viewModel.sinConexion,
            pendientes = viewModel.pendientesSincronizacion,
            aviso = viewModel.avisoSincronizacion,
            rechazo = viewModel.rechazoSincronizacion
        )

        viewModel.error?.let {
            Card(shape = MaterialTheme.shapes.medium, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)) {
                Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(it, color = MaterialTheme.colorScheme.error)
                    Button(onClick = viewModel::cargar, modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = com.ejemplo.publicarproducto.view.theme.TurquesaTecsup)) { Text("Reintentar") }
                }
            }
        }
        viewModel.mensaje?.let {
            Card(shape = MaterialTheme.shapes.medium, colors = CardDefaults.cardColors(containerColor = Color(0xFFFFF6CC))) {
                Text(it, Modifier.fillMaxWidth().padding(14.dp), color = RojoPulgaTecOscuro)
            }
        }

        if (viewModel.cargando && viewModel.publicaciones.isEmpty()) {
            Column(Modifier.fillMaxWidth().padding(vertical = 22.dp), horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)) {
                CircularProgressIndicator(color = com.ejemplo.publicarproducto.view.theme.GrafitoPulgaTec)
                Text("Cargando inventario…", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }

        if (!viewModel.cargando && viewModel.publicaciones.isEmpty() && viewModel.error == null) {
            Column(Modifier.fillMaxWidth().padding(vertical = 26.dp), horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Tu inventario está vacío", style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold, color = RojoPulgaTecOscuro)
                    Text("Cuando publiques productos podrás configurar aquí sus avisos de stock.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }

        viewModel.publicaciones.forEach { publicacion ->
            PublicacionUmbralCard(
                publicacion = publicacion,
                pendiente = viewModel.pendientes[publicacion.idProducto],
                guardando = viewModel.guardandoId == publicacion.idProducto,
                onGuardar = { valor ->
                    publicacion.idProducto?.let { id -> viewModel.guardarUmbral(id, valor) }
                },
                onEditar = { publicacion.idProducto?.let(onEditarPublicacion) },
                onVer = { publicacion.idProducto?.let(onVerPublicacion) }
            )
        }

        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Avisos de stock bajo", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold,
                    color = RojoPulgaTecOscuro)
                Text("Productos que requieren atención", style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Surface(shape = CircleShape, color = AmbarFondo) {
                Text(viewModel.avisos.size.toString(), color = AmbarTexto, fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp))
            }
        }
        if (viewModel.avisos.isEmpty()) {
            Text("No tienes avisos de stock bajo por ahora.", Modifier.fillMaxWidth().padding(vertical = 8.dp),
                color = MaterialTheme.colorScheme.onSurfaceVariant)
        } else {
            viewModel.avisos.forEach { aviso ->
                Column(Modifier.fillMaxWidth().background(Color.White).padding(vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            aviso.nombre?.let { "Stock bajo en «$it»" } ?: "Stock bajo en una publicación",
                            fontWeight = FontWeight.Bold, color = RojoPulgaTecOscuro
                        )
                        Text(
                            "Stock actual: ${aviso.stockActual ?: "-"} · " +
                                "Umbral: ${aviso.umbral ?: "-"} · ${fechaHoraPedidoVisible(aviso.fecha)}",
                            style = MaterialTheme.typography.bodySmall
                        )
                        aviso.idProducto?.let { id ->
                            TextButton(onClick = { onVerPublicacion(id) },
                                colors = ButtonDefaults.textButtonColors(contentColor = com.ejemplo.publicarproducto.view.theme.GrafitoPulgaTec)) {
                                Text("Ver publicación")
                            }
                        }
                    }
                }
            }
        }
    }

@Composable
private fun PublicacionUmbralCard(
    publicacion: UmbralStockResponse,
    pendiente: Int?,
    guardando: Boolean,
    onGuardar: (String) -> Unit,
    onEditar: () -> Unit,
    onVer: () -> Unit
) {
    var valor by remember(publicacion.idProducto, publicacion.umbral) {
        mutableStateOf(publicacion.umbral?.toString() ?: "")
    }

    val stockBajo = publicacion.stockBajo == true
    Column(
        Modifier.fillMaxWidth().background(Color.White).padding(vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                val foto = ConfiguracionServidor.urlImagen(publicacion.imagenUrl)
                if (foto != null) {
                    AsyncImage(foto, contentDescription = "Imagen de ${publicacion.nombre}",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.size(54.dp).clip(RoundedCornerShape(8.dp)))
                }
                Text(publicacion.nombre.orEmpty(), modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold,
                    color = RojoPulgaTecOscuro)
                val estadoColor = when {
                    stockBajo -> AmbarTexto
                    publicacion.umbral == null -> GrisTexto
                    else -> VerdeExito
                }
                Text(
                    when {
                        stockBajo -> "Stock bajo"
                        publicacion.umbral == null -> "Sin umbral"
                        else -> "Estable"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = estadoColor
                )
            }

            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Column(Modifier.weight(1f)) {
                    Text("Stock actual", style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("${publicacion.stock ?: 0} unidades", style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold, color = if (stockBajo) AmbarTexto else RojoPulgaTecOscuro)
                }
                Column(Modifier.weight(1f)) {
                    Text("Umbral actual", style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                    Text("${publicacion.umbral ?: "Sin configurar"}", style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold, color = RojoPulgaTecOscuro)
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            if (stockBajo) {
                Text(
                    "Repón este producto para evitar quedarte sin unidades.",
                    style = MaterialTheme.typography.bodySmall,
                    color = RojoPulgaTecOscuro
                )
            } else if (publicacion.alertaNotificada == true) {
                Text(
                    "Aviso ya notificado (espera una reposición para volver a avisar)",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Mejora técnica Offline First: el umbral propuesto en el
            // dispositivo se muestra como pendiente hasta que el servidor lo
            // confirme.
            pendiente?.let {
                Surface(shape = RoundedCornerShape(10.dp), color = Color(0xFFFFF6CC)) {
                    Text("Umbral pendiente de sincronizar: $it", modifier = Modifier.padding(10.dp),
                        style = MaterialTheme.typography.bodySmall, color = RojoPulgaTecOscuro)
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = valor,
                    onValueChange = { valor = it.filter { caracter -> caracter.isDigit() }.take(6) },
                    label = { Text("Nuevo mínimo") },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(10.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = com.ejemplo.publicarproducto.view.theme.GrafitoPulgaTec,
                        focusedLabelColor = com.ejemplo.publicarproducto.view.theme.GrafitoPulgaTec,
                        cursorColor = com.ejemplo.publicarproducto.view.theme.GrafitoPulgaTec
                    )
                )
                Text("unidades", style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }

            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Button(
                    onClick = { onGuardar(valor) },
                    enabled = !guardando,
                    modifier = Modifier.weight(1f).height(42.dp),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = com.ejemplo.publicarproducto.view.theme.TurquesaTecsup)
                ) { Text(if (guardando) "Guardando…" else "Guardar umbral") }
                TextButton(onClick = onEditar,
                    colors = ButtonDefaults.textButtonColors(contentColor = com.ejemplo.publicarproducto.view.theme.GrafitoPulgaTec)) { Text("Editar") }
                TextButton(onClick = onVer,
                    colors = ButtonDefaults.textButtonColors(contentColor = com.ejemplo.publicarproducto.view.theme.GrafitoPulgaTec)) { Text("Ver") }
            }
    }
    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
}
