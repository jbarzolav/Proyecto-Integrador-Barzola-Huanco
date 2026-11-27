package com.ejemplo.backenduserapi.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** Datos para activar las funciones de venta en la cuenta autenticada. */
public class ActivarVendedorRequest {
    @NotBlank(message = "El nombre comercial es obligatorio")
    @Size(max = 80, message = "El nombre comercial no puede superar 80 caracteres")
    private String nombreComercial;

    @NotBlank(message = "La descripción es obligatoria")
    @Size(max = 500, message = "La descripción no puede superar 500 caracteres")
    private String descripcion;

    @NotBlank(message = "El teléfono de contacto es obligatorio")
    @Pattern(regexp = "9[0-9]{8}", message = "El teléfono debe tener 9 dígitos y empezar con 9")
    private String telefono;

    @NotBlank(message = "El número Yape es obligatorio")
    @Pattern(regexp = "9[0-9]{8}", message = "El número Yape debe tener 9 dígitos y empezar con 9")
    private String numeroYape;

    private boolean confirmarNumeroYape;

    public String getNombreComercial() { return nombreComercial; }
    public void setNombreComercial(String nombreComercial) { this.nombreComercial = nombreComercial; }
    public String getDescripcion() { return descripcion; }
    public void setDescripcion(String descripcion) { this.descripcion = descripcion; }
    public String getTelefono() { return telefono; }
    public void setTelefono(String telefono) { this.telefono = telefono; }
    public String getNumeroYape() { return numeroYape; }
    public void setNumeroYape(String numeroYape) { this.numeroYape = numeroYape; }
    public boolean isConfirmarNumeroYape() { return confirmarNumeroYape; }
    public void setConfirmarNumeroYape(boolean confirmarNumeroYape) { this.confirmarNumeroYape = confirmarNumeroYape; }
}
