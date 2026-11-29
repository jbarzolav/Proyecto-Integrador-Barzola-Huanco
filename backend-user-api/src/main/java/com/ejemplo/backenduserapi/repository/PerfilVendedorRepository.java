package com.ejemplo.backenduserapi.repository;

import com.ejemplo.backenduserapi.entity.PerfilVendedor;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.Collection;
import java.util.List;

public interface PerfilVendedorRepository extends JpaRepository<PerfilVendedor, Long> {

    /** HU 29 - Un vendedor tiene a lo sumo un perfil (FK única). */
    Optional<PerfilVendedor> findByUsuarioId(Long usuarioId);

    List<PerfilVendedor> findByUsuarioIdIn(Collection<Long> usuarioIds);

    @Modifying
    @Query("update PerfilVendedor p set p.telefonoContacto = '' where p.usuarioId = :usuarioId")
    void limpiarTelefonoAnterior(@Param("usuarioId") Long usuarioId);
}
