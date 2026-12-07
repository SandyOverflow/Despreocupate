package com.despreocupate.despreocupate.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

// Lo que envía el frontend cuando el usuario escribe al asistente
public record PreguntaChatbot(
		@NotBlank(message = "La pregunta no puede estar vacía")
		@Size(max = 500, message = "La pregunta no puede tener más de 500 caracteres")
		String texto) {
}
