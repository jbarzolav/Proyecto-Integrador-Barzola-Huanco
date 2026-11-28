package com.ejemplo.backenduserapi.service;

import com.ejemplo.backenduserapi.entity.AccionAuditoria;
import com.ejemplo.backenduserapi.entity.RegistroAuditoria;
import com.ejemplo.backenduserapi.entity.Usuario;
import com.ejemplo.backenduserapi.repository.RegistroAuditoriaRepository;
import java.time.Instant;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Registra solo eventos tipados y presenta DTOs, nunca entidades de persistencia. */
@Service
public class AuditService {
    private final RegistroAuditoriaRepository registros;

    public AuditService(RegistroAuditoriaRepository registros) {
        this.registros = registros;
    }

    @Transactional
    public void registrar(Usuario usuario, AccionAuditoria accion) {
        registrar(usuario, accion, null);
    }

    @Transactional
    public void registrar(Usuario usuario, AccionAuditoria accion, Long usuarioAfectadoId) {
        registrar(usuario, accion, usuarioAfectadoId, null, null);
    }

    @Transactional
    public void registrar(Usuario usuario, AccionAuditoria accion, Long usuarioAfectadoId,
            String valorAnterior, String valorNuevo) {
        if (usuario == null || usuario.getCorreo() == null || accion == null) {
            throw new IllegalArgumentException("La acción de auditoría requiere identidad y tipo válidos.");
        }
        registros.save(new RegistroAuditoria(accion, usuario.getCorreo(), Instant.now(),
                usuarioAfectadoId, valorAnterior, valorNuevo));
    }

    @Transactional
    public void registrar(String correoActor, AccionAuditoria accion, Long usuarioAfectadoId) {
        registrar(correoActor, accion, usuarioAfectadoId, null, null);
    }

    @Transactional
    public void registrar(String correoActor, AccionAuditoria accion, Long usuarioAfectadoId,
            String valorAnterior, String valorNuevo) {
        if (correoActor == null || correoActor.isBlank() || accion == null) {
            throw new IllegalArgumentException("La acción de auditoría requiere identidad y tipo válidos.");
        }
        registros.save(new RegistroAuditoria(accion, correoActor, Instant.now(),
                usuarioAfectadoId, valorAnterior, valorNuevo));
    }

}
