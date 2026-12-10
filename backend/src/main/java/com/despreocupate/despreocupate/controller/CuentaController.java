package com.despreocupate.despreocupate.controller;

import com.despreocupate.despreocupate.entity.FotoUsuario;
import com.despreocupate.despreocupate.service.CuentaService;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

// Opciones de "Mi perfil" comunes a pacientes y profesionales, y las fotos de perfil
@RestController
public class CuentaController {

    private final CuentaService cuentaService;

    public CuentaController(CuentaService cuentaService) {
        this.cuentaService = cuentaService;
    }

    @GetMapping("/api/cuenta")
    public ResponseEntity<?> resumen(@RequestHeader(value = "Authorization", required = false) String authHeader) {
        try {
            return ResponseEntity.ok(cuentaService.resumenCuenta(RespuestasApi.extraerToken(authHeader)));
        } catch (IllegalArgumentException e) {
            return RespuestasApi.error(e);
        }
    }

    // Cuerpo: {"actual": "...", "nueva": "..."}
    @PutMapping("/api/cuenta/contrasena")
    public ResponseEntity<?> cambiarContrasena(
            @RequestHeader(value = "Authorization", required = false) String authHeader,
            @RequestBody CambiarContrasenaRequest req
    ) {
        try {
            cuentaService.cambiarContrasena(RespuestasApi.extraerToken(authHeader), req.actual(), req.nueva());
            return ResponseEntity.ok(Map.of("mensaje", "Contraseña cambiada correctamente."));
        } catch (IllegalArgumentException e) {
            return RespuestasApi.error(e);
        }
    }

    // Cuerpo: {"imagen": "data:image/jpeg;base64,..."} (el navegador la reduce antes de enviarla)
    @PutMapping("/api/cuenta/foto")
    public ResponseEntity<?> guardarFoto(
            @RequestHeader(value = "Authorization", required = false) String authHeader,
            @RequestBody FotoRequest req
    ) {
        try {
            cuentaService.guardarFoto(RespuestasApi.extraerToken(authHeader), req.imagen());
            return ResponseEntity.ok(Map.of("mensaje", "Foto guardada."));
        } catch (IllegalArgumentException e) {
            return RespuestasApi.error(e);
        }
    }

    @DeleteMapping("/api/cuenta/foto")
    public ResponseEntity<?> borrarFoto(@RequestHeader(value = "Authorization", required = false) String authHeader) {
        try {
            cuentaService.borrarFoto(RespuestasApi.extraerToken(authHeader));
            return ResponseEntity.ok(Map.of("mensaje", "Foto eliminada."));
        } catch (IllegalArgumentException e) {
            return RespuestasApi.error(e);
        }
    }

    // Pagos (paciente) o cobros (profesional)
    @GetMapping("/api/cuenta/pagos")
    public ResponseEntity<?> listarPagos(@RequestHeader(value = "Authorization", required = false) String authHeader) {
        try {
            return ResponseEntity.ok(cuentaService.listarPagos(RespuestasApi.extraerToken(authHeader)));
        } catch (IllegalArgumentException e) {
            return RespuestasApi.error(e);
        }
    }

    // La foto de un usuario como imagen, para usarla directamente en el CSS o en un <img>
    @GetMapping("/api/fotos/{idUsuario}")
    public ResponseEntity<?> verFoto(@PathVariable Integer idUsuario) {
        try {
            FotoUsuario foto = cuentaService.obtenerFoto(idUsuario);
            return ResponseEntity.ok()
                    .contentType(MediaType.parseMediaType(foto.getTipo()))
                    .cacheControl(CacheControl.noCache())
                    .body(foto.getImagen());
        } catch (IllegalArgumentException e) {
            return RespuestasApi.error(e);
        }
    }

    public record CambiarContrasenaRequest(String actual, String nueva) {}

    public record FotoRequest(String imagen) {}
}
