package com.despreocupate.despreocupate.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.despreocupate.despreocupate.dto.PreguntaChatbot;
import com.despreocupate.despreocupate.dto.RespuestaChatbot;
import com.despreocupate.despreocupate.service.ChatbotService;

import jakarta.validation.Valid;

// API del asistente de la zona del paciente.
// El frontend (js/chatbot.js) llama aquí con fetch.
@RestController
@RequestMapping("/api/chatbot")
public class ChatbotController {

	private final ChatbotService chatbotService;

	public ChatbotController(ChatbotService chatbotService) {
		this.chatbotService = chatbotService;
	}

	// GET /api/chatbot -> saludo inicial con las sugerencias
	@GetMapping
	public RespuestaChatbot saludo() {
		return chatbotService.responder("hola");
	}

	// POST /api/chatbot con {"texto": "..."} -> respuesta a la pregunta
	// Si el texto está vacío o pasa de 500 caracteres, @Valid devuelve un 400
	@PostMapping
	public RespuestaChatbot preguntar(@Valid @RequestBody PreguntaChatbot pregunta) {
		return chatbotService.responder(pregunta.texto());
	}
}
