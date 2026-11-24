package com.ejemplo.backenduserapi.service;

import com.ejemplo.backenduserapi.entity.*;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import static org.springframework.http.HttpStatus.*;

/**
 * Cobro del pedido con la estrategia acordada, al estilo inDrive:
 * el comprador paga con Yape (registra el código de operación) o en
 * efectivo al entregar, y el vendedor confirma el cobro.
 *
 * No contacta a ningún procesador financiero ni guarda datos de tarjetas:
 * la confirmación la da el propio vendedor. Con el cobro confirmado el
 * pedido pasa a PAGADO, se descuenta el stock y quedan habilitados el
 * chat de entrega (HU 63) y la devolución (HU 65).
 *
 * Reglas:
 *  - 404 si el pedido no existe o no tiene checkout; 403 si no participas.
 *  - El comprador registra el código de operación Yape mientras el pedido
 *    esté pendiente; un código no puede quedar vacío ni pasar de 40 caracteres.
 *  - El vendedor confirma el cobro (o rechaza el comprobante). Confirmar un
 *    cobro ya confirmado responde 200 con el mismo comprobante (idempotente).
 *  - La reserva vencida no se cobra: el comprador debe reintentar el checkout.
 */
@Service
@Transactional(isolation = Isolation.READ_COMMITTED)
public class PagoService {
    @PersistenceContext private EntityManager em;
    private final CheckoutService checkout;
    private final AlertaStockService alertas;
    private final NotificacionService avisos;

    /** Número que ve el comprador para enviar su Yape (demo, configurable). */
    @Value("${app.pago.yape.telefono:987654321}")
    private String telefonoYape;

    public PagoService(CheckoutService checkout, AlertaStockService alertas, NotificacionService avisos) {
        this.checkout = checkout;
        this.alertas = alertas;
        this.avisos = avisos;
    }

    /** Vista del checkout más las instrucciones del cobro para la app. */
    public record Comprobante(Long idPedido, String codigoPedido, Long clienteId, Long vendedorId, String moneda,
            BigDecimal total, String estadoPago, String estadoEntrega, String referencia, LocalDateTime reservaHasta,
            String estadoReembolso, String metodoPago, String codigoOperacion, LocalDateTime fechaPago,
            List<CheckoutService.Linea> lineas, String telefonoYape, String mensaje) {}

    public record CodigoOperacion(String codigoOperacion) {}
    public record Resultado(String resultado) {}

    // ------------------------------------------------------------------ consulta

    public Comprobante ver(Long id, Usuario u) {
        Pedido p = participante(id, u);
        return comprobante(p, mensaje(p));
    }

    // ------------------------------------------------------------------ comprador

    /**
     * Registra el código de operación del Yape enviado. El pedido sigue
     * pendiente hasta que el vendedor confirme que recibió el dinero.
     */
    public Comprobante pagarConYape(Long id, Usuario comprador, String codigo) {
        Pedido p = participante(id, comprador);
        exigirComprador(p, comprador);
        if (!"YAPE".equals(p.getMetodoPago()))
            throw new ResponseStatusException(CONFLICT,"Este pedido se paga en efectivo al entregar");
        if (Set.of("PAGADO","REEMBOLSADO","CANCELADO").contains(p.getEstadoPago()))
            throw new ResponseStatusException(CONFLICT,"El cobro ya está resuelto");
        String limpio = codigo == null ? "" : codigo.trim().replaceAll("\\s+"," ");
        if (limpio.length() < 6 || limpio.length() > 40)
            throw new ResponseStatusException(BAD_REQUEST,"El código de operación debe tener entre 6 y 40 caracteres");
        p.setCodigoOperacion(limpio);
        p.setEstadoPago("PENDIENTE_YAPE");
        return comprobante(p,"Comprobante Yape registrado: el vendedor debe confirmar el cobro.");
    }

    // ------------------------------------------------------------------ vendedor

    /** El vendedor confirma que recibió el dinero (Yape) o el efectivo entregado. */
    public Comprobante confirmarCobro(Long id, Usuario vendedor) {
        Pedido p = participante(id, vendedor);
        exigirVendedor(vendedor);
        if ("PAGADO".equals(p.getEstadoPago()))
            return comprobante(p,"Cobro ya confirmado: el pedido está pagado.");
        if (!Set.of("PENDIENTE_YAPE","PENDIENTE_EFECTIVO").contains(p.getEstadoPago()))
            throw new ResponseStatusException(CONFLICT,"El pedido no está pendiente de cobro");
        if (p.getReservaHasta()==null || !p.getReservaHasta().isAfter(LocalDateTime.now()))
            throw new ResponseStatusException(CONFLICT,"La reserva venció: el comprador debe reintentar el checkout");
        if ("YAPE".equals(p.getMetodoPago()) && (p.getCodigoOperacion()==null || p.getCodigoOperacion().isBlank()))
            throw new ResponseStatusException(CONFLICT,"El comprador aún no registra el código de operación Yape");
        cobrar(p);
        return comprobante(p,"Cobro confirmado: el pedido está pagado y se coordina la entrega.");
    }

    /** El vendedor descarta el comprobante Yape cuando el código no coincide. */
    public Comprobante rechazarComprobante(Long id, Usuario vendedor, String motivo) {
        Pedido p = participante(id, vendedor);
        exigirVendedor(vendedor);
        if (!"YAPE".equals(p.getMetodoPago()))
            throw new ResponseStatusException(CONFLICT,"Solo se rechazan comprobantes Yape");
        if (!"PENDIENTE_YAPE".equals(p.getEstadoPago()))
            throw new ResponseStatusException(CONFLICT,"El cobro no está esperando comprobante");
        p.setEstadoPago("RECHAZADO");
        p.setCodigoOperacion(null);
        String detalle = (motivo==null || motivo.isBlank()) ? "" : ": " + motivo.trim();
        return comprobante(p,"Comprobante rechazado" + detalle + ". El comprador puede registrar otro código.");
    }

    // ------------------------------------------------------------------ devolución

    /** El comprador solicita la devolución total de un pedido pagado (HU 65). */
    public Comprobante solicitarReembolso(Long id, Usuario comprador) {
        Pedido p = participante(id, comprador);
        exigirComprador(p, comprador);
        if ("REEMBOLSADO".equals(p.getEstadoPago()))
            return comprobante(p,"El pedido ya fue reembolsado.");
        if (!"PAGADO".equals(p.getEstadoPago()) || "ENTREGADO".equals(p.getEstado()))
            throw new ResponseStatusException(CONFLICT,"El pedido no admite devolución");
        if ("EN_TRAMITE".equals(p.getEstadoReembolso()))
            return comprobante(p,"La solicitud de reembolso ya está en trámite.");
        p.setEstadoReembolso("EN_TRAMITE");
        return comprobante(p,"Solicitud de reembolso registrada: espera la respuesta del vendedor.");
    }

    /** El vendedor aprueba o rechaza la devolución solicitada (HU 65). */
    public Comprobante resolverReembolso(Long id, Usuario vendedor, String resultado) {
        Pedido p = participante(id, vendedor);
        exigirVendedor(vendedor);
        if ("REEMBOLSADO".equals(p.getEstadoPago()))
            return comprobante(p,"El pedido ya fue reembolsado.");
        if (!"PAGADO".equals(p.getEstadoPago()) || "ENTREGADO".equals(p.getEstado()))
            throw new ResponseStatusException(CONFLICT,"El pedido no admite devolución");
        if (!"EN_TRAMITE".equals(p.getEstadoReembolso()))
            throw new ResponseStatusException(CONFLICT,"No hay devolución pendiente");
        if ("FALLIDO".equalsIgnoreCase(resultado)) {
            p.setEstadoReembolso("FALLIDO");
            return comprobante(p,"Devolución rechazada: el pedido sigue pagado.");
        }
        if (!"APROBADO".equalsIgnoreCase(resultado))
            throw new ResponseStatusException(BAD_REQUEST,"Resultado inválido: usa APROBADO o FALLIDO");
        for (var d:detallesOrdenados(p)) {
            Producto pr=d.getProducto(); em.refresh(pr,LockModeType.PESSIMISTIC_WRITE);
            int antes=pr.getStock(); pr.setStock(Math.addExact(antes,d.getCantidad()));
            alertas.registrarCambioStock(pr,antes,pr.getStock());
        }
        p.setEstadoPago("REEMBOLSADO"); p.setEstadoReembolso("REEMBOLSADO");
        p.setEstado("CANCELADO"); p.setFechaActualizacionEstado(LocalDateTime.now());
        return comprobante(p,"Devolución aprobada: stock repuesto y pedido cancelado.");
    }

    // ------------------------------------------------------------------ internos

    /** Descuenta el stock, libera el carrito y deja el pedido en PAGADO. */
    private void cobrar(Pedido p) {
        for (var d:detallesOrdenados(p)) {
            ItemCarrito i = d.getItemOrigenId()==null ? null : em.find(ItemCarrito.class,d.getItemOrigenId(),LockModeType.PESSIMISTIC_WRITE);
            if (i!=null) {
                if (i.getCantidad()<=d.getCantidad()) em.remove(i); else i.setCantidad(i.getCantidad()-d.getCantidad());
            }
            Producto pr=d.getProducto(); em.refresh(pr,LockModeType.PESSIMISTIC_WRITE);
            int antes=pr.getStock();
            if (antes<d.getCantidad()) throw new ResponseStatusException(CONFLICT,"Stock insuficiente para " + pr.getNombre());
            pr.setStock(antes-d.getCantidad()); alertas.registrarCambioStock(pr,antes,pr.getStock());
        }
        p.setEstadoPago("PAGADO");
        p.setFechaPago(LocalDateTime.now());
        p.setEstado("EN_PROCESO");
        p.setFechaActualizacionEstado(LocalDateTime.now());
        avisos.notificarNuevaCompra(p);
    }

    private List<DetallePedido> detallesOrdenados(Pedido p) {
        return p.getDetalles().stream()
                .sorted(Comparator.comparing(x->x.getProducto().getId())).toList();
    }

    /** Pedido con bloqueo de escritura; 404 si no existe, 403 si no participas. */
    private Pedido participante(Long id, Usuario u) {
        if (id==null || id<1) throw new ResponseStatusException(NOT_FOUND,"Pedido inexistente");
        Pedido p = em.find(Pedido.class,id,LockModeType.PESSIMISTIC_WRITE);
        if (p==null) throw new ResponseStatusException(NOT_FOUND,"Pedido inexistente");
        if (p.getCodigoPedido()==null) throw new ResponseStatusException(CONFLICT,"Pedido sin checkout");
        boolean comprador = p.getClienteId().equals(u.getId()) && u.getRol()==Rol.CLIENTE;
        boolean vendedor = u.getRol()==Rol.VENDEDOR && (p.getVendedorId()!=null
                ? p.getVendedorId().equals(u.getId())
                : p.getDetalles().stream().anyMatch(d->u.getId().equals(d.getProducto().getVendedorId())));
        if (!comprador && !vendedor)
            throw new ResponseStatusException(FORBIDDEN,"No participas en este pedido");
        return p;
    }

    private void exigirComprador(Pedido p, Usuario u) {
        if (u.getRol()!=Rol.CLIENTE || !p.getClienteId().equals(u.getId()))
            throw new ResponseStatusException(FORBIDDEN,"Solo el comprador puede operar sobre su pago");
    }

    private void exigirVendedor(Usuario u) {
        if (u.getRol()!=Rol.VENDEDOR)
            throw new ResponseStatusException(FORBIDDEN,"Solo el vendedor puede confirmar o rechazar el cobro");
    }

    private Comprobante comprobante(Pedido p, String mensaje) {
        CheckoutService.Vista v = CheckoutService.vista(p);
        return new Comprobante(v.idPedido(),v.codigoPedido(),v.clienteId(),v.vendedorId(),v.moneda(),v.total(),
                v.estadoPago(),v.estadoEntrega(),v.referencia(),v.reservaHasta(),v.estadoReembolso(),
                v.metodoPago(),v.codigoOperacion(),v.fechaPago(),v.lineas(),telefonoYape,mensaje);
    }

    /** Instrucción que la app muestra según el estado del cobro. */
    private String mensaje(Pedido p) {
        return switch (p.getEstadoPago()==null ? "" : p.getEstadoPago()) {
            case "PENDIENTE_YAPE" -> (p.getCodigoOperacion()==null || p.getCodigoOperacion().isBlank())
                    ? "Envía " + p.getTotal() + " S/ por Yape al " + telefonoYape + " y registra el código de operación."
                    : "Comprobante registrado: el vendedor debe confirmar el cobro.";
            case "PENDIENTE_EFECTIVO" -> "Paga en efectivo al entregar; el vendedor confirma el cobro.";
            case "PAGADO" -> "Cobro confirmado: coordina la entrega con el vendedor.";
            case "RECHAZADO" -> "El vendedor rechazó el comprobante: registra otro código de operación.";
            case "REEMBOLSADO" -> "Pedido reembolsado.";
            default -> "Pago pendiente.";
        };
    }
}
