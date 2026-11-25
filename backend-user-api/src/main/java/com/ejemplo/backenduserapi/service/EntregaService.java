package com.ejemplo.backenduserapi.service;

import com.ejemplo.backenduserapi.entity.*;
import jakarta.persistence.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import static org.springframework.http.HttpStatus.*;

/** El propio id de pedido es el id del hilo: abrirlo no crea otro recurso. */
@Service
@Transactional
public class EntregaService {
    @PersistenceContext protected EntityManager em;
    public record Hilo(Long idPedido, String codigoPedido, Long compradorId, Long vendedorId,
            String nombreComprador, String nombreVendedor) {}
    protected Pedido participante(Long id, Usuario u) {
        Pedido p=em.find(Pedido.class,id);
        if(p==null) throw new ResponseStatusException(NOT_FOUND,"Pedido inexistente");
        boolean comprador=p.getClienteId().equals(u.getId()) && u.getRol()==Rol.CLIENTE;
        boolean vendedor=u.getRol()==Rol.VENDEDOR && (p.getVendedorId()!=null ? p.getVendedorId().equals(u.getId()) :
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
        abrir(id,u);
        if(texto==null || texto.isBlank() || texto.trim().length()>2000) throw new ResponseStatusException(BAD_REQUEST,"Escribe de 1 a 2000 caracteres");
        var mensaje=new MensajeEntrega(em.getReference(Pedido.class,id),u.getId(),texto.trim()); em.persist(mensaje); return mensaje;
    }
}
