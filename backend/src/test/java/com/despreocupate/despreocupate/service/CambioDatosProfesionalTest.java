package com.despreocupate.despreocupate.service;

import com.despreocupate.despreocupate.entity.Profesional;
import com.despreocupate.despreocupate.entity.Usuario;
import com.despreocupate.despreocupate.repository.CitaRepository;
import com.despreocupate.despreocupate.repository.DocumentoProfesionalRepository;
import com.despreocupate.despreocupate.repository.FotoUsuarioRepository;
import com.despreocupate.despreocupate.repository.HistorialBienestarRepository;
import com.despreocupate.despreocupate.repository.PacienteRepository;
import com.despreocupate.despreocupate.repository.ProfesionalRepository;
import com.despreocupate.despreocupate.repository.SesionRepository;
import com.despreocupate.despreocupate.repository.UsuarioRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

// Cambios de datos del profesional: los personales van directos, los profesionales los aprueba el admin
class CambioDatosProfesionalTest {

    private static final String TOKEN_ADMIN = "token-admin";
    private static final String TOKEN_PROFESIONAL = "token-profesional";

    private AuthService authService;
    private UsuarioRepository usuarioRepository;
    private ProfesionalRepository profesionalRepository;
    private ProfesionalService profesionalService;
    private AdminService adminService;

    private Usuario usuarioProfesional;
    private Profesional profesional;

    @BeforeEach
    void preparar() {
        usuarioRepository = mock(UsuarioRepository.class);
        profesionalRepository = mock(ProfesionalRepository.class);
        // AuthService real para probar el cambio de correo, sin el resto de dependencias
        authService = spy(new AuthService(usuarioRepository, null, null, null, null));

        Usuario admin = new Usuario();
        admin.setIdUsuario(99);
        admin.setRol("admin");
        doReturn(admin).when(authService).validarSesion(TOKEN_ADMIN);

        usuarioProfesional = new Usuario();
        usuarioProfesional.setIdUsuario(2);
        usuarioProfesional.setRol("profesional");
        usuarioProfesional.setNombre("Andrés");
        usuarioProfesional.setApellidos("Molina");
        usuarioProfesional.setEmail("andres@correo.es");
        doReturn(usuarioProfesional).when(authService).validarSesion(TOKEN_PROFESIONAL);

        profesional = new Profesional();
        profesional.setIdProfesional(7);
        profesional.setUsuario(usuarioProfesional);
        profesional.setVerificado(true);
        profesional.setCancelado(false);
        profesional.setCambioPendiente(false);
        profesional.setEspecialidad("Psicología");
        profesional.setTitulacion("Grado en Psicología");
        profesional.setNumeroColegiado("M-12345");
        profesional.setAnyosExperiencia(5);
        profesional.setCiudad("Madrid");

        when(profesionalRepository.findById(7)).thenReturn(Optional.of(profesional));
        when(profesionalRepository.findByUsuarioIdUsuario(2)).thenReturn(Optional.of(profesional));
        when(profesionalRepository.save(any(Profesional.class))).thenAnswer(invocacion -> invocacion.getArgument(0));

        profesionalService = new ProfesionalService(authService, usuarioRepository, profesionalRepository,
                mock(PacienteRepository.class), mock(CitaRepository.class),
                mock(HistorialBienestarRepository.class), mock(FotoUsuarioRepository.class));
        adminService = new AdminService(authService, profesionalRepository, mock(DocumentoProfesionalRepository.class),
                mock(FotoUsuarioRepository.class), mock(SesionRepository.class));
    }

    @Test
    void losDatosPersonalesSeCambianDirectamente() {
        profesionalService.actualizarPerfil(TOKEN_PROFESIONAL, "Andrés", "Molina Ruiz", "Nuevo@Correo.es", "600111222", "Sevilla");

        assertEquals("Molina Ruiz", usuarioProfesional.getApellidos());
        assertEquals("nuevo@correo.es", usuarioProfesional.getEmail());
        assertEquals("600111222", usuarioProfesional.getTelefono());
        assertEquals("Sevilla", profesional.getCiudad());
    }

    @Test
    void noSePuedePonerElCorreoDeOtraCuenta() {
        when(usuarioRepository.existsByEmail("laura@correo.es")).thenReturn(true);

        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> profesionalService.actualizarPerfil(TOKEN_PROFESIONAL, null, null, "laura@correo.es", null, null));

        assertEquals("Ya existe una cuenta con ese correo electrónico.", error.getMessage());
        assertEquals("andres@correo.es", usuarioProfesional.getEmail());
    }

    @Test
    void dejarElMismoCorreoNoDaError() {
        when(usuarioRepository.existsByEmail("andres@correo.es")).thenReturn(true);

        profesionalService.actualizarPerfil(TOKEN_PROFESIONAL, null, null, "andres@correo.es", null, null);

        assertEquals("andres@correo.es", usuarioProfesional.getEmail());
    }

    @Test
    void unCorreoMalEscritoSeRechaza() {
        assertThrows(IllegalArgumentException.class,
                () -> profesionalService.actualizarPerfil(TOKEN_PROFESIONAL, null, null, "andres-correo", null, null));
    }

    @Test
    void pedirUnCambioNoTocaLosDatosHastaQueSeAprueba() {
        Map<String, Object> perfil = profesionalService.solicitarCambio(TOKEN_PROFESIONAL, "Nutrición", "Grado en Nutrición", "", 6);

        assertEquals("Psicología", profesional.getEspecialidad());
        assertEquals("Grado en Psicología", profesional.getTitulacion());
        assertTrue(profesional.getCambioPendiente());
        assertEquals("Nutrición", profesional.getEspecialidadNueva());
        assertNull(profesional.getNumeroColegiadoNuevo());
        assertEquals(LocalDate.now(), profesional.getFechaSolicitudCambio());
        assertNotNull(perfil.get("cambioPendiente"));
    }

    @Test
    void soloSeAceptanLasEspecialidadesDeLaLista() {
        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> profesionalService.solicitarCambio(TOKEN_PROFESIONAL, "Medicina general", "Grado", null, 6));

        assertTrue(error.getMessage().startsWith("Elige una especialidad"));
        assertFalse(profesional.getCambioPendiente());
    }

    @Test
    void sinCambiosNoSeEnviaNada() {
        assertThrows(IllegalArgumentException.class,
                () -> profesionalService.solicitarCambio(TOKEN_PROFESIONAL, "Psicología", "Grado en Psicología", "M-12345", 5));
        assertFalse(profesional.getCambioPendiente());
    }

    @Test
    void losAnyosDeExperienciaTienenUnLimite() {
        assertThrows(IllegalArgumentException.class,
                () -> profesionalService.solicitarCambio(TOKEN_PROFESIONAL, "Psicología", "Grado en Psicología", "M-12345", 80));
    }

    @Test
    void alAprobarSeAplicanLosDatosNuevos() {
        profesionalService.solicitarCambio(TOKEN_PROFESIONAL, "Nutrición", "Grado en Nutrición", null, 6);

        adminService.aprobarCambio(TOKEN_ADMIN, 7);

        assertEquals("Nutrición", profesional.getEspecialidad());
        assertEquals("Grado en Nutrición", profesional.getTitulacion());
        assertNull(profesional.getNumeroColegiado());
        assertEquals(6, profesional.getAnyosExperiencia());
        assertFalse(profesional.getCambioPendiente());
        assertNull(profesional.getEspecialidadNueva());
    }

    @Test
    void alRechazarSeQuedanLosDatosDeAntesYSeGuardaElMotivo() {
        profesionalService.solicitarCambio(TOKEN_PROFESIONAL, "Nutrición", "Grado en Nutrición", null, 6);

        Map<String, Object> resultado = adminService.rechazarCambio(TOKEN_ADMIN, 7, "  La titulación no aparece en el documento.  ");

        assertEquals("Psicología", profesional.getEspecialidad());
        assertFalse(profesional.getCambioPendiente());
        assertEquals("La titulación no aparece en el documento.", profesional.getMotivoRechazoCambio());
        assertNull(resultado.get("cambioPendiente"));
    }

    @Test
    void rechazarSinMotivoNoHaceNada() {
        profesionalService.solicitarCambio(TOKEN_PROFESIONAL, "Nutrición", "Grado en Nutrición", null, 6);

        assertThrows(IllegalArgumentException.class, () -> adminService.rechazarCambio(TOKEN_ADMIN, 7, "  "));
        assertTrue(profesional.getCambioPendiente());
    }

    @Test
    void noSeApruebaNadaSiNoHayCambioPendiente() {
        assertThrows(IllegalArgumentException.class, () -> adminService.aprobarCambio(TOKEN_ADMIN, 7));
    }

    @Test
    void elProfesionalPuedeRetirarSuSolicitud() {
        profesionalService.solicitarCambio(TOKEN_PROFESIONAL, "Nutrición", "Grado en Nutrición", null, 6);

        profesionalService.retirarCambio(TOKEN_PROFESIONAL);

        assertFalse(profesional.getCambioPendiente());
        assertEquals("Psicología", profesional.getEspecialidad());
    }

    @Test
    void unaSolicitudNuevaBorraElMotivoDelRechazoAnterior() {
        profesional.setMotivoRechazoCambio("Faltaba el documento.");

        profesionalService.solicitarCambio(TOKEN_PROFESIONAL, "Nutrición", "Grado en Nutrición", null, 6);

        assertNull(profesional.getMotivoRechazoCambio());
    }
}
