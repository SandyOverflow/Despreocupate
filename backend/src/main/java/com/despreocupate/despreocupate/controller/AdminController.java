package com.despreocupate.despreocupate.controller;

import com.despreocupate.despreocupate.entity.DocumentoProfesional;
import com.despreocupate.despreocupate.service.AdminService;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.nio.charset.StandardCharsets;
import java.util.Map;

// API del panel de administración (admin/inicio.html)
@RestController
@RequestMapping("/api/admin")
public class AdminController {

    private final AdminService adminService;

    public AdminController(AdminService adminService) {
        this.adminService = adminService;
    }

    @GetMapping("/profesionales")
    public ResponseEntity<?> listarProfesionales(
            @RequestHeader(value = "Authorization", required = false) String authHeader
    ) {
        try {
            return ResponseEntity.ok(adminService.listarProfesionales(extraerToken(authHeader)));
        } catch (IllegalArgumentException e) {
            return responderError(e);
        }
    }

    // Cuerpo: {"verificado": true} para verificar o {"verificado": false} para quitar la verificación
    @PatchMapping("/profesionales/{idProfesional}/verificacion")
    public ResponseEntity<?> cambiarVerificacion(
            @RequestHeader(value = "Authorization", required = false) String authHeader,
            @PathVariable Integer idProfesional,
            @RequestBody CambiarVerificacionRequest req
    ) {
        try {
            return ResponseEntity.ok(adminService.cambiarVerificacion(
                    extraerToken(authHeader), idProfesional, req.verificado()));
        } catch (IllegalArgumentException e) {
            return responderError(e);
        }
    }

    // Cancela la cuenta del profesional. Cuerpo: {"motivo": "..."} (obligatorio)
    @PostMapping("/profesionales/{idProfesional}/cancelacion")
    public ResponseEntity<?> cancelarCuenta(
            @RequestHeader(value = "Authorization", required = false) String authHeader,
            @PathVariable Integer idProfesional,
            @RequestBody CancelarCuentaRequest req
    ) {
        try {
            return ResponseEntity.ok(adminService.cancelarCuenta(
                    extraerToken(authHeader), idProfesional, req.motivo()));
        } catch (IllegalArgumentException e) {
            return responderError(e);
        }
    }

    // Reactiva una cuenta cancelada (vuelve a pendiente de verificar)
    @DeleteMapping("/profesionales/{idProfesional}/cancelacion")
    public ResponseEntity<?> reactivarCuenta(
            @RequestHeader(value = "Authorization", required = false) String authHeader,
            @PathVariable Integer idProfesional
    ) {
        try {
            return ResponseEntity.ok(adminService.reactivarCuenta(extraerToken(authHeader), idProfesional));
        } catch (IllegalArgumentException e) {
            return responderError(e);
        }
    }

    // Devuelve el archivo tal cual (PDF o imagen) para que el administrador lo vea en el navegador
    @GetMapping("/profesionales/{idProfesional}/documento")
    public ResponseEntity<?> verDocumento(
            @RequestHeader(value = "Authorization", required = false) String authHeader,
            @PathVariable Integer idProfesional
    ) {
        try {
            DocumentoProfesional documento = adminService.obtenerDocumento(extraerToken(authHeader), idProfesional);
            return ResponseEntity.ok()
                    .contentType(MediaType.parseMediaType(documento.getTipo()))
                    .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.inline()
                            .filename(documento.getNombreArchivo(), StandardCharsets.UTF_8).build().toString())
                    .body(documento.getArchivo());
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
        if (msg.contains("Token") || msg.contains("Sesión") || msg.contains("sesión")) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("error", msg));
        }
        if (msg.contains("rol de administrador")) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of("error", msg));
        }
        if (msg.contains("ningún documento")) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("error", msg));
        }
        return ResponseEntity.badRequest().body(Map.of("error", msg));
    }

    public record CambiarVerificacionRequest(Boolean verificado) {}

    public record CancelarCuentaRequest(String motivo) {}
}
