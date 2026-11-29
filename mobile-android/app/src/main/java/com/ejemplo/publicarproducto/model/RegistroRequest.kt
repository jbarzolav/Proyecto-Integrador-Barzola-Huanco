package com.ejemplo.publicarproducto.model

/**
 * HU 26 - DTO que envía la app al backend: POST /api/auth/registro
 * El cliente puede solicitar ventas durante el registro. El rol y los permisos
 * los asigna el backend según los datos comerciales validados.
 */
data class RegistroRequest(
    val nombre: String,
    val correo: String,
    val password: String,
    val confirmacionPassword: String,
    val telefono: String = "",
    val quieroVender: Boolean = false,
    val nombreComercial: String? = null,
    val descripcionVendedor: String? = null,
    val numeroYape: String? = null,
    val confirmarNumeroYape: Boolean = false
)
