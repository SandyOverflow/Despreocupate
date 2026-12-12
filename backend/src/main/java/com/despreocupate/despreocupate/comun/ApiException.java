package com.despreocupate.despreocupate.comun;

import org.springframework.http.HttpStatus;

/** Error previsto de la API: lleva el código HTTP que debe recibir el frontend. */
public class ApiException extends RuntimeException {

	private final HttpStatus estado;

	public ApiException(HttpStatus estado, String mensaje) {
		super(mensaje);
		this.estado = estado;
	}

	public HttpStatus getEstado() {
		return estado;
	}
}
