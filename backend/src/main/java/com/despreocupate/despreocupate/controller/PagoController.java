package com.despreocupate.despreocupate.controller;

import com.despreocupate.despreocupate.service.PagoService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

// Reserva y pago (simulado) de las citas. Lo usa paciente/pago.html
@RestController
@RequestMapping("/api/pagos")
public class PagoController {

    private final PagoService pagoService;

    public PagoController(PagoService pagoService) {
        this.pagoService = pagoService;
    }

    // POST /api/pagos con {"idProfesional": 5, "fecha": "2027-01-15", "hora": "10:00:00", "tipo": "online"}
    // Los datos de la tarjeta NO se envían: el pago es simulado
    @PostMapping
    public ResponseEntity<?> reservarYPagar(
            @RequestHeader(value = "Authorization", required = false) String authHeader,
            @RequestBody ReservaRequest req
    ) {
        try {
            return ResponseEntity.ok(pagoService.reservarYPagar(
                    extraerToken(authHeader), req.idProfesional(), req.fecha(), req.hora(), req.tipo()));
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
        if (msg.contains("rol de paciente")) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of("error", msg));
        }
        if (msg.contains("ya está reservada")) {
            return ResponseEntity.status(HttpStatus.CONFLICT).body(Map.of("error", msg));
        }
        return ResponseEntity.badRequest().body(Map.of("error", msg));
    }

    public record ReservaRequest(Integer idProfesional, String fecha, String hora, String tipo) {}
}
