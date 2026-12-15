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

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

@Service
public class ProfesionalService {

    // Las mismas que el desplegable del registro
    static final List<String> ESPECIALIDADES = List.of("Psicología", "Fisioterapia", "Nutrición", "Entrenamiento");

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
            String email,
            String telefono,
            String ciudad
    ) {
        Profesional profesional = obtenerProfesionalAutenticado(token);
        Usuario usuario = profesional.getUsuario();

        AuthService.comprobarLongitud(nombre, 100, "El nombre");
        AuthService.comprobarLongitud(apellidos, 150, "Los apellidos");
        AuthService.comprobarLongitud(telefono, 20, "El teléfono");
        AuthService.comprobarLongitud(ciudad, 100, "La ciudad");

        if (nombre != null && !nombre.isBlank()) {
            usuario.setNombre(nombre.trim());
        }
        if (apellidos != null && !apellidos.isBlank()) {
            usuario.setApellidos(apellidos.trim());
        }
        if (email != null) {
            authService.cambiarEmail(usuario, email);
        }
        if (telefono != null) {
            usuario.setTelefono(telefono.trim());
        }
        usuarioRepository.save(usuario);

        if (ciudad != null) {
            profesional.setCiudad(ciudad.trim());
        }

        profesionalRepository.save(profesional);
        return mapearPerfil(profesional);
    }

    // Los datos profesionales no se cambian directamente: se guardan aparte hasta que el admin los apruebe
    @Transactional
    public Map<String, Object> solicitarCambio(
            String token,
            String especialidad,
            String titulacion,
            String numeroColegiado,
            Integer anyosExperiencia
    ) {
        Profesional profesional = obtenerProfesionalAutenticado(token);

        String especialidadLimpia = limpiar(especialidad);
        if (especialidadLimpia == null || !ESPECIALIDADES.contains(especialidadLimpia)) {
            throw new IllegalArgumentException("Elige una especialidad: " + String.join(", ", ESPECIALIDADES) + ".");
        }
        String titulacionLimpia = limpiar(titulacion);
        if (titulacionLimpia == null) {
            throw new IllegalArgumentException("La titulación es obligatoria.");
        }
        String colegiadoLimpio = limpiar(numeroColegiado);
        if (titulacionLimpia.length() > 100 || (colegiadoLimpio != null && colegiadoLimpio.length() > 100)) {
            throw new IllegalArgumentException("La titulación y el número de colegiado no pueden tener más de 100 caracteres.");
        }
        if (anyosExperiencia == null || anyosExperiencia < 0 || anyosExperiencia > 60) {
            throw new IllegalArgumentException("Los años de experiencia deben estar entre 0 y 60.");
        }

        boolean igual = especialidadLimpia.equals(limpiar(profesional.getEspecialidad()))
                && titulacionLimpia.equals(limpiar(profesional.getTitulacion()))
                && Objects.equals(colegiadoLimpio, limpiar(profesional.getNumeroColegiado()))
                && anyosExperiencia.equals(profesional.getAnyosExperiencia());
        if (igual) {
            throw new IllegalArgumentException("No has cambiado ningún dato profesional.");
        }

        profesional.setCambioPendiente(true);
        profesional.setEspecialidadNueva(especialidadLimpia);
        profesional.setTitulacionNueva(titulacionLimpia);
        profesional.setNumeroColegiadoNuevo(colegiadoLimpio);
        profesional.setAnyosExperienciaNuevo(anyosExperiencia);
        profesional.setFechaSolicitudCambio(LocalDate.now());
        profesional.setMotivoRechazoCambio(null);
        return mapearPerfil(profesionalRepository.save(profesional));
    }

    @Transactional
    public Map<String, Object> retirarCambio(String token) {
        Profesional profesional = obtenerProfesionalAutenticado(token);
        if (!Boolean.TRUE.equals(profesional.getCambioPendiente())) {
            throw new IllegalArgumentException("No tienes ningún cambio pendiente de revisar.");
        }
        borrarCambioPendiente(profesional);
        return mapearPerfil(profesionalRepository.save(profesional));
    }

    // También lo usa AdminService al aprobar o rechazar
    static void borrarCambioPendiente(Profesional profesional) {
        profesional.setCambioPendiente(false);
        profesional.setEspecialidadNueva(null);
        profesional.setTitulacionNueva(null);
        profesional.setNumeroColegiadoNuevo(null);
        profesional.setAnyosExperienciaNuevo(null);
        profesional.setFechaSolicitudCambio(null);
    }

    // Texto sin espacios de más, o null si está vacío
    private static String limpiar(String texto) {
        if (texto == null || texto.isBlank()) {
            return null;
        }
        return texto.trim();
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

    // Solo el historial de pacientes con alguna cita con él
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
        datos.put("titulacion", profesional.getTitulacion());
        datos.put("anyosExperiencia", profesional.getAnyosExperiencia());
        datos.put("ciudad", profesional.getCiudad());
        datos.put("cambioPendiente", mapearCambioPendiente(profesional));
        datos.put("motivoRechazoCambio", profesional.getMotivoRechazoCambio());
        return datos;
    }

    // null si no hay nada pendiente
    static Map<String, Object> mapearCambioPendiente(Profesional profesional) {
        if (!Boolean.TRUE.equals(profesional.getCambioPendiente())) {
            return null;
        }
        Map<String, Object> cambio = new LinkedHashMap<>();
        cambio.put("especialidad", profesional.getEspecialidadNueva());
        cambio.put("titulacion", profesional.getTitulacionNueva());
        cambio.put("numeroColegiado", profesional.getNumeroColegiadoNuevo());
        cambio.put("anyosExperiencia", profesional.getAnyosExperienciaNuevo());
        cambio.put("fechaSolicitud", profesional.getFechaSolicitudCambio());
        return cambio;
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