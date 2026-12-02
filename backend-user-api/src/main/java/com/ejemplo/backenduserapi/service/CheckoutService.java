package com.ejemplo.backenduserapi.service;

import com.ejemplo.backenduserapi.entity.*;
import com.ejemplo.backenduserapi.exception.ExperienciaCompraException;
import com.ejemplo.backenduserapi.repository.ProductoRepository;
import com.ejemplo.backenduserapi.repository.YapeVendedorRepository;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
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

    /**
     * Confirma varias tiendas con una sola petición. Cada vendedor recibe un
     * pedido propio, conservando su subtotal, reserva y flujo de pago. La
     * clave hace idempotentes los reintentos cuando la respuesta HTTP se pierde.
     */
    public List<Vista> iniciarGrupo(Usuario u, List<Long> ids, String metodoPago, String claveCheckout) {
        if (ids == null || ids.isEmpty() || ids.contains(null) || new HashSet<>(ids).size() != ids.size())
            throw new ResponseStatusException(BAD_REQUEST, "Selección de carrito inválida");
        final String grupo;
        try {
            grupo = UUID.fromString(Objects.requireNonNullElse(claveCheckout, "").trim()).toString();
        } catch (RuntimeException ex) {
            throw new ResponseStatusException(BAD_REQUEST, "La clave de compra no es válida");
        }

        String metodo = normalizarMetodo(metodoPago);
        String huella = huella(ids, metodo);
        // Serializa dos reintentos del mismo comprador antes de comprobar si
        // la operación ya se había confirmado.
        em.find(Usuario.class, u.getId(), LockModeType.PESSIMISTIC_WRITE);
        List<Pedido> previos = em.createQuery(
                "select distinct p from Pedido p where p.clienteId=:cliente and p.checkoutGroupId=:grupo order by p.vendedorId",
                Pedido.class)
                .setParameter("cliente", u.getId())
                .setParameter("grupo", grupo)
                .setLockMode(LockModeType.PESSIMISTIC_WRITE)
                .getResultList();
        if (!previos.isEmpty()) {
            if (previos.stream().anyMatch(p -> !Objects.equals(p.getCheckoutFingerprint(), huella)))
                throw new ResponseStatusException(CONFLICT, "La clave de compra ya fue usada con otros productos");
            return previos.stream().map(CheckoutService::vista).toList();
        }

        List<ItemCarrito> items = em.createQuery(
                "select i from ItemCarrito i where i.carrito.clienteId=:cliente and i.id in :ids order by i.producto.id",
                ItemCarrito.class)
                .setParameter("cliente", u.getId())
                .setParameter("ids", ids)
                .setLockMode(LockModeType.PESSIMISTIC_WRITE)
                .getResultList();
        if (items.size() != ids.size())
            throw new ResponseStatusException(BAD_REQUEST, "Uno o más productos ya no están en tu carrito");
        if (items.stream().anyMatch(i -> i.getProducto().getVendedorId() == null))
            throw new ResponseStatusException(CONFLICT, "No se pudo identificar al vendedor de un producto");
        if (items.stream().anyMatch(i -> Objects.equals(i.getProducto().getVendedorId(), u.getId())))
            throw new ExperienciaCompraException(FORBIDDEN, "No puedes comprar tus propias publicaciones.");

        Map<Long, List<ItemCarrito>> porVendedor = new TreeMap<>();
        for (ItemCarrito item : items)
            porVendedor.computeIfAbsent(item.getProducto().getVendedorId(), ignored -> new ArrayList<>()).add(item);

        // Valida previamente la configuración Yape de todos los vendedores;
        // si uno no está listo, no se crea parcialmente ningún pedido.
        Map<Long, String> yapePorVendedor = new HashMap<>();
        if ("YAPE".equals(metodo))
            for (Long vendedorId : porVendedor.keySet())
                yapePorVendedor.put(vendedorId, numeroYape(vendedorId, metodo));

        List<Pedido> creados = new ArrayList<>();
        LocalDateTime ahora = LocalDateTime.now();
        for (var entrada : porVendedor.entrySet()) {
            Long vendedorId = entrada.getKey();
            Pedido pedido = new Pedido(u.getId(), ahora);
            pedido.iniciarCheckout(vendedorId, metodo);
            pedido.setCheckoutGroupId(grupo);
            pedido.setCheckoutFingerprint(huella);
            pedido.setTelefonoYape(yapePorVendedor.get(vendedorId));
            for (ItemCarrito item : entrada.getValue()) {
                DetallePedido detalle = new DetallePedido(pedido, item.getProducto(), item.getCantidad(), item.getPrecioUnitario());
                detalle.setItemOrigenId(item.getId());
                pedido.getDetalles().add(detalle);
                pedido.setTotal(pedido.getTotal().add(detalle.getSubtotal()));
            }
            validarReserva(pedido);
            em.persist(pedido);
            creados.add(pedido);
        }
        // El carrito se vacía al registrar la compra, sin esperar a que el
        // vendedor acepte el pedido ni a que el pago quede confirmado. Al ser
        // la misma transacción, nunca queda creado el pedido con sus líneas
        // todavía activas en el carrito si la operación termina correctamente.
        items.forEach(em::remove);
        em.flush();
        creados.forEach(notificaciones::notificarNuevaCompra);
        return creados.stream().map(CheckoutService::vista).toList();
    }

    private String huella(List<Long> ids, String metodo) {
        String contenido = ids.stream().sorted().map(String::valueOf).reduce((a, b) -> a + "," + b).orElse("") + "|" + metodo;
        try {
            byte[] bytes = MessageDigest.getInstance("SHA-256").digest(contenido.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(bytes);
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256 no está disponible", ex);
        }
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
