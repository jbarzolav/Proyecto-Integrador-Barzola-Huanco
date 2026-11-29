package com.ejemplo.backenduserapi.service;

import com.ejemplo.backenduserapi.entity.*;
import jakarta.persistence.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import static org.springframework.http.HttpStatus.*;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;

/** El propio id de pedido es el id del hilo: abrirlo no crea otro recurso. */
@Service
@Transactional
public class EntregaService {
    @PersistenceContext protected EntityManager em;
    private final NotificacionService notificaciones;
    public EntregaService(NotificacionService notificaciones) { this.notificaciones=notificaciones; }
    public record Hilo(Long idPedido, String codigoPedido, Long compradorId, Long vendedorId,
            String nombreComprador, String nombreVendedor) {}
    public record ResumenChat(Long idPedido, String codigoPedido, String nombreContacto, String estadoPago,
            String metodoPago, java.math.BigDecimal total, java.time.LocalDateTime fechaPedido, List<String> productos,
            String ultimoMensaje, Instant fechaUltimoMensaje, boolean mensajePropio) {}
    protected Pedido participante(Long id, Usuario u) {
        Pedido p=em.find(Pedido.class,id);
        if(p==null) throw new ResponseStatusException(NOT_FOUND,"Pedido inexistente");
        boolean comprador=p.getClienteId().equals(u.getId()) && u.getRol().puedeComprar();
        boolean vendedor=u.getRol().puedeVender() && (p.getVendedorId()!=null ? p.getVendedorId().equals(u.getId()) :
                p.getDetalles().stream().anyMatch(d->u.getId().equals(d.getProducto().getVendedorId())));
        if (!comprador && !vendedor) throw new ResponseStatusException(FORBIDDEN,"No participas en este pedido");
        return p;
    }
    public CheckoutService.Vista resumen(Long id, Usuario u) {
        Pedido p=participante(id,u);
        if (p.getCodigoPedido()==null) throw new ResponseStatusException(NOT_FOUND,"Pedido histórico sin checkout");
        return CheckoutService.vista(p);
    }
    public Hilo abrir(Long id, Usuario u) {
        var p=participante(id,u);
        boolean pagoConfirmado="PAGADO".equals(p.getEstadoPago());
        boolean coordinacionEfectivo="EFECTIVO".equals(p.getMetodoPago())
                && "PENDIENTE_EFECTIVO".equals(p.getEstadoPago());
        if (!pagoConfirmado && !coordinacionEfectivo)
            throw new ResponseStatusException(CONFLICT,"El chat se habilita tras confirmar Yape o para coordinar la entrega en efectivo");
        Long vendedorId=p.getVendedorId()!=null ? p.getVendedorId() : p.getDetalles().stream()
                .map(d->d.getProducto().getVendedorId()).filter(java.util.Objects::nonNull).findFirst().orElse(null);
        Usuario comprador=em.find(Usuario.class,p.getClienteId());
        Usuario vendedor=vendedorId==null ? null : em.find(Usuario.class,vendedorId);
        return new Hilo(id,p.getCodigoPedido(),p.getClienteId(),vendedorId,
                nombreVisible(comprador),nombreVisible(vendedor));
    }
    public List<ResumenChat> listar(Usuario u) {
        List<Pedido> pedidos;
        if (u.getRol() == Rol.CLIENTE) {
            pedidos = em.createQuery("from Pedido p where p.clienteId=:usuario and p.codigoPedido is not null order by p.fecha desc", Pedido.class)
                    .setParameter("usuario", u.getId()).getResultList();
        } else if (u.getRol() == Rol.VENDEDOR) {
            pedidos = em.createQuery("select distinct p from Pedido p left join p.detalles d where p.codigoPedido is not null and (p.clienteId=:usuario or p.vendedorId=:usuario or d.producto.vendedorId=:usuario) order by p.fecha desc", Pedido.class)
                    .setParameter("usuario", u.getId()).getResultList();
        } else {
            throw new ResponseStatusException(FORBIDDEN,"Solo clientes y vendedores pueden consultar chats de entrega");
        }
        return pedidos.stream()
                .filter(p -> chatHabilitado(p) && participa(p, u))
                .map(p -> resumen(p, u))
                .sorted(Comparator.comparing(ResumenChat::fechaUltimoMensaje,
                        Comparator.nullsLast(Comparator.reverseOrder())))
                .toList();
    }
    private boolean participa(Pedido p, Usuario u) {
        boolean comprador = u.getRol().puedeComprar() && p.getClienteId().equals(u.getId());
        boolean vendedor = u.getRol().puedeVender() && (u.getId().equals(p.getVendedorId()) ||
                p.getDetalles().stream().anyMatch(d -> u.getId().equals(d.getProducto().getVendedorId())));
        return comprador || vendedor;
    }
    private boolean chatHabilitado(Pedido p) {
        return "PAGADO".equals(p.getEstadoPago()) ||
                ("EFECTIVO".equals(p.getMetodoPago()) && "PENDIENTE_EFECTIVO".equals(p.getEstadoPago()));
    }
    private ResumenChat resumen(Pedido p, Usuario u) {
        Long vendedorId = p.getVendedorId() != null ? p.getVendedorId() : p.getDetalles().stream()
                .map(d -> d.getProducto().getVendedorId()).filter(java.util.Objects::nonNull).findFirst().orElse(null);
        boolean compraPropia = u.getId().equals(p.getClienteId()) && u.getRol().puedeComprar();
        Long contactoId = compraPropia ? vendedorId : p.getClienteId();
        Usuario contacto = contactoId == null ? null : em.find(Usuario.class, contactoId);
        var ultimo = em.createQuery("from MensajeEntrega m where m.pedido.id=:pedido order by m.id desc", MensajeEntrega.class)
                .setParameter("pedido", p.getId()).setMaxResults(1).getResultList().stream().findFirst().orElse(null);
        List<String> productos = p.getDetalles().stream()
                .filter(d -> compraPropia || u.getId().equals(d.getProducto().getVendedorId()))
                .map(d -> d.getProducto().getNombre()).distinct().toList();
        java.math.BigDecimal total = p.getDetalles().stream()
                .filter(d -> compraPropia || u.getId().equals(d.getProducto().getVendedorId()))
                .map(DetallePedido::getSubtotal).reduce(java.math.BigDecimal.ZERO, java.math.BigDecimal::add);
        return new ResumenChat(p.getId(),p.getCodigoPedido(),nombreVisible(contacto),p.getEstadoPago(),p.getMetodoPago(),total,
                p.getFecha(),productos,ultimo == null ? null : ultimo.getTexto(),ultimo == null ? null : ultimo.getFecha(),
                ultimo != null && u.getId().equals(ultimo.getAutorId()));
    }
    private String nombreVisible(Usuario usuario) {
        if (usuario==null) return null;
        String nombre=usuario.getNombre();
        return nombre==null || nombre.isBlank() ? usuario.getCorreo() : nombre.trim();
    }
    public java.util.List<MensajeEntrega> leer(Long id, Usuario u) {
        abrir(id,u);
        return em.createQuery("from MensajeEntrega m where m.pedido.id=:id order by m.id",MensajeEntrega.class).setParameter("id",id).getResultList();
    }
    public MensajeEntrega enviar(Long id, Usuario u,String texto) {
        var hilo=abrir(id,u);
        if(texto==null || texto.isBlank() || texto.trim().length()>2000) throw new ResponseStatusException(BAD_REQUEST,"Escribe de 1 a 2000 caracteres");
        var mensaje=new MensajeEntrega(em.getReference(Pedido.class,id),u.getId(),texto.trim()); em.persist(mensaje);
        Long destinatarioId=u.getId().equals(hilo.compradorId()) ? hilo.vendedorId() : hilo.compradorId();
        if (destinatarioId != null) {
            notificaciones.notificarEncuentro(mensaje, destinatarioId, u.getId(), nombreVisible(u));
            notificaciones.notificarEncuentro(mensaje, u.getId(), u.getId(), nombreVisible(u));
        }
        return mensaje;
    }
}
