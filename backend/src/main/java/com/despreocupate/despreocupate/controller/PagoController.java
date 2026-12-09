package com.despreocupate.despreocupate.controller;

import com.despreocupate.despreocupate.service.PagoService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

// Reserva y pago de las citas con Stripe. Lo usan paciente/pago.html y paciente/pago-exitoso.html
@RestController
@RequestMapping("/api/pagos")
public class PagoController {

    private final PagoService pagoService;

    public PagoController(PagoService pagoService) {
        this.pagoService = pagoService;
    }

    // POST /api/pagos/checkout con {"idProfesional": 5, "fecha": "2027-01-15", "hora": "10:00:00", "tipo": "online"}
    // Devuelve la URL de la página de pago de Stripe a la que hay que ir
    @PostMapping("/checkout")
    public ResponseEntity<?> iniciarPago(
            @RequestHeader(value = "Authorization", required = false) String authHeader,
            @RequestBody ReservaRequest req
    ) {
        try {
            return ResponseEntity.ok(pagoService.iniciarPago(
                    extraerToken(authHeader), req.idProfesional(), req.fecha(), req.hora(), req.tipo()));
        } catch (IllegalArgumentException | IllegalStateException e) {
            return responderError(e);
        }
    }

    // GET /api/pagos/confirmar?session_id=cs_test_...  (al volver de Stripe)
    @GetMapping("/confirmar")
    public ResponseEntity<?> confirmarPago(
            @RequestHeader(value = "Authorization", required = false) String authHeader,
            @RequestParam(value = "session_id", required = false) String idSesion
    ) {
        try {
            return ResponseEntity.ok(pagoService.confirmarPago(extraerToken(authHeader), idSesion));
        } catch (IllegalArgumentException | IllegalStateException e) {
            return responderError(e);
        }
    }

    // POST /api/pagos/7/cancelar  (el paciente ha vuelto atrás desde Stripe sin pagar)
    @PostMapping("/{idPago}/cancelar")
    public ResponseEntity<?> cancelarPago(
            @RequestHeader(value = "Authorization", required = false) String authHeader,
            @PathVariable Integer idPago
    ) {
        try {
            return ResponseEntity.ok(pagoService.cancelarPago(extraerToken(authHeader), idPago));
        } catch (IllegalArgumentException | IllegalStateException e) {
            return responderError(e);
        }
    }

    // POST /api/pagos/webhook  (avisos de Stripe: pago completado, caducado...)
    // No lleva token: se comprueba la firma que manda Stripe en la cabecera Stripe-Signature
    @PostMapping("/webhook")
    public ResponseEntity<?> avisoStripe(
            @RequestBody String cuerpo,
            @RequestHeader(value = "Stripe-Signature", required = false) String firma
    ) {
        try {
            pagoService.procesarAvisoStripe(cuerpo, firma);
            return ResponseEntity.ok(Map.of("recibido", true));
        } catch (IllegalArgumentException | IllegalStateException e) {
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

    private ResponseEntity<?> responderError(RuntimeException e) {
        String msg = e.getMessage() != null ? e.getMessage() : "Solicitud no válida.";
        if (e instanceof IllegalStateException) {
            // Stripe no está configurado o no responde
            return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(Map.of("error", msg));
        }
        if (msg.contains("Token") || msg.contains("Sesión") || msg.contains("sesión")) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("error", msg));
        }
        if (msg.contains("rol de paciente") || msg.contains("no es tuyo")) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of("error", msg));
        }
        if (msg.contains("ya está reservada")) {
            return ResponseEntity.status(HttpStatus.CONFLICT).body(Map.of("error", msg));
        }
        return ResponseEntity.badRequest().body(Map.of("error", msg));
    }

    public record ReservaRequest(Integer idProfesional, String fecha, String hora, String tipo) {}
}
