package com.despreocupate.despreocupate.service;

import com.despreocupate.despreocupate.entity.Cita;
import com.despreocupate.despreocupate.entity.Profesional;
import com.despreocupate.despreocupate.entity.Usuario;
import com.despreocupate.despreocupate.repository.CitaRepository;
import com.despreocupate.despreocupate.repository.FotoUsuarioRepository;
import com.despreocupate.despreocupate.repository.ProfesionalRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

// Datos públicos para reservar: qué profesionales hay y qué horas tienen ocupadas.
// No devuelve nada privado (ni correo ni teléfono, ni quién tiene las citas).
@Service
public class CatalogoService {

    private final ProfesionalRepository profesionalRepository;
    private final CitaRepository citaRepository;
    private final ValoracionService valoracionService;
    private final FotoUsuarioRepository fotoUsuarioRepository;

    public CatalogoService(
            ProfesionalRepository profesionalRepository,
            CitaRepository citaRepository,
            ValoracionService valoracionService,
            FotoUsuarioRepository fotoUsuarioRepository
    ) {
        this.profesionalRepository = profesionalRepository;
        this.citaRepository = citaRepository;
        this.valoracionService = valoracionService;
        this.fotoUsuarioRepository = fotoUsuarioRepository;
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> listarProfesionales(String especialidad) {
        if (especialidad == null || especialidad.isBlank()) {
            throw new IllegalArgumentException("Indica la especialidad.");
        }
        List<Map<String, Object>> resultado = new ArrayList<>();
        for (Profesional profesional : profesionalRepository
                .findByVerificadoTrueAndEspecialidadIgnoreCaseOrderByIdProfesionalAsc(especialidad.trim())) {
            Usuario usuario = profesional.getUsuario();
            Map<String, Object> datos = new LinkedHashMap<>();
            datos.put("idProfesional", profesional.getIdProfesional());
            datos.put("nombre", usuario.getNombre() + " " + usuario.getApellidos());
            datos.put("especialidad", profesional.getEspecialidad());
            datos.put("descripcion", profesional.getDescripcion());
            datos.put("titulacion", profesional.getTitulacion());
            datos.put("anyosExperiencia", profesional.getAnyosExperiencia());
            datos.put("ciudad", profesional.getCiudad());
            datos.put("precioHora", profesional.getPrecioHora());
            Map<String, Object> notas = valoracionService.resumenDe(profesional.getIdProfesional());
            datos.put("notaMedia", notas.get("media"));
            datos.put("totalValoraciones", notas.get("total"));
            datos.put("idUsuario", usuario.getIdUsuario());
            datos.put("conFoto", fotoUsuarioRepository.existsById(usuario.getIdUsuario()));
            resultado.add(datos);
        }
        return resultado;
    }

    // Horas ya reservadas de un profesional en un día, en formato "10:00"
    @Transactional(readOnly = true)
    public List<String> horasOcupadas(Integer idProfesional, String fechaTexto) {
        LocalDate fecha;
        try {
            fecha = LocalDate.parse(fechaTexto);
        } catch (DateTimeParseException | NullPointerException e) {
            throw new IllegalArgumentException("La fecha no es válida.");
        }
        List<String> horas = new ArrayList<>();
        for (Cita cita : citaRepository.findByProfesionalIdProfesionalAndFechaAndEstadoNot(idProfesional, fecha, "cancelada")) {
            horas.add(cita.getHora().toString().substring(0, 5));
        }
        return horas;
    }
}
