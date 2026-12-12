package com.despreocupate.despreocupate.profesional;

import java.security.Principal;
import java.time.LocalDate;
import java.util.List;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import com.despreocupate.despreocupate.profesional.ProfesionalDtos.*;

import jakarta.validation.Valid;

/** API de la zona de profesional. Todas las rutas cuelgan de /api/profesional. */
@RestController
@RequestMapping("/api/profesional")
public class ProfesionalController {

	private final ProfesionalService servicio;

	public ProfesionalController(ProfesionalService servicio) {
		this.servicio = servicio;
	}

	@GetMapping("/resumen")
	public Resumen resumen(Principal usuario) {
		return servicio.resumen(usuario.getName());
	}

	/** GET /api/profesional/citas?desde=2026-12-01&hasta=2026-12-31 (sin parámetros: hoy). */
	@GetMapping("/citas")
	public List<CitaVista> citas(Principal usuario,
			@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
			@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta) {
		return servicio.citas(usuario.getName(), desde, hasta);
	}

	@PutMapping("/citas/{id}/estado")
	public void cambiarEstado(Principal usuario, @PathVariable int id, @Valid @RequestBody CambioEstado cambio) {
		servicio.cambiarEstado(usuario.getName(), id, cambio.estado());
	}

	@GetMapping("/pacientes")
	public List<PacienteVista> pacientes(Principal usuario) {
		return servicio.pacientes(usuario.getName());
	}

	@GetMapping("/pacientes/{id}/historial")
	public HistorialVista historial(Principal usuario, @PathVariable int id) {
		return servicio.historial(usuario.getName(), id);
	}

	@PostMapping("/pacientes/{id}/documentos")
	@ResponseStatus(HttpStatus.CREATED)
	public DocumentoVista crearDocumento(Principal usuario, @PathVariable int id,
			@Valid @RequestBody NuevoDocumento documento) {
		return servicio.crearDocumento(usuario.getName(), id, documento);
	}

	@GetMapping("/valoraciones")
	public ValoracionesRespuesta valoraciones(Principal usuario) {
		return servicio.valoraciones(usuario.getName());
	}
}
