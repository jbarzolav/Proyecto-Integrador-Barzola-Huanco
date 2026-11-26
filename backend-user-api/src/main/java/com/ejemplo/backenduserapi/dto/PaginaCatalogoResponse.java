package com.ejemplo.backenduserapi.dto;

import com.ejemplo.backenduserapi.entity.Producto;
import org.springframework.data.domain.Page;

import java.util.List;

/** Respuesta estable para la carga progresiva del catálogo público. */
public record PaginaCatalogoResponse(
        List<Producto> content,
        int page,
        int size,
        long totalElements,
        int totalPages,
        boolean first,
        boolean last
) {
    public static PaginaCatalogoResponse desde(Page<Producto> pagina) {
        return new PaginaCatalogoResponse(
                pagina.getContent(), pagina.getNumber(), pagina.getSize(),
                pagina.getTotalElements(), pagina.getTotalPages(),
                pagina.isFirst(), pagina.isLast());
    }
}
