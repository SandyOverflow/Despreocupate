package com.despreocupate.despreocupate.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.despreocupate.despreocupate.dto.RespuestaChatbot;

// Pruebas unitarias del asistente. No necesitan arrancar Spring ni la base de datos.
class ChatbotServiceTest {

	private final ChatbotService chatbot = new ChatbotService();

	@Test
	void respondeComoReservarUnaCita() {
		RespuestaChatbot respuesta = chatbot.responder("¿Cómo reservo una cita?");

		assertTrue(respuesta.texto().contains("Profesionales"));
		assertFalse(respuesta.urgente());
	}

	@Test
	void daIgualLasMayusculasYLasTildes() {
		String conTildes = chatbot.responder("CANCELACIÓN de mi cita").texto();
		String sinTildes = chatbot.responder("cancelacion de mi cita").texto();

		assertEquals(conTildes, sinTildes);
		assertTrue(conTildes.contains("Cancelar"));
	}

	@Test
	void cancelarGanaAReservarSiSalenLosDos() {
		RespuestaChatbot respuesta = chatbot.responder("Quiero cancelar la reserva");

		assertTrue(respuesta.texto().contains("Reagendar"));
	}

	@Test
	void privacidadGanaAHistorialSiSalenLosDos() {
		RespuestaChatbot respuesta = chatbot.responder("¿Quién puede ver mi historial?");

		assertTrue(respuesta.texto().contains("solo los pueden ver"));
	}

	@Test
	void orientaSobreQueProfesionalElegir() {
		RespuestaChatbot respuesta = chatbot.responder("Tengo mucho estrés y duermo fatal");

		assertTrue(respuesta.texto().contains("Psicología"));
	}

	@Test
	void detectaUnaUrgenciaYDaLosTelefonos() {
		RespuestaChatbot respuesta = chatbot.responder("tengo un dolor en el pecho muy fuerte");

		assertTrue(respuesta.urgente());
		assertTrue(respuesta.texto().contains("112"));
		assertTrue(respuesta.sugerencias().isEmpty());
	}

	@Test
	void laUrgenciaVaAntesQueCualquierOtroTema() {
		// Aunque hable de una cita, si hay una palabra de urgencia se responde con los teléfonos
		RespuestaChatbot respuesta = chatbot.responder("no puedo ir a la cita, quiero hacerme daño");

		assertTrue(respuesta.urgente());
		assertTrue(respuesta.texto().contains("024"));
	}

	@Test
	void siNoEntiendeLaPreguntaDaSugerencias() {
		RespuestaChatbot respuesta = chatbot.responder("asdfgh");

		assertTrue(respuesta.texto().startsWith("No he entendido"));
		assertEquals(ChatbotService.SUGERENCIAS_INICIALES, respuesta.sugerencias());
	}

	@Test
	void unaPreguntaVaciaNoDaError() {
		RespuestaChatbot respuesta = chatbot.responder("   ");

		assertFalse(respuesta.urgente());
		assertFalse(respuesta.sugerencias().isEmpty());
	}

	@Test
	void todasLasSugerenciasTienenRespuesta() {
		// Si una sugerencia no se entendiera, el usuario pulsaría un botón y le diríamos "No he entendido"
		for (String sugerencia : ChatbotService.SUGERENCIAS_INICIALES) {
			RespuestaChatbot respuesta = chatbot.responder(sugerencia);
			assertFalse(respuesta.texto().startsWith("No he entendido"), "Sin respuesta para: " + sugerencia);
		}
	}
}
