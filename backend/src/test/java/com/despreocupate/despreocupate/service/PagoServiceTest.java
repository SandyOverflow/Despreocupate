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
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

// Pruebas de la reserva con pago. No se conecta a la base de datos:
// los repositorios son "mocks" de Mockito.
class PagoServiceTest {

    private static final String TOKEN = "token-de-prueba";
    private static final String MANANA = LocalDate.now().plusDays(1).toString();

    private AuthService authService;
    private PacienteRepository pacienteRepository;
    private ProfesionalRepository profesionalRepository;
    private CitaRepository citaRepository;
    private PagoRepository pagoRepository;
    private PagoService pagoService;

    private Usuario usuarioPaciente;
    private Profesional profesional;

    @BeforeEach
    void preparar() {
        authService = mock(AuthService.class);
        pacienteRepository = mock(PacienteRepository.class);
        profesionalRepository = mock(ProfesionalRepository.class);
        citaRepository = mock(CitaRepository.class);
        pagoRepository = mock(PagoRepository.class);
        pagoService = new PagoService(authService, pacienteRepository, profesionalRepository,
                citaRepository, pagoRepository);

        usuarioPaciente = new Usuario();
        usuarioPaciente.setIdUsuario(1);
        usuarioPaciente.setRol("paciente");
        Paciente paciente = new Paciente();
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
        when(citaRepository.save(any(Cita.class))).thenAnswer(invocacion -> invocacion.getArgument(0));
        when(pagoRepository.save(any(Pago.class))).thenAnswer(invocacion -> invocacion.getArgument(0));
    }

    @Test
    void laReservaGuardaLaCitaConfirmadaYElPagoConLaTarifaDelProfesional() {
        Map<String, Object> resumen = pagoService.reservarYPagar(TOKEN, 7, MANANA, "10:00:00", "presencial");

        ArgumentCaptor<Pago> pagoGuardado = ArgumentCaptor.forClass(Pago.class);
        verify(pagoRepository).save(pagoGuardado.capture());
        Pago pago = pagoGuardado.getValue();

        assertEquals("pagado", pago.getEstado());
        assertEquals(new BigDecimal("45.00"), pago.getCantidad());
        assertEquals(LocalDate.now(), pago.getFechaPago());
        assertEquals("confirmada", pago.getCita().getEstado());
        assertEquals("presencial", pago.getCita().getTipo());
        assertEquals("Alejandro Agud", resumen.get("profesionalNombre"));
    }

    @Test
    void noSePuedeReservarUnaHoraOcupada() {
        when(citaRepository.existsByProfesionalIdProfesionalAndFechaAndHoraAndEstadoNot(
                eq(7), any(), any(), eq("cancelada"))).thenReturn(true);

        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> pagoService.reservarYPagar(TOKEN, 7, MANANA, "10:00:00", "online"));

        assertTrue(error.getMessage().contains("ya está reservada"));
        verify(citaRepository, never()).save(any());
        verify(pagoRepository, never()).save(any());
    }

    @Test
    void noSePuedeReservarConUnProfesionalSinVerificar() {
        profesional.setVerificado(false);

        assertThrows(IllegalArgumentException.class,
                () -> pagoService.reservarYPagar(TOKEN, 7, MANANA, "10:00:00", "online"));
        verify(pagoRepository, never()).save(any());
    }

    @Test
    void noSePuedeReservarParaHoyNiParaUnDiaPasado() {
        String hoy = LocalDate.now().toString();
        String ayer = LocalDate.now().minusDays(1).toString();

        assertThrows(IllegalArgumentException.class,
                () -> pagoService.reservarYPagar(TOKEN, 7, hoy, "10:00:00", "online"));
        assertThrows(IllegalArgumentException.class,
                () -> pagoService.reservarYPagar(TOKEN, 7, ayer, "10:00:00", "online"));
    }

    @Test
    void laModalidadSoloPuedeSerOnlineOPresencial() {
        assertThrows(IllegalArgumentException.class,
                () -> pagoService.reservarYPagar(TOKEN, 7, MANANA, "10:00:00", "a domicilio"));
    }

    @Test
    void unProfesionalNoPuedeReservarComoPaciente() {
        usuarioPaciente.setRol("profesional");

        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> pagoService.reservarYPagar(TOKEN, 7, MANANA, "10:00:00", "online"));

        assertTrue(error.getMessage().contains("rol de paciente"));
    }

    @Test
    void unaFechaMalEscritaDaUnErrorClaro() {
        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> pagoService.reservarYPagar(TOKEN, 7, "15/01/2027", "10:00:00", "online"));

        assertEquals("La fecha o la hora no son válidas.", error.getMessage());
    }
}
