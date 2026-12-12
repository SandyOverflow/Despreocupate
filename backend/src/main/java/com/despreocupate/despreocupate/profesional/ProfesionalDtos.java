package com.despreocupate.despreocupate.profesional;

import java.util.List;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Objetos que entran y salen de la API del profesional. */
public final class ProfesionalDtos {

	private ProfesionalDtos() {
	}

	public record Resumen(String nombre, int citasHoy, int pacientes, int mensajesSinLeer, Double valoracionMedia) {
	}

	public record CitaVista(int id, String fecha, String hora, int idPaciente, String paciente,
			String estado, String tipo, String observaciones) {
	}

	public record CambioEstado(@NotNull(message = "es obligatorio") EstadoCita estado) {
	}

	public record PacienteVista(int idPaciente, String nombre, String ultimaCita, int totalCitas) {
	}

	public record DocumentoVista(int id, String titulo, String contenido, String fecha, String tipo, String profesional) {
	}

	public record HistorialVista(int idPaciente, String paciente, String antecedentes, String objetivos,
			String observacionesGenerales, List<DocumentoVista> documentos) {
	}

	public record NuevoDocumento(
			@NotBlank(message = "es obligatorio") @Size(max = 150, message = "máximo 150 caracteres") String titulo,
			@NotBlank(message = "es obligatorio") @Size(max = 10000, message = "máximo 10000 caracteres") String contenido,
			@NotNull(message = "es obligatorio") TipoDocumento tipo) {
	}

	public record ValoracionVista(int id, String paciente, int puntuacion, String comentario, String fecha) {
	}

	public record ValoracionesRespuesta(Double media, int total, List<ValoracionVista> valoraciones) {
	}
}
