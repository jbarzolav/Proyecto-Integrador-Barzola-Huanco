package com.ejemplo.backenduserapi.entity;
import java.util.Set;
/** HU 23 - Permisos por rol; Premium sigue siendo un beneficio del vendedor. */
public enum Rol {
    CLIENTE(Set.of("COMPRAR")),
    // Una cuenta de vendedor también puede comprar con la misma sesión.
    VENDEDOR(Set.of("COMPRAR", "GESTIONAR_PRODUCTOS")),
    ADMINISTRADOR(Set.of("ASIGNAR_ROLES"));
    private final Set<String> permisos;
    Rol(Set<String> permisos) { this.permisos = permisos; }
    public Set<String> getPermisos() { return permisos; }
    public boolean puedeComprar() { return permisos.contains("COMPRAR"); }
    public boolean puedeVender() { return permisos.contains("GESTIONAR_PRODUCTOS"); }
}
