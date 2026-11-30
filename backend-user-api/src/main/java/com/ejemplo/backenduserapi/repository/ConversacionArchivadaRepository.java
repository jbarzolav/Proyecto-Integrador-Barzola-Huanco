package com.ejemplo.backenduserapi.repository;

import com.ejemplo.backenduserapi.entity.ConversacionArchivada;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface ConversacionArchivadaRepository extends JpaRepository<ConversacionArchivada, Long> {
    List<ConversacionArchivada> findByUsuarioId(Long usuarioId);
    List<ConversacionArchivada> findByConversacion_Id(Long conversacionId);
    Optional<ConversacionArchivada> findByUsuarioIdAndConversacion_Id(Long usuarioId, Long conversacionId);
}
