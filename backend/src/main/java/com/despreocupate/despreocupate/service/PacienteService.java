package com.despreocupate.despreocupate.service;

import com.despreocupate.despreocupate.entity.Cita;
import com.despreocupate.despreocupate.entity.HistorialBienestar;
import com.despreocupate.despreocupate.entity.Paciente;
import com.despreocupate.despreocupate.entity.Profesional;
import com.despreocupate.despreocupate.entity.Usuario;
import com.despreocupate.despreocupate.repository.CitaRepository;
import com.despreocupate.despreocupate.repository.HistorialBienestarRepository;
import com.despreocupate.despreocupate.repository.PacienteRepository;
import com.despreocupate.despreocupate.repository.ProfesionalRepository;
import com.despreocupate.despreocupate.repository.UsuarioRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class PacienteService {

    private final AuthService authService;
    private final UsuarioRepository usuarioRepository;
    private final PacienteRepository pacienteRepository;
    private final ProfesionalRepository profesionalRepository;
    private final CitaRepository citaRepository;
    private final HistorialBienestarRepository historialRepository;

    public PacienteService(
            AuthService authService,
            UsuarioRepository usuarioRepository,
            PacienteRepository pacienteRepository,
            ProfesionalRepository profesionalRepository,
            CitaRepository citaRepository,
            HistorialBienestarRepository historialRepository
    ) {
        this.authService = authService;
        this.usuarioRepository = usuarioRepository;
        this.pacienteRepository = pacienteRepository;
        this.profesionalRepository = profesionalRepository;
        this.citaRepository = citaRepository;
        this.historialRepository = historialRepository;
    }

    @Transactional(readOnly = true)
    public Map<String, Object> obtenerPerfil(String token) {
        Paciente paciente = obtenerPacienteAutenticado(token);
        return mapearPerfil(paciente);
    }

    @Transactional
    public Map<String, Object> actualizarPerfil(
            String token,
            String nombre,
            String apellidos,
            String email,
            String telefono,
            LocalDate fechaNacimiento,
            String genero,
            String objetivosBienestar,
            String tarjetaSanitaria,
            String codigoPostal,
            String ciudad
    ) {
        Paciente paciente = obtenerPacienteAutenticado(token);
        Usuario usuario = paciente.getUsuario();

        if (fechaNacimiento != null && fechaNacimiento.isAfter(LocalDate.now())) {
            throw new IllegalArgumentException("La fecha de nacimiento no puede ser posterior a hoy.");
        }
        AuthService.comprobarLongitud(nombre, 100, "El nombre");
        AuthService.comprobarLongitud(apellidos, 150, "Los apellidos");
        AuthService.comprobarLongitud(telefono, 20, "El teléfono");
        AuthService.comprobarLongitud(tarjetaSanitaria, 30, "La tarjeta sanitaria");
        AuthService.comprobarLongitud(codigoPostal, 5, "El código postal");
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

        if (fechaNacimiento != null) {
            paciente.setFechaNacimiento(fechaNacimiento);
        }
        if (genero != null) {
            paciente.setGenero(genero.trim());
        }
        if (objetivosBienestar != null) {
            paciente.setObjetivosBienestar(objetivosBienestar.trim());
        }
        if (tarjetaSanitaria != null) {
            paciente.setTarjetaSanitaria(tarjetaSanitaria.trim());
        }
        if (codigoPostal != null) {
            paciente.setCodigoPostal(codigoPostal.trim());
        }
        if (ciudad != null) {
            paciente.setCiudad(ciudad.trim());
        }

        pacienteRepository.save(paciente);
        return mapearPerfil(paciente);
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    @Transactional(readOnly = true)
    public List listarCitas(String token) {
        Paciente paciente = obtenerPacienteAutenticado(token);
        var citas = citaRepository.findByPacienteIdPacienteOrderByFechaAscHoraAsc(paciente.getIdPaciente());
        var resultado = new ArrayList();
        for (var cita : citas) {
            resultado.add(mapearCita(cita));
        }
        return resultado;
    }

    @Transactional
    public Map<String, Object> crearCita(
            String token,
            Integer idProfesional,
            LocalDate fecha,
            LocalTime hora,
            String tipo,
            String observaciones
    ) {
        Paciente paciente = obtenerPacienteAutenticado(token);

        if (idProfesional == null || fecha == null || hora == null) {
            throw new IllegalArgumentException("Debes indicar idProfesional, fecha y hora.");
        }

        Profesional profesional = profesionalRepository.findById(idProfesional)
                .orElseThrow(() -> new IllegalArgumentException("Profesional no encontrado."));

        String tipoNormalizado = (tipo == null || tipo.isBlank()) ? "online" : tipo.trim().toLowerCase();
        if (!tipoNormalizado.equals("online") && !tipoNormalizado.equals("presencial")) {
            throw new IllegalArgumentException("El tipo de cita debe ser 'online' o 'presencial'.");
        }

        Cita cita = new Cita();
        cita.setPaciente(paciente);
        cita.setProfesional(profesional);
        cita.setFecha(fecha);
        cita.setHora(hora);
        cita.setTipo(tipoNormalizado);
        cita.setEstado("pendiente");
        cita.setObservaciones(observaciones);

        return mapearCita(citaRepository.save(cita));
    }

    @Transactional
    public Map<String, Object> cancelarCita(String token, Integer idCita) {
        Paciente paciente = obtenerPacienteAutenticado(token);
        Cita cita = citaRepository.findByIdCitaAndPacienteIdPaciente(idCita, paciente.getIdPaciente())
                .orElseThrow(() -> new IllegalArgumentException("Cita no encontrada para este paciente."));

        cita.setEstado("cancelada");
        return mapearCita(citaRepository.save(cita));
    }

    // Cambia el día, la hora o la modalidad de una cita sin volver a pagarla.
    // El profesional es siempre el mismo.
    @Transactional
    public Map<String, Object> reagendarCita(String token, Integer idCita, LocalDate fecha, LocalTime hora, String tipo) {
        Paciente paciente = obtenerPacienteAutenticado(token);
        Cita cita = citaRepository.findByIdCitaAndPacienteIdPaciente(idCita, paciente.getIdPaciente())
                .orElseThrow(() -> new IllegalArgumentException("Cita no encontrada para este paciente."));

        if ("cancelada".equals(cita.getEstado()) || "finalizada".equals(cita.getEstado())) {
            throw new IllegalArgumentException("Esta cita ya no se puede cambiar.");
        }
        LocalDate hoy = LocalDate.now();
        if (cita.getFecha().isBefore(hoy)) {
            throw new IllegalArgumentException("Una cita pasada no se puede reagendar.");
        }
        if (fecha == null || hora == null) {
            throw new IllegalArgumentException("Debes indicar el nuevo día y la nueva hora.");
        }
        if (!fecha.isAfter(hoy)) {
            throw new IllegalArgumentException("Solo se pueden reservar citas a partir de mañana.");
        }

        String tipoNuevo = (tipo == null || tipo.isBlank()) ? cita.getTipo() : tipo.trim().toLowerCase();
        if (!tipoNuevo.equals("online") && !tipoNuevo.equals("presencial")) {
            throw new IllegalArgumentException("La modalidad debe ser online o presencial.");
        }
        if (fecha.equals(cita.getFecha()) && hora.equals(cita.getHora()) && tipoNuevo.equals(cita.getTipo())) {
            throw new IllegalArgumentException("No has cambiado ni el día, ni la hora, ni la modalidad.");
        }

        // La hora tiene que estar libre (sin contar esta misma cita)
        Integer idProfesional = cita.getProfesional().getIdProfesional();
        for (Cita otra : citaRepository.findByProfesionalIdProfesionalAndFechaAndHoraAndEstadoNot(idProfesional, fecha, hora, "cancelada")) {
            if (!otra.getIdCita().equals(cita.getIdCita())) {
                throw new IllegalArgumentException("Esa hora ya está reservada. Elige otra, por favor.");
            }
        }

        cita.setFecha(fecha);
        cita.setHora(hora);
        cita.setTipo(tipoNuevo);
        return mapearCita(citaRepository.save(cita));
    }

    @Transactional(readOnly = true)
    public Map<String, Object> obtenerHistorial(String token) {
        Paciente paciente = obtenerPacienteAutenticado(token);
        HistorialBienestar historial = historialRepository.findByPacienteIdPaciente(paciente.getIdPaciente())
                .orElse(null);

        if (historial == null) {
            Map<String, Object> vacio = new LinkedHashMap<String, Object>();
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
    public Map<String, Object> guardarHistorial(
            String token,
            String antecedentes,
            String objetivos,
            String observacionesGenerales
    ) {
        Paciente paciente = obtenerPacienteAutenticado(token);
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

    private Paciente obtenerPacienteAutenticado(String token) {
        Usuario usuario = authService.validarSesion(token);
        if (!"paciente".equalsIgnoreCase(usuario.getRol())) {
            throw new IllegalArgumentException("El usuario autenticado no tiene rol de paciente.");
        }
        return pacienteRepository.findByUsuarioIdUsuario(usuario.getIdUsuario())
                .orElseThrow(() -> new IllegalArgumentException("Ficha de paciente no encontrada."));
    }

    private Map<String, Object> mapearPerfil(Paciente paciente) {
        Usuario usuario = paciente.getUsuario();
        Map<String, Object> datos = new LinkedHashMap<String, Object>();
        datos.put("idPaciente", paciente.getIdPaciente());
        datos.put("idUsuario", usuario.getIdUsuario());
        datos.put("nombre", usuario.getNombre());
        datos.put("apellidos", usuario.getApellidos());
        datos.put("email", usuario.getEmail());
        datos.put("telefono", usuario.getTelefono());
        datos.put("rol", usuario.getRol());
        datos.put("fechaNacimiento", paciente.getFechaNacimiento());
        datos.put("genero", paciente.getGenero());
        datos.put("objetivosBienestar", paciente.getObjetivosBienestar());
        datos.put("tarjetaSanitaria", paciente.getTarjetaSanitaria());
        datos.put("codigoPostal", paciente.getCodigoPostal());
        datos.put("ciudad", paciente.getCiudad());
        return datos;
    }

    private Map<String, Object> mapearCita(Cita cita) {
        Usuario profUsuario = cita.getProfesional().getUsuario();
        Map<String, Object> datos = new LinkedHashMap<String, Object>();
        datos.put("idCita", cita.getIdCita());
        datos.put("idProfesional", cita.getProfesional().getIdProfesional());
        datos.put("profesionalNombre", profUsuario.getNombre() + " " + profUsuario.getApellidos());
        datos.put("especialidad", cita.getProfesional().getEspecialidad());
        datos.put("fecha", cita.getFecha());
        datos.put("hora", cita.getHora());
        datos.put("tipo", cita.getTipo());
        datos.put("estado", cita.getEstado());
        datos.put("observaciones", cita.getObservaciones());
        return datos;
    }

    private Map<String, Object> mapearHistorial(HistorialBienestar historial) {
        Map<String, Object> datos = new LinkedHashMap<String, Object>();
        datos.put("idHistorial", historial.getIdHistorial());
        datos.put("idPaciente", historial.getPaciente().getIdPaciente());
        datos.put("antecedentes", historial.getAntecedentes());
        datos.put("objetivos", historial.getObjetivos());
        datos.put("observacionesGenerales", historial.getObservacionesGenerales());
        datos.put("fechaActualizacion", historial.getFechaActualizacion());
        return datos;
    }
}