package com.ejemplo.backenduserapi.repository;

import com.ejemplo.backenduserapi.entity.PerfilVendedor;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface PerfilVendedorRepository extends JpaRepository<PerfilVendedor, Long> {

    /** HU 29 - Un vendedor tiene a lo sumo un perfil (FK única). */
    Optional<PerfilVendedor> findByUsuarioId(Long usuarioId);

    @Modifying
    @Query("update PerfilVendedor p set p.telefonoContacto = '' where p.usuarioId = :usuarioId")
    void limpiarTelefonoAnterior(@Param("usuarioId") Long usuarioId);
}
