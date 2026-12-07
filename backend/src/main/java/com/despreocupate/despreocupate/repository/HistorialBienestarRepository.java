package com.despreocupate.despreocupate.repository;

import com.despreocupate.despreocupate.entity.HistorialBienestar;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface HistorialBienestarRepository extends JpaRepository<HistorialBienestar, Integer> {
    Optional<HistorialBienestar> findByPacienteIdPaciente(Integer idPaciente);
}