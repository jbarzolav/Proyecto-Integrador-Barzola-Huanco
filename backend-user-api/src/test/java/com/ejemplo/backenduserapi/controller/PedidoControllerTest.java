package com.ejemplo.backenduserapi.controller;

import com.ejemplo.backenduserapi.entity.Carrito;
import com.ejemplo.backenduserapi.entity.ItemCarrito;
import com.ejemplo.backenduserapi.entity.Producto;
import com.ejemplo.backenduserapi.repository.CarritoRepository;
import com.ejemplo.backenduserapi.repository.DetallePedidoRepository;
import com.ejemplo.backenduserapi.repository.ItemCarritoRepository;
import com.ejemplo.backenduserapi.repository.PedidoRepository;
import com.ejemplo.backenduserapi.repository.ProductoRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * HU 15 - "Confirmar mi compra": POST /api/pedidos
 * pedido exitoso · carrito vacío · stock insuficiente · fallo de validación.
 */
@SpringBootTest
@AutoConfigureMockMvc
class PedidoControllerTest extends SesionControllerTest {

    private static final Long CLIENTE_PRUEBA = 2L;

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ProductoRepository productoRepository;

    @Autowired
    private CarritoRepository carritoRepository;

    @Autowired
    private ItemCarritoRepository itemCarritoRepository;

    @Autowired
    private PedidoRepository pedidoRepository;

    @Autowired
    private DetallePedidoRepository detallePedidoRepository;

    @BeforeEach
    void preparar() {
        limpiar();
    }

    @AfterEach
    void finalizar() {
        limpiar();
    }

    /** Orden por claves foráneas: detalles → pedidos → items → carritos → productos. */
    private void limpiar() {
        detallePedidoRepository.deleteAll();
        pedidoRepository.deleteAll();
        itemCarritoRepository.deleteAll();
        carritoRepository.deleteAll();
        productoRepository.deleteAll();
    }

    private Producto crearProducto(String nombre, String precio, int stock) {
        Producto producto = new Producto();
        producto.setNombre(nombre);
        producto.setDescripcion("Producto para pruebas HU15");
        producto.setPrecio(new BigDecimal(precio));
        producto.setStock(stock);
        producto.setCategoria("Electronica");
        producto.setEstado("DISPONIBLE");
        producto.setImagenUrl("/imagenes/producto.png");
        producto.setVendedorId(1L);
        return productoRepository.save(producto);
    }

    private Long agregarAlCarrito(Producto producto, int cantidad) {
        return agregarAlCarrito(producto, cantidad, CLIENTE_PRUEBA);
    }

    private Long agregarAlCarrito(Producto producto, int cantidad, Long clienteId) {
        Carrito carrito = carritoRepository.findByClienteId(clienteId)
                .orElseGet(() -> carritoRepository.save(new Carrito(clienteId)));
        return itemCarritoRepository.save(
                new ItemCarrito(carrito, producto, cantidad, producto.getPrecio())
        ).getId();
    }

    // ---------------------------------------------------------------
    // 1) Pedido exitoso: 201 + total + descuento de stock + carrito vaciado
    // ---------------------------------------------------------------
    @Test
    void pedidoExitosoDescuentaStockYVaciaElCarrito() throws Exception {
        Producto notebook = crearProducto("Notebook Lenovo", "199.90", 5);
        agregarAlCarrito(notebook, 2);

        mockMvc.perform(post("/api/pedidos").with(comoCliente(CLIENTE_PRUEBA)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.idPedido").isNumber())
                .andExpect(jsonPath("$.total").value(399.80))
                .andExpect(jsonPath("$.detalles.length()").value(1))
                .andExpect(jsonPath("$.detalles[0].nombreProducto").value("Notebook Lenovo"))
                .andExpect(jsonPath("$.detalles[0].cantidad").value(2))
                .andExpect(jsonPath("$.detalles[0].subtotal").value(399.80));

        // Stock descontado: 5 - 2 = 3
        assertEquals(3, productoRepository.findById(notebook.getId()).orElseThrow().getStock());

        // Carrito vaciado: sin ítems y sin carrito del cliente de prueba.
        assertTrue(itemCarritoRepository.findAll().isEmpty());
        assertTrue(carritoRepository.findByClienteId(CLIENTE_PRUEBA).isEmpty());
    }

    // ---------------------------------------------------------------
    // 2) Carrito vacío -> 400
    // ---------------------------------------------------------------
    @Test
    void pedidoConCarritoVacioDevuelve400() throws Exception {
        mockMvc.perform(post("/api/pedidos").with(comoCliente(CLIENTE_PRUEBA)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error").value("Pedido inválido"))
                .andExpect(jsonPath("$.messages[0]").value("El carrito está vacío"));
    }

    // ---------------------------------------------------------------
    // 3) Stock insuficiente -> 400 y NO se descuenta nada
    // ---------------------------------------------------------------
    @Test
    void pedidoConStockInsuficienteDevuelve400YNoseDescuenta() throws Exception {
        Producto mouse = crearProducto("Mouse", "50.00", 3);
        Long idItem = agregarAlCarrito(mouse, 5);

        mockMvc.perform(post("/api/pedidos").with(comoCliente(CLIENTE_PRUEBA)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error").value("Stock insuficiente"))
                .andExpect(jsonPath("$.messages[0]").value(
                        "Stock insuficiente para \"Mouse\": se solicitan 5 y hay 3 disponibles"));

        // Nada cambió: stock intacto, ítem y carrito conservados
        assertEquals(3, productoRepository.findById(mouse.getId()).orElseThrow().getStock());
        assertTrue(itemCarritoRepository.existsById(idItem));
        assertTrue(carritoRepository.findByClienteId(CLIENTE_PRUEBA).isPresent());
    }

    // ---------------------------------------------------------------
    // 4) HU 23 - Identidad distinta de la sesión -> 403
    // ---------------------------------------------------------------
    @Test
    void pedidoConIdentidadDistintaDevuelve403() throws Exception {
        mockMvc.perform(post("/api/pedidos").with(comoCliente(CLIENTE_PRUEBA)).param("clienteId", "0"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403))
                .andExpect(jsonPath("$.error").value("Autorización"))
                .andExpect(jsonPath("$.messages[0]").value("No puedes operar con datos de otro usuario."));
    }

    @Test
    void vendedorNoPuedeComprarseSuPropioProductoEnNingunCheckout() throws Exception {
        Producto producto = crearProducto("Mi propio producto", "25.00", 4);
        Long idItem = agregarAlCarrito(producto, 1, 1L);

        mockMvc.perform(post("/api/pedidos").with(comoVendedor(1L)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.messages[0]").value("No puedes comprar tus propias publicaciones."));

        mockMvc.perform(post("/api/pedidos/checkout").with(comoVendedor(1L))
                        .contentType("application/json")
                        .content("{\"vendedorId\":1,\"itemIds\":[" + idItem + "],\"metodoPago\":\"EFECTIVO\"}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.messages[0]").value("No puedes comprar tus propias publicaciones."));

        assertEquals(4, productoRepository.findById(producto.getId()).orElseThrow().getStock());
        assertTrue(itemCarritoRepository.existsById(idItem));
    }
}
