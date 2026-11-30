package com.ejemplo.publicarproducto.view

import com.ejemplo.publicarproducto.domain.*
import com.ejemplo.publicarproducto.view.components.*
import com.ejemplo.publicarproducto.viewmodel.*
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.background
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.material3.Switch
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.ejemplo.publicarproducto.model.ComparativaMetricaResponse
import com.ejemplo.publicarproducto.model.MetricasVentasResponse
import com.ejemplo.publicarproducto.model.ProductoVendidoResponse
import java.math.BigDecimal
import com.ejemplo.publicarproducto.view.theme.FondoNeutro
import com.ejemplo.publicarproducto.view.theme.RojoPulgaTec
import com.ejemplo.publicarproducto.view.theme.RojoPulgaTecOscuro
import com.ejemplo.publicarproducto.view.theme.RojoPulgaTecSuave

/**
 * HU 57 - Panel de métricas de ventas del vendedor.
 *
 * Muestra los ingresos confirmados, el número de pedidos, el promedio por
 * pedido, los productos más vendidos y la comparación con el periodo
 * anterior (diferencia absoluta, variación porcentual y tendencia).
 */
@Composable
fun MetricasVentasScreen(
    modifier: Modifier = Modifier,
    viewModel: MetricasVentasViewModel = viewModel()
) {
    var desde by remember { mutableStateOf("") }
    var hasta by remember { mutableStateOf("") }

    LaunchedEffect(Unit) { viewModel.cargar() }

    Column(
        modifier.fillMaxSize().background(FondoNeutro).verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text("Métricas", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, color = RojoPulgaTecOscuro)
            Text("Conoce cómo avanzan tus ventas", style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
        }

        IndicadorOffline(
            sinConexion = viewModel.sinConexion,
            pendientes = viewModel.pendientesSincronizacion,
            aviso = viewModel.avisoSincronizacion,
            rechazo = viewModel.rechazoSincronizacion
        )

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.large,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Periodo", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = RojoPulgaTecOscuro)
                SelectorFiltro(
                    etiqueta = "Selecciona un periodo",
                    seleccionado = viewModel.preset,
                    opciones = MetricasVentasViewModel.PERIODOS
                ) { viewModel.cambiarPreset(it) }

                if (viewModel.preset == MetricasVentasViewModel.PRESET_PERSONALIZADO) {
                    OutlinedTextField(
                        value = desde,
                        onValueChange = { desde = it.take(10) },
                        label = { Text("Desde (AAAA-MM-DD)") },
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.medium,
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = RojoPulgaTec, focusedLabelColor = RojoPulgaTec, cursorColor = RojoPulgaTec)
                    )
                    OutlinedTextField(
                        value = hasta,
                        onValueChange = { hasta = it.take(10) },
                        label = { Text("Hasta (AAAA-MM-DD)") },
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.medium,
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = RojoPulgaTec, focusedLabelColor = RojoPulgaTec, cursorColor = RojoPulgaTec)
                    )
                    Button(
                        onClick = { viewModel.aplicarPeriodoPersonalizado(desde, hasta) },
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.medium,
                        colors = ButtonDefaults.buttonColors(containerColor = RojoPulgaTec, contentColor = com.ejemplo.publicarproducto.view.theme.GrafitoPulgaTec)
                    ) { Text("Aplicar periodo") }
                }
            }
        }

        viewModel.errorPeriodo?.let {
            Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
        }

        Card(shape = MaterialTheme.shapes.large, colors = CardDefaults.cardColors(containerColor = RojoPulgaTecSuave)) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column(Modifier.weight(1f)) {
                    Text("Comparar periodos", fontWeight = FontWeight.Bold, color = RojoPulgaTecOscuro)
                    Text("Frente al periodo anterior", style = MaterialTheme.typography.bodySmall, color = RojoPulgaTecOscuro.copy(alpha = 0.75f))
                }
                Switch(checked = viewModel.comparar, onCheckedChange = viewModel::cambiarComparacion)
            }
        }

        viewModel.error?.let {
            Card(shape = MaterialTheme.shapes.medium, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)) {
                Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(it, color = MaterialTheme.colorScheme.error)
                    Button(onClick = viewModel::cargar, modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = RojoPulgaTec, contentColor = com.ejemplo.publicarproducto.view.theme.GrafitoPulgaTec)) { Text("Reintentar") }
                }
            }
        }

        if (viewModel.cargando && viewModel.metricas == null) {
            Column(Modifier.fillMaxWidth().padding(vertical = 24.dp), horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)) {
                CircularProgressIndicator(color = com.ejemplo.publicarproducto.view.theme.TurquesaTexto)
                Text("Cargando tus métricas…", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }

        val panel = viewModel.metricas
        if (!viewModel.cargando && panel == null && viewModel.error == null) {
            Card(shape = MaterialTheme.shapes.large, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(Modifier.fillMaxWidth().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Aún no hay métricas", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = RojoPulgaTecOscuro)
                    Text("Cuando tengas ventas confirmadas, aquí verás el resumen de tu actividad.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }

        panel?.let { datos ->
            Surface(shape = RoundedCornerShape(50.dp), color = RojoPulgaTecSuave) {
            Text(
                "Periodo analizado: ${datos.desde ?: "-"} al ${datos.hasta ?: "-"}" +
                    if (datos.compararPeriodoAnterior == true && datos.desdeAnterior != null) {
                        " · Periodo anterior: ${datos.desdeAnterior} al ${datos.hastaAnterior}"
                    } else {
                        ""
                    },
                style = MaterialTheme.typography.labelMedium,
                color = RojoPulgaTecOscuro,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp)
            )
            }

            val periodo = datos.periodoActual
            if (periodo == null || (periodo.cantidadPedidos ?: 0L) == 0L) {
                Text("No hay ventas confirmadas en el periodo seleccionado.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }

            MetricaCard(
                titulo = "Ingresos confirmados",
                valor = "S/ ${moneda(periodo?.ingresosConfirmados)}",
                comparativa = datos.comparativaIngresos,
                esMoneda = true,
                anterior = datos.periodoAnterior?.ingresosConfirmados,
                destacado = true
            )
            MetricaCard(
                titulo = "N.º de pedidos",
                valor = (periodo?.cantidadPedidos ?: 0L).toString(),
                comparativa = datos.comparativaPedidos,
                esMoneda = false,
                anterior = datos.periodoAnterior?.cantidadPedidos?.let { BigDecimal.valueOf(it) }
            )
            MetricaCard(
                titulo = "Promedio por pedido",
                valor = "S/ ${moneda(periodo?.promedioPorPedido)}",
                comparativa = datos.comparativaPromedio,
                esMoneda = true,
                anterior = datos.periodoAnterior?.promedioPorPedido
            )

            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Productos más vendidos", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = RojoPulgaTecOscuro)
                    Text("Los que más aportan a tus ventas", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                if (datos.productosMasVendidos.orEmpty().isNotEmpty()) {
                    Surface(shape = CircleShape, color = RojoPulgaTecSuave) {
                        Text(datos.productosMasVendidos.orEmpty().size.toString(), color = RojoPulgaTecOscuro,
                            fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp))
                    }
                }
            }
            val productos = datos.productosMasVendidos.orEmpty()
            if (productos.isEmpty()) {
                Text("No hay productos vendidos en el periodo seleccionado.")
            } else {
                productos.forEachIndexed { indice, producto -> ProductoVendidoFila(indice + 1, producto) }
            }
        }
    }
}

@Composable
private fun MetricaCard(
    titulo: String,
    valor: String,
    comparativa: ComparativaMetricaResponse?,
    esMoneda: Boolean,
    anterior: BigDecimal?,
    destacado: Boolean = false
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = if (destacado) com.ejemplo.publicarproducto.view.theme.TurquesaTecsup else MaterialTheme.colorScheme.surface),
        border = if (destacado) null else BorderStroke(1.dp, RojoPulgaTecSuave)
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(titulo, style = MaterialTheme.typography.titleSmall,
                color = if (destacado) com.ejemplo.publicarproducto.view.theme.GrafitoPulgaTec else com.ejemplo.publicarproducto.view.theme.GrafitoPulgaTec)
            Text(valor, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold,
                color = if (destacado) com.ejemplo.publicarproducto.view.theme.GrafitoPulgaTec else com.ejemplo.publicarproducto.view.theme.GrafitoPulgaTec)
            if (comparativa != null) {
                Text(
                    tendenciaVisible(comparativa.tendencia) + " · " + variacionVisible(comparativa.variacionPorcentual),
                    style = MaterialTheme.typography.bodySmall,
                    color = if (destacado) RojoPulgaTecSuave else colorTendencia(comparativa.tendencia)
                )
                val diferencia = comparativa.diferenciaAbsoluta
                Text(
                    "Diferencia: " + (if (esMoneda) "S/ ${moneda(diferencia)}" else diferencia?.toPlainString() ?: "0"),
                    style = MaterialTheme.typography.labelSmall,
                    color = if (destacado) com.ejemplo.publicarproducto.view.theme.GrafitoPulgaTec.copy(alpha = 0.78f) else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (anterior != null) {
                Text(
                    "Periodo anterior: " + (if (esMoneda) "S/ ${moneda(anterior)}" else anterior.toPlainString()),
                    style = MaterialTheme.typography.bodySmall,
                    color = if (destacado) com.ejemplo.publicarproducto.view.theme.GrafitoPulgaTec.copy(alpha = 0.78f) else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun ProductoVendidoFila(posicion: Int, producto: ProductoVendidoResponse) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, RojoPulgaTecSuave)
    ) {
        Row(
            Modifier.fillMaxWidth().padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(shape = CircleShape, color = if (posicion == 1) RojoPulgaTec else RojoPulgaTecSuave, modifier = Modifier.size(42.dp)) {
                Box(contentAlignment = Alignment.Center) {
                    Text(posicion.toString(), fontWeight = FontWeight.Bold,
                        color = com.ejemplo.publicarproducto.view.theme.GrafitoPulgaTec)
                }
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(producto.nombre.orEmpty(), fontWeight = FontWeight.Bold, color = RojoPulgaTecOscuro)
                Text("${producto.unidadesVendidas ?: 0L} unidades vendidas", style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Text("S/ ${moneda(producto.importeAtribuido)}", fontWeight = FontWeight.Bold, color = com.ejemplo.publicarproducto.view.theme.TurquesaTexto)
        }
    }
}

/** Formatea un importe con dos decimales. */
internal fun moneda(valor: BigDecimal?): String =
    (valor ?: BigDecimal.ZERO).setScale(2, java.math.RoundingMode.HALF_UP).toPlainString()

/** Texto de la tendencia de la comparativa. */
internal fun tendenciaVisible(tendencia: String?): String = when (tendencia) {
    "AUMENTO" -> "Aumento"
    "DISMINUCION" -> "Disminución"
    "IGUAL" -> "Sin cambios"
    else -> ""
}

/** Variación porcentual; sin base de comparación cuando el valor es nulo. */
internal fun variacionVisible(variacion: BigDecimal?): String {
    if (variacion == null) return "sin base de comparación"
    val valor = variacion.setScale(2, java.math.RoundingMode.HALF_UP)
    val signo = if (valor.signum() > 0) "+" else ""
    return "$signo${valor.toPlainString()} %"
}

/** Color de la tendencia: verde si sube, rojo si baja. */
@Composable
internal fun colorTendencia(tendencia: String?) = when (tendencia) {
    "AUMENTO" -> if (isSystemInDarkTheme()) Color(0xFF81C995) else Color(0xFF246B42)
    "DISMINUCION" -> MaterialTheme.colorScheme.error
    else -> MaterialTheme.colorScheme.onSurfaceVariant
}
