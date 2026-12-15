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
                    req.email(),
                    req.telefono(),
                    req.ciudad()
            );
            return ResponseEntity.ok(actualizado);
        } catch (IllegalArgumentException e) {
            return responderError(e);
        }
    }

    // Especialidad, titulación, colegiado y experiencia: quedan pendientes hasta que el admin los apruebe
    @PostMapping("/perfil/cambio")
    public ResponseEntity<?> solicitarCambio(
            @RequestHeader(value = "Authorization", required = false) String authHeader,
            @RequestBody SolicitarCambioRequest req
    ) {
        try {
            return ResponseEntity.ok(profesionalService.solicitarCambio(
                    extraerToken(authHeader),
                    req.especialidad(),
                    req.titulacion(),
                    req.numeroColegiado(),
                    req.anyosExperiencia()
            ));
        } catch (IllegalArgumentException e) {
            return responderError(e);
        }
    }

    // Retirar la solicitud antes de que el admin la revise
    @DeleteMapping("/perfil/cambio")
    public ResponseEntity<?> retirarCambio(
            @RequestHeader(value = "Authorization", required = false) String authHeader
    ) {
        try {
            return ResponseEntity.ok(profesionalService.retirarCambio(extraerToken(authHeader)));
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
        // Paciente que no es suyo o sin rol de profesional: 403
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
            String email,
            String telefono,
            String ciudad
    ) {}

    public record SolicitarCambioRequest(
            String especialidad,
            String titulacion,
            String numeroColegiado,
            Integer anyosExperiencia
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