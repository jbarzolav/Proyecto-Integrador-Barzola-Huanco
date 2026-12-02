package com.ejemplo.publicarproducto.viewmodel

import androidx.compose.runtime.*
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ejemplo.publicarproducto.model.ErrorResponse
import com.ejemplo.publicarproducto.model.ItemCarritoResponse
import com.ejemplo.publicarproducto.model.di.ProveedorDatos
import com.ejemplo.publicarproducto.model.remote.*
import com.google.gson.Gson
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import retrofit2.HttpException
import java.util.UUID

class PagoGrupoViewModel : ViewModel() {
    private val repo = com.ejemplo.publicarproducto.model.repository.PagoGrupoRepositorio()
    var pago by mutableStateOf<PagoGrupo?>(null); private set
    var pagos by mutableStateOf<List<PagoGrupo>>(emptyList()); private set
    var ocupado by mutableStateOf(false); private set
    var error by mutableStateOf<String?>(null); private set
    private var idsPendientesDeRetirar by mutableStateOf<List<Long>>(emptyList())
    val requiereRetiroCarrito: Boolean get() = idsPendientesDeRetirar.isNotEmpty()
    private var lineasPendientesRestaurar by mutableStateOf<List<ItemCarritoResponse>>(emptyList())
    val requiereRestaurarCarrito: Boolean get() = lineasPendientesRestaurar.isNotEmpty()
    private var claveCheckoutPendiente: String? = null
    private var huellaCheckoutPendiente: String? = null

    private fun actualizarPago(resultado: PagoGrupo) {
        pago = resultado
        pagos = if (pagos.any { it.idPedido == resultado.idPedido }) {
            pagos.map { if (it.idPedido == resultado.idPedido) resultado else it }
        } else listOf(resultado)
    }

    fun seleccionarPago(idPedido: Long) {
        pagos.firstOrNull { it.idPedido == idPedido }?.let { pago = it }
    }

    private fun ejecutar(
        accion: suspend () -> PagoGrupo,
        despuesDeCrear: (suspend (PagoGrupo) -> Unit)? = null
    ) {
        if (ocupado) return
        ocupado=true; error=null
        viewModelScope.launch {
            try {
                val resultado = accion()
                actualizarPago(resultado)
                despuesDeCrear?.invoke(resultado)
            }
            catch (e: CancellationException) { throw e }
            catch (e: HttpException) { error = mensajeCheckout(e) }
            catch (e: Exception) { error="No se pudo conectar. Comprueba la conexión y actualiza el pedido." }
            finally { ocupado=false }
        }
    }

    fun crear(lineas:List<ItemCarritoResponse>, metodoPago:String) {
        val compradorId = ProveedorDatos.actual.sesion.obtenerUsuarioId()
        if (compradorId <= 0) {
            error = "Inicia sesión de nuevo para verificar tus pedidos antes de comprar."
            return
        }
        if (lineas.any { it.vendedorId == compradorId }) {
            error = "No puedes comprar una publicación de tu propia cuenta."
            return
        }
        val idsCarrito = lineas.mapNotNull { it.id }.distinct()
        if (idsCarrito.isEmpty() || lineas.any { it.productoId == null }) {
            error = "No se pudieron identificar los productos seleccionados. Actualiza el carrito."
            return
        }
        if (ocupado) return
        ocupado = true
        error = null
        viewModelScope.launch {
            try {
                // Un intento conserva su clave mientras pueda reintentarse;
                // el backend devuelve los mismos subpedidos si la respuesta
                // anterior se perdió en la red.
                val huella = idsCarrito.sorted().joinToString(",") + "|" + metodoPago
                if (huellaCheckoutPendiente != huella) {
                    claveCheckoutPendiente = UUID.randomUUID().toString()
                    huellaCheckoutPendiente = huella
                }
                val clave = requireNotNull(claveCheckoutPendiente)
                val resultados = repo.crearGrupo(idsCarrito, metodoPago, clave)
                if (resultados.isEmpty()) throw IllegalStateException("El backend no devolvió los pedidos creados")
                pagos = resultados
                pago = resultados.first()
                claveCheckoutPendiente = null
                huellaCheckoutPendiente = null
                // El checkout ya reservó el pedido en el backend. Retiramos del
                // carrito solo las líneas seleccionadas; el pedido conserva sus
                // detalles para continuar con el pago y la entrega.
                idsPendientesDeRetirar = idsCarrito
                retirarDelCarrito()
            } catch (e: CancellationException) {
                throw e
            } catch (e: HttpException) {
                error = mensajeCheckout(e)
            } catch (_: Exception) {
                error = "No se pudo completar la compra. Comprueba tu conexión y actualiza tus pedidos antes de reintentar."
            } finally {
                ocupado = false
            }
        }
    }

    fun reintentarRetiroDelCarrito() {
        if (ocupado || idsPendientesDeRetirar.isEmpty()) return
        ocupado = true
        error = null
        viewModelScope.launch {
            try { retirarDelCarrito() }
            finally { ocupado = false }
        }
    }

    private suspend fun retirarDelCarrito() {
        val carrito = ProveedorDatos.actual.carrito
        val lectura = carrito.obtenerCarrito()
        if (lectura !is ResultadoApi.Exito) {
            error = "El pedido se creó, pero no se pudo actualizar el carrito. Reintenta retirar los productos."
            return
        }

        // Reconsultar hace idempotente el reintento si el DELETE anterior sí
        // llegó al servidor, pero se perdió su respuesta.
        val presentes = lectura.valor.mapNotNull { it.id }.toSet()
        val porRetirar = idsPendientesDeRetirar.filter { it in presentes }
        if (porRetirar.isEmpty()) {
            idsPendientesDeRetirar = emptyList()
            return
        }
        porRetirar.forEach { id -> carrito.eliminarItem(id) }

        val verificacion = carrito.obtenerCarrito()
        if (verificacion is ResultadoApi.Exito) {
            val aunPresentes = verificacion.valor.mapNotNull { it.id }.toSet()
            idsPendientesDeRetirar = porRetirar.filter { it in aunPresentes }
        }
        if (verificacion !is ResultadoApi.Exito || idsPendientesDeRetirar.isNotEmpty()) {
            error = "El pedido se creó, pero algunos productos siguen en el carrito. Reintenta retirarlos."
        } else {
            error = null
        }
    }

    fun refrescar(id: Long) = ejecutar(accion = { repo.resumen(id) })
    fun pagarYape(p: PagoGrupo, codigo: String, comentario: String?) =
        ejecutar(accion = { repo.pagarYape(p.idPedido,codigo,comentario) })
    fun reintentar(id: Long) = ejecutar(accion = { repo.reintentar(id) })

    /**
     * Permite corregir el método elegido mientras el pedido sigue registrado
     * y todavía no se envió un código Yape. Usa la cancelación existente del
     * backend y devuelve las líneas seleccionadas al carrito de la cuenta.
     */
    fun cancelarParaCambiarMetodo(
        lineas: List<ItemCarritoResponse>,
        alCompletar: () -> Unit
    ) {
        val pedido = pago ?: return
        if (ocupado || requiereRetiroCarrito || requiereRestaurarCarrito) return
        if (pedido.estadoEntrega != "REGISTRADO" || !pedido.codigoOperacion.isNullOrBlank()) {
            error = "El método ya no se puede cambiar porque el pedido avanzó o ya se envió el pago."
            return
        }
        if (lineas.isEmpty()) {
            error = "No se encontraron los productos para devolverlos al carrito."
            return
        }

        val usuarioId = ProveedorDatos.actual.sesion.obtenerUsuarioId()
        ocupado = true
        error = null
        viewModelScope.launch {
            try {
                when (val cancelacion = ProveedorDatos.actual.pedidos.cancelarPedido(usuarioId, pedido.idPedido)) {
                    is ResultadoApi.Exito -> {
                        actualizarPago(pedido.copy(
                            estadoPago = "CANCELADO",
                            estadoEntrega = cancelacion.valor.estado ?: "CANCELADO",
                            mensaje = "Reserva cancelada para cambiar el método de pago."
                        ))
                        lineasPendientesRestaurar = lineas
                        if (restaurarLineasEnCarrito()) {
                            finalizarCambioMetodo(alCompletar)
                        } else {
                            error = "La reserva se canceló, pero no se pudieron restaurar todos los productos. Reintenta devolverlos al carrito."
                        }
                    }
                    is ResultadoApi.Error -> error = cancelacion.mensaje
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                error = "No se pudo cancelar la reserva. Actualiza el pedido e inténtalo de nuevo."
            } finally {
                ocupado = false
            }
        }
    }

    fun reintentarRestauracionCarrito(alCompletar: () -> Unit) {
        if (ocupado || !requiereRestaurarCarrito) return
        ocupado = true
        error = null
        viewModelScope.launch {
            try {
                if (restaurarLineasEnCarrito()) finalizarCambioMetodo(alCompletar)
                else error = "Aún no se pudieron restaurar todos los productos. Reintenta cuando haya conexión."
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                error = "No se pudieron restaurar los productos. Inténtalo de nuevo."
            } finally {
                ocupado = false
            }
        }
    }

    private suspend fun restaurarLineasEnCarrito(): Boolean {
        val carrito = ProveedorDatos.actual.carrito
        val lectura = carrito.obtenerCarrito()
        if (lectura !is ResultadoApi.Exito) return false
        var actuales = lectura.valor

        for (linea in lineasPendientesRestaurar) {
            val productoId = linea.productoId ?: return false
            val cantidad = linea.cantidad?.takeIf { it > 0 } ?: return false
            val existente = actuales.find { it.productoId == productoId }
            val idExistente = existente?.id
            val resultado = if (idExistente != null) {
                val cantidadActual = existente?.cantidad ?: 0
                val cantidadFinal = maxOf(cantidadActual, cantidad)
                if (cantidadFinal == cantidadActual) continue
                carrito.actualizarCantidad(idExistente, cantidadFinal)
            } else {
                carrito.agregarItem(productoId, cantidad)
            }
            if (resultado !is ResultadoApi.Exito) return false
            actuales = carrito.obtenerCarrito().let { actualizado ->
                (actualizado as? ResultadoApi.Exito)?.valor ?: return false
            }
        }
        return true
    }

    private fun finalizarCambioMetodo(alCompletar: () -> Unit) {
        lineasPendientesRestaurar = emptyList()
        idsPendientesDeRetirar = emptyList()
        pago = null
        pagos = emptyList()
        error = null
        alCompletar()
    }

    fun limpiar() { if (!ocupado) { pago=null; pagos=emptyList(); error=null; claveCheckoutPendiente=null; huellaCheckoutPendiente=null } }
}

private fun mensajeCheckout(e: HttpException): String {
    val detalle = mensajeDelBackend(e)
    if (e.code() == 409 && detalle?.contains("stock no disponible", ignoreCase = true) == true) {
        val producto = detalle.substringAfter("Stock no disponible para", "")
            .trim()
            .trim('"', '\'')
            .takeIf(String::isNotBlank)
        return if (producto != null) {
            "Compra no disponible: $producto está sin stock. Actualiza el carrito o elige otro producto."
        } else {
            "Compra no disponible: este producto está sin stock. Actualiza el carrito o elige otro producto."
        }
    }
    return detalle ?: "No se pudo completar la operación (${e.code()}). Actualiza el pedido antes de reintentar."
}

internal fun mensajeDelBackend(e: HttpException): String? = try {
    Gson().fromJson(e.response()?.errorBody()?.string(), ErrorResponse::class.java)
        ?.let { respuesta ->
            respuesta.messages?.firstOrNull()
                ?: respuesta.detail
                ?: respuesta.message
        }
} catch (_: Exception) { null }
