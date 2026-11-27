package com.ejemplo.backenduserapi.service;

import com.ejemplo.backenduserapi.dto.AuthMessageResponse;
import com.ejemplo.backenduserapi.dto.RegistroRequest;
import com.ejemplo.backenduserapi.entity.Usuario;
import com.ejemplo.backenduserapi.entity.Rol;
import com.ejemplo.backenduserapi.entity.PerfilVendedor;
import com.ejemplo.backenduserapi.entity.YapeVendedor;
import com.ejemplo.backenduserapi.exception.CorreoYaRegistradoException;
import com.ejemplo.backenduserapi.exception.RegistroInvalidoException;
import com.ejemplo.backenduserapi.repository.PerfilVendedorRepository;
import com.ejemplo.backenduserapi.repository.YapeVendedorRepository;
import com.ejemplo.backenduserapi.repository.UsuarioRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.util.Locale;

/**
 * HU 26 - Registro de cuenta: normaliza el correo, guarda solo el hash
 * BCrypt y asigna permisos de compra, habilitando además ventas solo cuando
 * se completa el perfil comercial solicitado.
 */
@Service
public class RegistroService {

    public static final String MENSAJE_CUENTA_CREADA = "Cuenta creada correctamente.";

    private final UsuarioRepository usuarios;
    private final PasswordEncoder encoder;
    private final PerfilVendedorRepository perfilesVendedor;
    private final YapeVendedorRepository numerosYape;

    @Autowired
    public RegistroService(UsuarioRepository usuarios, PasswordEncoder encoder,
                           PerfilVendedorRepository perfilesVendedor, YapeVendedorRepository numerosYape) {
        this.usuarios = usuarios;
        this.encoder = encoder;
        this.perfilesVendedor = perfilesVendedor;
        this.numerosYape = numerosYape;
    }

    /** Constructor de compatibilidad para pruebas unitarias existentes. */
    public RegistroService(UsuarioRepository usuarios, PasswordEncoder encoder) {
        this(usuarios, encoder, null, null);
    }

    @Transactional
    public AuthMessageResponse registrar(RegistroRequest solicitud) {
        if (!solicitud.getPassword().equals(solicitud.getConfirmacionPassword())) {
            throw new RegistroInvalidoException("Las contraseñas no coinciden.");
        }
        // BCrypt solo considera los primeros 72 bytes: se rechaza antes de codificar.
        if (solicitud.getPassword().getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new RegistroInvalidoException("La contraseña supera el límite de 72 bytes.");
        }
        String correo = solicitud.getCorreo().trim().toLowerCase(Locale.ROOT);
        if (usuarios.findByCorreoIgnoreCase(correo).isPresent()) {
            throw new CorreoYaRegistradoException("El correo ya está registrado.");
        }
        Usuario usuario = new Usuario(correo, encoder.encode(solicitud.getPassword()));
        usuario.setNombre(solicitud.getNombre().trim());
        String telefono = solicitud.getTelefono() == null ? "" : solicitud.getTelefono().trim();
        if (!telefono.isEmpty() && !telefono.matches("9[0-9]{8}"))
            throw new RegistroInvalidoException("El teléfono debe tener 9 dígitos y empezar con 9.");
        usuario.setTelefono(telefono.isEmpty() ? null : telefono);

        if (solicitud.isQuieroVender()) {
            String nombreComercial = solicitud.getNombreComercial() == null ? "" : solicitud.getNombreComercial().trim();
            String descripcion = solicitud.getDescripcionVendedor() == null ? "" : solicitud.getDescripcionVendedor().trim();
            String numeroYape = solicitud.getNumeroYape() == null ? "" : solicitud.getNumeroYape().trim();
            if (telefono.isEmpty())
                throw new RegistroInvalidoException("Registra un teléfono de contacto de 9 dígitos para vender.");
            if (nombreComercial.isEmpty() || nombreComercial.length() > 80)
                throw new RegistroInvalidoException("Indica un nombre comercial de hasta 80 caracteres.");
            if (descripcion.isEmpty() || descripcion.length() > 500)
                throw new RegistroInvalidoException("Escribe una descripción de hasta 500 caracteres para tu perfil de vendedor.");
            if (!numeroYape.matches("9[0-9]{8}"))
                throw new RegistroInvalidoException("El número Yape debe tener 9 dígitos y empezar con 9.");
            if (!solicitud.isConfirmarNumeroYape())
                throw new RegistroInvalidoException("Confirma que el número indicado está afiliado a Yape y puede recibir pagos.");
            if (perfilesVendedor == null || numerosYape == null)
                throw new IllegalStateException("No se configuró el registro de perfiles vendedores.");
            usuario.setRol(Rol.VENDEDOR);
            usuario = usuarios.save(usuario);
            perfilesVendedor.save(new PerfilVendedor(usuario.getId(), nombreComercial, descripcion, telefono));
            numerosYape.save(new YapeVendedor(usuario.getId(), numeroYape));
        } else {
            usuario = usuarios.save(usuario);
        }
        return new AuthMessageResponse(MENSAJE_CUENTA_CREADA);
    }
}
