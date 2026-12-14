package com.despreocupate.despreocupate.controller;

import com.despreocupate.despreocupate.service.ProfesionalService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/profesional")
@CrossOrigin(origins = "*")
public class ProfesionalController {

    private final ProfesionalService profesionalService;

    public ProfesionalController(ProfesionalService profesionalService) {
        this.profesionalService = profesionalService;
    }

    @GetMapping("/perfil")
    public ResponseEntity<?> obtenerPerfil(
            @RequestHeader(value = "Authorization", required = false) String authHeader
    ) {
        try {
            return ResponseEntity.ok(profesionalService.obtenerPerfil(extraerToken(authHeader)));
        } catch (IllegalArgumentException e) {
            return responderError(e);
        }
    }

    @PutMapping("/perfil")
    public ResponseEntity<?> actualizarPerfil(
            @RequestHeader(value = "Authorization", required = false) String authHeader,
            @RequestBody ActualizarPerfilProfesionalRequest req
    ) {
        try {
            Map<String, Object> actualizado = profesionalService.actualizarPerfil(
                    extraerToken(authHeader),
                    req.nombre(),
                    req.apellidos(),
                    req.telefono(),
                    req.especialidad()
            );
            return ResponseEntity.ok(actualizado);
        } catch (IllegalArgumentException e) {
            return responderError(e);
        }
    }

    @GetMapping("/agenda")
    public ResponseEntity<?> listarAgenda(
            @RequestHeader(value = "Authorization", required = false) String authHeader
    ) {
        try {
            return ResponseEntity.ok(profesionalService.listarAgenda(extraerToken(authHeader)));
        } catch (IllegalArgumentException e) {
            return responderError(e);
        }
    }

    @PatchMapping("/citas/{idCita}/estado")
    public ResponseEntity<?> actualizarEstadoCita(
            @RequestHeader(value = "Authorization", required = false) String authHeader,
            @PathVariable Integer idCita,
            @RequestBody CambiarEstadoCitaRequest req
    ) {
        try {
            return ResponseEntity.ok(
                    profesionalService.actualizarEstadoCita(extraerToken(authHeader), idCita, req.estado())
            );
        } catch (IllegalArgumentException e) {
            return responderError(e);
        }
    }

    @GetMapping("/pacientes")
    public ResponseEntity<?> listarPacientes(
            @RequestHeader(value = "Authorization", required = false) String authHeader
    ) {
        try {
            return ResponseEntity.ok(profesionalService.listarPacientes(extraerToken(authHeader)));
        } catch (IllegalArgumentException e) {
            return responderError(e);
        }
    }

    @GetMapping("/pacientes/{idPaciente}/historial")
    public ResponseEntity<?> obtenerHistorialPaciente(
            @RequestHeader(value = "Authorization", required = false) String authHeader,
            @PathVariable Integer idPaciente
    ) {
        try {
            return ResponseEntity.ok(
                    profesionalService.obtenerHistorialPaciente(extraerToken(authHeader), idPaciente)
            );
        } catch (IllegalArgumentException e) {
            return responderError(e);
        }
    }

    @PutMapping("/pacientes/{idPaciente}/historial")
    public ResponseEntity<?> guardarHistorialPaciente(
            @RequestHeader(value = "Authorization", required = false) String authHeader,
            @PathVariable Integer idPaciente,
            @RequestBody GuardarHistorialPacienteRequest req
    ) {
        try {
            return ResponseEntity.ok(
                    profesionalService.guardarHistorialPaciente(
                            extraerToken(authHeader),
                            idPaciente,
                            req.antecedentes(),
                            req.objetivos(),
                            req.observacionesGenerales()
                    )
            );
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
        // Historial de un paciente que no es suyo, o ha iniciado sesión pero no es profesional: 403 (prohibido)
        if (msg.startsWith("No tienes acceso") || msg.contains("rol de")) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of("error", msg));
        }
        if (msg.contains("Token") || msg.contains("Sesión") || msg.contains("sesión")) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("error", msg));
        }
        return ResponseEntity.badRequest().body(Map.of("error", msg));
    }

    public record ActualizarPerfilProfesionalRequest(
            String nombre,
            String apellidos,
            String telefono,
            String especialidad
    ) {}

    public record CambiarEstadoCitaRequest(
            String estado
    ) {}

    public record GuardarHistorialPacienteRequest(
            String antecedentes,
            String objetivos,
            String observacionesGenerales
    ) {}
}