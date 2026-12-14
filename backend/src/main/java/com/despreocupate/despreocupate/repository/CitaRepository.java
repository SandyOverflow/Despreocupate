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

    // Si el paciente ha tenido alguna cita con el profesional
    boolean existsByPacienteIdPacienteAndProfesionalIdProfesional(Integer idPaciente, Integer idProfesional);

    // Hora ya reservada (estado = "cancelada" para no contarlas)
    boolean existsByProfesionalIdProfesionalAndFechaAndHoraAndEstadoNot(
            Integer idProfesional, LocalDate fecha, LocalTime hora, String estado);

    // Para ver si es un pago a medias del mismo paciente
    List<Cita> findByProfesionalIdProfesionalAndFechaAndHoraAndEstadoNot(
            Integer idProfesional, LocalDate fecha, LocalTime hora, String estado);

    // Horas ocupadas de un día
    List<Cita> findByProfesionalIdProfesionalAndFechaAndEstadoNot(Integer idProfesional, LocalDate fecha, String estado);
}