package com.despreocupate.despreocupate.controller;

import com.despreocupate.despreocupate.service.VideollamadaService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

// Dirección de la sala de Jitsi de una cita online
@RestController
@RequestMapping("/api/videollamada")
public class VideollamadaController {

    private final VideollamadaService videollamadaService;

    public VideollamadaController(VideollamadaService videollamadaService) {
        this.videollamadaService = videollamadaService;
    }

    // GET /api/videollamada/cita/12
    @GetMapping("/cita/{idCita}")
    public ResponseEntity<?> salaDeCita(
            @RequestHeader(value = "Authorization", required = false) String authHeader,
            @PathVariable Integer idCita
    ) {
        try {
            return ResponseEntity.ok(videollamadaService.salaDeCita(RespuestasApi.extraerToken(authHeader), idCita));
        } catch (IllegalArgumentException e) {
            return RespuestasApi.error(e);
        }
    }

    // GET /api/videollamada/contacto/5  (botón de vídeo del chat: la próxima cita online con esa persona)
    @GetMapping("/contacto/{idContacto}")
    public ResponseEntity<?> salaConContacto(
            @RequestHeader(value = "Authorization", required = false) String authHeader,
            @PathVariable Integer idContacto
    ) {
        try {
            return ResponseEntity.ok(videollamadaService.salaConContacto(RespuestasApi.extraerToken(authHeader), idContacto));
        } catch (IllegalArgumentException e) {
            return RespuestasApi.error(e);
        }
    }
}
