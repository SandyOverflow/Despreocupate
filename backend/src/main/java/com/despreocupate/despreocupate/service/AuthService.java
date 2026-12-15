package com.despreocupate.despreocupate.service;

import com.despreocupate.despreocupate.entity.DocumentoProfesional;
import com.despreocupate.despreocupate.entity.Paciente;
import com.despreocupate.despreocupate.entity.Profesional;
import com.despreocupate.despreocupate.entity.Sesion;
import com.despreocupate.despreocupate.entity.Usuario;
import com.despreocupate.despreocupate.repository.DocumentoProfesionalRepository;
import com.despreocupate.despreocupate.repository.PacienteRepository;
import com.despreocupate.despreocupate.repository.ProfesionalRepository;
import com.despreocupate.despreocupate.repository.SesionRepository;
import com.despreocupate.despreocupate.repository.UsuarioRepository;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@Service
public class AuthService {

    private final UsuarioRepository usuarioRepository;
    private final PacienteRepository pacienteRepository;
    private final ProfesionalRepository profesionalRepository;
    private final SesionRepository sesionRepository;
    private final DocumentoProfesionalRepository documentoProfesionalRepository;
    private final BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    // Documento del título: PDF o imagen, de 5 MB como mucho
    private static final List<String> TIPOS_DOCUMENTO = List.of("application/pdf", "image/jpeg", "image/png");
    private static final int MAXIMO_DOCUMENTO = 5 * 1024 * 1024;

    public AuthService(
            UsuarioRepository usuarioRepository,
            PacienteRepository pacienteRepository,
            ProfesionalRepository profesionalRepository,
            SesionRepository sesionRepository,
            DocumentoProfesionalRepository documentoProfesionalRepository
    ) {
        this.usuarioRepository = usuarioRepository;
        this.pacienteRepository = pacienteRepository;
        this.profesionalRepository = profesionalRepository;
        this.sesionRepository = sesionRepository;
        this.documentoProfesionalRepository = documentoProfesionalRepository;
    }

    @Transactional
    public Usuario registrarPaciente(
            String nombre,
            String apellidos,
            String email,
            String contrasenyaPlana,
            String telefono,
            LocalDate fechaNacimiento,
            String genero,
            String objetivosBienestar,
            String tarjetaSanitaria,
            String codigoPostal,
            String ciudad
    ) {
        comprobarLongitud(ciudad, 100, "La ciudad");
        Usuario usuario = crearUsuarioBase(nombre, apellidos, email, contrasenyaPlana, telefono, "paciente");

        Paciente paciente = new Paciente();
        paciente.setUsuario(usuario);
        paciente.setFechaNacimiento(fechaNacimiento);
        paciente.setGenero(genero);
        paciente.setObjetivosBienestar(objetivosBienestar);
        paciente.setTarjetaSanitaria(tarjetaSanitaria);
        paciente.setCodigoPostal(codigoPostal);
        paciente.setCiudad(ciudad != null ? ciudad.trim() : null);
        pacienteRepository.save(paciente);

        return usuario;
    }

    @Transactional
    public Usuario registrarProfesional(
            String nombre,
            String apellidos,
            String email,
            String contrasenyaPlana,
            String telefono,
            String especialidad,
            String numeroColegiado,
            String titulacion,
            String descripcion,
            Integer anyosExperiencia,
            String ciudad,
            BigDecimal precioHora,
            String documentoAcreditativo,
            String documentoArchivo
    ) {
        // Validar el archivo antes de crear la cuenta
        ArchivoSubido archivo = null;
        if (documentoArchivo != null && !documentoArchivo.isBlank()) {
            archivo = ArchivoSubido.desdeDataUrl(documentoArchivo, TIPOS_DOCUMENTO, MAXIMO_DOCUMENTO);
        }

        Usuario usuario = crearUsuarioBase(nombre, apellidos, email, contrasenyaPlana, telefono, "profesional");

        Profesional profesional = new Profesional();
        profesional.setUsuario(usuario);
        profesional.setEspecialidad(especialidad);
        profesional.setNumeroColegiado(numeroColegiado);
        profesional.setTitulacion(titulacion);
        profesional.setDescripcion(descripcion);
        profesional.setVerificado(false);
        profesional.setAnyosExperiencia(anyosExperiencia != null ? anyosExperiencia : 0);
        profesional.setCiudad(ciudad);
        // Tarifa por defecto: 50 €
        if (precioHora != null && precioHora.compareTo(BigDecimal.ZERO) > 0) {
            profesional.setPrecioHora(precioHora);
        }
        profesional.setDocumentoAcreditativo(documentoAcreditativo);
        profesionalRepository.save(profesional);

        if (archivo != null) {
            DocumentoProfesional documento = new DocumentoProfesional();
            documento.setIdProfesional(profesional.getIdProfesional());
            documento.setArchivo(archivo.contenido());
            documento.setTipo(archivo.tipo());
            documento.setNombreArchivo(documentoAcreditativo != null && !documentoAcreditativo.isBlank()
                    ? documentoAcreditativo.trim()
                    : "documento");
            documento.setFechaSubida(LocalDate.now());
            documentoProfesionalRepository.save(documento);
        }

        return usuario;
    }

    @Transactional
    public Sesion login(String email, String contrasenyaPlana) {
        if (email == null || email.isBlank() || contrasenyaPlana == null || contrasenyaPlana.isBlank()) {
            throw new IllegalArgumentException("Debes indicar correo y contraseña.");
        }

        Usuario usuario = usuarioRepository.findByEmail(email.trim().toLowerCase())
                .orElseThrow(() -> new IllegalArgumentException("Credenciales no válidas."));

        if (!passwordEncoder.matches(contrasenyaPlana, usuario.getContrasenya())) {
            throw new IllegalArgumentException("Credenciales no válidas.");
        }

        // Cuenta cancelada (después de la contraseña para no dar el motivo a cualquiera)
        if ("profesional".equalsIgnoreCase(usuario.getRol())) {
            profesionalRepository.findByUsuarioIdUsuario(usuario.getIdUsuario())
                    .filter(profesional -> Boolean.TRUE.equals(profesional.getCancelado()))
                    .ifPresent(profesional -> {
                        String motivo = profesional.getMotivoCancelacion();
                        throw new IllegalArgumentException("Tu cuenta de profesional ha sido cancelada."
                                + (motivo != null && !motivo.isBlank() ? " Motivo: " + motivo : ""));
                    });
        }

        Sesion sesion = new Sesion();
        sesion.setUsuario(usuario);
        sesion.setToken(UUID.randomUUID().toString());
        sesion.setInicio(LocalDate.now());
        sesion.setExpiracion(LocalDate.now().plusDays(7));

        return sesionRepository.save(sesion);
    }

    @Transactional
    public void cerrarSesion(String token) {
        if (token != null && !token.isBlank()) {
            sesionRepository.deleteByToken(token.trim());
        }
    }

    @Transactional(readOnly = true)
    public Usuario validarSesion(String token) {
        if (token == null || token.isBlank()) {
            throw new IllegalArgumentException("Token de sesión ausente.");
        }

        Sesion sesion = sesionRepository.findByToken(token.trim())
                .orElseThrow(() -> new IllegalArgumentException("Sesión no válida."));

        if (sesion.getExpiracion() != null && sesion.getExpiracion().isBefore(LocalDate.now())) {
            throw new IllegalArgumentException("La sesión ha caducado.");
        }

        return sesion.getUsuario();
    }

    // Cambio de correo desde el perfil, sin repetir el de otra cuenta
    public void cambiarEmail(Usuario usuario, String email) {
        String emailNormalizado = email != null ? email.trim().toLowerCase() : "";
        if (emailNormalizado.equals(usuario.getEmail())) {
            return;
        }
        if (!emailNormalizado.matches("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$")) {
            throw new IllegalArgumentException("Escribe un correo electrónico válido.");
        }
        comprobarLongitud(emailNormalizado, 150, "El correo");
        if (usuarioRepository.existsByEmail(emailNormalizado)) {
            throw new IllegalArgumentException("Ya existe una cuenta con ese correo electrónico.");
        }
        usuario.setEmail(emailNormalizado);
    }

    // Mismo tamaño que la columna de la base de datos
    public static void comprobarLongitud(String valor, int maximo, String campo) {
        if (valor != null && valor.trim().length() > maximo) {
            throw new IllegalArgumentException(campo + " no puede tener más de " + maximo + " caracteres.");
        }
    }

    private Usuario crearUsuarioBase(
            String nombre,
            String apellidos,
            String email,
            String contrasenyaPlana,
            String telefono,
            String rol
    ) {
        String emailNormalizado = email != null ? email.trim().toLowerCase() : "";
        if (emailNormalizado.isBlank()) {
            throw new IllegalArgumentException("El correo electrónico es obligatorio.");
        }
        if (usuarioRepository.existsByEmail(emailNormalizado)) {
            throw new IllegalArgumentException("Ya existe una cuenta con ese correo electrónico.");
        }
        if (contrasenyaPlana == null || contrasenyaPlana.length() < 6) {
            throw new IllegalArgumentException("La contraseña debe tener al menos 6 caracteres.");
        }

        Usuario usuario = new Usuario();
        usuario.setNombre(nombre != null ? nombre.trim() : "");
        usuario.setApellidos(apellidos != null ? apellidos.trim() : "");
        usuario.setEmail(emailNormalizado);
        usuario.setContrasenya(passwordEncoder.encode(contrasenyaPlana));
        usuario.setTelefono(telefono);
        usuario.setFechaRegistro(LocalDate.now());
        usuario.setRol(rol);

        return usuarioRepository.save(usuario);
    }
}