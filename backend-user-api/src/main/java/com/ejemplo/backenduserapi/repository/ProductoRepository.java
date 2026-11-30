package com.ejemplo.backenduserapi.repository;

import com.ejemplo.backenduserapi.entity.Producto;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.QueryHints;
import org.springframework.data.repository.query.Param;

import jakarta.persistence.LockModeType;
import jakarta.persistence.QueryHint;

import java.util.List;
import java.util.Optional;
import java.math.BigDecimal;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
public interface ProductoRepository extends JpaRepository<Producto, Long> {
    // Efectivo aceptado conserva las unidades reservadas hasta cobrar o cerrar el pedido.
    @Query("select coalesce(sum(d.cantidad),0) from DetallePedido d where d.producto.id=:producto and ((d.pedido.estadoPago in ('PENDIENTE','PENDIENTE_YAPE','PENDIENTE_EFECTIVO') and d.pedido.reservaHasta>:ahora) or (d.pedido.estado='EN_PROCESO' and d.pedido.metodoPago='EFECTIVO' and d.pedido.estadoPago='PENDIENTE_EFECTIVO')) and (:excluir is null or d.pedido.id<>:excluir)")
    long reservadas(@Param("producto") Long producto, @Param("ahora") java.time.LocalDateTime ahora, @Param("excluir") Long excluir);
    // Serializa la creación/reutilización de conversaciones sobre un producto.
    @org.springframework.data.jpa.repository.Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    @org.springframework.data.jpa.repository.Query("select p from Producto p where p.id = :id")
    java.util.Optional<Producto> buscarParaConsulta(@org.springframework.data.repository.query.Param("id") Long id);

    /**
     * HU 58 - Lee la publicación con bloqueo de escritura y refrescando la
     * caché de primer nivel: dos ventas simultaneas no pueden descontar stock
     * sobre una copia obsoleta ni generar dos avisos del mismo cruce.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @QueryHints(@QueryHint(name = "jakarta.persistence.cache.storeMode", value = "REFRESH"))
    @Query("select p from Producto p where p.id = :id")
    Optional<Producto> buscarParaActualizar(@Param("id") Long id);

    List<Producto> findByVendedorId(Long vendedorId);

    // HU 06 - Buscar productos disponibles por coincidencia de nombre
    @Query("select p from Producto p where lower(p.nombre) like lower(concat('%', :nombre, '%')) "
            + "and p.estado = :estado and not exists "
            + "(select u.id from Usuario u where u.id = p.vendedorId and u.activo = false)")
    List<Producto> findByNombreContainingIgnoreCaseAndEstado(
            @Param("nombre") String nombre, @Param("estado") String estado);

    // HU 07 - Catálogo: listado por estado (el service solo pide DISPONIBLE)
    @Query("select p from Producto p where p.estado = :estado and not exists "
            + "(select u.id from Usuario u where u.id = p.vendedorId and u.activo = false)")
    List<Producto> findByEstado(@Param("estado") String estado);

    @Query("select p from Producto p where p.estado = 'DISPONIBLE' "
            + "and (:categoria is null or lower(p.categoria) = lower(:categoria)) "
            + "and (:precioMin is null or p.precio >= :precioMin) "
            + "and (:precioMax is null or p.precio <= :precioMax) "
            + "and (:vendedorId is null or p.vendedorId = :vendedorId) "
            + "and not exists (select u.id from Usuario u where u.id = p.vendedorId and u.activo = false)")
    Page<Producto> buscarCatalogoPaginado(
            @Param("categoria") String categoria,
            @Param("precioMin") BigDecimal precioMin,
            @Param("precioMax") BigDecimal precioMax,
            @Param("vendedorId") Long vendedorId,
            Pageable pageable);

    // HU 20 - Recomendaciones: coincidencia de categoría (solo DISPONIBLE)
    @Query("select p from Producto p where lower(p.categoria) like lower(concat('%', :categoria, '%')) "
            + "and p.estado = :estado and not exists "
            + "(select u.id from Usuario u where u.id = p.vendedorId and u.activo = false)")
    List<Producto> findByCategoriaContainingIgnoreCaseAndEstado(
            @Param("categoria") String categoria, @Param("estado") String estado);

    @Query("select (count(u) > 0) from Usuario u where u.id = :vendedorId and u.activo = false")
    boolean vendedorDesactivado(@Param("vendedorId") Long vendedorId);
}
