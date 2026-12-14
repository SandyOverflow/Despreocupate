package com.despreocupate.despreocupate.repository;

import com.despreocupate.despreocupate.entity.Mensaje;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface MensajeRepository extends JpaRepository<Mensaje, Integer> {

    // Bandeja de mensajes
    List<Mensaje> findByPacienteIdPacienteOrderByFechaEnvioDesc(Integer idPaciente);
    List<Mensaje> findByProfesionalIdProfesionalOrderByFechaEnvioDesc(Integer idProfesional);

    // Conversación, de más antiguo a más nuevo
    List<Mensaje> findByPacienteIdPacienteAndProfesionalIdProfesionalOrderByFechaEnvioAscIdMensajeAsc(
            Integer idPaciente, Integer idProfesional);

    // Sin leer (los que escribió el otro)
    long countByPacienteIdPacienteAndEmisorAndLeidoFalse(Integer idPaciente, String emisor);
    long countByProfesionalIdProfesionalAndEmisorAndLeidoFalse(Integer idProfesional, String emisor);

    boolean existsByPacienteIdPacienteAndProfesionalIdProfesional(Integer idPaciente, Integer idProfesional);
}
