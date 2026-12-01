package com.ejemplo.publicarproducto.viewmodel

import com.ejemplo.publicarproducto.domain.*
import java.math.BigDecimal
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ejemplo.publicarproducto.model.repository.CarritoRepositorio
import com.ejemplo.publicarproducto.model.di.ProveedorDatos
import com.ejemplo.publicarproducto.model.ItemCarritoResponse
import com.ejemplo.publicarproducto.model.remote.ResultadoApi
import kotlinx.coroutines.launch

sealed interface CarritoUiState {
    data object Loading : CarritoUiState
    data object Success : CarritoUiState
    data class Error(val mensaje: String) : CarritoUiState
}

/**
 * HU 12 - Carrito de compras: lista de ítems con controles [-] / [+]
 * y subtotales recalculados SIEMPRE por el backend (PUT).
 * HU 13 - Eliminar producto del carrito.
 * HU 14 - Total del carrito.
 *
 * El ViewModel no habla con Retrofit: delega en [CarritoRepositorio].
 */
class CarritoViewModel : ViewModel() {

    /** Repositorio del carrito (se resuelve en cada llamada). */
    private val repositorio: CarritoRepositorio
        get() = ProveedorDatos.actual.carrito

    private val productosRepositorio
        get() = ProveedorDatos.actual.productos

    var items by mutableStateOf<List<ItemCarritoResponse>>(emptyList())
        private set

    var imagenesProductos by mutableStateOf<Map<Long, String?>>(emptyMap())
        private set

    var totalCarrito by mutableStateOf(BigDecimal.ZERO)
        private set

    var uiState by mutableStateOf<CarritoUiState>(CarritoUiState.Loading)
        private set

    // ítem que se está actualizando (para deshabilitar sus botones)
    var actualizandoId by mutableStateOf<Long?>(null)
        private set

    var mensajeError by mutableStateOf<String?>(null)
        private set

    private var cargandoCarrito = false
    private var usuarioCacheId: Long? = null

    fun cargarCarrito() {
        if (cargandoCarrito) return
        val usuarioActual = ProveedorDatos.actual.sesion.obtenerUsuarioId()
        if (usuarioCacheId != null && usuarioCacheId != usuarioActual) {
            items = emptyList()
            imagenesProductos = emptyMap()
            totalCarrito = BigDecimal.ZERO
            uiState = CarritoUiState.Loading
        }
        usuarioCacheId = usuarioActual
        // Al volver al carrito dejamos la lista anterior visible mientras
        // sincronizamos con el servidor, evitando una pantalla vacía.
        if (items.isEmpty() && uiState !is CarritoUiState.Success) {
            uiState = CarritoUiState.Loading
        }
        mensajeError = null
        cargandoCarrito = true

        viewModelScope.launch {
            try {
                when (val resultado = repositorio.obtenerCarrito()) {
                    is ResultadoApi.Exito -> {
                        items = resultado.valor
                        imagenesProductos = imagenesProductos.filterKeys { id -> items.any { it.productoId == id } }
                        uiState = CarritoUiState.Success
                        cargarTotalCarrito()
                        items.mapNotNull { it.productoId }.distinct().forEach { prodId ->
                            viewModelScope.launch {
                                when (val resProd = productosRepositorio.obtenerDetalleProducto(prodId)) {
                                    is ResultadoApi.Exito -> {
                                        imagenesProductos = imagenesProductos + (prodId to resProd.valor.imagenUrl)
                                    }
                                    else -> {}
                                }
                            }
                        }
                    }

                    is ResultadoApi.Error -> {
                        if (items.isEmpty()) uiState = CarritoUiState.Error(resultado.mensaje)
                        else mensajeError = resultado.mensaje
                    }
                }
            } finally {
                cargandoCarrito = false
            }
        }
    }

    /**
     * HU 12 - PUT /api/carrito/items/{id} con la nueva cantidad.
     * El backend valida el stock y devuelve el ítem con el subtotal ya recalculado.
     */
    fun cambiarCantidad(item: ItemCarritoResponse, delta: Int) {
        val idItem = item.id ?: return
        val cantidadActual = item.cantidad ?: return
        val nuevaCantidad = ReglasCarrito.nuevaCantidad(cantidadActual, delta) ?: return

        actualizandoId = idItem
        mensajeError = null

        viewModelScope.launch {
            when (val resultado = repositorio.actualizarCantidad(idItem, nuevaCantidad)) {
                is ResultadoApi.Exito -> {
                    val actualizado = resultado.valor
                    items = items.map { elemento ->
                        if (elemento.id == actualizado.id) actualizado else elemento
                    }
                    cargarTotalCarrito()
                }

                is ResultadoApi.Error -> mensajeError = resultado.mensaje
            }
            actualizandoId = null
        }
    }

    // HU 13 - Eliminar producto del carrito
    fun eliminarProducto(item: ItemCarritoResponse) {
        val idItem = item.id ?: return
        if (actualizandoId != null) return

        actualizandoId = idItem
        mensajeError = null

        viewModelScope.launch {
            when (val resultado = repositorio.eliminarItem(idItem)) {
                is ResultadoApi.Exito -> {
                    items = items.filter { it.id != idItem }
                    cargarTotalCarrito()
                }

                is ResultadoApi.Error -> mensajeError = resultado.mensaje
            }
            actualizandoId = null
        }
    }

    // HU 14 - Consultar el total calculado por Spring Boot
    fun cargarTotalCarrito() {
        viewModelScope.launch {
            when (val resultado = repositorio.obtenerTotal()) {
                is ResultadoApi.Exito -> totalCarrito = resultado.valor.total

                is ResultadoApi.Error -> mensajeError = resultado.mensaje
            }
        }
    }
}
