package com.despreocupate.despreocupate.service;

import com.despreocupate.despreocupate.entity.Cita;
import com.despreocupate.despreocupate.entity.Paciente;
import com.despreocupate.despreocupate.entity.Pago;
import com.despreocupate.despreocupate.entity.Profesional;
import com.despreocupate.despreocupate.entity.Usuario;
import com.despreocupate.despreocupate.repository.CitaRepository;
import com.despreocupate.despreocupate.repository.PacienteRepository;
import com.despreocupate.despreocupate.repository.PagoRepository;
import com.despreocupate.despreocupate.repository.ProfesionalRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Reserva y pago de una cita.
 *
 * El pago es simulado: no hay pasarela de pago real, así que los datos de la tarjeta
 * se comprueban en el navegador y no llegan al servidor. Aquí se comprueba que la reserva
 * es válida y se guardan la cita (confirmada) y el pago (pagado) en la base de datos.
 * Conectar una pasarela real, como Stripe, queda como mejora futura.
 */
@Service
public class PagoService {

    private final AuthService authService;
    private final PacienteRepository pacienteRepository;
    private final ProfesionalRepository profesionalRepository;
    private final CitaRepository citaRepository;
    private final PagoRepository pagoRepository;

    public PagoService(
            AuthService authService,
            PacienteRepository pacienteRepository,
            ProfesionalRepository profesionalRepository,
            CitaRepository citaRepository,
            PagoRepository pagoRepository
    ) {
        this.authService = authService;
        this.pacienteRepository = pacienteRepository;
        this.profesionalRepository = profesionalRepository;
        this.citaRepository = citaRepository;
        this.pagoRepository = pagoRepository;
    }

    @Transactional
    public Map<String, Object> reservarYPagar(
            String token,
            Integer idProfesional,
            String fechaTexto,
            String horaTexto,
            String tipo
    ) {
        Paciente paciente = obtenerPacienteAutenticado(token);

        if (idProfesional == null) {
            throw new IllegalArgumentException("Debes elegir un profesional.");
        }

        LocalDate fecha;
        LocalTime hora;
        try {
            fecha = LocalDate.parse(fechaTexto);
            hora = LocalTime.parse(horaTexto);
        } catch (DateTimeParseException | NullPointerException e) {
            throw new IllegalArgumentException("La fecha o la hora no son válidas.");
        }
        if (!fecha.isAfter(LocalDate.now())) {
            throw new IllegalArgumentException("Solo se pueden reservar citas a partir de mañana.");
        }

        String tipoNormalizado = (tipo == null || tipo.isBlank()) ? "online" : tipo.trim().toLowerCase();
        if (!tipoNormalizado.equals("online") && !tipoNormalizado.equals("presencial")) {
            throw new IllegalArgumentException("La modalidad debe ser online o presencial.");
        }

        Profesional profesional = profesionalRepository.findById(idProfesional)
                .orElseThrow(() -> new IllegalArgumentException("Profesional no encontrado."));
        if (!Boolean.TRUE.equals(profesional.getVerificado())) {
            throw new IllegalArgumentException("Este profesional todavía no está verificado.");
        }

        // Que nadie más tenga ya esa hora (las citas canceladas no cuentan)
        if (citaRepository.existsByProfesionalIdProfesionalAndFechaAndHoraAndEstadoNot(
                profesional.getIdProfesional(), fecha, hora, "cancelada")) {
            throw new IllegalArgumentException("Esa hora ya está reservada. Elige otra, por favor.");
        }

        Cita cita = new Cita();
        cita.setPaciente(paciente);
        cita.setProfesional(profesional);
        cita.setFecha(fecha);
        cita.setHora(hora);
        cita.setTipo(tipoNormalizado);
        cita.setEstado("confirmada");
        cita.setObservaciones("Pagada con tarjeta (pago simulado)");
        citaRepository.save(cita);

        Pago pago = new Pago();
        pago.setPaciente(paciente);
        pago.setProfesional(profesional);
        pago.setCita(cita);
        pago.setCantidad(profesional.getPrecioHora());
        pago.setMetodoPago("Tarjeta (simulado)");
        pago.setEstado("pagado");
        pago.setFechaPago(LocalDate.now());
        pagoRepository.save(pago);

        return resumir(pago);
    }

    private Map<String, Object> resumir(Pago pago) {
        Map<String, Object> datos = new LinkedHashMap<>();
        datos.put("idPago", pago.getIdPago());
        datos.put("estadoPago", pago.getEstado());
        datos.put("importe", pago.getCantidad());
        datos.put("fechaPago", pago.getFechaPago());

        Usuario usuarioProfesional = pago.getProfesional().getUsuario();
        datos.put("profesionalNombre", usuarioProfesional.getNombre() + " " + usuarioProfesional.getApellidos());
        datos.put("especialidad", pago.getProfesional().getEspecialidad());

        Cita cita = pago.getCita();
        datos.put("idCita", cita.getIdCita());
        datos.put("estadoCita", cita.getEstado());
        datos.put("fecha", cita.getFecha());
        datos.put("hora", cita.getHora());
        datos.put("tipo", cita.getTipo());
        return datos;
    }

    private Paciente obtenerPacienteAutenticado(String token) {
        Usuario usuario = authService.validarSesion(token);
        if (!"paciente".equalsIgnoreCase(usuario.getRol())) {
            throw new IllegalArgumentException("El usuario autenticado no tiene rol de paciente.");
        }
        return pacienteRepository.findByUsuarioIdUsuario(usuario.getIdUsuario())
                .orElseThrow(() -> new IllegalArgumentException("Ficha de paciente no encontrada."));
    }
}
