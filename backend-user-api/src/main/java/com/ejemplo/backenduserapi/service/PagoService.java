package com.ejemplo.backenduserapi.service;

import com.ejemplo.backenduserapi.entity.*;
import com.ejemplo.backenduserapi.exception.ExperienciaCompraException;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.*;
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
     *    esté pendiente; el código debe tener exactamente tres dígitos.
 *  - El vendedor confirma el cobro (o rechaza el comprobante). Confirmar un
 *    cobro ya confirmado responde 200 con el mismo comprobante (idempotente).
 *  - La reserva vencida no se cobra: el comprador debe reintentar el checkout.
 */
@Service
@Transactional(isolation = Isolation.READ_COMMITTED)
public class PagoService {
    @PersistenceContext private EntityManager em;
    private final AlertaStockService alertas;
    private final NotificacionService avisos;

    public PagoService(AlertaStockService alertas, NotificacionService avisos) {
        this.alertas = alertas;
        this.avisos = avisos;
    }

    /** Vista del checkout más las instrucciones del cobro para la app. */
    public record Comprobante(Long idPedido, String codigoPedido, Long clienteId, Long vendedorId, String moneda,
            BigDecimal total, String estadoPago, String estadoEntrega, String referencia, LocalDateTime reservaHasta,
            String estadoReembolso, String metodoPago, String codigoOperacion, LocalDateTime fechaPago,
            List<CheckoutService.Linea> lineas, String telefonoYape, String comentarioPago,
            int edicionesCodigoRestantes, String mensaje) {}

    public record CodigoOperacion(String codigoOperacion, String comentario) {}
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
    public Comprobante pagarConYape(Long id, Usuario comprador, String codigo, String comentario) {
        Pedido p = participante(id, comprador);
        exigirComprador(p, comprador);
        normalizarEnviosCodigo(p);
        if (!"YAPE".equals(p.getMetodoPago()))
            throw new ExperienciaCompraException(CONFLICT,"Este pedido se paga en efectivo al entregar");
        if (Set.of("PAGADO","REEMBOLSADO","CANCELADO").contains(p.getEstadoPago()))
            throw new ExperienciaCompraException(CONFLICT,"El cobro ya está resuelto");
        if (p.getEnviosCodigoYape() >= 4)
            throw new ExperienciaCompraException(CONFLICT,"Ya se alcanzó el límite de tres ediciones del código Yape");
        if (p.getReservaHasta()==null || !p.getReservaHasta().isAfter(LocalDateTime.now()))
            throw new ExperienciaCompraException(CONFLICT,"La reserva venció: reintenta para reservar stock antes de enviar el comprobante");
        String limpio = codigo == null ? "" : codigo;
        if (!limpio.matches("[0-9]{3}"))
            throw new ExperienciaCompraException(BAD_REQUEST,"El código de operación Yape debe tener exactamente 3 dígitos");
        String nota = comentario == null ? "" : comentario.trim();
        if (nota.length() > 200)
            throw new ExperienciaCompraException(BAD_REQUEST,"El comentario no puede superar 200 caracteres");
        p.setCodigoOperacion(limpio);
        p.setComentarioPago(nota.isEmpty() ? null : nota);
        p.setEnviosCodigoYape(p.getEnviosCodigoYape() + 1);
        p.setEstadoPago("PENDIENTE_YAPE");
        avisos.notificarComprobanteYape(p, limpio);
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
            throw new ExperienciaCompraException(CONFLICT,"El pedido no está pendiente de cobro");
        boolean efectivoAceptado = "EFECTIVO".equals(p.getMetodoPago()) && "EN_PROCESO".equals(p.getEstado());
        if ("EFECTIVO".equals(p.getMetodoPago()) && !efectivoAceptado)
            throw new ExperienciaCompraException(CONFLICT,"El vendedor debe aceptar el pedido antes de coordinar y confirmar el efectivo");
        if (!efectivoAceptado && (p.getReservaHasta()==null || !p.getReservaHasta().isAfter(LocalDateTime.now())))
            throw new ExperienciaCompraException(CONFLICT,"La reserva venció: el comprador debe reintentar el checkout");
        if ("YAPE".equals(p.getMetodoPago())
                && (p.getCodigoOperacion()==null || !p.getCodigoOperacion().matches("[0-9]{3}")))
            throw new ExperienciaCompraException(CONFLICT,"El comprador debe registrar el código de 3 dígitos del comprobante Yape; nunca su PIN de seguridad");
        cobrar(p);
        return comprobante(p,"Cobro confirmado: el pedido está pagado y se coordina la entrega.");
    }

    /** El vendedor descarta el comprobante Yape cuando el código no coincide. */
    public Comprobante rechazarComprobante(Long id, Usuario vendedor, String motivo) {
        Pedido p = participante(id, vendedor);
        exigirVendedor(vendedor);
        if (!"YAPE".equals(p.getMetodoPago()))
            throw new ExperienciaCompraException(CONFLICT,"Solo se rechazan comprobantes Yape");
        if (!"PENDIENTE_YAPE".equals(p.getEstadoPago()))
            throw new ExperienciaCompraException(CONFLICT,"El cobro no está esperando comprobante");
        p.setEstadoPago("RECHAZADO");
        p.setCodigoOperacion(null);
        p.setComentarioPago(null);
        avisos.notificarComprobanteRechazado(p);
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
            throw new ExperienciaCompraException(CONFLICT,"El pedido no admite devolución");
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
            throw new ExperienciaCompraException(CONFLICT,"El pedido no admite devolución");
        if (!"EN_TRAMITE".equals(p.getEstadoReembolso()))
            throw new ExperienciaCompraException(CONFLICT,"No hay devolución pendiente");
        if ("FALLIDO".equalsIgnoreCase(resultado)) {
            p.setEstadoReembolso("FALLIDO");
            return comprobante(p,"Devolución rechazada: el pedido sigue pagado.");
        }
        if (!"APROBADO".equalsIgnoreCase(resultado))
            throw new ExperienciaCompraException(BAD_REQUEST,"Resultado inválido: usa APROBADO o FALLIDO");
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
            if (antes<d.getCantidad()) throw new ExperienciaCompraException(CONFLICT,"Stock insuficiente para " + pr.getNombre());
            pr.setStock(antes-d.getCantidad()); alertas.registrarCambioStock(pr,antes,pr.getStock());
        }
        p.setEstadoPago("PAGADO");
        p.setFechaPago(LocalDateTime.now());
        p.setEstado("EN_PROCESO");
        p.setFechaActualizacionEstado(LocalDateTime.now());
        avisos.notificarNuevaCompra(p);
        avisos.notificarPagoConfirmado(p);
    }

    private List<DetallePedido> detallesOrdenados(Pedido p) {
        return p.getDetalles().stream()
                .sorted(Comparator.comparing(x->x.getProducto().getId())).toList();
    }

    /** Pedido con bloqueo de escritura; 404 si no existe, 403 si no participas. */
    private Pedido participante(Long id, Usuario u) {
        if (id==null || id<1) throw new ExperienciaCompraException(NOT_FOUND,"Pedido inexistente");
        Pedido p = em.find(Pedido.class,id,LockModeType.PESSIMISTIC_WRITE);
        if (p==null) throw new ExperienciaCompraException(NOT_FOUND,"Pedido inexistente");
        if (p.getCodigoPedido()==null) throw new ExperienciaCompraException(CONFLICT,"Pedido sin checkout");
        boolean comprador = p.getClienteId().equals(u.getId()) && u.getRol().puedeComprar();
        boolean vendedor = u.getRol()==Rol.VENDEDOR && (p.getVendedorId()!=null
                ? p.getVendedorId().equals(u.getId())
                : p.getDetalles().stream().anyMatch(d->u.getId().equals(d.getProducto().getVendedorId())));
        if (!comprador && !vendedor)
            throw new ExperienciaCompraException(FORBIDDEN,"No participas en este pedido");
        return p;
    }

    private void exigirComprador(Pedido p, Usuario u) {
        if (!u.getRol().puedeComprar() || !p.getClienteId().equals(u.getId()))
            throw new ExperienciaCompraException(FORBIDDEN,"Solo el comprador puede operar sobre su pago");
    }

    private void exigirVendedor(Usuario u) {
        if (u.getRol()!=Rol.VENDEDOR)
            throw new ExperienciaCompraException(FORBIDDEN,"Solo el vendedor puede confirmar o rechazar el cobro");
    }

    private Comprobante comprobante(Pedido p, String mensaje) {
        normalizarEnviosCodigo(p);
        CheckoutService.Vista v = CheckoutService.vista(p);
        return new Comprobante(v.idPedido(),v.codigoPedido(),v.clienteId(),v.vendedorId(),v.moneda(),v.total(),
                v.estadoPago(),v.estadoEntrega(),v.referencia(),v.reservaHasta(),v.estadoReembolso(),
                v.metodoPago(),v.codigoOperacion(),v.fechaPago(),v.lineas(),v.telefonoYape(),v.comentarioPago(),
                Math.max(0, 3 - Math.max(0, p.getEnviosCodigoYape() - 1)), mensaje);
    }

    /** Los pedidos anteriores a este contador ya tenían su primer código enviado. */
    private void normalizarEnviosCodigo(Pedido p) {
        if (p.getEnviosCodigoYape() == 0 && p.getCodigoOperacion() != null && !p.getCodigoOperacion().isBlank())
            p.setEnviosCodigoYape(1);
    }

    /** Instrucción que la app muestra según el estado del cobro. */
    private String mensaje(Pedido p) {
        return switch (p.getEstadoPago()==null ? "" : p.getEstadoPago()) {
            case "PENDIENTE_YAPE" -> (p.getCodigoOperacion()==null || p.getCodigoOperacion().isBlank())
                    ? "Envía " + p.getTotal() + " S/ por Yape al " + p.getTelefonoYape() + " y registra el código de operación."
                    : "Comprobante registrado: el vendedor debe confirmar el cobro.";
            case "PENDIENTE_EFECTIVO" -> "Paga en efectivo al entregar; el vendedor confirma el cobro.";
            case "PAGADO" -> "Cobro confirmado: coordina la entrega con el vendedor.";
            case "RECHAZADO" -> "El vendedor rechazó el comprobante: registra otro código de operación.";
            case "REEMBOLSADO" -> "Pedido reembolsado.";
            default -> "Pago pendiente.";
        };
    }
}
