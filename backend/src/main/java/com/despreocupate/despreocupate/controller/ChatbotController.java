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

// Chatbot de la zona del paciente
@RestController
@RequestMapping("/api/chatbot")
public class ChatbotController {

	private final ChatbotService chatbotService;

	public ChatbotController(ChatbotService chatbotService) {
		this.chatbotService = chatbotService;
	}

	// GET /api/chatbot (saludo y sugerencias)
	@GetMapping
	public RespuestaChatbot saludo() {
		return chatbotService.responder("hola");
	}

	// POST /api/chatbot con {"texto": "..."}, máximo 500 caracteres
	@PostMapping
	public RespuestaChatbot preguntar(@Valid @RequestBody PreguntaChatbot pregunta) {
		return chatbotService.responder(pregunta.texto());
	}
}
