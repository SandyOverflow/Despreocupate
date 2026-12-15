package com.despreocupate.despreocupate.controller;

import com.despreocupate.despreocupate.entity.Sesion;
import com.despreocupate.despreocupate.entity.Usuario;
import com.despreocupate.despreocupate.service.AuthService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/auth")
@CrossOrigin(origins = "*")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/registro/paciente")
    public ResponseEntity<?> registrarPaciente(@RequestBody RegistroPacienteRequest req) {
        try {
            Usuario usuario = authService.registrarPaciente(
                    req.nombre(),
                    req.apellidos(),
                    req.email(),
                    req.contrasenya(),
                    req.telefono(),
                    req.fechaNacimiento(),
                    req.genero(),
                    req.objetivosBienestar(),
                    req.tarjetaSanitaria(),
                    req.codigoPostal(),
                    req.ciudad()
            );

            return ResponseEntity.status(HttpStatus.CREATED).body(Map.of(
                    "mensaje", "Paciente registrado correctamente",
                    "usuario", resumirUsuario(usuario)
            ));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @PostMapping("/registro/profesional")
    public ResponseEntity<?> registrarProfesional(@RequestBody RegistroProfesionalRequest req) {
        try {
            Usuario usuario = authService.registrarProfesional(
                    req.nombre(),
                    req.apellidos(),
                    req.email(),
                    req.contrasenya(),
                    req.telefono(),
                    req.especialidad(),
                    req.numeroColegiado(),
                    req.titulacion(),
                    req.descripcion(),
                    req.anyosExperiencia(),
                    req.ciudad(),
                    req.precioHora(),
                    req.documentoAcreditativo(),
                    req.documentoArchivo()
            );

            return ResponseEntity.status(HttpStatus.CREATED).body(Map.of(
                    "mensaje", "Profesional registrado correctamente",
                    "usuario", resumirUsuario(usuario)
            ));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @PostMapping("/login")
    public ResponseEntity<?> login(@RequestBody LoginRequest req) {
        try {
            Sesion sesion = authService.login(req.email(), req.contrasenya());
            Usuario usuario = sesion.getUsuario();

            Map<String, Object> respuesta = new LinkedHashMap<>();
            respuesta.put("mensaje", "Inicio de sesión correcto");
            respuesta.put("token", sesion.getToken());
            respuesta.put("expiracion", sesion.getExpiracion());
            respuesta.put("usuario", resumirUsuario(usuario));

            return ResponseEntity.ok(respuesta);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("error", e.getMessage()));
        }
    }

    @GetMapping("/me")
    public ResponseEntity<?> obtenerUsuarioActual(
            @RequestHeader(value = "Authorization", required = false) String authHeader
    ) {
        try {
            String token = extraerToken(authHeader);
            Usuario usuario = authService.validarSesion(token);
            return ResponseEntity.ok(resumirUsuario(usuario));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("error", e.getMessage()));
        }
    }

    @PostMapping("/logout")
    public ResponseEntity<?> logout(
            @RequestHeader(value = "Authorization", required = false) String authHeader
    ) {
        String token = extraerToken(authHeader);
        authService.cerrarSesion(token);
        return ResponseEntity.ok(Map.of("mensaje", "Sesión cerrada correctamente"));
    }

    private String extraerToken(String authHeader) {
        if (authHeader == null) {
            return "";
        }
        if (authHeader.startsWith("Bearer ")) {
            return authHeader.substring(7).trim();
        }
        return authHeader.trim();
    }

    private Map<String, Object> resumirUsuario(Usuario usuario) {
        Map<String, Object> datos = new LinkedHashMap<>();
        datos.put("idUsuario", usuario.getIdUsuario());
        datos.put("nombre", usuario.getNombre());
        datos.put("apellidos", usuario.getApellidos());
        datos.put("email", usuario.getEmail());
        datos.put("telefono", usuario.getTelefono());
        datos.put("rol", usuario.getRol());
        return datos;
    }

    // DTOs de entrada
    public record RegistroPacienteRequest(
            String nombre,
            String apellidos,
            String email,
            String contrasenya,
            String telefono,
            LocalDate fechaNacimiento,
            String genero,
            String objetivosBienestar,
            String tarjetaSanitaria,
            String codigoPostal,
            String ciudad
    ) {}

    public record RegistroProfesionalRequest(
            String nombre,
            String apellidos,
            String email,
            String contrasenya,
            String telefono,
            String especialidad,
            String numeroColegiado,
            String titulacion,
            String descripcion,
            Integer anyosExperiencia,
            String ciudad,
            BigDecimal precioHora,
            String documentoAcreditativo,
            // Título en base64 ("data:application/pdf;base64,...")
            String documentoArchivo
    ) {}

    public record LoginRequest(
            String email,
            String contrasenya
    ) {}
}