package com.ejemplo.backenduserapi.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.Pattern;

/**
 * HU 26 - Cuerpo del POST /api/auth/registro.
 *
 * No se acepta un rol arbitrario: el usuario puede solicitar habilitar ventas
 * y el backend concede únicamente los permisos de vendedor definidos.
 */
public class RegistroRequest {

    @NotBlank(message = "El nombre es obligatorio")
    @Size(max = 100, message = "El nombre no puede superar 100 caracteres")
    private String nombre;

    @NotBlank(message = "El teléfono es obligatorio")
    @Pattern(regexp = "9[0-9]{8}", message = "El teléfono debe tener 9 dígitos y empezar con 9")
    private String telefono;

    private boolean quieroVender;

    @Size(max = 80, message = "El nombre comercial no puede superar 80 caracteres")
    private String nombreComercial;

    @Size(max = 500, message = "La descripción no puede superar 500 caracteres")
    private String descripcionVendedor;

    @Pattern(regexp = "9[0-9]{8}", message = "El número Yape debe tener 9 dígitos y empezar con 9")
    private String numeroYape;

    private boolean confirmarNumeroYape;

    @NotBlank(message = "El correo es obligatorio")
    @Email(message = "El correo debe tener un formato válido")
    private String correo;

    @NotBlank(message = "La contraseña es obligatoria")
    @Size(min = 8, message = "La contraseña debe tener al menos 8 caracteres")
    private String password;

    @NotBlank(message = "La confirmación de contraseña es obligatoria")
    private String confirmacionPassword;

    public RegistroRequest() {
    }

    public RegistroRequest(String nombre, String correo, String password, String confirmacionPassword) {
        this.nombre = nombre;
        this.correo = correo;
        this.password = password;
        this.confirmacionPassword = confirmacionPassword;
    }

    public String getNombre() {
        return nombre;
    }

    public String getTelefono() { return telefono; }
    public void setTelefono(String telefono) { this.telefono = telefono; }
    public boolean isQuieroVender() { return quieroVender; }
    public void setQuieroVender(boolean quieroVender) { this.quieroVender = quieroVender; }
    public String getNombreComercial() { return nombreComercial; }
    public void setNombreComercial(String nombreComercial) { this.nombreComercial = nombreComercial; }
    public String getDescripcionVendedor() { return descripcionVendedor; }
    public void setDescripcionVendedor(String descripcionVendedor) { this.descripcionVendedor = descripcionVendedor; }
    public String getNumeroYape() { return numeroYape; }
    public void setNumeroYape(String numeroYape) { this.numeroYape = numeroYape; }
    public boolean isConfirmarNumeroYape() { return confirmarNumeroYape; }
    public void setConfirmarNumeroYape(boolean confirmarNumeroYape) { this.confirmarNumeroYape = confirmarNumeroYape; }

    public void setNombre(String nombre) {
        this.nombre = nombre;
    }

    public String getCorreo() {
        return correo;
    }

    public void setCorreo(String correo) {
        this.correo = correo;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }

    public String getConfirmacionPassword() {
        return confirmacionPassword;
    }

    public void setConfirmacionPassword(String confirmacionPassword) {
        this.confirmacionPassword = confirmacionPassword;
    }
}
