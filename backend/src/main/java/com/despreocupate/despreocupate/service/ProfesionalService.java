package com.despreocupate.despreocupate.service;

import com.despreocupate.despreocupate.entity.Cita;
import com.despreocupate.despreocupate.entity.HistorialBienestar;
import com.despreocupate.despreocupate.entity.Paciente;
import com.despreocupate.despreocupate.entity.Profesional;
import com.despreocupate.despreocupate.entity.Usuario;
import com.despreocupate.despreocupate.repository.CitaRepository;
import com.despreocupate.despreocupate.repository.FotoUsuarioRepository;
import com.despreocupate.despreocupate.repository.HistorialBienestarRepository;
import com.despreocupate.despreocupate.repository.PacienteRepository;
import com.despreocupate.despreocupate.repository.ProfesionalRepository;
import com.despreocupate.despreocupate.repository.UsuarioRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
public class ProfesionalService {

    private final AuthService authService;
    private final UsuarioRepository usuarioRepository;
    private final ProfesionalRepository profesionalRepository;
    private final PacienteRepository pacienteRepository;
    private final CitaRepository citaRepository;
    private final HistorialBienestarRepository historialRepository;
    private final FotoUsuarioRepository fotoUsuarioRepository;

    public ProfesionalService(
            AuthService authService,
            UsuarioRepository usuarioRepository,
            ProfesionalRepository profesionalRepository,
            PacienteRepository pacienteRepository,
            CitaRepository citaRepository,
            HistorialBienestarRepository historialRepository,
            FotoUsuarioRepository fotoUsuarioRepository
    ) {
        this.authService = authService;
        this.usuarioRepository = usuarioRepository;
        this.profesionalRepository = profesionalRepository;
        this.pacienteRepository = pacienteRepository;
        this.citaRepository = citaRepository;
        this.historialRepository = historialRepository;
        this.fotoUsuarioRepository = fotoUsuarioRepository;
    }

    @Transactional(readOnly = true)
    public Map<String, Object> obtenerPerfil(String token) {
        Profesional profesional = obtenerProfesionalAutenticado(token);
        return mapearPerfil(profesional);
    }

    @Transactional
    public Map<String, Object> actualizarPerfil(
            String token,
            String nombre,
            String apellidos,
            String telefono,
            String especialidad
    ) {
        Profesional profesional = obtenerProfesionalAutenticado(token);
        Usuario usuario = profesional.getUsuario();

        if (nombre != null && !nombre.isBlank()) {
            usuario.setNombre(nombre.trim());
        }
        if (apellidos != null && !apellidos.isBlank()) {
            usuario.setApellidos(apellidos.trim());
        }
        if (telefono != null) {
            usuario.setTelefono(telefono.trim());
        }
        usuarioRepository.save(usuario);

        if (especialidad != null && !especialidad.isBlank()) {
            profesional.setEspecialidad(especialidad.trim());
        }

        profesionalRepository.save(profesional);
        return mapearPerfil(profesional);
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    @Transactional(readOnly = true)
    public List listarAgenda(String token) {
        Profesional profesional = obtenerProfesionalAutenticado(token);
        var citas = citaRepository.findByProfesionalIdProfesionalOrderByFechaAscHoraAsc(profesional.getIdProfesional());
        var resultado = new ArrayList();
        for (var cita : citas) {
            resultado.add(mapearCita(cita));
        }
        return resultado;
    }

    @Transactional
    public Map<String, Object> actualizarEstadoCita(String token, Integer idCita, String estado) {
        Profesional profesional = obtenerProfesionalAutenticado(token);
        Cita cita = citaRepository.findByIdCitaAndProfesionalIdProfesional(idCita, profesional.getIdProfesional())
                .orElseThrow(() -> new IllegalArgumentException("Cita no encontrada en la agenda de este profesional."));

        if (estado == null || estado.isBlank()) {
            throw new IllegalArgumentException("Debes indicar un estado.");
        }

        String estadoNormalizado = estado.trim().toLowerCase();
        if (!estadoNormalizado.equals("pendiente")
                && !estadoNormalizado.equals("confirmada")
                && !estadoNormalizado.equals("cancelada")
                && !estadoNormalizado.equals("finalizada")) {
            throw new IllegalArgumentException("Estado no válido. Usa: pendiente, confirmada, cancelada o finalizada.");
        }

        cita.setEstado(estadoNormalizado);
        return mapearCita(citaRepository.save(cita));
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    @Transactional(readOnly = true)
    public List listarPacientes(String token) {
        Profesional profesional = obtenerProfesionalAutenticado(token);
        var citas = citaRepository.findByProfesionalIdProfesionalOrderByFechaAscHoraAsc(profesional.getIdProfesional());

        Set idsVistos = new HashSet();
        var resultado = new ArrayList();
        for (var cita : citas) {
            Paciente p = cita.getPaciente();
            if (p != null && idsVistos.add(p.getIdPaciente())) {
                resultado.add(mapearResumenPaciente(p));
            }
        }
        return resultado;
    }

    @Transactional(readOnly = true)
    public Map<String, Object> obtenerHistorialPaciente(String token, Integer idPaciente) {
        Profesional profesional = obtenerProfesionalAutenticado(token);
        Paciente paciente = pacienteRepository.findById(idPaciente)
                .orElseThrow(() -> new IllegalArgumentException("Paciente no encontrado."));
        comprobarQueEsSuPaciente(profesional, paciente);

        HistorialBienestar historial = historialRepository.findByPacienteIdPaciente(paciente.getIdPaciente())
                .orElse(null);

        if (historial == null) {
            Map<String, Object> vacio = new LinkedHashMap<>();
            vacio.put("idHistorial", null);
            vacio.put("idPaciente", paciente.getIdPaciente());
            vacio.put("antecedentes", null);
            vacio.put("objetivos", paciente.getObjetivosBienestar());
            vacio.put("observacionesGenerales", null);
            vacio.put("fechaActualizacion", null);
            return vacio;
        }
        return mapearHistorial(historial);
    }

    @Transactional
    public Map<String, Object> guardarHistorialPaciente(
            String token,
            Integer idPaciente,
            String antecedentes,
            String objetivos,
            String observacionesGenerales
    ) {
        Profesional profesional = obtenerProfesionalAutenticado(token);
        Paciente paciente = pacienteRepository.findById(idPaciente)
                .orElseThrow(() -> new IllegalArgumentException("Paciente no encontrado."));
        comprobarQueEsSuPaciente(profesional, paciente);

        HistorialBienestar historial = historialRepository.findByPacienteIdPaciente(paciente.getIdPaciente())
                .orElseGet(() -> {
                    HistorialBienestar nuevo = new HistorialBienestar();
                    nuevo.setPaciente(paciente);
                    return nuevo;
                });

        if (antecedentes != null) {
            historial.setAntecedentes(antecedentes.trim());
        }
        if (objetivos != null) {
            historial.setObjetivos(objetivos.trim());
        }
        if (observacionesGenerales != null) {
            historial.setObservacionesGenerales(observacionesGenerales.trim());
        }

        return mapearHistorial(historialRepository.save(historial));
    }

    // Un profesional solo puede ver y completar el historial de los pacientes que tienen
    // (o han tenido) alguna cita con él. Así nadie puede abrir otro historial cambiando el id en la URL.
    private void comprobarQueEsSuPaciente(Profesional profesional, Paciente paciente) {
        boolean tieneCita = citaRepository.existsByPacienteIdPacienteAndProfesionalIdProfesional(
                paciente.getIdPaciente(), profesional.getIdProfesional());
        if (!tieneCita) {
            throw new IllegalArgumentException("No tienes acceso al historial de este paciente.");
        }
    }

    private Profesional obtenerProfesionalAutenticado(String token) {
        Usuario usuario = authService.validarSesion(token);
        if (!"profesional".equalsIgnoreCase(usuario.getRol())) {
            throw new IllegalArgumentException("El usuario autenticado no tiene rol de profesional.");
        }
        return profesionalRepository.findByUsuarioIdUsuario(usuario.getIdUsuario())
                .orElseThrow(() -> new IllegalArgumentException("Ficha de profesional no encontrada."));
    }

    private Map<String, Object> mapearPerfil(Profesional profesional) {
        Usuario usuario = profesional.getUsuario();
        Map<String, Object> datos = new LinkedHashMap<>();
        datos.put("idProfesional", profesional.getIdProfesional());
        datos.put("idUsuario", usuario.getIdUsuario());
        datos.put("nombre", usuario.getNombre());
        datos.put("apellidos", usuario.getApellidos());
        datos.put("email", usuario.getEmail());
        datos.put("telefono", usuario.getTelefono());
        datos.put("rol", usuario.getRol());
        datos.put("especialidad", profesional.getEspecialidad());
        datos.put("numeroColegiado", profesional.getNumeroColegiado());
        datos.put("ciudad", profesional.getCiudad());
        return datos;
    }

    private Map<String, Object> mapearCita(Cita cita) {
        Usuario pacUsuario = cita.getPaciente().getUsuario();
        Map<String, Object> datos = new LinkedHashMap<>();
        datos.put("idCita", cita.getIdCita());
        datos.put("idPaciente", cita.getPaciente().getIdPaciente());
        datos.put("pacienteNombre", pacUsuario.getNombre() + " " + pacUsuario.getApellidos());
        datos.put("fecha", cita.getFecha());
        datos.put("hora", cita.getHora());
        datos.put("tipo", cita.getTipo());
        datos.put("estado", cita.getEstado());
        datos.put("observaciones", cita.getObservaciones());
        return datos;
    }

    private Map<String, Object> mapearResumenPaciente(Paciente paciente) {
        Usuario usuario = paciente.getUsuario();
        Map<String, Object> datos = new LinkedHashMap<>();
        datos.put("idPaciente", paciente.getIdPaciente());
        datos.put("idUsuario", usuario.getIdUsuario());
        datos.put("conFoto", fotoUsuarioRepository.existsById(usuario.getIdUsuario()));
        datos.put("nombre", usuario.getNombre());
        datos.put("apellidos", usuario.getApellidos());
        datos.put("email", usuario.getEmail());
        datos.put("telefono", usuario.getTelefono());
        datos.put("objetivosBienestar", paciente.getObjetivosBienestar());
        datos.put("codigoPostal", paciente.getCodigoPostal());
        return datos;
    }

    private Map<String, Object> mapearHistorial(HistorialBienestar historial) {
        Map<String, Object> datos = new LinkedHashMap<>();
        datos.put("idHistorial", historial.getIdHistorial());
        datos.put("idPaciente", historial.getPaciente().getIdPaciente());
        datos.put("antecedentes", historial.getAntecedentes());
        datos.put("objetivos", historial.getObjetivos());
        datos.put("observacionesGenerales", historial.getObservacionesGenerales());
        datos.put("fechaActualizacion", historial.getFechaActualizacion());
        return datos;
    }
}