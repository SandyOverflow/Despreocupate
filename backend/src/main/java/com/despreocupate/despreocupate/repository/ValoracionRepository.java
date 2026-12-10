package com.despreocupate.despreocupate.repository;

import com.despreocupate.despreocupate.entity.Valoracion;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ValoracionRepository extends JpaRepository<Valoracion, Integer> {

    List<Valoracion> findByProfesionalIdProfesionalOrderByFechaDescIdValoracionDesc(Integer idProfesional);

    Optional<Valoracion> findFirstByPacienteIdPacienteAndProfesionalIdProfesional(Integer idPaciente, Integer idProfesional);
}
