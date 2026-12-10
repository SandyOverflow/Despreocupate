package com.despreocupate.despreocupate.service;

import com.despreocupate.despreocupate.entity.Cita;
import com.despreocupate.despreocupate.entity.Mensaje;
import com.despreocupate.despreocupate.entity.Paciente;
import com.despreocupate.despreocupate.entity.Profesional;
import com.despreocupate.despreocupate.entity.Usuario;
import com.despreocupate.despreocupate.entity.Valoracion;
import com.despreocupate.despreocupate.repository.CitaRepository;
import com.despreocupate.despreocupate.repository.FotoUsuarioRepository;
import com.despreocupate.despreocupate.repository.MensajeRepository;
import com.despreocupate.despreocupate.repository.PacienteRepository;
import com.despreocupate.despreocupate.repository.PagoRepository;
import com.despreocupate.despreocupate.repository.ProfesionalRepository;
import com.despreocupate.despreocupate.repository.UsuarioRepository;
import com.despreocupate.despreocupate.repository.ValoracionRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

// Pruebas de mensajes, valoraciones, cuenta y videollamada.
// Igual que en PagoServiceTest, los repositorios son mocks y no hace falta base de datos.
class ComunicacionServicesTest {

    private static final String TOKEN_PACIENTE = "token-paciente";
    private static final String TOKEN_PROFESIONAL = "token-profesional";

    private AuthService authService;
    private PacienteRepository pacienteRepository;
    private ProfesionalRepository profesionalRepository;
    private CitaRepository citaRepository;

    private Usuario usuarioPaciente;
    private Usuario usuarioProfesional;
    private Paciente paciente;
    private Profesional profesional;

    @BeforeEach
    void preparar() {
        authService = mock(AuthService.class);
        pacienteRepository = mock(PacienteRepository.class);
        profesionalRepository = mock(ProfesionalRepository.class);
        citaRepository = mock(CitaRepository.class);

        usuarioPaciente = new Usuario();
        usuarioPaciente.setIdUsuario(1);
        usuarioPaciente.setRol("paciente");
        usuarioPaciente.setNombre("Laura");
        usuarioPaciente.setApellidos("Gómez");
        usuarioPaciente.setEmail("laura@correo.es");
        paciente = new Paciente();
        paciente.setIdPaciente(10);
        paciente.setUsuario(usuarioPaciente);

        usuarioProfesional = new Usuario();
        usuarioProfesional.setIdUsuario(2);
        usuarioProfesional.setRol("profesional");
        usuarioProfesional.setNombre("Alejandro");
        usuarioProfesional.setApellidos("Agud");
        usuarioProfesional.setEmail("alejandro@correo.es");
        profesional = new Profesional();
        profesional.setIdProfesional(7);
        profesional.setUsuario(usuarioProfesional);
        profesional.setEspecialidad("Psicología");
        profesional.setVerificado(true);

        when(authService.validarSesion(TOKEN_PACIENTE)).thenReturn(usuarioPaciente);
        when(authService.validarSesion(TOKEN_PROFESIONAL)).thenReturn(usuarioProfesional);
        when(pacienteRepository.findByUsuarioIdUsuario(1)).thenReturn(Optional.of(paciente));
        when(pacienteRepository.findById(10)).thenReturn(Optional.of(paciente));
        when(profesionalRepository.findByUsuarioIdUsuario(2)).thenReturn(Optional.of(profesional));
        when(profesionalRepository.findById(7)).thenReturn(Optional.of(profesional));
    }

    private Cita cita(LocalDate fecha, String tipo, String estado) {
        Cita cita = new Cita();
        cita.setIdCita(100);
        cita.setPaciente(paciente);
        cita.setProfesional(profesional);
        cita.setFecha(fecha);
        cita.setHora(LocalTime.of(10, 0));
        cita.setTipo(tipo);
        cita.setEstado(estado);
        return cita;
    }

    // ---------- Mensajes ----------

    private MensajeService mensajeService(MensajeRepository mensajeRepository) {
        return new MensajeService(authService, pacienteRepository, profesionalRepository,
                citaRepository, mensajeRepository, mock(FotoUsuarioRepository.class));
    }

    @Test
    void elPacienteEnviaUnMensajeASuProfesional() {
        MensajeRepository mensajeRepository = mock(MensajeRepository.class);
        Map<String, Object> respuesta = mensajeService(mensajeRepository).enviar(TOKEN_PACIENTE, 7, "  Hola, ¿qué tal?  ");

        ArgumentCaptor<Mensaje> guardado = ArgumentCaptor.forClass(Mensaje.class);
        verify(mensajeRepository).save(guardado.capture());
        assertEquals("Hola, ¿qué tal?", guardado.getValue().getContenido());
        assertEquals("paciente", guardado.getValue().getEmisor());
        assertFalse(guardado.getValue().getLeido());
        assertEquals(true, respuesta.get("yo"));
    }

    @Test
    void noSeEnvianMensajesVaciosNiDemasiadoLargos() {
        MensajeService servicio = mensajeService(mock(MensajeRepository.class));
        assertThrows(IllegalArgumentException.class, () -> servicio.enviar(TOKEN_PACIENTE, 7, "   "));
        assertThrows(IllegalArgumentException.class, () -> servicio.enviar(TOKEN_PACIENTE, 7, "a".repeat(2001)));
    }

    @Test
    void elProfesionalSoloEscribeASusPacientes() {
        MensajeRepository mensajeRepository = mock(MensajeRepository.class);
        // Sin citas ni mensajes anteriores con ese paciente
        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> mensajeService(mensajeRepository).enviar(TOKEN_PROFESIONAL, 10, "Hola"));
        assertTrue(error.getMessage().contains("tus pacientes"));
        verify(mensajeRepository, never()).save(any());
    }

    @Test
    void noSePuedeEscribirAUnProfesionalSinVerificarSinCita() {
        profesional.setVerificado(false);
        assertThrows(IllegalArgumentException.class,
                () -> mensajeService(mock(MensajeRepository.class)).enviar(TOKEN_PACIENTE, 7, "Hola"));
    }

    // ---------- Valoraciones ----------

    private ValoracionService valoracionService(ValoracionRepository valoracionRepository) {
        return new ValoracionService(authService, pacienteRepository, profesionalRepository,
                citaRepository, valoracionRepository);
    }

    @Test
    void soloSeValoraDespuesDeUnaSesion() {
        ValoracionRepository valoracionRepository = mock(ValoracionRepository.class);
        // La única cita es de mañana: todavía no puede valorar
        when(citaRepository.findByPacienteIdPacienteOrderByFechaAscHoraAsc(10))
                .thenReturn(List.of(cita(LocalDate.now().plusDays(1), "online", "confirmada")));

        assertThrows(IllegalArgumentException.class,
                () -> valoracionService(valoracionRepository).valorar(TOKEN_PACIENTE, 7, 5, "Muy bien"));
        verify(valoracionRepository, never()).save(any());
    }

    @Test
    void laPuntuacionTieneQueSerDeUnoACinco() {
        when(citaRepository.findByPacienteIdPacienteOrderByFechaAscHoraAsc(10))
                .thenReturn(List.of(cita(LocalDate.now().minusDays(3), "online", "confirmada")));
        ValoracionService servicio = valoracionService(mock(ValoracionRepository.class));

        assertThrows(IllegalArgumentException.class, () -> servicio.valorar(TOKEN_PACIENTE, 7, 0, null));
        assertThrows(IllegalArgumentException.class, () -> servicio.valorar(TOKEN_PACIENTE, 7, 6, null));
    }

    @Test
    void siYaHabiaValoradoSeActualizaLaMismaValoracion() {
        ValoracionRepository valoracionRepository = mock(ValoracionRepository.class);
        Valoracion anterior = new Valoracion();
        anterior.setIdValoracion(55);
        anterior.setPuntuacion(3);
        when(citaRepository.findByPacienteIdPacienteOrderByFechaAscHoraAsc(10))
                .thenReturn(List.of(cita(LocalDate.now().minusDays(3), "online", "confirmada")));
        when(valoracionRepository.findFirstByPacienteIdPacienteAndProfesionalIdProfesional(10, 7))
                .thenReturn(Optional.of(anterior));

        valoracionService(valoracionRepository).valorar(TOKEN_PACIENTE, 7, 5, "Ahora mejor");

        verify(valoracionRepository).save(anterior);
        assertEquals(55, anterior.getIdValoracion());
        assertEquals(5, anterior.getPuntuacion());
        assertEquals("Ahora mejor", anterior.getComentario());
    }

    @Test
    void laMediaSeRedondeaAUnDecimal() {
        ValoracionRepository valoracionRepository = mock(ValoracionRepository.class);
        Valoracion v1 = new Valoracion();
        v1.setPuntuacion(4);
        Valoracion v2 = new Valoracion();
        v2.setPuntuacion(5);
        Valoracion v3 = new Valoracion();
        v3.setPuntuacion(5);
        when(valoracionRepository.findByProfesionalIdProfesionalOrderByFechaDescIdValoracionDesc(7))
                .thenReturn(List.of(v1, v2, v3));

        Map<String, Object> resumen = valoracionService(valoracionRepository).resumenDe(7);

        assertEquals(3, resumen.get("total"));
        assertEquals("4.7", resumen.get("media").toString());
    }

    // ---------- Cuenta ----------

    private CuentaService cuentaService(UsuarioRepository usuarioRepository, FotoUsuarioRepository fotoRepository) {
        return new CuentaService(authService, usuarioRepository, fotoRepository,
                pacienteRepository, profesionalRepository, mock(PagoRepository.class));
    }

    @Test
    void cambiarContrasenaCompruebaLaActual() {
        BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();
        usuarioPaciente.setContrasenya(encoder.encode("Paciente2026"));
        UsuarioRepository usuarioRepository = mock(UsuarioRepository.class);
        CuentaService servicio = cuentaService(usuarioRepository, mock(FotoUsuarioRepository.class));

        assertThrows(IllegalArgumentException.class,
                () -> servicio.cambiarContrasena(TOKEN_PACIENTE, "otra", "NuevaClave1"));
        assertThrows(IllegalArgumentException.class,
                () -> servicio.cambiarContrasena(TOKEN_PACIENTE, "Paciente2026", "corta"));
        verify(usuarioRepository, never()).save(any());

        servicio.cambiarContrasena(TOKEN_PACIENTE, "Paciente2026", "NuevaClave1");
        verify(usuarioRepository).save(usuarioPaciente);
        assertTrue(encoder.matches("NuevaClave1", usuarioPaciente.getContrasenya()));
    }

    @Test
    void laFotoTieneQueSerUnaImagen() {
        FotoUsuarioRepository fotoRepository = mock(FotoUsuarioRepository.class);
        CuentaService servicio = cuentaService(mock(UsuarioRepository.class), fotoRepository);
        String pdf = "data:application/pdf;base64," + Base64.getEncoder().encodeToString("%PDF".getBytes());
        String png = "data:image/png;base64," + Base64.getEncoder().encodeToString(new byte[]{1, 2, 3});

        assertThrows(IllegalArgumentException.class, () -> servicio.guardarFoto(TOKEN_PACIENTE, pdf));
        assertThrows(IllegalArgumentException.class, () -> servicio.guardarFoto(TOKEN_PACIENTE, "no es una imagen"));

        servicio.guardarFoto(TOKEN_PACIENTE, png);
        verify(fotoRepository).save(any());
    }

    // ---------- Videollamada ----------

    private VideollamadaService videollamadaService() {
        return new VideollamadaService(authService, citaRepository, pacienteRepository, profesionalRepository);
    }

    @Test
    void laSalaEsSiempreLaMismaParaLaMismaCita() {
        Cita cita = cita(LocalDate.now().plusDays(2), "online", "confirmada");
        VideollamadaService servicio = videollamadaService();

        String sala = servicio.nombreSala(cita);
        assertEquals(sala, servicio.nombreSala(cita));
        assertTrue(sala.matches("DesPreocupate-[0-9a-f]{20}"));

        cita.setHora(LocalTime.of(11, 0));
        assertNotEquals(sala, servicio.nombreSala(cita));
    }

    @Test
    void lasCitasPresencialesOPendientesNoTienenVideollamada() {
        Cita presencial = cita(LocalDate.now().plusDays(2), "presencial", "confirmada");
        when(citaRepository.findById(100)).thenReturn(Optional.of(presencial));
        assertThrows(IllegalArgumentException.class, () -> videollamadaService().salaDeCita(TOKEN_PACIENTE, 100));

        presencial.setTipo("online");
        presencial.setEstado("pendiente");
        assertThrows(IllegalArgumentException.class, () -> videollamadaService().salaDeCita(TOKEN_PACIENTE, 100));
    }

    @Test
    void laUrlLlevaLaSalaYElNombreDeQuienEntra() {
        when(citaRepository.findById(100)).thenReturn(Optional.of(cita(LocalDate.now(), "online", "confirmada")));

        Map<String, Object> datos = videollamadaService().salaDeCita(TOKEN_PROFESIONAL, 100);

        String url = (String) datos.get("url");
        assertTrue(url.startsWith("https://meet.jit.si/" + datos.get("sala")));
        assertTrue(url.contains("Alejandro%20Agud"));
    }

    @Test
    void otraPersonaNoPuedeEntrarEnLaSala() {
        Usuario intruso = new Usuario();
        intruso.setIdUsuario(99);
        intruso.setRol("paciente");
        when(authService.validarSesion("token-intruso")).thenReturn(intruso);
        when(citaRepository.findById(100)).thenReturn(Optional.of(cita(LocalDate.now(), "online", "confirmada")));

        assertThrows(IllegalArgumentException.class, () -> videollamadaService().salaDeCita("token-intruso", 100));
    }
}
