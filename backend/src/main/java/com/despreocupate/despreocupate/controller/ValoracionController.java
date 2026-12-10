package com.despreocupate.despreocupate.controller;

import com.despreocupate.despreocupate.service.ValoracionService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

// Valoraciones: el paciente valora desde el detalle de la cita y el profesional las ve en "Mis valoraciones"
@RestController
@RequestMapping("/api/valoraciones")
public class ValoracionController {

    private final ValoracionService valoracionService;

    public ValoracionController(ValoracionService valoracionService) {
        this.valoracionService = valoracionService;
    }

    // Paciente: GET /api/valoraciones/mia?idProfesional=5
    @GetMapping("/mia")
    public ResponseEntity<?> consultarMiValoracion(
            @RequestHeader(value = "Authorization", required = false) String authHeader,
            @RequestParam(required = false) Integer idProfesional
    ) {
        try {
            return ResponseEntity.ok(valoracionService.consultarMiValoracion(RespuestasApi.extraerToken(authHeader), idProfesional));
        } catch (IllegalArgumentException e) {
            return RespuestasApi.error(e);
        }
    }

    // Paciente: {"idProfesional": 5, "puntuacion": 4, "comentario": "Muy atenta"}
    @PostMapping
    public ResponseEntity<?> valorar(
            @RequestHeader(value = "Authorization", required = false) String authHeader,
            @RequestBody ValorarRequest req
    ) {
        try {
            return ResponseEntity.ok(valoracionService.valorar(
                    RespuestasApi.extraerToken(authHeader), req.idProfesional(), req.puntuacion(), req.comentario()));
        } catch (IllegalArgumentException e) {
            return RespuestasApi.error(e);
        }
    }

    // Profesional: nota media, número de valoraciones y la lista
    @GetMapping("/recibidas")
    public ResponseEntity<?> listarRecibidas(@RequestHeader(value = "Authorization", required = false) String authHeader) {
        try {
            return ResponseEntity.ok(valoracionService.listarRecibidas(RespuestasApi.extraerToken(authHeader)));
        } catch (IllegalArgumentException e) {
            return RespuestasApi.error(e);
        }
    }

    public record ValorarRequest(Integer idProfesional, Integer puntuacion, String comentario) {}
}
