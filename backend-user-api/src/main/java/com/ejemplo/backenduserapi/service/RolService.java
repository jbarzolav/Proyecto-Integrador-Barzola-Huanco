package com.ejemplo.backenduserapi.service;
import com.ejemplo.backenduserapi.dto.UsuarioRolResponse;
import com.ejemplo.backenduserapi.entity.Rol;
import com.ejemplo.backenduserapi.entity.AccionAuditoria;
import com.ejemplo.backenduserapi.entity.Usuario;
import com.ejemplo.backenduserapi.exception.AutorizacionException;
import com.ejemplo.backenduserapi.repository.SesionRepository;
import com.ejemplo.backenduserapi.repository.UsuarioRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
/** HU 23 - Administración de roles separada del almacenamiento de usuarios. */
@Service
public class RolService {
    private final UsuarioRepository usuarios;
    private final AutorizacionService autorizacion;
    private final AuditService auditoria;
    private final TokenService tokens;

    @Autowired
    public RolService(UsuarioRepository usuarios, AutorizacionService autorizacion,
            AuditService auditoria, TokenService tokens) {
        this.usuarios = usuarios;
        this.autorizacion = autorizacion;
        this.auditoria = auditoria;
        this.tokens = tokens;
    }

    /** Constructor de compatibilidad para servicios de prueba. */
    public RolService(UsuarioRepository usuarios, AutorizacionService autorizacion, AuditService auditoria) {
        this(usuarios, autorizacion, auditoria, new TokenService(new SesionRepository()));
    }

    @Transactional
    public UsuarioRolResponse asignar(Usuario administrador, Long id, String nombreRol) {
        autorizacion.exigirPermiso(administrador, "ASIGNAR_ROLES");
        Rol rol;
        try { rol = Rol.valueOf(nombreRol); }
        catch (IllegalArgumentException ex) { throw new AutorizacionException(HttpStatus.BAD_REQUEST, "El rol debe ser CLIENTE o VENDEDOR."); }
        if (rol == Rol.ADMINISTRADOR)
            throw new AutorizacionException(HttpStatus.BAD_REQUEST,
                    "El rol ADMINISTRADOR se crea mediante la configuración inicial y no se asigna desde el cambio de rol.");
        Usuario usuario = usuarios.findById(id).orElseThrow(() -> new AutorizacionException(HttpStatus.NOT_FOUND, "Usuario no encontrado."));
        if (usuario.getRol() == Rol.ADMINISTRADOR)
            throw new AutorizacionException(HttpStatus.CONFLICT,
                    "Las cuentas administradoras se gestionan fuera del cambio de rol.");
        if (!usuario.isActivo())
            throw new AutorizacionException(HttpStatus.CONFLICT, "No se puede cambiar el rol de una cuenta desactivada.");
        String rolAnterior = usuario.getRol().name();
        usuario.setRol(rol);
        UsuarioRolResponse respuesta = UsuarioRolResponse.de(usuarios.save(usuario));
        auditoria.registrar(administrador, AccionAuditoria.CAMBIO_ROL, usuario.getId(),
                rolAnterior, rol.name());
        return respuesta;
    }

    /** Cambio de rol solicitado por Django tras validar una sesión superusuario. */
    @Transactional
    public UsuarioRolResponse asignarDesdePanel(String correoAdministrador, Long id, String nombreRol) {
        validarActorPanel(correoAdministrador);
        Rol rol;
        try { rol = Rol.valueOf(nombreRol); }
        catch (IllegalArgumentException ex) {
            throw new AutorizacionException(HttpStatus.BAD_REQUEST, "El rol debe ser CLIENTE o VENDEDOR.");
        }
        if (rol == Rol.ADMINISTRADOR)
            throw new AutorizacionException(HttpStatus.BAD_REQUEST,
                    "El rol ADMINISTRADOR se crea mediante la configuración inicial.");
        Usuario usuario = usuarios.findById(id).orElseThrow(
                () -> new AutorizacionException(HttpStatus.NOT_FOUND, "Usuario no encontrado."));
        if (usuario.getRol() == Rol.ADMINISTRADOR)
            throw new AutorizacionException(HttpStatus.CONFLICT,
                    "Las cuentas administradoras no se pueden modificar desde el cambio de rol.");
        if (!usuario.isActivo())
            throw new AutorizacionException(HttpStatus.CONFLICT,
                    "No se puede cambiar el rol de una cuenta desactivada.");
        String anterior = usuario.getRol().name();
        usuario.setRol(rol);
        UsuarioRolResponse respuesta = UsuarioRolResponse.de(usuarios.save(usuario));
        auditoria.registrar(correoAdministrador, AccionAuditoria.CAMBIO_ROL,
                usuario.getId(), anterior, rol.name());
        return respuesta;
    }

    @Transactional
    public Usuario desactivar(Usuario administrador, Long id) {
        autorizacion.exigirPermiso(administrador, "ASIGNAR_ROLES");
        return desactivarComo(administrador.getCorreo(), administrador.getId(), id);
    }

    /** Operación solicitada por Django tras validar una sesión superusuario. */
    @Transactional
    public Usuario desactivarDesdePanel(String correoAdministrador, Long id) {
        validarActorPanel(correoAdministrador);
        return desactivarComo(correoAdministrador, null, id);
    }

    private Usuario desactivarComo(String correoAdministrador, Long administradorId, Long id) {
        Usuario usuario = usuarios.findById(id)
                .orElseThrow(() -> new AutorizacionException(HttpStatus.NOT_FOUND, "Usuario no encontrado."));
        if (!usuario.isActivo())
            throw new AutorizacionException(HttpStatus.CONFLICT, "La cuenta ya está desactivada.");
        if ((administradorId != null && usuario.getId().equals(administradorId))
                || usuario.getCorreo().equalsIgnoreCase(correoAdministrador))
            throw new AutorizacionException(HttpStatus.CONFLICT, "No puedes desactivar tu propia cuenta.");
        if (usuario.getRol() == Rol.ADMINISTRADOR)
            exigirOtroAdministradorActivo(usuario);

        usuario.setActivo(false);
        Usuario guardado = usuarios.save(usuario);
        tokens.invalidarSesionesUsuario(usuario.getId());
        auditoria.registrar(correoAdministrador, AccionAuditoria.DESACTIVAR_CUENTA,
                usuario.getId(), "ACTIVA", "INACTIVA");
        return guardado;
    }

    @Transactional
    public Usuario reactivar(Usuario administrador, Long id) {
        autorizacion.exigirPermiso(administrador, "ASIGNAR_ROLES");
        return reactivarComo(administrador.getCorreo(), id);
    }

    /** Operación solicitada por Django tras validar una sesión superusuario. */
    @Transactional
    public Usuario reactivarDesdePanel(String correoAdministrador, Long id) {
        validarActorPanel(correoAdministrador);
        return reactivarComo(correoAdministrador, id);
    }

    private Usuario reactivarComo(String correoAdministrador, Long id) {
        Usuario usuario = usuarios.findById(id)
                .orElseThrow(() -> new AutorizacionException(HttpStatus.NOT_FOUND, "Usuario no encontrado."));
        if (usuario.isActivo())
            throw new AutorizacionException(HttpStatus.CONFLICT, "La cuenta ya está activa.");

        usuario.setActivo(true);
        Usuario guardado = usuarios.save(usuario);
        auditoria.registrar(correoAdministrador, AccionAuditoria.REACTIVAR_CUENTA,
                usuario.getId(), "INACTIVA", "ACTIVA");
        return guardado;
    }

    private void validarActorPanel(String correoAdministrador) {
        if (correoAdministrador == null || correoAdministrador.isBlank()) {
            throw new AutorizacionException(HttpStatus.BAD_REQUEST,
                    "La sesión del administrador de Django no incluye un correo válido.");
        }
    }

    private void exigirOtroAdministradorActivo(Usuario usuario) {
        if (usuarios.countByRolAndActivoTrue(Rol.ADMINISTRADOR) <= 1) {
            throw new AutorizacionException(HttpStatus.CONFLICT,
                    "No se puede desactivar o quitar el rol del último administrador activo.");
        }
    }
}
