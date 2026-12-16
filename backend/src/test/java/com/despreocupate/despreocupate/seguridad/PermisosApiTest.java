package com.despreocupate.despreocupate.seguridad;

import com.despreocupate.despreocupate.config.SecurityConfig;
import com.despreocupate.despreocupate.entity.Cita;
import com.despreocupate.despreocupate.entity.Paciente;
import com.despreocupate.despreocupate.entity.Profesional;
import com.despreocupate.despreocupate.entity.Sesion;
import com.despreocupate.despreocupate.entity.Usuario;
import com.despreocupate.despreocupate.repository.CitaRepository;
import com.despreocupate.despreocupate.repository.DocumentoProfesionalRepository;
import com.despreocupate.despreocupate.repository.FotoUsuarioRepository;
import com.despreocupate.despreocupate.repository.HistorialBienestarRepository;
import com.despreocupate.despreocupate.repository.MensajeRepository;
import com.despreocupate.despreocupate.repository.PacienteRepository;
import com.despreocupate.despreocupate.repository.PagoRepository;
import com.despreocupate.despreocupate.repository.ProfesionalRepository;
import com.despreocupate.despreocupate.repository.SesionRepository;
import com.despreocupate.despreocupate.repository.UsuarioRepository;
import com.despreocupate.despreocupate.repository.ValoracionRepository;
import com.despreocupate.despreocupate.service.AdminService;
import com.despreocupate.despreocupate.service.AuthService;
import com.despreocupate.despreocupate.service.CatalogoService;
import com.despreocupate.despreocupate.service.ChatbotService;
import com.despreocupate.despreocupate.service.CuentaService;
import com.despreocupate.despreocupate.service.MensajeService;
import com.despreocupate.despreocupate.service.PacienteService;
import com.despreocupate.despreocupate.service.PagoService;
import com.despreocupate.despreocupate.service.PagoStripe;
import com.despreocupate.despreocupate.service.ProfesionalService;
import com.despreocupate.despreocupate.service.ValoracionService;
import com.despreocupate.despreocupate.service.VideollamadaService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// Pruebas de permisos de la API (repositorios simulados)
// Laura (paciente 100) tiene la cita 5 con Alejandro (profesional 200)
// Bruno (paciente 101) tiene la cita 6 con Yolanda (profesional 201, sin verificar)
// Laura y Alejandro no pueden ver los datos de Bruno ni de Yolanda
@WebMvcTest
@Import({
        SecurityConfig.class,
        AuthService.class, AdminService.class, CatalogoService.class, ChatbotService.class,
        CuentaService.class, MensajeService.class, PacienteService.class, PagoService.class,
        PagoStripe.class, ProfesionalService.class, ValoracionService.class, VideollamadaService.class
})
class PermisosApiTest {

    private static final String TOKEN_ADMIN = "token-admin";
    private static final String TOKEN_LAURA = "token-laura";
    private static final String TOKEN_ALEJANDRO = "token-alejandro";
    private static final String TOKEN_CADUCADO = "token-caducado";
    private static final String CONTRASENA_LAURA = "Paciente2026";

    @Autowired
    private MockMvc mvc;

    @MockitoBean private UsuarioRepository usuarioRepository;
    @MockitoBean private PacienteRepository pacienteRepository;
    @MockitoBean private ProfesionalRepository profesionalRepository;
    @MockitoBean private SesionRepository sesionRepository;
    @MockitoBean private CitaRepository citaRepository;
    @MockitoBean private PagoRepository pagoRepository;
    @MockitoBean private MensajeRepository mensajeRepository;
    @MockitoBean private ValoracionRepository valoracionRepository;
    @MockitoBean private HistorialBienestarRepository historialRepository;
    @MockitoBean private FotoUsuarioRepository fotoUsuarioRepository;
    @MockitoBean private DocumentoProfesionalRepository documentoProfesionalRepository;

    private Usuario usuarioLaura;
    private Paciente laura;
    private Paciente bruno;
    private Profesional alejandro;
    private Profesional yolanda;
    private Cita citaLauraAlejandro;
    private Cita citaBrunoYolanda;

    @BeforeEach
    void preparar() {
        Usuario admin = usuario(1, "admin", "Ana", "Admin");

        usuarioLaura = usuario(10, "paciente", "Laura", "Gómez");
        usuarioLaura.setContrasenya(new BCryptPasswordEncoder().encode(CONTRASENA_LAURA));
        usuarioLaura.setEmail("laura@correo.es");
        laura = paciente(100, usuarioLaura);
        bruno = paciente(101, usuario(11, "paciente", "Bruno", "Díaz"));

        Usuario usuarioAlejandro = usuario(20, "profesional", "Alejandro", "Agud");
        usuarioAlejandro.setEmail("alejandro@correo.es");
        usuarioAlejandro.setTelefono("600000000");
        alejandro = profesional(200, usuarioAlejandro, true);
        yolanda = profesional(201, usuario(21, "profesional", "Yolanda", "Ruiz"), false);

        citaLauraAlejandro = cita(5, laura, alejandro);
        citaBrunoYolanda = cita(6, bruno, yolanda);

        sesion(TOKEN_ADMIN, admin, LocalDate.now().plusDays(7));
        sesion(TOKEN_LAURA, usuarioLaura, LocalDate.now().plusDays(7));
        sesion(TOKEN_ALEJANDRO, usuarioAlejandro, LocalDate.now().plusDays(7));
        sesion(TOKEN_CADUCADO, usuarioLaura, LocalDate.now().minusDays(1));

        when(usuarioRepository.findByEmail("laura@correo.es")).thenReturn(Optional.of(usuarioLaura));
        when(pacienteRepository.findByUsuarioIdUsuario(10)).thenReturn(Optional.of(laura));
        when(pacienteRepository.findById(100)).thenReturn(Optional.of(laura));
        when(pacienteRepository.findById(101)).thenReturn(Optional.of(bruno));
        when(profesionalRepository.findByUsuarioIdUsuario(20)).thenReturn(Optional.of(alejandro));
        when(profesionalRepository.findById(200)).thenReturn(Optional.of(alejandro));
        when(profesionalRepository.findById(201)).thenReturn(Optional.of(yolanda));
        when(citaRepository.findById(5)).thenReturn(Optional.of(citaLauraAlejandro));
        when(citaRepository.findById(6)).thenReturn(Optional.of(citaBrunoYolanda));
        // Solo existe relación entre Laura y Alejandro
        when(citaRepository.existsByPacienteIdPacienteAndProfesionalIdProfesional(100, 200)).thenReturn(true);
        when(citaRepository.save(any(Cita.class))).thenAnswer(invocacion -> invocacion.getArgument(0));
    }

    // Sesión: sin token, con un token inventado o con uno caducado no se entra en ningún sitio

    // Rutas que necesitan sesión (añadir aquí las nuevas)
    static Stream<Arguments> rutasProtegidas() {
        return Stream.of(
                Arguments.of("GET", "/api/auth/me"),
                Arguments.of("GET", "/api/admin/profesionales"),
                Arguments.of("PATCH", "/api/admin/profesionales/201/verificacion"),
                Arguments.of("POST", "/api/admin/profesionales/201/cancelacion"),
                Arguments.of("DELETE", "/api/admin/profesionales/201/cancelacion"),
                Arguments.of("POST", "/api/admin/profesionales/201/cambio/aprobar"),
                Arguments.of("POST", "/api/admin/profesionales/201/cambio/rechazar"),
                Arguments.of("GET", "/api/admin/profesionales/201/documento"),
                Arguments.of("GET", "/api/paciente/perfil"),
                Arguments.of("PUT", "/api/paciente/perfil"),
                Arguments.of("GET", "/api/paciente/citas"),
                Arguments.of("POST", "/api/paciente/citas"),
                Arguments.of("PATCH", "/api/paciente/citas/5/cancelar"),
                Arguments.of("PATCH", "/api/paciente/citas/5/reagendar"),
                Arguments.of("GET", "/api/paciente/historial"),
                Arguments.of("PUT", "/api/paciente/historial"),
                Arguments.of("GET", "/api/profesional/perfil"),
                Arguments.of("PUT", "/api/profesional/perfil"),
                Arguments.of("POST", "/api/profesional/perfil/cambio"),
                Arguments.of("DELETE", "/api/profesional/perfil/cambio"),
                Arguments.of("GET", "/api/profesional/agenda"),
                Arguments.of("PATCH", "/api/profesional/citas/5/estado"),
                Arguments.of("GET", "/api/profesional/pacientes"),
                Arguments.of("GET", "/api/profesional/pacientes/100/historial"),
                Arguments.of("PUT", "/api/profesional/pacientes/100/historial"),
                Arguments.of("POST", "/api/pagos/checkout"),
                Arguments.of("POST", "/api/pagos/1/cancelar"),
                Arguments.of("GET", "/api/mensajes"),
                Arguments.of("GET", "/api/mensajes/sin-leer"),
                Arguments.of("GET", "/api/mensajes/200"),
                Arguments.of("POST", "/api/mensajes/200"),
                Arguments.of("GET", "/api/valoraciones/mia?idProfesional=200"),
                Arguments.of("POST", "/api/valoraciones"),
                Arguments.of("GET", "/api/valoraciones/recibidas"),
                Arguments.of("GET", "/api/cuenta"),
                Arguments.of("PUT", "/api/cuenta/contrasena"),
                Arguments.of("PUT", "/api/cuenta/foto"),
                Arguments.of("DELETE", "/api/cuenta/foto"),
                Arguments.of("GET", "/api/cuenta/pagos"),
                Arguments.of("GET", "/api/videollamada/cita/5"),
                Arguments.of("GET", "/api/videollamada/contacto/200")
        );
    }

    @ParameterizedTest(name = "{0} {1} sin token → 401")
    @MethodSource("rutasProtegidas")
    void sinTokenNoSeEntra(String metodo, String ruta) throws Exception {
        llamar(metodo, ruta, null).andExpect(status().isUnauthorized());
    }

    @ParameterizedTest(name = "{0} {1} con token inventado → 401")
    @MethodSource("rutasProtegidas")
    void conTokenInventadoNoSeEntra(String metodo, String ruta) throws Exception {
        llamar(metodo, ruta, "token-que-no-existe").andExpect(status().isUnauthorized());
    }

    @ParameterizedTest(name = "{0} {1} con sesión caducada → 401")
    @MethodSource("rutasProtegidas")
    void conSesionCaducadaNoSeEntra(String metodo, String ruta) throws Exception {
        llamar(metodo, ruta, TOKEN_CADUCADO).andExpect(status().isUnauthorized());
    }

    @Test
    void elTokenSeAceptaConYSinElPrefijoBearer() throws Exception {
        mvc.perform(request(HttpMethod.GET, "/api/auth/me").header("Authorization", "Bearer " + TOKEN_LAURA))
                .andExpect(status().isOk());
        mvc.perform(request(HttpMethod.GET, "/api/auth/me").header("Authorization", TOKEN_LAURA))
                .andExpect(status().isOk());
    }

    // Login: no debe revelar si un correo está registrado

    @Test
    void elLoginDaElMismoErrorConCorreoDesconocidoQueConContrasenaIncorrecta() throws Exception {
        mvc.perform(json(HttpMethod.POST, "/api/auth/login", null,
                        "{\"email\":\"laura@correo.es\",\"contrasenya\":\"incorrecta\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error").value("Credenciales no válidas."));

        mvc.perform(json(HttpMethod.POST, "/api/auth/login", null,
                        "{\"email\":\"nadie@correo.es\",\"contrasenya\":\"incorrecta\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error").value("Credenciales no válidas."));

        verify(sesionRepository, never()).save(any());
    }

    // Panel del administrador: solo el rol admin

    @Nested
    class Administrador {

        static Stream<Arguments> rutasDeAdmin() {
            return Stream.of(
                    Arguments.of("GET", "/api/admin/profesionales"),
                    Arguments.of("PATCH", "/api/admin/profesionales/201/verificacion"),
                    Arguments.of("POST", "/api/admin/profesionales/201/cancelacion"),
                    Arguments.of("DELETE", "/api/admin/profesionales/201/cancelacion"),
                    Arguments.of("POST", "/api/admin/profesionales/201/cambio/aprobar"),
                    Arguments.of("POST", "/api/admin/profesionales/201/cambio/rechazar"),
                    Arguments.of("GET", "/api/admin/profesionales/201/documento")
            );
        }

        @ParameterizedTest(name = "paciente: {0} {1} → 403")
        @MethodSource("rutasDeAdmin")
        void unPacienteNoPuedeUsarElPanel(String metodo, String ruta) throws Exception {
            llamar(metodo, ruta, TOKEN_LAURA).andExpect(status().isForbidden());
            verify(profesionalRepository, never()).save(any());
        }

        @ParameterizedTest(name = "profesional: {0} {1} → 403")
        @MethodSource("rutasDeAdmin")
        void unProfesionalNoPuedeUsarElPanel(String metodo, String ruta) throws Exception {
            llamar(metodo, ruta, TOKEN_ALEJANDRO).andExpect(status().isForbidden());
            verify(profesionalRepository, never()).save(any());
        }

        @Test
        void unProfesionalNoPuedeVerificarseASiMismo() throws Exception {
            mvc.perform(json(HttpMethod.PATCH, "/api/admin/profesionales/201/verificacion", TOKEN_ALEJANDRO,
                            "{\"verificado\":true}"))
                    .andExpect(status().isForbidden());
            verify(profesionalRepository, never()).save(any());
        }

        @Test
        void elAdministradorSiPuedeVerLaLista() throws Exception {
            llamar("GET", "/api/admin/profesionales", TOKEN_ADMIN).andExpect(status().isOk());
        }
    }

    // Zona del paciente

    @Nested
    class ZonaPaciente {

        // Ha iniciado sesión (no es 401) pero no tiene el rol adecuado: 403
        @ParameterizedTest(name = "profesional: GET {0} → 403")
        @ValueSource(strings = {"/api/paciente/perfil", "/api/paciente/citas", "/api/paciente/historial"})
        void unProfesionalNoEntraEnLaZonaDelPaciente(String ruta) throws Exception {
            llamar("GET", ruta, TOKEN_ALEJANDRO).andExpect(status().isForbidden());
        }

        @Test
        void unPacienteNoPuedeCancelarLaCitaDeOtro() throws Exception {
            llamar("PATCH", "/api/paciente/citas/6/cancelar", TOKEN_LAURA).andExpect(status().isBadRequest());

            // La cita se busca siempre filtrando por el paciente que hace la petición
            verify(citaRepository).findByIdCitaAndPacienteIdPaciente(6, 100);
            verify(citaRepository, never()).save(any());
        }

        @Test
        void unPacienteSiPuedeCancelarSuPropiaCita() throws Exception {
            when(citaRepository.findByIdCitaAndPacienteIdPaciente(5, 100)).thenReturn(Optional.of(citaLauraAlejandro));

            llamar("PATCH", "/api/paciente/citas/5/cancelar", TOKEN_LAURA).andExpect(status().isOk());
            verify(citaRepository).save(citaLauraAlejandro);
        }

        @Test
        void unPacienteNoPuedeReagendarLaCitaDeOtro() throws Exception {
            mvc.perform(json(HttpMethod.PATCH, "/api/paciente/citas/6/reagendar", TOKEN_LAURA, cuerpoReagendar(5, "11:30")))
                    .andExpect(status().isBadRequest());

            verify(citaRepository).findByIdCitaAndPacienteIdPaciente(6, 100);
            verify(citaRepository, never()).save(any());
        }

        @Test
        void reagendarCambiaLaMismaCitaSinVolverAPagar() throws Exception {
            when(citaRepository.findByIdCitaAndPacienteIdPaciente(5, 100)).thenReturn(Optional.of(citaLauraAlejandro));

            mvc.perform(json(HttpMethod.PATCH, "/api/paciente/citas/5/reagendar", TOKEN_LAURA, cuerpoReagendar(5, "11:30")))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.idCita").value(5))
                    .andExpect(jsonPath("$.idProfesional").value(200))
                    .andExpect(jsonPath("$.estado").value("confirmada"));

            verify(citaRepository).save(citaLauraAlejandro);
            org.junit.jupiter.api.Assertions.assertEquals(LocalDate.now().plusDays(5), citaLauraAlejandro.getFecha());
            org.junit.jupiter.api.Assertions.assertEquals(LocalTime.of(11, 30), citaLauraAlejandro.getHora());
            verify(pagoRepository, never()).save(any());
        }

        @Test
        void noSePuedeReagendarAUnaHoraYaReservada() throws Exception {
            when(citaRepository.findByIdCitaAndPacienteIdPaciente(5, 100)).thenReturn(Optional.of(citaLauraAlejandro));
            when(citaRepository.findByProfesionalIdProfesionalAndFechaAndHoraAndEstadoNot(
                    200, LocalDate.now().plusDays(5), LocalTime.of(11, 30), "cancelada"))
                    .thenReturn(List.of(cita(9, bruno, alejandro)));

            mvc.perform(json(HttpMethod.PATCH, "/api/paciente/citas/5/reagendar", TOKEN_LAURA, cuerpoReagendar(5, "11:30")))
                    .andExpect(status().isBadRequest());
            verify(citaRepository, never()).save(any());
        }

        @Test
        void noSePuedeReagendarUnaCitaCancelada() throws Exception {
            citaLauraAlejandro.setEstado("cancelada");
            when(citaRepository.findByIdCitaAndPacienteIdPaciente(5, 100)).thenReturn(Optional.of(citaLauraAlejandro));

            mvc.perform(json(HttpMethod.PATCH, "/api/paciente/citas/5/reagendar", TOKEN_LAURA, cuerpoReagendar(5, "11:30")))
                    .andExpect(status().isBadRequest());
            verify(citaRepository, never()).save(any());
        }

        private String cuerpoReagendar(int diasDesdeHoy, String hora) {
            return "{\"fecha\":\"" + LocalDate.now().plusDays(diasDesdeHoy) + "\",\"hora\":\"" + hora + "\",\"tipo\":\"online\"}";
        }

        @Test
        void unPacienteNoPuedeAnularElPagoDeOtro() throws Exception {
            llamar("POST", "/api/pagos/77/cancelar", TOKEN_LAURA).andExpect(status().isBadRequest());

            verify(pagoRepository).findByIdPagoAndPacienteIdPaciente(77, 100);
            verify(pagoRepository, never()).save(any());
        }

        @Test
        void unProfesionalNoPuedeReservarNiPagar() throws Exception {
            mvc.perform(json(HttpMethod.POST, "/api/pagos/checkout", TOKEN_ALEJANDRO,
                            "{\"idProfesional\":200,\"fecha\":\"2030-01-15\",\"hora\":\"10:00\",\"tipo\":\"online\"}"))
                    .andExpect(status().isForbidden());
            verify(pagoRepository, never()).save(any());
        }
    }

    // Zona del profesional

    @Nested
    class ZonaProfesional {

        // Ha iniciado sesión (no es 401) pero no tiene el rol adecuado: 403
        @ParameterizedTest(name = "paciente: GET {0} → 403")
        @ValueSource(strings = {"/api/profesional/perfil", "/api/profesional/agenda", "/api/profesional/pacientes"})
        void unPacienteNoEntraEnLaZonaDelProfesional(String ruta) throws Exception {
            llamar("GET", ruta, TOKEN_LAURA).andExpect(status().isForbidden());
        }

        @Test
        void unPacienteNoPuedePedirCambiosDeDatosProfesionales() throws Exception {
            mvc.perform(json(HttpMethod.POST, "/api/profesional/perfil/cambio", TOKEN_LAURA,
                            "{\"especialidad\":\"Psicología\",\"titulacion\":\"Grado\",\"anyosExperiencia\":3}"))
                    .andExpect(status().isForbidden());
        }

        // Los datos profesionales no se cambian por la ruta de los datos personales
        @Test
        void laEspecialidadNoSeCambiaDesdeLosDatosPersonales() throws Exception {
            mvc.perform(json(HttpMethod.PUT, "/api/profesional/perfil", TOKEN_ALEJANDRO,
                            "{\"nombre\":\"Alejandro\",\"especialidad\":\"Nutrición\"}"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.especialidad").value("Psicología"));
        }

        @Test
        void unProfesionalNoPuedeLeerElHistorialDeUnPacienteAjeno() throws Exception {
            llamar("GET", "/api/profesional/pacientes/101/historial", TOKEN_ALEJANDRO)
                    .andExpect(status().isForbidden());
            verify(historialRepository, never()).findByPacienteIdPaciente(101);
        }

        @Test
        void unProfesionalNoPuedeModificarElHistorialDeUnPacienteAjeno() throws Exception {
            mvc.perform(json(HttpMethod.PUT, "/api/profesional/pacientes/101/historial", TOKEN_ALEJANDRO,
                            "{\"antecedentes\":\"inventado\"}"))
                    .andExpect(status().isForbidden());
            verify(historialRepository, never()).save(any());
        }

        @Test
        void unProfesionalSiPuedeLeerElHistorialDeSuPaciente() throws Exception {
            llamar("GET", "/api/profesional/pacientes/100/historial", TOKEN_ALEJANDRO)
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.idPaciente").value(100));
        }

        @Test
        void unProfesionalNoPuedeCambiarElEstadoDeUnaCitaAjena() throws Exception {
            mvc.perform(json(HttpMethod.PATCH, "/api/profesional/citas/6/estado", TOKEN_ALEJANDRO,
                            "{\"estado\":\"cancelada\"}"))
                    .andExpect(status().isBadRequest());

            verify(citaRepository).findByIdCitaAndProfesionalIdProfesional(6, 200);
            verify(citaRepository, never()).save(any());
        }
    }

    // Mensajes, valoraciones, videollamadas y cuenta

    @Nested
    class Comunicacion {

        @Test
        void unProfesionalNoPuedeEscribirAUnPacienteQueNoEsSuyo() throws Exception {
            mvc.perform(json(HttpMethod.POST, "/api/mensajes/101", TOKEN_ALEJANDRO, "{\"texto\":\"Hola\"}"))
                    .andExpect(status().isForbidden());
            verify(mensajeRepository, never()).save(any());
        }

        @Test
        void unPacienteNoPuedeEscribirAUnProfesionalSinVerificarConElQueNoTieneCita() throws Exception {
            mvc.perform(json(HttpMethod.POST, "/api/mensajes/201", TOKEN_LAURA, "{\"texto\":\"Hola\"}"))
                    .andExpect(status().isForbidden());
            verify(mensajeRepository, never()).save(any());
        }

        @Test
        void unPacienteNoPuedeLeerUnaConversacionAjena() throws Exception {
            llamar("GET", "/api/mensajes/201", TOKEN_LAURA).andExpect(status().isForbidden());
        }

        @Test
        void unPacienteNoPuedeValorarSinHaberTenidoSesion() throws Exception {
            mvc.perform(json(HttpMethod.POST, "/api/valoraciones", TOKEN_LAURA,
                            "{\"idProfesional\":201,\"puntuacion\":1,\"comentario\":\"Fatal\"}"))
                    .andExpect(status().isForbidden());
            verify(valoracionRepository, never()).save(any());
        }

        @Test
        void unProfesionalNoPuedeValorar() throws Exception {
            mvc.perform(json(HttpMethod.POST, "/api/valoraciones", TOKEN_ALEJANDRO,
                            "{\"idProfesional\":200,\"puntuacion\":5,\"comentario\":\"Soy el mejor\"}"))
                    .andExpect(status().isForbidden());
            verify(valoracionRepository, never()).save(any());
        }

        @Test
        void unPacienteNoPuedeVerLasValoracionesRecibidasDeUnProfesional() throws Exception {
            llamar("GET", "/api/valoraciones/recibidas", TOKEN_LAURA).andExpect(status().isForbidden());
        }

        @Test
        void nadieEntraEnLaVideollamadaDeUnaCitaAjena() throws Exception {
            llamar("GET", "/api/videollamada/cita/6", TOKEN_LAURA).andExpect(status().isForbidden());
            llamar("GET", "/api/videollamada/cita/6", TOKEN_ALEJANDRO).andExpect(status().isForbidden());
        }

        @Test
        void elPacienteYElProfesionalDeLaCitaSiEntranEnSuVideollamada() throws Exception {
            llamar("GET", "/api/videollamada/cita/5", TOKEN_LAURA).andExpect(status().isOk());
            llamar("GET", "/api/videollamada/cita/5", TOKEN_ALEJANDRO).andExpect(status().isOk());
        }

        @Test
        void elAdministradorNoTieneHistorialDePagos() throws Exception {
            llamar("GET", "/api/cuenta/pagos", TOKEN_ADMIN).andExpect(status().isForbidden());
        }

        @Test
        void noSeCambiaLaContrasenaSinSaberLaActual() throws Exception {
            mvc.perform(json(HttpMethod.PUT, "/api/cuenta/contrasena", TOKEN_LAURA,
                            "{\"actual\":\"no-es-la-mia\",\"nueva\":\"NuevaClave2026\"}"))
                    .andExpect(status().isBadRequest());
            verify(usuarioRepository, never()).save(any());
        }
    }

    // Rutas públicas: abiertas, pero sin datos personales

    @Nested
    class RutasPublicas {

        @Test
        void elCatalogoEsPublicoPeroNoMuestraCorreoNiTelefono() throws Exception {
            when(profesionalRepository.findByVerificadoTrueAndEspecialidadIgnoreCaseOrderByIdProfesionalAsc("Psicología"))
                    .thenReturn(List.of(alejandro));

            llamar("GET", "/api/profesionales?especialidad=Psicología", null)
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$[0].idProfesional").value(200))
                    .andExpect(jsonPath("$[0].email").doesNotExist())
                    .andExpect(jsonPath("$[0].telefono").doesNotExist());
        }

        @Test
        void elCatalogoSoloPideProfesionalesVerificados() throws Exception {
            llamar("GET", "/api/profesionales?especialidad=Psicología", null).andExpect(status().isOk());

            verify(profesionalRepository).findByVerificadoTrueAndEspecialidadIgnoreCaseOrderByIdProfesionalAsc("Psicología");
            verify(profesionalRepository, never()).findAll();
        }
    }

    // Ayudas

    private ResultActions llamar(String metodo, String ruta, String token) throws Exception {
        HttpMethod httpMethod = HttpMethod.valueOf(metodo);
        boolean llevaCuerpo = httpMethod == HttpMethod.POST || httpMethod == HttpMethod.PUT || httpMethod == HttpMethod.PATCH;
        return mvc.perform(llevaCuerpo ? json(httpMethod, ruta, token, "{}") : peticion(httpMethod, ruta, token));
    }

    private MockHttpServletRequestBuilder peticion(HttpMethod metodo, String ruta, String token) {
        MockHttpServletRequestBuilder peticion = request(metodo, ruta);
        if (token != null) {
            peticion.header("Authorization", "Bearer " + token);
        }
        return peticion;
    }

    private MockHttpServletRequestBuilder json(HttpMethod metodo, String ruta, String token, String cuerpo) {
        return peticion(metodo, ruta, token).contentType(MediaType.APPLICATION_JSON).content(cuerpo);
    }

    private void sesion(String token, Usuario usuario, LocalDate expiracion) {
        Sesion sesion = new Sesion();
        sesion.setToken(token);
        sesion.setUsuario(usuario);
        sesion.setInicio(LocalDate.now().minusDays(1));
        sesion.setExpiracion(expiracion);
        when(sesionRepository.findByToken(token)).thenReturn(Optional.of(sesion));
    }

    private static Usuario usuario(int id, String rol, String nombre, String apellidos) {
        Usuario usuario = new Usuario();
        usuario.setIdUsuario(id);
        usuario.setRol(rol);
        usuario.setNombre(nombre);
        usuario.setApellidos(apellidos);
        usuario.setEmail(nombre.toLowerCase() + "@correo.es");
        usuario.setContrasenya(new BCryptPasswordEncoder().encode("ClaveDePrueba1"));
        usuario.setFechaRegistro(LocalDate.now().minusMonths(1));
        return usuario;
    }

    private static Paciente paciente(int id, Usuario usuario) {
        Paciente paciente = new Paciente();
        paciente.setIdPaciente(id);
        paciente.setUsuario(usuario);
        return paciente;
    }

    private static Profesional profesional(int id, Usuario usuario, boolean verificado) {
        Profesional profesional = new Profesional();
        profesional.setIdProfesional(id);
        profesional.setUsuario(usuario);
        profesional.setEspecialidad("Psicología");
        profesional.setVerificado(verificado);
        profesional.setCancelado(false);
        return profesional;
    }

    private static Cita cita(int id, Paciente paciente, Profesional profesional) {
        Cita cita = new Cita();
        cita.setIdCita(id);
        cita.setPaciente(paciente);
        cita.setProfesional(profesional);
        cita.setFecha(LocalDate.now().plusDays(3));
        cita.setHora(LocalTime.of(10, 0));
        cita.setEstado("confirmada");
        cita.setTipo("online");
        return cita;
    }
}
