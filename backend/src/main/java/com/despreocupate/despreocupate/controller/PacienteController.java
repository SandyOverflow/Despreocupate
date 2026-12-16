package com.despreocupate.despreocupate.controller;

import com.despreocupate.despreocupate.service.PacienteService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Map;

@RestController
@RequestMapping("/api/paciente")
@CrossOrigin(origins = "*")
public class PacienteController {

    private final PacienteService pacienteService;

    public PacienteController(PacienteService pacienteService) {
        this.pacienteService = pacienteService;
    }

    @GetMapping("/perfil")
    public ResponseEntity<?> obtenerPerfil(
            @RequestHeader(value = "Authorization", required = false) String authHeader
    ) {
        try {
            return ResponseEntity.ok(pacienteService.obtenerPerfil(extraerToken(authHeader)));
        } catch (IllegalArgumentException e) {
            return responderError(e);
        }
    }

    @PutMapping("/perfil")
    public ResponseEntity<?> actualizarPerfil(
            @RequestHeader(value = "Authorization", required = false) String authHeader,
            @RequestBody ActualizarPerfilRequest req
    ) {
        try {
            Map<String, Object> actualizado = pacienteService.actualizarPerfil(
                    extraerToken(authHeader),
                    req.nombre(),
                    req.apellidos(),
                    req.email(),
                    req.telefono(),
                    req.fechaNacimiento(),
                    req.genero(),
                    req.objetivosBienestar(),
                    req.tarjetaSanitaria(),
                    req.codigoPostal(),
                    req.ciudad()
            );
            return ResponseEntity.ok(actualizado);
        } catch (IllegalArgumentException e) {
            return responderError(e);
        }
    }

    @GetMapping("/citas")
    public ResponseEntity<?> listarCitas(
            @RequestHeader(value = "Authorization", required = false) String authHeader
    ) {
        try {
            return ResponseEntity.ok(pacienteService.listarCitas(extraerToken(authHeader)));
        } catch (IllegalArgumentException e) {
            return responderError(e);
        }
    }

    @PostMapping("/citas")
    public ResponseEntity<?> crearCita(
            @RequestHeader(value = "Authorization", required = false) String authHeader,
            @RequestBody CrearCitaRequest req
    ) {
        try {
            Map<String, Object> creada = pacienteService.crearCita(
                    extraerToken(authHeader),
                    req.idProfesional(),
                    req.fecha(),
                    req.hora(),
                    req.tipo(),
                    req.observaciones()
            );
            return ResponseEntity.status(HttpStatus.CREATED).body(creada);
        } catch (IllegalArgumentException e) {
            return responderError(e);
        }
    }

    @PatchMapping("/citas/{idCita}/cancelar")
    public ResponseEntity<?> cancelarCita(
            @RequestHeader(value = "Authorization", required = false) String authHeader,
            @PathVariable Integer idCita
    ) {
        try {
            return ResponseEntity.ok(pacienteService.cancelarCita(extraerToken(authHeader), idCita));
        } catch (IllegalArgumentException e) {
            return responderError(e);
        }
    }

    @PatchMapping("/citas/{idCita}/reagendar")
    public ResponseEntity<?> reagendarCita(
            @RequestHeader(value = "Authorization", required = false) String authHeader,
            @PathVariable Integer idCita,
            @RequestBody ReagendarCitaRequest req
    ) {
        try {
            return ResponseEntity.ok(pacienteService.reagendarCita(
                    extraerToken(authHeader), idCita, req.fecha(), req.hora(), req.tipo()));
        } catch (IllegalArgumentException e) {
            return responderError(e);
        }
    }

    @GetMapping("/historial")
    public ResponseEntity<?> obtenerHistorial(
            @RequestHeader(value = "Authorization", required = false) String authHeader
    ) {
        try {
            return ResponseEntity.ok(pacienteService.obtenerHistorial(extraerToken(authHeader)));
        } catch (IllegalArgumentException e) {
            return responderError(e);
        }
    }

    @PutMapping("/historial")
    public ResponseEntity<?> guardarHistorial(
            @RequestHeader(value = "Authorization", required = false) String authHeader,
            @RequestBody GuardarHistorialRequest req
    ) {
        try {
            return ResponseEntity.ok(pacienteService.guardarHistorial(
                    extraerToken(authHeader),
                    req.antecedentes(),
                    req.objetivos(),
                    req.observacionesGenerales()
            ));
        } catch (IllegalArgumentException e) {
            return responderError(e);
        }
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

    private ResponseEntity<?> responderError(IllegalArgumentException e) {
        String msg = e.getMessage() != null ? e.getMessage() : "Solicitud no válida.";
        // Con sesión pero sin rol de paciente: 403
        if (msg.contains("rol de")) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of("error", msg));
        }
        if (msg.contains("Token") || msg.contains("Sesión") || msg.contains("sesión")) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("error", msg));
        }
        return ResponseEntity.badRequest().body(Map.of("error", msg));
    }

    public record ActualizarPerfilRequest(
            String nombre,
            String apellidos,
            String email,
            String telefono,
            LocalDate fechaNacimiento,
            String genero,
            String objetivosBienestar,
            String tarjetaSanitaria,
            String codigoPostal,
            String ciudad
    ) {}

    public record CrearCitaRequest(
            Integer idProfesional,
            LocalDate fecha,
            LocalTime hora,
            String tipo,
            String observaciones
    ) {}

    public record ReagendarCitaRequest(
            LocalDate fecha,
            LocalTime hora,
            String tipo
    ) {}

    public record GuardarHistorialRequest(
            String antecedentes,
            String objetivos,
            String observacionesGenerales
    ) {}
}