package com.ejemplo.backenduserapi.service;

import com.ejemplo.backenduserapi.dto.ProductoResumenResponse;
import com.ejemplo.backenduserapi.entity.Producto;
import com.ejemplo.backenduserapi.repository.ProductoRepository;
import com.ejemplo.backenduserapi.repository.PerfilVendedorRepository;
import com.ejemplo.backenduserapi.repository.UsuarioRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * HU 20 - Recomendaciones relacionadas con las búsquedas del usuario.
 *
 * Recibe el término buscado y devuelve productos relacionados por
 * nombre o por categoría, únicamente en estado DISPONIBLE (se excluyen
 * RETIRADO, INACTIVO y AGOTADO) y sin productos repetidos.
 *
 * La consulta vive en el Repository; el Controller solo la invoca.
 */
@Service
public class RecomendacionService {

    private static final String ESTADO_DISPONIBLE = "DISPONIBLE";

    private final ProductoRepository productoRepository;
    private final PerfilVendedorRepository perfilesVendedor;
    private final UsuarioRepository usuarios;

    public RecomendacionService(ProductoRepository productoRepository,
                                PerfilVendedorRepository perfilesVendedor,
                                UsuarioRepository usuarios) {
        this.productoRepository = productoRepository;
        this.perfilesVendedor = perfilesVendedor;
        this.usuarios = usuarios;
    }

    // ------------------------------------------------------------------
    // HU 20 - Recomendaciones por término de búsqueda.
    // Término vacío o nulo -> lista vacía con 200, nunca error 500.
    // ------------------------------------------------------------------
    @Transactional(readOnly = true)
    public List<ProductoResumenResponse> recomendar(String termino) {

        if (termino == null || termino.isBlank()) {
            return List.of();
        }

        String criterio = termino.trim();

        // LinkedHashMap conserva el orden e ignora claves repetidas:
        // un producto puede coincidir por nombre Y por categoría a la vez.
        Map<Long, Producto> relacionados = new LinkedHashMap<>();

        productoRepository
                .findByNombreContainingIgnoreCaseAndEstado(criterio, ESTADO_DISPONIBLE)
                .forEach(producto -> relacionados.putIfAbsent(producto.getId(), producto));

        productoRepository
                .findByCategoriaContainingIgnoreCaseAndEstado(criterio, ESTADO_DISPONIBLE)
                .forEach(producto -> relacionados.putIfAbsent(producto.getId(), producto));

        List<Producto> productos = List.copyOf(relacionados.values());
        Map<Long, String> nombresVendedor = new LinkedHashMap<>();
        List<Long> vendedores = productos.stream().map(Producto::getVendedorId)
                .filter(java.util.Objects::nonNull).distinct().toList();
        usuarios.findAllById(vendedores).forEach(usuario -> {
            if (usuario.getNombre() != null && !usuario.getNombre().isBlank())
                nombresVendedor.put(usuario.getId(), usuario.getNombre().trim());
        });
        perfilesVendedor.findByUsuarioIdIn(vendedores).forEach(perfil -> {
            if (perfil.getNombreComercial() != null && !perfil.getNombreComercial().isBlank())
                nombresVendedor.put(perfil.getUsuarioId(), perfil.getNombreComercial().trim());
        });

        return productos.stream()
                .map(producto -> toResumen(producto, nombresVendedor.get(producto.getVendedorId())))
                .toList();
    }

    // ============================================================
    // CONVERTIR PRODUCTO A DTO (mismo mapeo que el chatbot HU 16)
    // ============================================================
    private ProductoResumenResponse toResumen(Producto producto, String vendedorNombre) {

        return new ProductoResumenResponse(
                producto.getId(),
                producto.getNombre(),
                producto.getPrecio(),
                producto.getStock(),
                producto.getCategoria(),
                producto.getImagenUrl(),
                producto.getVendedorId(),
                vendedorNombre
        );
    }
}
