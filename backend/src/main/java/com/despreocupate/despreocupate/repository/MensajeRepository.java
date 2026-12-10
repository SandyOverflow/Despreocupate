package com.despreocupate.despreocupate.repository;

import com.despreocupate.despreocupate.entity.Mensaje;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface MensajeRepository extends JpaRepository<Mensaje, Integer> {

    // Todos los mensajes de un paciente o de un profesional (para montar la bandeja)
    List<Mensaje> findByPacienteIdPacienteOrderByFechaEnvioDesc(Integer idPaciente);
    List<Mensaje> findByProfesionalIdProfesionalOrderByFechaEnvioDesc(Integer idProfesional);

    // La conversación entre un paciente y un profesional, de más antiguo a más nuevo
    List<Mensaje> findByPacienteIdPacienteAndProfesionalIdProfesionalOrderByFechaEnvioAscIdMensajeAsc(
            Integer idPaciente, Integer idProfesional);

    // Mensajes sin leer que ha recibido cada uno (los que escribió el otro)
    long countByPacienteIdPacienteAndEmisorAndLeidoFalse(Integer idPaciente, String emisor);
    long countByProfesionalIdProfesionalAndEmisorAndLeidoFalse(Integer idProfesional, String emisor);

    boolean existsByPacienteIdPacienteAndProfesionalIdProfesional(Integer idPaciente, Integer idProfesional);
}
