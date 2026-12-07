package com.despreocupate.despreocupate.dto;

import java.util.List;

// Lo que devuelve el asistente:
// - texto: la respuesta que se muestra en el chat
// - sugerencias: botones con preguntas que el usuario puede pulsar después
// - urgente: true si se ha detectado una situación de urgencia (el frontend la pinta en rojo)
public record RespuestaChatbot(String texto, List<String> sugerencias, boolean urgente) {
}
