package com.despreocupate.despreocupate.controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.util.Map;

// Lo que repiten los controladores nuevos (mensajes, valoraciones, cuenta y videollamada):
// sacar el token de la cabecera y convertir los errores del servicio en el código HTTP adecuado.
final class RespuestasApi {

    private RespuestasApi() {
    }

    static String extraerToken(String authHeader) {
        if (authHeader == null) {
            return "";
        }
        if (authHeader.startsWith("Bearer ")) {
            return authHeader.substring(7).trim();
        }
        return authHeader.trim();
    }

    static ResponseEntity<?> error(IllegalArgumentException e) {
        String msg = e.getMessage() != null ? e.getMessage() : "Solicitud no válida.";
        // Primero lo prohibido (403): "Solo puedes valorar … después de tener una sesión con él"
        // habla de una sesión con el profesional, no de la sesión iniciada, y no debe dar 401.
        if (msg.contains("rol de") || msg.contains("No tienes acceso") || msg.contains("No puedes")
                || msg.contains("Solo puedes") || msg.contains("solo para")) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of("error", msg));
        }
        if (msg.contains("Token") || msg.contains("Sesión") || msg.contains("sesión")) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("error", msg));
        }
        if (msg.contains("no encontrad") || msg.contains("no tiene foto")) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("error", msg));
        }
        return ResponseEntity.badRequest().body(Map.of("error", msg));
    }
}
