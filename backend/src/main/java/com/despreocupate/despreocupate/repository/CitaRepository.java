package com.despreocupate.despreocupate.repository;

import com.despreocupate.despreocupate.entity.Cita;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface CitaRepository extends JpaRepository<Cita, Integer> {
    List<Cita> findByPacienteIdPacienteOrderByFechaAscHoraAsc(Integer idPaciente);
    Optional<Cita> findByIdCitaAndPacienteIdPaciente(Integer idCita, Integer idPaciente);
    List<Cita> findByProfesionalIdProfesionalOrderByFechaAscHoraAsc(Integer idProfesional);
    Optional<Cita> findByIdCitaAndProfesionalIdProfesional(Integer idCita, Integer idProfesional);

    // Para saber si un paciente es "de" un profesional (tiene o ha tenido alguna cita con él)
    boolean existsByPacienteIdPacienteAndProfesionalIdProfesional(Integer idPaciente, Integer idProfesional);
}