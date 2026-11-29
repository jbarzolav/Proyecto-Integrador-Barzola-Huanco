package com.ejemplo.backenduserapi.service;

import com.ejemplo.backenduserapi.entity.MensajeEntrega;
import com.ejemplo.backenduserapi.entity.Usuario;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/** Crea avisos para el último mensaje de cada coordinación ya existente. */
@Service
public class EncuentrosNotificacionService {

    @PersistenceContext
    private EntityManager em;

    private final NotificacionService notificaciones;

    public EncuentrosNotificacionService(NotificacionService notificaciones) {
        this.notificaciones = notificaciones;
    }

    @Transactional
    public void cargarUltimosMensajes(Usuario usuario) {
        List<MensajeEntrega> mensajes = em.createQuery("""
                SELECT m FROM MensajeEntrega m JOIN m.pedido p
                WHERE p.codigoPedido IS NOT NULL
                  AND (p.estadoPago = 'PAGADO'
                       OR (p.metodoPago = 'EFECTIVO' AND p.estadoPago = 'PENDIENTE_EFECTIVO'))
                  AND m.id = (SELECT MAX(ultimo.id) FROM MensajeEntrega ultimo WHERE ultimo.pedido = p)
                  AND (p.clienteId = :usuarioId OR p.vendedorId = :usuarioId
                       OR EXISTS (SELECT d.id FROM DetallePedido d
                                  WHERE d.pedido = p AND d.producto.vendedorId = :usuarioId))
                """, MensajeEntrega.class)
                .setParameter("usuarioId", usuario.getId())
                .getResultList();

        for (MensajeEntrega mensaje : mensajes) {
            Usuario emisor = em.find(Usuario.class, mensaje.getAutorId());
            String nombre = emisor == null ? null : emisor.getNombre();
            if (nombre == null || nombre.isBlank()) nombre = emisor == null ? null : emisor.getCorreo();
            notificaciones.notificarEncuentro(mensaje, usuario.getId(), mensaje.getAutorId(), nombre);
        }
    }
}
