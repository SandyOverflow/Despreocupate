package com.despreocupate.despreocupate.service;

import com.despreocupate.despreocupate.entity.Cita;
import com.despreocupate.despreocupate.entity.Paciente;
import com.despreocupate.despreocupate.entity.Profesional;
import com.despreocupate.despreocupate.entity.Usuario;
import com.despreocupate.despreocupate.entity.Valoracion;
import com.despreocupate.despreocupate.repository.CitaRepository;
import com.despreocupate.despreocupate.repository.PacienteRepository;
import com.despreocupate.despreocupate.repository.ProfesionalRepository;
import com.despreocupate.despreocupate.repository.ValoracionRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Valoraciones de los profesionales.
 *
 * Un paciente solo puede valorar a un profesional con el que ya ha tenido una sesión
 * (una cita confirmada de hoy o de un día anterior). Cada paciente deja como mucho una
 * valoración por profesional: si vuelve a valorar, se actualiza la que tenía.
 */
@Service
public class ValoracionService {

    private static final int LONGITUD_MAXIMA = 1000;

    private final AuthService authService;
    private final PacienteRepository pacienteRepository;
    private final ProfesionalRepository profesionalRepository;
    private final CitaRepository citaRepository;
    private final ValoracionRepository valoracionRepository;

    public ValoracionService(
            AuthService authService,
            PacienteRepository pacienteRepository,
            ProfesionalRepository profesionalRepository,
            CitaRepository citaRepository,
            ValoracionRepository valoracionRepository
    ) {
        this.authService = authService;
        this.pacienteRepository = pacienteRepository;
        this.profesionalRepository = profesionalRepository;
        this.citaRepository = citaRepository;
        this.valoracionRepository = valoracionRepository;
    }

    // ---------- Paciente ----------

    // Para la pantalla de detalle de la cita: si puede valorar y la valoración que ya dejó
    @Transactional(readOnly = true)
    public Map<String, Object> consultarMiValoracion(String token, Integer idProfesional) {
        Paciente paciente = obtenerPaciente(token);
        Profesional profesional = buscarProfesional(idProfesional);

        Map<String, Object> datos = new LinkedHashMap<>();
        datos.put("puedeValorar", haTenidoSesion(paciente, profesional));
        datos.put("valoracion", valoracionRepository
                .findFirstByPacienteIdPacienteAndProfesionalIdProfesional(paciente.getIdPaciente(), profesional.getIdProfesional())
                .map(this::mapear)
                .orElse(null));
        return datos;
    }

    @Transactional
    public Map<String, Object> valorar(String token, Integer idProfesional, Integer puntuacion, String comentario) {
        Paciente paciente = obtenerPaciente(token);
        Profesional profesional = buscarProfesional(idProfesional);

        if (puntuacion == null || puntuacion < 1 || puntuacion > 5) {
            throw new IllegalArgumentException("La puntuación tiene que ser de 1 a 5 estrellas.");
        }
        String texto = comentario == null ? "" : comentario.trim();
        if (texto.length() > LONGITUD_MAXIMA) {
            throw new IllegalArgumentException("El comentario es demasiado largo (máximo " + LONGITUD_MAXIMA + " caracteres).");
        }
        if (!haTenidoSesion(paciente, profesional)) {
            throw new IllegalArgumentException("Solo puedes valorar a un profesional después de tener una sesión con él.");
        }

        Valoracion valoracion = valoracionRepository
                .findFirstByPacienteIdPacienteAndProfesionalIdProfesional(paciente.getIdPaciente(), profesional.getIdProfesional())
                .orElseGet(Valoracion::new);
        valoracion.setPaciente(paciente);
        valoracion.setProfesional(profesional);
        valoracion.setPuntuacion(puntuacion);
        valoracion.setComentario(texto.isEmpty() ? null : texto);
        valoracion.setFecha(LocalDate.now());
        valoracionRepository.save(valoracion);
        return mapear(valoracion);
    }

    // ---------- Profesional ----------

    // Pantalla "Mis valoraciones" y la nota del perfil
    @Transactional(readOnly = true)
    public Map<String, Object> listarRecibidas(String token) {
        Usuario usuario = authService.validarSesion(token);
        if (!"profesional".equalsIgnoreCase(usuario.getRol())) {
            throw new IllegalArgumentException("El usuario autenticado no tiene rol de profesional.");
        }
        Profesional profesional = profesionalRepository.findByUsuarioIdUsuario(usuario.getIdUsuario())
                .orElseThrow(() -> new IllegalArgumentException("Ficha de profesional no encontrada."));

        List<Valoracion> lista = valoracionRepository
                .findByProfesionalIdProfesionalOrderByFechaDescIdValoracionDesc(profesional.getIdProfesional());
        List<Map<String, Object>> valoraciones = new ArrayList<>();
        for (Valoracion v : lista) {
            valoraciones.add(mapear(v));
        }

        Map<String, Object> datos = new LinkedHashMap<>(resumen(lista));
        datos.put("valoraciones", valoraciones);
        return datos;
    }

    // ---------- Para otros servicios ----------

    // Nota media (con un decimal) y número de valoraciones de un profesional
    @Transactional(readOnly = true)
    public Map<String, Object> resumenDe(Integer idProfesional) {
        return resumen(valoracionRepository.findByProfesionalIdProfesionalOrderByFechaDescIdValoracionDesc(idProfesional));
    }

    private Map<String, Object> resumen(List<Valoracion> lista) {
        Map<String, Object> datos = new LinkedHashMap<>();
        datos.put("total", lista.size());
        if (lista.isEmpty()) {
            datos.put("media", null);
            return datos;
        }
        int suma = 0;
        for (Valoracion v : lista) {
            suma += v.getPuntuacion();
        }
        datos.put("media", BigDecimal.valueOf(suma)
                .divide(BigDecimal.valueOf(lista.size()), 1, RoundingMode.HALF_UP));
        return datos;
    }

    // ---------- Auxiliares ----------

    // Tiene al menos una cita confirmada con el profesional que ya ha llegado (hoy o antes)
    private boolean haTenidoSesion(Paciente paciente, Profesional profesional) {
        LocalDate hoy = LocalDate.now();
        for (Cita cita : citaRepository.findByPacienteIdPacienteOrderByFechaAscHoraAsc(paciente.getIdPaciente())) {
            if (cita.getProfesional().getIdProfesional().equals(profesional.getIdProfesional())
                    && "confirmada".equals(cita.getEstado())
                    && !cita.getFecha().isAfter(hoy)) {
                return true;
            }
        }
        return false;
    }

    private Map<String, Object> mapear(Valoracion v) {
        Usuario usuarioPaciente = v.getPaciente().getUsuario();
        Map<String, Object> datos = new LinkedHashMap<>();
        datos.put("idValoracion", v.getIdValoracion());
        datos.put("paciente", usuarioPaciente.getNombre() + " " + usuarioPaciente.getApellidos());
        datos.put("puntuacion", v.getPuntuacion());
        datos.put("comentario", v.getComentario());
        datos.put("fecha", v.getFecha());
        return datos;
    }

    private Profesional buscarProfesional(Integer idProfesional) {
        if (idProfesional == null) {
            throw new IllegalArgumentException("Falta el profesional.");
        }
        return profesionalRepository.findById(idProfesional)
                .orElseThrow(() -> new IllegalArgumentException("Profesional no encontrado."));
    }

    private Paciente obtenerPaciente(String token) {
        Usuario usuario = authService.validarSesion(token);
        if (!"paciente".equalsIgnoreCase(usuario.getRol())) {
            throw new IllegalArgumentException("El usuario autenticado no tiene rol de paciente.");
        }
        return pacienteRepository.findByUsuarioIdUsuario(usuario.getIdUsuario())
                .orElseThrow(() -> new IllegalArgumentException("Ficha de paciente no encontrada."));
    }
}
