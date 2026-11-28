package com.ejemplo.publicarproducto.model

/** Datos para habilitar las funciones de venta en la cuenta activa. */
data class ActivarVendedorRequest(
    val nombreComercial: String,
    val descripcion: String,
    val telefono: String,
    val numeroYape: String,
    val confirmarNumeroYape: Boolean
)
