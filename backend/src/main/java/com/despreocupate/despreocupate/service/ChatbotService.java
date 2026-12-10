package com.despreocupate.despreocupate.service;

import java.text.Normalizer;
import java.util.List;

import org.springframework.stereotype.Service;

import com.despreocupate.despreocupate.dto.RespuestaChatbot;

/**
 * Asistente de preguntas frecuentes de la zona del paciente.
 *
 * Funciona por palabras clave: cada tema tiene una lista de palabras y una respuesta.
 * Se busca qué tema tiene más palabras dentro de la pregunta y se devuelve su respuesta.
 * Si no coincide ninguno, se devuelve una respuesta por defecto con sugerencias.
 *
 * Las palabras se escriben sin tildes y en minúsculas porque la pregunta se normaliza
 * antes de compararla (así "Cancelación" y "cancelacion" valen igual).
 * Algunas palabras están cortadas a propósito ("reserv", "psicolog") para que sirvan
 * para varias formas: reservar, reserva, reservé...
 */
@Service
public class ChatbotService {

	// Un tema de conversación: palabras que lo activan, respuesta y preguntas sugeridas
	private record Tema(List<String> palabras, String respuesta, List<String> sugerencias) {
	}

	// Sugerencias que se enseñan al abrir el asistente o cuando no se entiende la pregunta
	public static final List<String> SUGERENCIAS_INICIALES = List.of(
			"¿Cómo reservo una cita?",
			"Quiero cancelar una cita",
			"¿Qué profesional necesito?",
			"¿Dónde veo mi historial?");

	// Si aparece alguna de estas palabras no se busca tema: se responde siempre con los teléfonos de urgencias
	private static final List<String> PALABRAS_URGENCIA = List.of(
			"suicid", "matarme", "quitarme la vida", "no quiero vivir", "hacerme dano", "autolesion",
			"urgencia", "emergencia", "no puedo respirar", "dolor en el pecho", "infarto");

	private static final String RESPUESTA_URGENCIA =
			"Si estás en peligro o es una urgencia médica, llama ahora al 112. "
			+ "Si estás pensando en quitarte la vida, puedes llamar al 024: es gratuito, "
			+ "confidencial y atiende las 24 horas. Este asistente no puede atender urgencias, "
			+ "pero no estás solo/a: pide ayuda a alguien de confianza.";

	private static final String RESPUESTA_POR_DEFECTO =
			"No he entendido bien tu pregunta. Puedo ayudarte con tus citas, los pagos, "
			+ "los profesionales, tu historial o tu cuenta. Prueba con otras palabras "
			+ "o elige una de estas opciones:";

	// El orden importa: si dos temas empatan, gana el que está antes en la lista.
	// Por eso "cancelar" va antes que "reservar" (en "cancelar la reserva" salen los dos)
	// y "privacidad" antes que "historial" (en "¿quién puede ver mi historial?").
	private final List<Tema> temas = List.of(
			new Tema(
					List.of("cancel", "anular", "reagend", "cambiar la cita", "cambiar mi cita",
							"cambiar de hora", "cambiar el dia", "mover la cita", "no puedo ir", "no voy a poder"),
					"Para cambiar o cancelar una cita entra en Agenda, pulsa «Ver detalles» en la cita "
					+ "y elige «Reagendar» o «Cancelar». Si es con poca antelación, te recomendamos "
					+ "avisar también a tu profesional desde Mensajes.",
					List.of("¿Cómo reservo una cita?", "¿Cómo escribo a mi profesional?")),
			new Tema(
					List.of("reserv", "pedir cita", "pedir una cita", "coger cita", "agendar",
							"nueva cita", "sacar cita", "concertar", "primera cita"),
					"Reservar es muy fácil: entra en Profesionales, elige la especialidad y el profesional, "
					+ "selecciona el día y la hora que te vengan bien y pulsa «Continuar». "
					+ "Antes de pagar verás un resumen con la fecha, la hora y el precio.",
					List.of("¿Cómo se paga?", "¿Qué profesional necesito?")),
			new Tema(
					List.of("pago", "pagar", "paga", "pague", "tarjeta", "cobr", "precio", "cuesta", "cuanto vale", "factura",
							"reembols", "devolucion", "dinero", "bizum"),
					"El pago se hace con tarjeta justo después de elegir día y hora. Primero verás el resumen "
					+ "de la reserva con el precio de la sesión y, al pulsar \"Pagar con tarjeta\", irás a la página "
					+ "segura de Stripe. Tus datos de la tarjeta no pasan por DesPreocúpate+. "
					+ "Cuando el pago se completa aparece la confirmación y la cita se añade a tu agenda.",
					List.of("¿Cómo reservo una cita?", "¿Mis datos están protegidos?")),
			new Tema(
					List.of("videollamada", "video", "online", "camara", "conectarme", "unirme",
							"enlace de la sesion", "sesion online"),
					"Las sesiones online se hacen por videollamada con Jitsi Meet, sin instalar nada. "
					+ "Entra en Agenda, abre los detalles de la cita y pulsa «Unirse a videollamada» "
					+ "unos minutos antes de la hora; se abre en otra pestaña. También puedes entrar "
					+ "con el botón de la cámara del chat con tu profesional. La cita tiene que estar confirmada.",
					List.of("Quiero cancelar una cita", "¿Cómo escribo a mi profesional?")),
			new Tema(
					List.of("privacidad", "proteg", "quien puede ver", "quien ve", "confidencial",
							"seguridad", "rgpd", "datos estan", "borrar mi cuenta"),
					"Tus datos de salud solo los pueden ver tú y los profesionales que te atienden. "
					+ "La conexión con la aplicación va cifrada y puedes consultar en cualquier momento "
					+ "la política de privacidad que aceptaste al registrarte.",
					List.of("¿Dónde veo mi historial?", "Quiero cambiar mis datos")),
			new Tema(
					List.of("historial", "informe", "documento", "progreso", "evolucion", "seguimiento",
							"mis datos de salud", "descargar"),
					"Tu historial de bienestar está en Inicio, en el apartado «Mi historial». "
					+ "Ahí puedes consultar y completar tus antecedentes, tus objetivos y tus observaciones. "
					+ "Los profesionales con los que tienes cita también lo consultan para coordinarse entre ellos.",
					List.of("¿Quién puede ver mi historial?", "¿Qué profesional necesito?")),
			new Tema(
					List.of("mensaje", "escribir", "escribo", "chat", "contactar", "hablar con",
							"preguntar a mi", "comunicarme"),
					"Puedes escribir a tus profesionales desde Mensajes, en el menú de abajo. "
					+ "Elige la conversación y escribe tu mensaje; el número rojo del menú te avisa "
					+ "de los mensajes que aún no has leído.",
					List.of("¿Cómo funciona la videollamada?", "Quiero cancelar una cita")),
			new Tema(
					List.of("perfil", "contrasena", "foto", "correo", "telefono", "cuenta",
							"notificacion", "cambiar mis datos", "cerrar sesion", "direccion"),
					"Tus datos personales están en «Mi perfil», en el menú de abajo. Desde ahí puedes "
					+ "subir o quitar tu foto, cambiar la contraseña, ver tus pagos, activar o desactivar "
					+ "las notificaciones y cerrar sesión.",
					List.of("¿Mis datos están protegidos?", "¿Dónde veo mi historial?")),
			new Tema(
					List.of("valorar", "valoracion", "resena", "opinion", "estrellas", "puntuar"),
					"Cuando ya has tenido una sesión, entra en Agenda, abre los detalles de esa cita "
					+ "y en «Valora tu sesión» elige de 1 a 5 estrellas y, si quieres, deja un comentario. "
					+ "Si cambias de opinión puedes actualizar tu valoración más adelante.",
					List.of("¿Qué profesional necesito?", "¿Cómo escribo a mi profesional?")),
			new Tema(
					List.of("que profesional", "cual elijo", "no se a quien", "psicolog", "nutricion",
							"fisio", "entrenador", "ansiedad", "estres", "dormir", "insomnio", "dieta",
							"adelgazar", "comer", "dolor", "duele", "espalda", "rodilla", "lesion",
							"contractura", "ejercicio", "deporte", "especialista"),
					"Te oriento según lo que necesites:\n"
					+ "• Psicología: estrés, ansiedad, ánimo o problemas para dormir.\n"
					+ "• Nutrición: alimentación, peso o dietas adaptadas.\n"
					+ "• Fisioterapia: dolores, lesiones o contracturas.\n"
					+ "• Entrenamiento personal: empezar a hacer ejercicio o mejorar tu forma física.\n"
					+ "No puedo valorar tu caso, pero cualquiera de ellos te puede ayudar en la primera "
					+ "sesión. Los encuentras en Profesionales.",
					List.of("¿Cómo reservo una cita?", "¿Cómo se paga?")),
			new Tema(
					List.of("gracias", "adios", "hasta luego", "perfecto", "genial", "vale"),
					"¡De nada! Si te surge cualquier otra duda, aquí estaré. Que tengas un buen día.",
					List.of()),
			new Tema(
					List.of("hola", "buenas", "buenos dias", "hey", "ayuda", "que puedes hacer"),
					"¡Hola! Soy el asistente de DesPreocúpate+. Te ayudo con dudas sobre tus citas, "
					+ "los pagos, los profesionales o tu historial. ¿Qué necesitas?",
					SUGERENCIAS_INICIALES));

	public RespuestaChatbot responder(String pregunta) {
		String texto = normalizar(pregunta);

		if (texto.isEmpty()) {
			return new RespuestaChatbot(RESPUESTA_POR_DEFECTO, SUGERENCIAS_INICIALES, false);
		}

		// Lo primero, comprobar si es una urgencia
		for (String palabra : PALABRAS_URGENCIA) {
			if (texto.contains(palabra)) {
				return new RespuestaChatbot(RESPUESTA_URGENCIA, List.of(), true);
			}
		}

		// Buscamos el tema con más palabras clave dentro de la pregunta
		Tema mejorTema = null;
		int mejorPuntuacion = 0;

		for (Tema tema : temas) {
			int puntuacion = 0;
			for (String palabra : tema.palabras()) {
				if (texto.contains(palabra)) {
					puntuacion++;
				}
			}
			// Con ">" (y no ">=") en caso de empate se queda el primero de la lista
			if (puntuacion > mejorPuntuacion) {
				mejorPuntuacion = puntuacion;
				mejorTema = tema;
			}
		}

		if (mejorTema == null) {
			return new RespuestaChatbot(RESPUESTA_POR_DEFECTO, SUGERENCIAS_INICIALES, false);
		}

		return new RespuestaChatbot(mejorTema.respuesta(), mejorTema.sugerencias(), false);
	}

	// Pasa el texto a minúsculas y le quita las tildes (á -> a, ñ -> n)
	// para que dé igual cómo escriba el usuario
	private String normalizar(String texto) {
		if (texto == null) {
			return "";
		}
		String sinTildes = Normalizer.normalize(texto.toLowerCase(), Normalizer.Form.NFD)
				.replaceAll("\\p{M}", "");
		return sinTildes.trim();
	}
}
