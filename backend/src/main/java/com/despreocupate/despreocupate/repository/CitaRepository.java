package com.despreocupate.despreocupate.repository;

import com.despreocupate.despreocupate.entity.Cita;
import org.springframework.data.jpa.repository.JpaRepository;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

public interface CitaRepository extends JpaRepository<Cita, Integer> {
    List<Cita> findByPacienteIdPacienteOrderByFechaAscHoraAsc(Integer idPaciente);
    Optional<Cita> findByIdCitaAndPacienteIdPaciente(Integer idCita, Integer idPaciente);
    List<Cita> findByProfesionalIdProfesionalOrderByFechaAscHoraAsc(Integer idProfesional);
    Optional<Cita> findByIdCitaAndProfesionalIdProfesional(Integer idCita, Integer idProfesional);

    // Para saber si un paciente es "de" un profesional (tiene o ha tenido alguna cita con él)
    boolean existsByPacienteIdPacienteAndProfesionalIdProfesional(Integer idPaciente, Integer idProfesional);

    // Para no reservar dos veces la misma hora con el mismo profesional (estado = "cancelada" para excluirlas)
    boolean existsByProfesionalIdProfesionalAndFechaAndHoraAndEstadoNot(
            Integer idProfesional, LocalDate fecha, LocalTime hora, String estado);

    // Citas que ya ocupan una hora concreta (para ver si es un pago a medias del mismo paciente)
    List<Cita> findByProfesionalIdProfesionalAndFechaAndHoraAndEstadoNot(
            Integer idProfesional, LocalDate fecha, LocalTime hora, String estado);

    // Citas de un profesional en un día (para saber qué horas están ocupadas)
    List<Cita> findByProfesionalIdProfesionalAndFechaAndEstadoNot(Integer idProfesional, LocalDate fecha, String estado);
}