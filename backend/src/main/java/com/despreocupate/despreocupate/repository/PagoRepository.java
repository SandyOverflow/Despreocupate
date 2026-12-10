package com.despreocupate.despreocupate.repository;

import com.despreocupate.despreocupate.entity.Pago;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface PagoRepository extends JpaRepository<Pago, Integer> {

    // Un pago solo lo puede ver o confirmar el paciente que lo hizo
    Optional<Pago> findByIdPagoAndPacienteIdPaciente(Integer idPago, Integer idPaciente);

    // El pago de una cita
    Optional<Pago> findFirstByCitaIdCita(Integer idCita);

    // Pagos de un paciente y cobros de un profesional (pantalla Mi perfil)
    List<Pago> findByPacienteIdPacienteOrderByIdPagoDesc(Integer idPaciente);
    List<Pago> findByProfesionalIdProfesionalOrderByIdPagoDesc(Integer idProfesional);
}
