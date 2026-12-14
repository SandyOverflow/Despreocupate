package com.despreocupate.despreocupate.repository;

import com.despreocupate.despreocupate.entity.Pago;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface PagoRepository extends JpaRepository<Pago, Integer> {

    // Solo el paciente que hizo el pago
    Optional<Pago> findByIdPagoAndPacienteIdPaciente(Integer idPago, Integer idPaciente);

    Optional<Pago> findFirstByCitaIdCita(Integer idCita);

    // Pagos y cobros de Mi perfil
    List<Pago> findByPacienteIdPacienteOrderByIdPagoDesc(Integer idPaciente);
    List<Pago> findByProfesionalIdProfesionalOrderByIdPagoDesc(Integer idProfesional);
}
