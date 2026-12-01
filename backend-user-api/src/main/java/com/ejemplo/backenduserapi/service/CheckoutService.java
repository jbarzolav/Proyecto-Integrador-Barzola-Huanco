package com.ejemplo.backenduserapi.service;

import com.ejemplo.backenduserapi.entity.*;
import com.ejemplo.backenduserapi.exception.ExperienciaCompraException;
import com.ejemplo.backenduserapi.repository.ProductoRepository;
import com.ejemplo.backenduserapi.repository.YapeVendedorRepository;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import static org.springframework.http.HttpStatus.*;

@Service
@Transactional(isolation = Isolation.READ_COMMITTED)
public class CheckoutService {
    @PersistenceContext private EntityManager em;
    private final ProductoRepository productos;
    private final YapeVendedorRepository numerosYape;
    private final NotificacionService notificaciones;
    public CheckoutService(ProductoRepository productos, YapeVendedorRepository numerosYape,
                           NotificacionService notificaciones) {
        this.productos = productos;
        this.numerosYape = numerosYape;
        this.notificaciones = notificaciones;
    }

    public record Linea(Long productoId, int cantidad, BigDecimal precioUnitario) {}
    public record Vista(Long idPedido, String codigoPedido, Long clienteId, Long vendedorId, String moneda,
            BigDecimal total, String estadoPago, String estadoEntrega, String referencia, LocalDateTime reservaHasta,
            String estadoReembolso, String metodoPago, String codigoOperacion, LocalDateTime fechaPago, List<Linea> lineas,
            String telefonoYape, String comentarioPago) {}
    public static Vista vista(Pedido p) {
        return new Vista(p.getId(),p.getCodigoPedido(),p.getClienteId(),p.getVendedorId(),"PEN",p.getTotal(),
                p.getEstadoPago(),p.getEstado(),p.getReferenciaPago(),p.getReservaHasta(),p.getEstadoReembolso(),
                p.getMetodoPago(),p.getCodigoOperacion(),p.getFechaPago(),p.getDetalles().stream()
                .map(d->new Linea(d.getProducto().getId(),d.getCantidad(),d.getPrecioUnitario())).toList(),
                p.getTelefonoYape(),p.getComentarioPago());
    }

    /** Checkout directo desde una publicación, sin modificar el carrito existente. */
    public Vista iniciarDirecto(Usuario u, Long productoId, Integer cantidad, String metodoPago) {
        if (productoId == null || productoId < 1 || cantidad == null || cantidad < 1)
            throw new ResponseStatusException(BAD_REQUEST,"Producto y cantidad son obligatorios");
        em.find(Usuario.class,u.getId(),LockModeType.PESSIMISTIC_WRITE);
        Producto producto = em.find(Producto.class,productoId,LockModeType.PESSIMISTIC_WRITE);
        if (producto == null) throw new ResponseStatusException(NOT_FOUND,"Producto inexistente");
        Long vendedor = producto.getVendedorId();
        if (vendedor == null) throw new ResponseStatusException(BAD_REQUEST,"El producto no tiene vendedor");
        if (Objects.equals(u.getId(),vendedor))
            throw new ExperienciaCompraException(FORBIDDEN,"No puedes comprar tus propias publicaciones.");
        String metodo = normalizarMetodo(metodoPago);
        String numero = numeroYape(vendedor,metodo);
        Pedido p = new Pedido(u.getId(),LocalDateTime.now());
        p.iniciarCheckout(vendedor,metodo);
        p.setTelefonoYape(numero);
        DetallePedido detalle = new DetallePedido(p,producto,cantidad,producto.getPrecio());
        p.getDetalles().add(detalle);
        p.setTotal(detalle.getSubtotal());
        validarReserva(p);
        em.persist(p);
        em.flush();
        notificaciones.notificarNuevaCompra(p);
        return vista(p);
    }

    public Pedido propio(Long id, Usuario u) {
        Pedido p = em.find(Pedido.class,id,LockModeType.PESSIMISTIC_WRITE);
        if (p==null) throw new ResponseStatusException(NOT_FOUND,"Pedido inexistente");
        if (!p.getClienteId().equals(u.getId())) throw new ResponseStatusException(FORBIDDEN,"Compra ajena");
        if (p.getCodigoPedido()==null) throw new ResponseStatusException(CONFLICT,"Pedido sin checkout");
        return p;
    }
    public Vista iniciar(Usuario u, Long vendedor, List<Long> ids, String metodoPago) {
        if (ids==null || ids.isEmpty() || ids.contains(null) || new HashSet<>(ids).size()!=ids.size())
            throw new ResponseStatusException(BAD_REQUEST,"Selección de carrito inválida");
        if (u != null && Objects.equals(u.getId(), vendedor))
            throw new ExperienciaCompraException(FORBIDDEN, "No puedes comprar tus propias publicaciones.");
        String metodo = normalizarMetodo(metodoPago);
        String numeroYape = numeroYape(vendedor, metodo);
        em.find(Usuario.class,u.getId(),LockModeType.PESSIMISTIC_WRITE);
        List<ItemCarrito> items = em.createQuery("select i from ItemCarrito i where i.carrito.clienteId=:cliente and i.id in :ids order by i.producto.id",ItemCarrito.class)
                .setParameter("cliente",u.getId()).setParameter("ids",ids).setLockMode(LockModeType.PESSIMISTIC_WRITE).getResultList();
        if (items.size()!=ids.size() || items.stream().anyMatch(i->!Objects.equals(i.getProducto().getVendedorId(),vendedor)))
            throw new ResponseStatusException(BAD_REQUEST,"Selecciona productos propios del carrito y de un solo vendedor");
        Pedido p = new Pedido(u.getId(),LocalDateTime.now()); p.iniciarCheckout(vendedor, metodo);
        p.setTelefonoYape(numeroYape);
        for (var i:items) {
            var d=new DetallePedido(p,i.getProducto(),i.getCantidad(),i.getPrecioUnitario());
            d.setItemOrigenId(i.getId()); p.getDetalles().add(d); p.setTotal(p.getTotal().add(d.getSubtotal()));
        }
        validarReserva(p);
        em.persist(p);
        em.flush();
        notificaciones.notificarNuevaCompra(p);

        // El pedido conserva su propia copia de las líneas, así que los ítems
        // reservados ya no deben seguir apareciendo en el carrito. Eliminar
        // solo los seleccionados permite conservar los productos de otros
        // vendedores que aún esperan su checkout.
        items.forEach(em::remove);
        return vista(p);
    }
    /** Yape o efectivo: cualquier otro valor se rechaza antes de tocar el carrito. */
    static String normalizarMetodo(String metodoPago) {
        String metodo = metodoPago == null ? "" : metodoPago.trim().toUpperCase(Locale.ROOT);
        if (metodo.isEmpty()) return "YAPE";
        if (!Set.of("YAPE","EFECTIVO").contains(metodo))
            throw new ResponseStatusException(BAD_REQUEST,"Método de pago no admitido: usa YAPE o EFECTIVO");
        return metodo;
    }
    private String numeroYape(Long vendedor, String metodo) {
        if (!"YAPE".equals(metodo)) return null;
        if (vendedor == null) throw new ResponseStatusException(BAD_REQUEST, "Selecciona un vendedor");
        return numerosYape.findById(vendedor)
                .map(com.ejemplo.backenduserapi.entity.YapeVendedor::getNumero)
                .orElseThrow(() -> new ResponseStatusException(CONFLICT, "El vendedor aún no configuró su número Yape"));
    }
    void validarReserva(Pedido p) {
        for (var d:p.getDetalles().stream().sorted(Comparator.comparing(x->x.getProducto().getId())).toList()) {
            Producto producto=d.getProducto(); em.refresh(producto,LockModeType.PESSIMISTIC_WRITE);
            if (!"DISPONIBLE".equals(producto.getEstado()) || producto.getStock()-productos.reservadas(producto.getId(),LocalDateTime.now(),p.getId())<d.getCantidad())
                throw new ResponseStatusException(CONFLICT,"Stock no disponible para " + producto.getNombre());
        }
    }
    public Vista reintentar(Long id, Usuario u) {
        Pedido p=propio(id,u);
        if ("EFECTIVO".equals(p.getMetodoPago()) && "EN_PROCESO".equals(p.getEstado()))
            throw new ResponseStatusException(CONFLICT,"El pedido ya fue aceptado; continúa la coordinación con el vendedor");
        if (Set.of("PENDIENTE","PENDIENTE_YAPE","PENDIENTE_EFECTIVO").contains(p.getEstadoPago())
                && p.getReservaHasta()!=null && p.getReservaHasta().isAfter(LocalDateTime.now())) return vista(p);
        if (!Set.of("PENDIENTE","RECHAZADO","PENDIENTE_YAPE","PENDIENTE_EFECTIVO").contains(p.getEstadoPago()))
            throw new ResponseStatusException(CONFLICT,"No admite reintento");
        if ("YAPE".equals(p.getMetodoPago()) && p.getTelefonoYape()==null)
            p.setTelefonoYape(numeroYape(p.getVendedorId(),p.getMetodoPago()));
        validarReserva(p); p.renovarReserva(); return vista(p);
    }
    public Vista consultar(Long id, Usuario u) { return vista(propio(id,u)); }
}
