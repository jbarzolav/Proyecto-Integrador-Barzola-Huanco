package com.ejemplo.backenduserapi.service;

import com.ejemplo.backenduserapi.dto.ActivarVendedorRequest;
import com.ejemplo.backenduserapi.dto.UsuarioRolResponse;
import com.ejemplo.backenduserapi.entity.PerfilVendedor;
import com.ejemplo.backenduserapi.entity.Rol;
import com.ejemplo.backenduserapi.entity.Usuario;
import com.ejemplo.backenduserapi.entity.YapeVendedor;
import com.ejemplo.backenduserapi.exception.AutorizacionException;
import com.ejemplo.backenduserapi.exception.PerfilInvalidoException;
import com.ejemplo.backenduserapi.repository.PerfilVendedorRepository;
import com.ejemplo.backenduserapi.repository.UsuarioRepository;
import com.ejemplo.backenduserapi.repository.YapeVendedorRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Activa la venta en la propia cuenta sin cambiar de usuario ni cerrar sesión. */
@Service
public class ActivarVendedorService {
    private final UsuarioRepository usuarios;
    private final PerfilVendedorRepository perfiles;
    private final YapeVendedorRepository numerosYape;

    public ActivarVendedorService(UsuarioRepository usuarios, PerfilVendedorRepository perfiles,
                                  YapeVendedorRepository numerosYape) {
        this.usuarios = usuarios;
        this.perfiles = perfiles;
        this.numerosYape = numerosYape;
    }

    @Transactional
    public UsuarioRolResponse activar(Usuario usuarioSesion, ActivarVendedorRequest solicitud) {
        Usuario usuario = usuarios.findById(usuarioSesion.getId())
                .orElseThrow(() -> new AutorizacionException(HttpStatus.UNAUTHORIZED, "La sesión es inválida o ha vencido."));
        if (usuario.getRol() != Rol.CLIENTE)
            throw new AutorizacionException(HttpStatus.CONFLICT, "Esta cuenta ya tiene activadas las funciones de vendedor.");
        if (!solicitud.isConfirmarNumeroYape())
            throw new PerfilInvalidoException("Confirma que el número indicado está afiliado a Yape y puede recibir pagos.");

        String nombre = solicitud.getNombreComercial().trim();
        String descripcion = solicitud.getDescripcion().trim();
        String telefono = solicitud.getTelefono().trim();
        String numero = solicitud.getNumeroYape().trim();
        usuario.setTelefono(telefono);
        usuario.setRol(Rol.VENDEDOR);
        Usuario vendedor = usuarios.save(usuario);
        String telefonoContacto = vendedor.getTelefono();
        PerfilVendedor perfil = perfiles.findByUsuarioId(vendedor.getId())
                .orElseGet(() -> new PerfilVendedor(vendedor.getId(), "", "", telefonoContacto));
        perfil.setNombreComercial(nombre);
        perfil.setDescripcion(descripcion);
        perfil.setTelefonoContacto(telefonoContacto);
        perfiles.save(perfil);
        numerosYape.save(new YapeVendedor(vendedor.getId(), numero));
        return UsuarioRolResponse.de(vendedor);
    }
}
