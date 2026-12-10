package com.despreocupate.despreocupate.service;

import com.despreocupate.despreocupate.entity.Cita;
import com.despreocupate.despreocupate.entity.Paciente;
import com.despreocupate.despreocupate.entity.Profesional;
import com.despreocupate.despreocupate.entity.Usuario;
import com.despreocupate.despreocupate.repository.CitaRepository;
import com.despreocupate.despreocupate.repository.PacienteRepository;
import com.despreocupate.despreocupate.repository.ProfesionalRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.LocalDate;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Videollamadas de las citas online, con Jitsi Meet (meet.jit.si).
 *
 * No hace falta crear nada en Jitsi: una sala existe en cuanto alguien entra en su dirección.
 * Por eso el nombre de la sala se calcula a partir de los datos de la cita (con un resumen SHA-256),
 * de forma que el paciente y el profesional entran en la misma sala y nadie más puede adivinarla.
 * La sala solo se da a las dos personas de la cita, y solo si la cita es online y está confirmada.
 */
@Service
public class VideollamadaService {

    private static final String SERVIDOR_JITSI = "https://meet.jit.si/";

    private final AuthService authService;
    private final CitaRepository citaRepository;
    private final PacienteRepository pacienteRepository;
    private final ProfesionalRepository profesionalRepository;

    public VideollamadaService(
            AuthService authService,
            CitaRepository citaRepository,
            PacienteRepository pacienteRepository,
            ProfesionalRepository profesionalRepository
    ) {
        this.authService = authService;
        this.citaRepository = citaRepository;
        this.pacienteRepository = pacienteRepository;
        this.profesionalRepository = profesionalRepository;
    }

    // Sala de una cita concreta (detalle de la cita del paciente, agenda del profesional)
    @Transactional(readOnly = true)
    public Map<String, Object> salaDeCita(String token, Integer idCita) {
        Usuario usuario = authService.validarSesion(token);
        Cita cita = citaRepository.findById(idCita == null ? -1 : idCita)
                .orElseThrow(() -> new IllegalArgumentException("Cita no encontrada."));

        boolean esSuPaciente = cita.getPaciente().getUsuario().getIdUsuario().equals(usuario.getIdUsuario());
        boolean esSuProfesional = cita.getProfesional().getUsuario().getIdUsuario().equals(usuario.getIdUsuario());
        if (!esSuPaciente && !esSuProfesional) {
            throw new IllegalArgumentException("No tienes acceso a esta cita.");
        }
        return datosSala(cita, usuario);
    }

    // Próxima cita online con un contacto (botón de vídeo del chat)
    @Transactional(readOnly = true)
    public Map<String, Object> salaConContacto(String token, Integer idContacto) {
        Usuario usuario = authService.validarSesion(token);
        Iterable<Cita> citas;
        if ("paciente".equalsIgnoreCase(usuario.getRol())) {
            Paciente paciente = pacienteRepository.findByUsuarioIdUsuario(usuario.getIdUsuario())
                    .orElseThrow(() -> new IllegalArgumentException("Ficha de paciente no encontrada."));
            citas = citaRepository.findByPacienteIdPacienteOrderByFechaAscHoraAsc(paciente.getIdPaciente());
        } else if ("profesional".equalsIgnoreCase(usuario.getRol())) {
            Profesional profesional = profesionalRepository.findByUsuarioIdUsuario(usuario.getIdUsuario())
                    .orElseThrow(() -> new IllegalArgumentException("Ficha de profesional no encontrada."));
            citas = citaRepository.findByProfesionalIdProfesionalOrderByFechaAscHoraAsc(profesional.getIdProfesional());
        } else {
            throw new IllegalArgumentException("Las videollamadas son solo para pacientes y profesionales.");
        }

        LocalDate hoy = LocalDate.now();
        for (Cita cita : citas) {
            Integer idOtro = "paciente".equalsIgnoreCase(usuario.getRol())
                    ? cita.getProfesional().getIdProfesional()
                    : cita.getPaciente().getIdPaciente();
            if (idOtro.equals(idContacto) && esCitaOnlineConfirmada(cita) && !cita.getFecha().isBefore(hoy)) {
                return datosSala(cita, usuario);
            }
        }
        throw new IllegalArgumentException("No tenéis ninguna cita online confirmada pendiente.");
    }

    private Map<String, Object> datosSala(Cita cita, Usuario usuario) {
        if (!"online".equals(cita.getTipo())) {
            throw new IllegalArgumentException("Esta cita es presencial, no tiene videollamada.");
        }
        if (!"confirmada".equals(cita.getEstado())) {
            throw new IllegalArgumentException("La videollamada solo está disponible para citas confirmadas.");
        }

        String sala = nombreSala(cita);
        String nombre = usuario.getNombre() + " " + usuario.getApellidos();
        // Jitsi lee estas opciones de la parte final (#) de la dirección
        String url = SERVIDOR_JITSI + sala
                + "#userInfo.displayName=%22" + URLEncoder.encode(nombre, StandardCharsets.UTF_8).replace("+", "%20") + "%22"
                + "&config.prejoinPageEnabled=true";

        Map<String, Object> datos = new LinkedHashMap<>();
        datos.put("idCita", cita.getIdCita());
        datos.put("sala", sala);
        datos.put("url", url);
        datos.put("fecha", cita.getFecha());
        datos.put("hora", cita.getHora());
        return datos;
    }

    private boolean esCitaOnlineConfirmada(Cita cita) {
        return "online".equals(cita.getTipo()) && "confirmada".equals(cita.getEstado());
    }

    // Siempre el mismo nombre para la misma cita, pero imposible de adivinar sin conocer sus datos
    String nombreSala(Cita cita) {
        String datos = "despreocupate|" + cita.getIdCita()
                + "|" + cita.getPaciente().getUsuario().getEmail()
                + "|" + cita.getProfesional().getUsuario().getEmail()
                + "|" + cita.getFecha() + "|" + cita.getHora();
        try {
            byte[] resumen = MessageDigest.getInstance("SHA-256").digest(datos.getBytes(StandardCharsets.UTF_8));
            return "DesPreocupate-" + HexFormat.of().formatHex(resumen).substring(0, 20);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("No se ha podido crear la sala de la videollamada.");
        }
    }
}
