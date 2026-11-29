package com.ejemplo.backenduserapi.repository;

import com.ejemplo.backenduserapi.entity.Pedido;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Collection;

public interface PedidoRepository extends JpaRepository<Pedido, Long> {
    List<Pedido> findByClienteIdOrderByFechaDesc(Long clienteId);

    // HU 48 - Busca pedidos que incluyen publicaciones del vendedor autenticado.
    @Query("select distinct p from Pedido p join p.detalles d where d.producto.vendedorId = :vendedorId order by p.fecha desc")
    List<Pedido> findPedidosConProductosDeVendedor(@Param("vendedorId") Long vendedorId);

    /** Imagen del primer artículo para dar contexto visual a los avisos del pedido. */
    @Query("select p.id as pedidoId, d.producto.imagenUrl as imagenUrl from Pedido p join p.detalles d " +
            "where p.id in :pedidoIds and d.id = (select min(d2.id) from DetallePedido d2 where d2.pedido.id = p.id)")
    List<PedidoImagenProjection> findImagenesPrimerProducto(@Param("pedidoIds") Collection<Long> pedidoIds);

    interface PedidoImagenProjection {
        Long getPedidoId();
        String getImagenUrl();
    }
}
