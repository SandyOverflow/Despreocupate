package com.despreocupate.despreocupate.repository;

import com.despreocupate.despreocupate.entity.Sesion;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface SesionRepository extends JpaRepository<Sesion, Integer> {
    Optional<Sesion> findByToken(String token);
    void deleteByToken(String token);

    // Cierra todas las sesiones de un usuario (por ejemplo, al cancelar su cuenta)
    void deleteByUsuarioIdUsuario(Integer idUsuario);
}