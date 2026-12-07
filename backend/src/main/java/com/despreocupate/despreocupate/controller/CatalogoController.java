package com.despreocupate.despreocupate.controller;

import com.despreocupate.despreocupate.service.CatalogoService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

// Consulta pública de profesionales para la pantalla de reserva (paciente/reserva.html)
@RestController
@RequestMapping("/api/profesionales")
public class CatalogoController {

    private final CatalogoService catalogoService;

    public CatalogoController(CatalogoService catalogoService) {
        this.catalogoService = catalogoService;
    }

    // GET /api/profesionales?especialidad=Psicología
    @GetMapping
    public ResponseEntity<?> listar(@RequestParam(required = false) String especialidad) {
        try {
            return ResponseEntity.ok(catalogoService.listarProfesionales(especialidad));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    // GET /api/profesionales/5/horas-ocupadas?fecha=2027-01-15 -> ["10:00", "17:30"]
    @GetMapping("/{idProfesional}/horas-ocupadas")
    public ResponseEntity<?> horasOcupadas(@PathVariable Integer idProfesional, @RequestParam(required = false) String fecha) {
        try {
            return ResponseEntity.ok(catalogoService.horasOcupadas(idProfesional, fecha));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }
}
