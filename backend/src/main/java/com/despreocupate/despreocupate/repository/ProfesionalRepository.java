package com.despreocupate.despreocupate.repository;

import com.despreocupate.despreocupate.entity.Profesional;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface ProfesionalRepository extends JpaRepository<Profesional, Integer> {
    Optional<Profesional> findByUsuarioIdUsuario(Integer idUsuario);
}