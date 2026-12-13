package com.despreocupate.despreocupate.service;

import com.despreocupate.despreocupate.entity.Profesional;
import com.despreocupate.despreocupate.entity.Usuario;
import com.despreocupate.despreocupate.repository.DocumentoProfesionalRepository;
import com.despreocupate.despreocupate.repository.FotoUsuarioRepository;
import com.despreocupate.despreocupate.repository.PacienteRepository;
import com.despreocupate.despreocupate.repository.ProfesionalRepository;
import com.despreocupate.despreocupate.repository.SesionRepository;
import com.despreocupate.despreocupate.repository.UsuarioRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import java.time.LocalDate;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

// Pruebas de la cancelación de cuentas de profesional desde el panel del administrador.
// Igual que en el resto de pruebas de servicios, los repositorios son mocks y no hace falta base de datos.
class CancelacionProfesionalTest {

    private static final String TOKEN_ADMIN = "token-admin";
    private static final String CONTRASENA = "Profesional2026";

    private AuthService authService;
    private ProfesionalRepository profesionalRepository;
    private SesionRepository sesionRepository;
    private UsuarioRepository usuarioRepository;
    private AdminService adminService;

    private Usuario usuarioProfesional;
    private Profesional profesional;

    @BeforeEach
    void preparar() {
        authService = mock(AuthService.class);
        profesionalRepository = mock(ProfesionalRepository.class);
        sesionRepository = mock(SesionRepository.class);
        usuarioRepository = mock(UsuarioRepository.class);
        DocumentoProfesionalRepository documentoRepository = mock(DocumentoProfesionalRepository.class);
        FotoUsuarioRepository fotoRepository = mock(FotoUsuarioRepository.class);

        Usuario admin = new Usuario();
        admin.setIdUsuario(99);
        admin.setRol("admin");
        when(authService.validarSesion(TOKEN_ADMIN)).thenReturn(admin);

        usuarioProfesional = new Usuario();
        usuarioProfesional.setIdUsuario(2);
        usuarioProfesional.setRol("profesional");
        usuarioProfesional.setNombre("Andrés");
        usuarioProfesional.setApellidos("Molina");
        usuarioProfesional.setEmail("andres@correo.es");
        usuarioProfesional.setContrasenya(new BCryptPasswordEncoder().encode(CONTRASENA));

        profesional = new Profesional();
        profesional.setIdProfesional(7);
        profesional.setUsuario(usuarioProfesional);
        profesional.setVerificado(true);
        profesional.setCancelado(false);

        when(profesionalRepository.findById(7)).thenReturn(Optional.of(profesional));
        when(profesionalRepository.findByUsuarioIdUsuario(2)).thenReturn(Optional.of(profesional));
        when(profesionalRepository.save(any(Profesional.class))).thenAnswer(invocacion -> invocacion.getArgument(0));
        when(usuarioRepository.findByEmail("andres@correo.es")).thenReturn(Optional.of(usuarioProfesional));

        adminService = new AdminService(authService, profesionalRepository, documentoRepository, fotoRepository, sesionRepository);
    }

    @Test
    void cancelarGuardaElMotivoQuitaLaVerificacionYCierraSesiones() {
        Map<String, Object> resultado = adminService.cancelarCuenta(TOKEN_ADMIN, 7, "  El número de colegiado no existe.  ");

        assertTrue(profesional.getCancelado());
        assertFalse(profesional.getVerificado());
        assertEquals("El número de colegiado no existe.", profesional.getMotivoCancelacion());
        assertEquals(LocalDate.now(), profesional.getFechaCancelacion());
        assertEquals(true, resultado.get("cancelado"));
        verify(sesionRepository).deleteByUsuarioIdUsuario(2);
    }

    @Test
    void cancelarSinMotivoNoHaceNada() {
        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> adminService.cancelarCuenta(TOKEN_ADMIN, 7, "   "));

        assertEquals("Escribe el motivo de la cancelación.", error.getMessage());
        assertFalse(profesional.getCancelado());
        verify(profesionalRepository, never()).save(any());
        verify(sesionRepository, never()).deleteByUsuarioIdUsuario(any());
    }

    @Test
    void cancelarConMotivoDemasiadoLargoFalla() {
        String motivo = "x".repeat(AdminService.MAXIMO_MOTIVO + 1);

        assertThrows(IllegalArgumentException.class, () -> adminService.cancelarCuenta(TOKEN_ADMIN, 7, motivo));
        assertFalse(profesional.getCancelado());
    }

    @Test
    void soloElAdministradorPuedeCancelar() {
        when(authService.validarSesion("token-profesional")).thenReturn(usuarioProfesional);

        assertThrows(IllegalArgumentException.class,
                () -> adminService.cancelarCuenta("token-profesional", 7, "Motivo"));
        assertFalse(profesional.getCancelado());
    }

    @Test
    void reactivarBorraElMotivoYVuelveAPendiente() {
        adminService.cancelarCuenta(TOKEN_ADMIN, 7, "Documento ilegible.");

        adminService.reactivarCuenta(TOKEN_ADMIN, 7);

        assertFalse(profesional.getCancelado());
        assertFalse(profesional.getVerificado());
        assertNull(profesional.getMotivoCancelacion());
        assertNull(profesional.getFechaCancelacion());
    }

    @Test
    void noSePuedeVerificarUnaCuentaCancelada() {
        adminService.cancelarCuenta(TOKEN_ADMIN, 7, "Documento ilegible.");

        assertThrows(IllegalArgumentException.class, () -> adminService.cambiarVerificacion(TOKEN_ADMIN, 7, true));
        assertFalse(profesional.getVerificado());
    }

    @Test
    void elProfesionalCanceladoNoPuedeEntrarYVeElMotivo() {
        AuthService authReal = new AuthService(usuarioRepository, mock(PacienteRepository.class),
                profesionalRepository, sesionRepository, mock(DocumentoProfesionalRepository.class));
        profesional.setCancelado(true);
        profesional.setMotivoCancelacion("El número de colegiado no existe.");

        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> authReal.login("andres@correo.es", CONTRASENA));

        assertEquals("Tu cuenta de profesional ha sido cancelada. Motivo: El número de colegiado no existe.",
                error.getMessage());
        verify(sesionRepository, never()).save(any());
    }

    @Test
    void conContrasenaIncorrectaNoSeMuestraElMotivo() {
        AuthService authReal = new AuthService(usuarioRepository, mock(PacienteRepository.class),
                profesionalRepository, sesionRepository, mock(DocumentoProfesionalRepository.class));
        profesional.setCancelado(true);
        profesional.setMotivoCancelacion("Motivo privado.");

        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> authReal.login("andres@correo.es", "otra-contrasena"));

        assertEquals("Credenciales no válidas.", error.getMessage());
    }
}
