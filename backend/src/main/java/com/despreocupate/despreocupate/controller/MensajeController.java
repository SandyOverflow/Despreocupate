package com.despreocupate.despreocupate.controller;

import com.despreocupate.despreocupate.service.MensajeService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

// Mensajes entre paciente y profesional (mensajes.html y chat.html de las dos zonas).
// El {idContacto} es el idProfesional si escribe un paciente, o el idPaciente si escribe un profesional.
@RestController
@RequestMapping("/api/mensajes")
public class MensajeController {

    private final MensajeService mensajeService;

    public MensajeController(MensajeService mensajeService) {
        this.mensajeService = mensajeService;
    }

    @GetMapping
    public ResponseEntity<?> listarConversaciones(@RequestHeader(value = "Authorization", required = false) String authHeader) {
        try {
            return ResponseEntity.ok(mensajeService.listarConversaciones(RespuestasApi.extraerToken(authHeader)));
        } catch (IllegalArgumentException e) {
            return RespuestasApi.error(e);
        }
    }

    @GetMapping("/sin-leer")
    public ResponseEntity<?> contarSinLeer(@RequestHeader(value = "Authorization", required = false) String authHeader) {
        try {
            return ResponseEntity.ok(Map.of("total", mensajeService.contarSinLeer(RespuestasApi.extraerToken(authHeader))));
        } catch (IllegalArgumentException e) {
            return RespuestasApi.error(e);
        }
    }

    @GetMapping("/{idContacto}")
    public ResponseEntity<?> obtenerConversacion(
            @RequestHeader(value = "Authorization", required = false) String authHeader,
            @PathVariable Integer idContacto
    ) {
        try {
            return ResponseEntity.ok(mensajeService.obtenerConversacion(RespuestasApi.extraerToken(authHeader), idContacto));
        } catch (IllegalArgumentException e) {
            return RespuestasApi.error(e);
        }
    }

    // Cuerpo: {"texto": "Hola, ¿la sesión sigue siendo online?"}
    @PostMapping("/{idContacto}")
    public ResponseEntity<?> enviar(
            @RequestHeader(value = "Authorization", required = false) String authHeader,
            @PathVariable Integer idContacto,
            @RequestBody EnviarMensajeRequest req
    ) {
        try {
            return ResponseEntity.ok(mensajeService.enviar(RespuestasApi.extraerToken(authHeader), idContacto, req.texto()));
        } catch (IllegalArgumentException e) {
            return RespuestasApi.error(e);
        }
    }

    public record EnviarMensajeRequest(String texto) {}
}
