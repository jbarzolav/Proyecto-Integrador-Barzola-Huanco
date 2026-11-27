package com.ejemplo.backenduserapi.repository;

import com.ejemplo.backenduserapi.entity.Usuario;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;
import com.ejemplo.backenduserapi.entity.Rol;

public interface UsuarioRepository extends JpaRepository<Usuario, Long> {

    /** HU 21 - busca la cuenta por correo sin distinguir mayúsculas. */
    Optional<Usuario> findByCorreoIgnoreCase(String correo);

    long countByRolAndActivoTrue(Rol rol);

    @Transactional
    @Modifying
    @Query("""
            update Usuario u set u.telefono = (
                select p.telefonoContacto from PerfilVendedor p where p.usuarioId = u.id
            )
            where (u.telefono is null or trim(u.telefono) = '')
              and exists (
                select p.id from PerfilVendedor p
                where p.usuarioId = u.id and trim(p.telefonoContacto) <> ''
              )
            """)
    int recuperarTelefonosComerciales();
}
