package com.despreocupate.despreocupate.service;

import com.despreocupate.despreocupate.entity.Cita;
import com.despreocupate.despreocupate.entity.Mensaje;
import com.despreocupate.despreocupate.entity.Paciente;
import com.despreocupate.despreocupate.entity.Profesional;
import com.despreocupate.despreocupate.entity.Usuario;
import com.despreocupate.despreocupate.repository.CitaRepository;
import com.despreocupate.despreocupate.repository.FotoUsuarioRepository;
import com.despreocupate.despreocupate.repository.MensajeRepository;
import com.despreocupate.despreocupate.repository.PacienteRepository;
import com.despreocupate.despreocupate.repository.ProfesionalRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Mensajes entre pacientes y profesionales.
 *
 * El mismo servicio sirve para los dos roles. El "contacto" es la otra persona de la conversación:
 * para un paciente es un profesional (idProfesional) y para un profesional es un paciente (idPaciente).
 *
 * Quién puede escribir a quién:
 * - un paciente puede escribir a cualquier profesional verificado (por ejemplo, para preguntar antes de reservar);
 * - un profesional solo puede escribir a sus pacientes (los que tienen o han tenido cita con él)
 *   o a quien ya le haya escrito antes.
 */
@Service
public class MensajeService {

    // El servidor puede estar en otra zona horaria: las horas de los mensajes se guardan en la de España
    private static final ZoneId ZONA = ZoneId.of("Europe/Madrid");
    private static final int LONGITUD_MAXIMA = 2000;

    private final AuthService authService;
    private final PacienteRepository pacienteRepository;
    private final ProfesionalRepository profesionalRepository;
    private final CitaRepository citaRepository;
    private final MensajeRepository mensajeRepository;
    private final FotoUsuarioRepository fotoUsuarioRepository;

    public MensajeService(
            AuthService authService,
            PacienteRepository pacienteRepository,
            ProfesionalRepository profesionalRepository,
            CitaRepository citaRepository,
            MensajeRepository mensajeRepository,
            FotoUsuarioRepository fotoUsuarioRepository
    ) {
        this.authService = authService;
        this.pacienteRepository = pacienteRepository;
        this.profesionalRepository = profesionalRepository;
        this.citaRepository = citaRepository;
        this.mensajeRepository = mensajeRepository;
        this.fotoUsuarioRepository = fotoUsuarioRepository;
    }

    // ---------- Bandeja ----------

    // Una entrada por contacto: último mensaje, cuántos sin leer, y también los contactos con cita
    // con los que todavía no hay mensajes (para poder empezar a hablar).
    @Transactional(readOnly = true)
    public List<Map<String, Object>> listarConversaciones(String token) {
        Usuario usuario = authService.validarSesion(token);
        Map<Integer, Map<String, Object>> porContacto = new LinkedHashMap<>();

        if (esPaciente(usuario)) {
            Paciente paciente = obtenerPaciente(usuario);
            // Los mensajes vienen del más nuevo al más antiguo: el primero de cada contacto es el último
            for (Mensaje m : mensajeRepository.findByPacienteIdPacienteOrderByFechaEnvioDesc(paciente.getIdPaciente())) {
                Integer id = m.getProfesional().getIdProfesional();
                Map<String, Object> conversacion = porContacto.get(id);
                if (conversacion == null) {
                    conversacion = datosContacto(m.getProfesional());
                    conversacion.put("ultimoMensaje", m.getContenido());
                    conversacion.put("ultimoEsMio", "paciente".equals(m.getEmisor()));
                    conversacion.put("fecha", m.getFechaEnvio());
                    conversacion.put("sinLeer", 0);
                    porContacto.put(id, conversacion);
                }
                if ("profesional".equals(m.getEmisor()) && !Boolean.TRUE.equals(m.getLeido())) {
                    conversacion.put("sinLeer", (Integer) conversacion.get("sinLeer") + 1);
                }
            }
            for (Cita cita : citaRepository.findByPacienteIdPacienteOrderByFechaAscHoraAsc(paciente.getIdPaciente())) {
                if (!"cancelada".equals(cita.getEstado()) && !porContacto.containsKey(cita.getProfesional().getIdProfesional())) {
                    porContacto.put(cita.getProfesional().getIdProfesional(), conversacionVacia(datosContacto(cita.getProfesional())));
                }
            }
        } else if (esProfesional(usuario)) {
            Profesional profesional = obtenerProfesional(usuario);
            for (Mensaje m : mensajeRepository.findByProfesionalIdProfesionalOrderByFechaEnvioDesc(profesional.getIdProfesional())) {
                Integer id = m.getPaciente().getIdPaciente();
                Map<String, Object> conversacion = porContacto.get(id);
                if (conversacion == null) {
                    conversacion = datosContacto(m.getPaciente());
                    conversacion.put("ultimoMensaje", m.getContenido());
                    conversacion.put("ultimoEsMio", "profesional".equals(m.getEmisor()));
                    conversacion.put("fecha", m.getFechaEnvio());
                    conversacion.put("sinLeer", 0);
                    porContacto.put(id, conversacion);
                }
                if ("paciente".equals(m.getEmisor()) && !Boolean.TRUE.equals(m.getLeido())) {
                    conversacion.put("sinLeer", (Integer) conversacion.get("sinLeer") + 1);
                }
            }
            for (Cita cita : citaRepository.findByProfesionalIdProfesionalOrderByFechaAscHoraAsc(profesional.getIdProfesional())) {
                if (!"cancelada".equals(cita.getEstado()) && !porContacto.containsKey(cita.getPaciente().getIdPaciente())) {
                    porContacto.put(cita.getPaciente().getIdPaciente(), conversacionVacia(datosContacto(cita.getPaciente())));
                }
            }
        } else {
            throw new IllegalArgumentException("Los mensajes son solo para pacientes y profesionales.");
        }
        return new ArrayList<>(porContacto.values());
    }

    // Número total de mensajes sin leer (el globito rojo del menú)
    @Transactional(readOnly = true)
    public long contarSinLeer(String token) {
        Usuario usuario = authService.validarSesion(token);
        if (esPaciente(usuario)) {
            return mensajeRepository.countByPacienteIdPacienteAndEmisorAndLeidoFalse(
                    obtenerPaciente(usuario).getIdPaciente(), "profesional");
        }
        if (esProfesional(usuario)) {
            return mensajeRepository.countByProfesionalIdProfesionalAndEmisorAndLeidoFalse(
                    obtenerProfesional(usuario).getIdProfesional(), "paciente");
        }
        return 0;
    }

    // ---------- Chat ----------

    // Mensajes con un contacto. Los que ha recibido el usuario se marcan como leídos.
    @Transactional
    public Map<String, Object> obtenerConversacion(String token, Integer idContacto) {
        Usuario usuario = authService.validarSesion(token);
        Pareja pareja = resolverPareja(usuario, idContacto);

        List<Map<String, Object>> mensajes = new ArrayList<>();
        for (Mensaje m : mensajeRepository.findByPacienteIdPacienteAndProfesionalIdProfesionalOrderByFechaEnvioAscIdMensajeAsc(
                pareja.paciente.getIdPaciente(), pareja.profesional.getIdProfesional())) {
            boolean esMio = pareja.rolUsuario.equals(m.getEmisor());
            if (!esMio && !Boolean.TRUE.equals(m.getLeido())) {
                m.setLeido(true);
                mensajeRepository.save(m);
            }
            mensajes.add(mapearMensaje(m, esMio));
        }

        Map<String, Object> datos = new LinkedHashMap<>();
        datos.put("contacto", pareja.esPaciente()
                ? datosContacto(pareja.profesional)
                : datosContacto(pareja.paciente));
        datos.put("mensajes", mensajes);
        return datos;
    }

    @Transactional
    public Map<String, Object> enviar(String token, Integer idContacto, String texto) {
        Usuario usuario = authService.validarSesion(token);
        Pareja pareja = resolverPareja(usuario, idContacto);

        String contenido = texto == null ? "" : texto.trim();
        if (contenido.isEmpty()) {
            throw new IllegalArgumentException("El mensaje está vacío.");
        }
        if (contenido.length() > LONGITUD_MAXIMA) {
            throw new IllegalArgumentException("El mensaje es demasiado largo (máximo " + LONGITUD_MAXIMA + " caracteres).");
        }

        Mensaje mensaje = new Mensaje();
        mensaje.setPaciente(pareja.paciente);
        mensaje.setProfesional(pareja.profesional);
        mensaje.setContenido(contenido);
        mensaje.setEmisor(pareja.rolUsuario);
        mensaje.setLeido(false);
        mensaje.setFechaEnvio(LocalDateTime.now(ZONA).withNano(0));
        mensajeRepository.save(mensaje);

        return mapearMensaje(mensaje, true);
    }

    // ---------- Auxiliares ----------

    // El paciente y el profesional de la conversación, comprobando que pueden hablar entre ellos
    private Pareja resolverPareja(Usuario usuario, Integer idContacto) {
        if (idContacto == null) {
            throw new IllegalArgumentException("Falta la persona con la que hablas.");
        }
        if (esPaciente(usuario)) {
            Paciente paciente = obtenerPaciente(usuario);
            Profesional profesional = profesionalRepository.findById(idContacto)
                    .orElseThrow(() -> new IllegalArgumentException("Profesional no encontrado."));
            boolean tieneRelacion = citaRepository.existsByPacienteIdPacienteAndProfesionalIdProfesional(
                    paciente.getIdPaciente(), profesional.getIdProfesional());
            if (!Boolean.TRUE.equals(profesional.getVerificado()) && !tieneRelacion) {
                throw new IllegalArgumentException("No puedes escribir a este profesional.");
            }
            return new Pareja(paciente, profesional, "paciente");
        }
        if (esProfesional(usuario)) {
            Profesional profesional = obtenerProfesional(usuario);
            Paciente paciente = pacienteRepository.findById(idContacto)
                    .orElseThrow(() -> new IllegalArgumentException("Paciente no encontrado."));
            boolean tieneRelacion = citaRepository.existsByPacienteIdPacienteAndProfesionalIdProfesional(
                    paciente.getIdPaciente(), profesional.getIdProfesional())
                    || mensajeRepository.existsByPacienteIdPacienteAndProfesionalIdProfesional(
                    paciente.getIdPaciente(), profesional.getIdProfesional());
            if (!tieneRelacion) {
                throw new IllegalArgumentException("Solo puedes escribir a tus pacientes.");
            }
            return new Pareja(paciente, profesional, "profesional");
        }
        throw new IllegalArgumentException("Los mensajes son solo para pacientes y profesionales.");
    }

    private Map<String, Object> datosContacto(Profesional profesional) {
        Usuario u = profesional.getUsuario();
        Map<String, Object> datos = new LinkedHashMap<>();
        datos.put("idContacto", profesional.getIdProfesional());
        datos.put("idUsuario", u.getIdUsuario());
        datos.put("nombre", u.getNombre() + " " + u.getApellidos());
        datos.put("detalle", profesional.getEspecialidad());
        datos.put("conFoto", fotoUsuarioRepository.existsById(u.getIdUsuario()));
        return datos;
    }

    private Map<String, Object> datosContacto(Paciente paciente) {
        Usuario u = paciente.getUsuario();
        Map<String, Object> datos = new LinkedHashMap<>();
        datos.put("idContacto", paciente.getIdPaciente());
        datos.put("idUsuario", u.getIdUsuario());
        datos.put("nombre", u.getNombre() + " " + u.getApellidos());
        datos.put("detalle", "Paciente");
        datos.put("conFoto", fotoUsuarioRepository.existsById(u.getIdUsuario()));
        return datos;
    }

    private Map<String, Object> conversacionVacia(Map<String, Object> contacto) {
        contacto.put("ultimoMensaje", null);
        contacto.put("ultimoEsMio", false);
        contacto.put("fecha", null);
        contacto.put("sinLeer", 0);
        return contacto;
    }

    private Map<String, Object> mapearMensaje(Mensaje m, boolean esMio) {
        Map<String, Object> datos = new LinkedHashMap<>();
        datos.put("idMensaje", m.getIdMensaje());
        datos.put("yo", esMio);
        datos.put("texto", m.getContenido());
        datos.put("fecha", m.getFechaEnvio());
        return datos;
    }

    private boolean esPaciente(Usuario usuario) {
        return "paciente".equalsIgnoreCase(usuario.getRol());
    }

    private boolean esProfesional(Usuario usuario) {
        return "profesional".equalsIgnoreCase(usuario.getRol());
    }

    private Paciente obtenerPaciente(Usuario usuario) {
        return pacienteRepository.findByUsuarioIdUsuario(usuario.getIdUsuario())
                .orElseThrow(() -> new IllegalArgumentException("Ficha de paciente no encontrada."));
    }

    private Profesional obtenerProfesional(Usuario usuario) {
        return profesionalRepository.findByUsuarioIdUsuario(usuario.getIdUsuario())
                .orElseThrow(() -> new IllegalArgumentException("Ficha de profesional no encontrada."));
    }

    // Las dos personas de una conversación y el rol de quien está usando la app
    private record Pareja(Paciente paciente, Profesional profesional, String rolUsuario) {
        boolean esPaciente() {
            return "paciente".equals(rolUsuario);
        }
    }
}
