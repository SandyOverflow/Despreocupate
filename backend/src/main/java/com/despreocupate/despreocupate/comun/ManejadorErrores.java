package com.despreocupate.despreocupate.comun;

import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

/** Convierte las excepciones en respuestas JSON con la forma {"error": "mensaje"}. */
@RestControllerAdvice
public class ManejadorErrores {

	@ExceptionHandler(ApiException.class)
	public ResponseEntity<Map<String, String>> apiException(ApiException e) {
		return ResponseEntity.status(e.getEstado()).body(Map.of("error", e.getMessage()));
	}

	@ExceptionHandler(MethodArgumentNotValidException.class)
	public ResponseEntity<Map<String, String>> validacion(MethodArgumentNotValidException e) {
		String mensaje = e.getBindingResult().getFieldErrors().stream()
				.map(f -> f.getField() + ": " + f.getDefaultMessage())
				.collect(Collectors.joining("; "));
		return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(Map.of("error", mensaje));
	}

	@ExceptionHandler({ HttpMessageNotReadableException.class, MethodArgumentTypeMismatchException.class })
	public ResponseEntity<Map<String, String>> peticionIncorrecta(Exception e) {
		return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(Map.of("error", "Petición incorrecta"));
	}

	/** Cualquier otro fallo: no se devuelve el detalle para no filtrar datos internos. */
	@ExceptionHandler(Exception.class)
	public ResponseEntity<Map<String, String>> inesperado(Exception e) {
		return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(Map.of("error", "Error interno del servidor"));
	}
}
