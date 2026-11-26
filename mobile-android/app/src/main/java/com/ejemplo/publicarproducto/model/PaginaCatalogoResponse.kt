package com.ejemplo.publicarproducto.model

data class PaginaCatalogoResponse(
    val content: List<ProductoResponse> = emptyList(),
    val page: Int = 0,
    val size: Int = 20,
    val totalElements: Long = 0,
    val totalPages: Int = 0,
    val first: Boolean = true,
    val last: Boolean = true
)
