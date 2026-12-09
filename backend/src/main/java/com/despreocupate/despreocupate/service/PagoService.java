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
import com.stripe.exception.SignatureVerificationException;
import com.stripe.exception.StripeException;
import com.stripe.model.Event;
import com.stripe.model.StripeObject;
import com.stripe.model.checkout.Session;
import com.stripe.param.checkout.SessionCreateParams;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Reserva y pago de una cita con Stripe Checkout (modo de prueba).
 *
 * 1. iniciarPago: comprueba la reserva, guarda la cita y el pago como "pendiente" y crea
 *    la página de pago de Stripe. El paciente paga en la web de Stripe, así que los datos
 *    de la tarjeta nunca pasan por nuestro servidor.
 * 2. Cuando Stripe confirma el pago (aviso/webhook o al volver a pago-exitoso.html),
 *    la cita pasa a "confirmada" y el pago a "pagado". Las dos vías llaman a completarPago,
 *    que no hace nada si el pago ya estaba confirmado.
 * 3. Si el paciente cancela o la página de pago caduca (30 minutos), la cita se cancela
 *    y la hora vuelve a quedar libre.
 */
@Service
public class PagoService {

    // Etiqueta para reconocer estos pagos en el panel de Stripe
    private static final String ETIQUETA_STRIPE = "despreocupate_citas_qhzmrvta";
    private static final long MINUTOS_PARA_PAGAR = 30;

    private final AuthService authService;
    private final PacienteRepository pacienteRepository;
    private final ProfesionalRepository profesionalRepository;
    private final CitaRepository citaRepository;
    private final PagoRepository pagoRepository;
    private final PagoStripe pagoStripe;
    private final String urlPublica;

    public PagoService(
            AuthService authService,
            PacienteRepository pacienteRepository,
            ProfesionalRepository profesionalRepository,
            CitaRepository citaRepository,
            PagoRepository pagoRepository,
            PagoStripe pagoStripe,
            @Value("${app.url-publica:http://localhost:8080}") String urlPublica
    ) {
        this.authService = authService;
        this.pacienteRepository = pacienteRepository;
        this.profesionalRepository = profesionalRepository;
        this.citaRepository = citaRepository;
        this.pagoRepository = pagoRepository;
        this.pagoStripe = pagoStripe;
        this.urlPublica = urlPublica.endsWith("/") ? urlPublica.substring(0, urlPublica.length() - 1) : urlPublica;
    }

    // ---------- 1. Empezar el pago ----------

    @Transactional
    public Map<String, Object> iniciarPago(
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

        // Que nadie más tenga ya esa hora (las citas canceladas no cuentan).
        // Si es el mismo paciente con un pago a medias (por ejemplo, volvió atrás desde Stripe),
        // se anula ese intento y se empieza uno nuevo.
        List<Cita> ocupadas = citaRepository.findByProfesionalIdProfesionalAndFechaAndHoraAndEstadoNot(
                profesional.getIdProfesional(), fecha, hora, "cancelada");
        for (Cita ocupada : ocupadas) {
            boolean esSuyaSinPagar = "pendiente".equals(ocupada.getEstado())
                    && ocupada.getPaciente().getIdPaciente().equals(paciente.getIdPaciente());
            if (!esSuyaSinPagar) {
                throw new IllegalArgumentException("Esa hora ya está reservada. Elige otra, por favor.");
            }
            pagoRepository.findFirstByCitaIdCita(ocupada.getIdCita()).ifPresent(this::anular);
        }

        if (!pagoStripe.estaConfigurado()) {
            throw new IllegalStateException("El pago con tarjeta no está configurado (falta la variable STRIPE_SECRET_KEY).");
        }

        Cita cita = new Cita();
        cita.setPaciente(paciente);
        cita.setProfesional(profesional);
        cita.setFecha(fecha);
        cita.setHora(hora);
        cita.setTipo(tipoNormalizado);
        cita.setEstado("pendiente");
        cita.setObservaciones("Pendiente de pago");
        citaRepository.save(cita);

        Pago pago = new Pago();
        pago.setPaciente(paciente);
        pago.setProfesional(profesional);
        pago.setCita(cita);
        pago.setCantidad(profesional.getPrecioHora());
        pago.setMetodoPago("Tarjeta (Stripe)");
        pago.setEstado("pendiente");
        pagoRepository.save(pago);

        Session sesion;
        try {
            sesion = pagoStripe.crearSesion(parametrosDePago(pago));
        } catch (StripeException e) {
            // Al lanzar la excepción se deshace todo lo guardado (la cita y el pago)
            throw new IllegalStateException("No se ha podido conectar con Stripe. Inténtalo de nuevo en unos minutos.");
        }

        Map<String, Object> datos = new LinkedHashMap<>();
        datos.put("idPago", pago.getIdPago());
        datos.put("url", sesion.getUrl());
        return datos;
    }

    // Lo que se le manda a Stripe para crear la página de pago
    SessionCreateParams parametrosDePago(Pago pago) {
        Cita cita = pago.getCita();
        Profesional profesional = pago.getProfesional();
        Usuario usuarioProfesional = profesional.getUsuario();

        // Stripe trabaja en céntimos
        long centimos = pago.getCantidad().multiply(BigDecimal.valueOf(100))
                .setScale(0, RoundingMode.HALF_UP).longValue();

        String descripcion = cita.getFecha().format(DateTimeFormatter.ofPattern("dd/MM/yyyy"))
                + " a las " + cita.getHora().format(DateTimeFormatter.ofPattern("HH:mm"))
                + " · " + (cita.getTipo().equals("online") ? "Online" : "Presencial");

        return SessionCreateParams.builder()
                .setMode(SessionCreateParams.Mode.PAYMENT)
                .setLocale(SessionCreateParams.Locale.ES)
                .setCustomerEmail(pago.getPaciente().getUsuario().getEmail())
                .setClientReferenceId(String.valueOf(pago.getIdPago()))
                .putMetadata("idPago", String.valueOf(pago.getIdPago()))
                .putMetadata("idCita", String.valueOf(cita.getIdCita()))
                .setIntegrationIdentifier(ETIQUETA_STRIPE)
                .setExpiresAt(Instant.now().plusSeconds(MINUTOS_PARA_PAGAR * 60).getEpochSecond())
                .setSuccessUrl(urlPublica + "/paciente/pago-exitoso.html?session_id={CHECKOUT_SESSION_ID}")
                .setCancelUrl(urlPublica + "/paciente/pago.html?cancelado=" + pago.getIdPago())
                .addLineItem(SessionCreateParams.LineItem.builder()
                        .setQuantity(1L)
                        .setPriceData(SessionCreateParams.LineItem.PriceData.builder()
                                .setCurrency("eur")
                                .setUnitAmount(centimos)
                                .setProductData(SessionCreateParams.LineItem.PriceData.ProductData.builder()
                                        .setName("Sesión de " + profesional.getEspecialidad() + " con "
                                                + usuarioProfesional.getNombre() + " " + usuarioProfesional.getApellidos())
                                        .setDescription(descripcion)
                                        .build())
                                .build())
                        .build())
                .build();
    }

    // ---------- 2. Confirmar el pago ----------

    // Al volver de Stripe, pago-exitoso.html pregunta cómo ha ido el pago
    @Transactional
    public Map<String, Object> confirmarPago(String token, String idSesion) {
        Paciente paciente = obtenerPacienteAutenticado(token);
        if (idSesion == null || idSesion.isBlank()) {
            throw new IllegalArgumentException("Falta el identificador del pago.");
        }

        Session sesion;
        try {
            sesion = pagoStripe.obtenerSesion(idSesion.trim());
        } catch (StripeException e) {
            throw new IllegalArgumentException("No se ha encontrado ese pago en Stripe.");
        }

        Pago pago = buscarPagoDeLaSesion(sesion);
        if (!pago.getPaciente().getIdPaciente().equals(paciente.getIdPaciente())) {
            throw new IllegalArgumentException("Este pago no es tuyo.");
        }
        completarPago(sesion, pago);
        return resumir(pago);
    }

    // Avisos que manda Stripe a /api/pagos/webhook
    @Transactional
    public void procesarAvisoStripe(String cuerpo, String firma) {
        Event evento;
        try {
            evento = pagoStripe.leerEvento(cuerpo, firma);
        } catch (SignatureVerificationException e) {
            throw new IllegalArgumentException("La firma del aviso de Stripe no es válida.");
        }

        String tipo = evento.getType();
        boolean pagado = tipo.equals("checkout.session.completed")
                || tipo.equals("checkout.session.async_payment_succeeded");
        boolean fallido = tipo.equals("checkout.session.expired")
                || tipo.equals("checkout.session.async_payment_failed");
        if (!pagado && !fallido) {
            return; // El resto de avisos no nos interesan
        }

        Session sesionDelAviso = leerSesionDelEvento(evento);
        if (sesionDelAviso == null) {
            return;
        }
        try {
            // Se vuelve a pedir la sesión a Stripe para trabajar con su estado más reciente
            Session sesion = pagoStripe.obtenerSesion(sesionDelAviso.getId());
            Pago pago = buscarPagoDeLaSesion(sesion);
            if (pagado) {
                completarPago(sesion, pago);
            } else {
                anular(pago);
            }
        } catch (StripeException e) {
            // Si Stripe no responde, se devuelve error y Stripe vuelve a mandar el aviso más tarde
            throw new IllegalStateException("No se ha podido consultar el pago en Stripe.");
        }
    }

    private Session leerSesionDelEvento(Event evento) {
        try {
            StripeObject objeto = evento.getDataObjectDeserializer().deserializeUnsafe();
            return objeto instanceof Session ? (Session) objeto : null;
        } catch (Exception e) {
            return null;
        }
    }

    // Pasa la cita a confirmada y el pago a pagado. Si ya lo estaban, no hace nada.
    void completarPago(Session sesion, Pago pago) {
        if (!"pendiente".equals(pago.getEstado()) && !"fallido".equals(pago.getEstado())) {
            return;
        }
        String estadoStripe = sesion.getPaymentStatus();
        if (!"paid".equals(estadoStripe) && !"no_payment_required".equals(estadoStripe)) {
            return; // Todavía no está pagado
        }

        Cita cita = pago.getCita();
        if ("cancelada".equals(cita.getEstado())) {
            // Se canceló (o caducó) pero al final pagó: si la hora sigue libre se recupera la cita,
            // y si ya la ha cogido otro paciente se le devuelve el dinero.
            boolean ocupada = citaRepository.existsByProfesionalIdProfesionalAndFechaAndHoraAndEstadoNot(
                    cita.getProfesional().getIdProfesional(), cita.getFecha(), cita.getHora(), "cancelada");
            if (ocupada) {
                try {
                    pagoStripe.devolverPago(sesion.getPaymentIntent());
                } catch (StripeException e) {
                    throw new IllegalStateException("No se ha podido devolver el pago en Stripe.");
                }
                pago.setEstado("reembolsado");
                pago.setFechaPago(LocalDate.now());
                pagoRepository.save(pago);
                cita.setObservaciones("Pago devuelto: la hora ya estaba ocupada");
                citaRepository.save(cita);
                return;
            }
        }

        cita.setEstado("confirmada");
        cita.setObservaciones("Pagada con tarjeta (Stripe)");
        citaRepository.save(cita);

        pago.setEstado("pagado");
        pago.setFechaPago(LocalDate.now());
        pagoRepository.save(pago);
    }

    // ---------- 3. Cancelar ----------

    // Cuando el paciente pulsa "volver" en la página de Stripe
    @Transactional
    public Map<String, Object> cancelarPago(String token, Integer idPago) {
        Paciente paciente = obtenerPacienteAutenticado(token);
        Pago pago = pagoRepository.findByIdPagoAndPacienteIdPaciente(idPago, paciente.getIdPaciente())
                .orElseThrow(() -> new IllegalArgumentException("Pago no encontrado."));
        anular(pago);
        return resumir(pago);
    }

    // Solo se anulan los pagos que siguen pendientes
    void anular(Pago pago) {
        if (!"pendiente".equals(pago.getEstado())) {
            return;
        }
        pago.setEstado("fallido");
        pagoRepository.save(pago);

        Cita cita = pago.getCita();
        if (cita != null && "pendiente".equals(cita.getEstado())) {
            cita.setEstado("cancelada");
            cita.setObservaciones("Pago no completado");
            citaRepository.save(cita);
        }
    }

    // ---------- Auxiliares ----------

    private Pago buscarPagoDeLaSesion(Session sesion) {
        String idPago = sesion.getMetadata() != null ? sesion.getMetadata().get("idPago") : null;
        if (idPago == null) {
            throw new IllegalArgumentException("Ese pago no es de una cita de DesPreocúpate+.");
        }
        try {
            return pagoRepository.findById(Integer.valueOf(idPago))
                    .orElseThrow(() -> new IllegalArgumentException("Pago no encontrado."));
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Pago no encontrado.");
        }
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
