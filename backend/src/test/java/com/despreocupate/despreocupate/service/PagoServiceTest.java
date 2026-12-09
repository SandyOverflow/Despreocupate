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
import com.stripe.model.checkout.Session;
import com.stripe.param.checkout.SessionCreateParams;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

// Pruebas de la reserva con pago por Stripe. No se conecta ni a la base de datos ni a Stripe:
// los repositorios y la clase PagoStripe son "mocks" de Mockito.
class PagoServiceTest {

    private static final String TOKEN = "token-de-prueba";
    private static final String MANANA = LocalDate.now().plusDays(1).toString();

    private AuthService authService;
    private PacienteRepository pacienteRepository;
    private ProfesionalRepository profesionalRepository;
    private CitaRepository citaRepository;
    private PagoRepository pagoRepository;
    private PagoStripe pagoStripe;
    private PagoService pagoService;

    private Paciente paciente;
    private Profesional profesional;

    @BeforeEach
    void preparar() throws Exception {
        authService = mock(AuthService.class);
        pacienteRepository = mock(PacienteRepository.class);
        profesionalRepository = mock(ProfesionalRepository.class);
        citaRepository = mock(CitaRepository.class);
        pagoRepository = mock(PagoRepository.class);
        pagoStripe = mock(PagoStripe.class);
        pagoService = new PagoService(authService, pacienteRepository, profesionalRepository,
                citaRepository, pagoRepository, pagoStripe, "https://despreocupate.example/");

        Usuario usuarioPaciente = new Usuario();
        usuarioPaciente.setIdUsuario(1);
        usuarioPaciente.setRol("paciente");
        usuarioPaciente.setEmail("laura@correo.es");
        paciente = new Paciente();
        paciente.setIdPaciente(10);
        paciente.setUsuario(usuarioPaciente);

        Usuario usuarioProfesional = new Usuario();
        usuarioProfesional.setNombre("Alejandro");
        usuarioProfesional.setApellidos("Agud");
        profesional = new Profesional();
        profesional.setIdProfesional(7);
        profesional.setUsuario(usuarioProfesional);
        profesional.setEspecialidad("Psicología");
        profesional.setVerificado(true);
        profesional.setPrecioHora(new BigDecimal("45.00"));

        when(authService.validarSesion(TOKEN)).thenReturn(usuarioPaciente);
        when(pacienteRepository.findByUsuarioIdUsuario(1)).thenReturn(Optional.of(paciente));
        when(profesionalRepository.findById(7)).thenReturn(Optional.of(profesional));
        when(citaRepository.findByProfesionalIdProfesionalAndFechaAndHoraAndEstadoNot(
                eq(7), any(), any(), eq("cancelada"))).thenReturn(List.of());

        // Al guardar, la base de datos les daría un id
        when(citaRepository.save(any(Cita.class))).thenAnswer(invocacion -> {
            Cita cita = invocacion.getArgument(0);
            if (cita.getIdCita() == null) { cita.setIdCita(50); }
            return cita;
        });
        when(pagoRepository.save(any(Pago.class))).thenAnswer(invocacion -> {
            Pago pago = invocacion.getArgument(0);
            if (pago.getIdPago() == null) { pago.setIdPago(99); }
            return pago;
        });

        when(pagoStripe.estaConfigurado()).thenReturn(true);
        Session sesionCreada = new Session();
        sesionCreada.setUrl("https://checkout.stripe.com/c/pay/cs_test_123");
        when(pagoStripe.crearSesion(any(SessionCreateParams.class))).thenReturn(sesionCreada);
    }

    // Un pago pendiente de una cita pendiente, como el que deja iniciarPago
    private Pago pagoPendiente() {
        Cita cita = new Cita();
        cita.setIdCita(50);
        cita.setPaciente(paciente);
        cita.setProfesional(profesional);
        cita.setFecha(LocalDate.now().plusDays(1));
        cita.setHora(LocalTime.of(10, 0));
        cita.setTipo("online");
        cita.setEstado("pendiente");

        Pago pago = new Pago();
        pago.setIdPago(99);
        pago.setPaciente(paciente);
        pago.setProfesional(profesional);
        pago.setCita(cita);
        pago.setCantidad(new BigDecimal("45.00"));
        pago.setEstado("pendiente");
        when(pagoRepository.findById(99)).thenReturn(Optional.of(pago));
        when(pagoRepository.findByIdPagoAndPacienteIdPaciente(99, 10)).thenReturn(Optional.of(pago));
        return pago;
    }

    private Session sesionDeStripe(String estadoDelPago) throws Exception {
        Session sesion = new Session();
        sesion.setId("cs_test_123");
        sesion.setPaymentStatus(estadoDelPago);
        sesion.setPaymentIntent("pi_test_456");
        sesion.setMetadata(Map.of("idPago", "99"));
        when(pagoStripe.obtenerSesion("cs_test_123")).thenReturn(sesion);
        return sesion;
    }

    @Test
    void alEmpezarElPagoLaCitaYElPagoQuedanPendientesYSeDevuelveLaUrlDeStripe() {
        Map<String, Object> respuesta = pagoService.iniciarPago(TOKEN, 7, MANANA, "10:00:00", "presencial");

        ArgumentCaptor<Pago> pagoGuardado = ArgumentCaptor.forClass(Pago.class);
        verify(pagoRepository).save(pagoGuardado.capture());
        Pago pago = pagoGuardado.getValue();

        assertEquals("pendiente", pago.getEstado());
        assertEquals(new BigDecimal("45.00"), pago.getCantidad());
        assertEquals("pendiente", pago.getCita().getEstado());
        assertEquals("presencial", pago.getCita().getTipo());
        assertEquals("https://checkout.stripe.com/c/pay/cs_test_123", respuesta.get("url"));
    }

    @Test
    void aStripeSeLeMandaElPrecioEnCentimosYLasDireccionesDeVuelta() throws Exception {
        pagoService.iniciarPago(TOKEN, 7, MANANA, "10:00:00", "online");

        ArgumentCaptor<SessionCreateParams> parametros = ArgumentCaptor.forClass(SessionCreateParams.class);
        verify(pagoStripe).crearSesion(parametros.capture());
        SessionCreateParams enviados = parametros.getValue();

        assertEquals(4500L, enviados.getLineItems().get(0).getPriceData().getUnitAmount());
        assertEquals("eur", enviados.getLineItems().get(0).getPriceData().getCurrency());
        assertEquals("99", enviados.getMetadata().get("idPago"));
        assertEquals("https://despreocupate.example/paciente/pago-exitoso.html?session_id={CHECKOUT_SESSION_ID}",
                enviados.getSuccessUrl());
        assertEquals("https://despreocupate.example/paciente/pago.html?cancelado=99", enviados.getCancelUrl());
        assertNotNull(enviados.getExpiresAt());
    }

    @Test
    void noSePuedeReservarUnaHoraQueYaTieneOtroPaciente() throws Exception {
        Paciente otroPaciente = new Paciente();
        otroPaciente.setIdPaciente(11);
        Cita citaDeOtro = new Cita();
        citaDeOtro.setPaciente(otroPaciente);
        citaDeOtro.setEstado("confirmada");
        when(citaRepository.findByProfesionalIdProfesionalAndFechaAndHoraAndEstadoNot(
                eq(7), any(), any(), eq("cancelada"))).thenReturn(List.of(citaDeOtro));

        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> pagoService.iniciarPago(TOKEN, 7, MANANA, "10:00:00", "online"));
        assertTrue(error.getMessage().contains("ya está reservada"));
        verify(pagoStripe, never()).crearSesion(any());
    }

    @Test
    void siElMismoPacienteVuelveAIntentarloSeAnulaSuPagoAMedias() {
        Pago anterior = pagoPendiente();
        when(citaRepository.findByProfesionalIdProfesionalAndFechaAndHoraAndEstadoNot(
                eq(7), any(), any(), eq("cancelada"))).thenReturn(List.of(anterior.getCita()));
        when(pagoRepository.findFirstByCitaIdCita(50)).thenReturn(Optional.of(anterior));

        Map<String, Object> respuesta = pagoService.iniciarPago(TOKEN, 7, MANANA, "10:00:00", "online");

        assertEquals("fallido", anterior.getEstado());
        assertEquals("cancelada", anterior.getCita().getEstado());
        assertNotNull(respuesta.get("url"));
    }

    @Test
    void sinLaClaveDeStripeNoSeGuardaNada() {
        when(pagoStripe.estaConfigurado()).thenReturn(false);

        assertThrows(IllegalStateException.class,
                () -> pagoService.iniciarPago(TOKEN, 7, MANANA, "10:00:00", "online"));
        verify(citaRepository, never()).save(any());
        verify(pagoRepository, never()).save(any());
    }

    @Test
    void noSePuedeReservarConUnProfesionalSinVerificar() {
        profesional.setVerificado(false);
        assertThrows(IllegalArgumentException.class,
                () -> pagoService.iniciarPago(TOKEN, 7, MANANA, "10:00:00", "online"));
    }

    @Test
    void noSePuedeReservarParaHoy() {
        assertThrows(IllegalArgumentException.class,
                () -> pagoService.iniciarPago(TOKEN, 7, LocalDate.now().toString(), "10:00:00", "online"));
    }

    @Test
    void unProfesionalNoPuedeReservar() {
        Usuario usuarioProfesional = new Usuario();
        usuarioProfesional.setIdUsuario(2);
        usuarioProfesional.setRol("profesional");
        when(authService.validarSesion("token-profesional")).thenReturn(usuarioProfesional);

        assertThrows(IllegalArgumentException.class,
                () -> pagoService.iniciarPago("token-profesional", 7, MANANA, "10:00:00", "online"));
    }

    @Test
    void cuandoStripeConfirmaElPagoLaCitaQuedaConfirmada() throws Exception {
        Pago pago = pagoPendiente();
        sesionDeStripe("paid");

        Map<String, Object> resumen = pagoService.confirmarPago(TOKEN, "cs_test_123");

        assertEquals("pagado", pago.getEstado());
        assertEquals(LocalDate.now(), pago.getFechaPago());
        assertEquals("confirmada", pago.getCita().getEstado());
        assertEquals("Alejandro Agud", resumen.get("profesionalNombre"));

        // Si se confirma otra vez (por ejemplo, llega también el aviso de Stripe) no cambia nada
        pagoService.confirmarPago(TOKEN, "cs_test_123");
        verify(pagoRepository, times(1)).save(pago);
    }

    @Test
    void siTodaviaNoEstaPagadoSigueTodoPendiente() throws Exception {
        Pago pago = pagoPendiente();
        sesionDeStripe("unpaid");

        pagoService.confirmarPago(TOKEN, "cs_test_123");

        assertEquals("pendiente", pago.getEstado());
        assertEquals("pendiente", pago.getCita().getEstado());
    }

    @Test
    void unPacienteNoPuedeVerElPagoDeOtro() throws Exception {
        Pago pago = pagoPendiente();
        Paciente otroPaciente = new Paciente();
        otroPaciente.setIdPaciente(11);
        pago.setPaciente(otroPaciente);
        sesionDeStripe("paid");

        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> pagoService.confirmarPago(TOKEN, "cs_test_123"));
        assertTrue(error.getMessage().contains("no es tuyo"));
        assertEquals("pendiente", pago.getEstado());
    }

    @Test
    void alCancelarElPagoLaHoraVuelveAQuedarLibre() {
        Pago pago = pagoPendiente();

        pagoService.cancelarPago(TOKEN, 99);

        assertEquals("fallido", pago.getEstado());
        assertEquals("cancelada", pago.getCita().getEstado());
    }

    @Test
    void siPagaDespuesDeCancelarYLaHoraYaEstaOcupadaSeLeDevuelveElDinero() throws Exception {
        Pago pago = pagoPendiente();
        pagoService.cancelarPago(TOKEN, 99);
        when(citaRepository.existsByProfesionalIdProfesionalAndFechaAndHoraAndEstadoNot(
                eq(7), any(), any(), eq("cancelada"))).thenReturn(true);
        sesionDeStripe("paid");

        pagoService.confirmarPago(TOKEN, "cs_test_123");

        verify(pagoStripe).devolverPago("pi_test_456");
        assertEquals("reembolsado", pago.getEstado());
        assertEquals("cancelada", pago.getCita().getEstado());
    }

    @Test
    void unAvisoConFirmaFalsaSeRechaza() throws Exception {
        when(pagoStripe.leerEvento(anyString(), anyString()))
                .thenThrow(new com.stripe.exception.SignatureVerificationException("firma", "cabecera"));

        assertThrows(IllegalArgumentException.class,
                () -> pagoService.procesarAvisoStripe("{}", "firma-falsa"));
    }
}
