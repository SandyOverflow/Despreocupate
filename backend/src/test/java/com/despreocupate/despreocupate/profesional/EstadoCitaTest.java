package com.despreocupate.despreocupate.profesional;

import static com.despreocupate.despreocupate.profesional.EstadoCita.*;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class EstadoCitaTest {

	@Test
	void unaCitaPendienteSePuedeConfirmarOCancelar() {
		assertTrue(pendiente.puedePasarA(confirmada));
		assertTrue(pendiente.puedePasarA(cancelada));
	}

	@Test
	void noSePuedeFinalizarUnaCitaSinConfirmar() {
		assertFalse(pendiente.puedePasarA(finalizada));
	}

	@Test
	void unaCitaConfirmadaSePuedeFinalizarOCancelar() {
		assertTrue(confirmada.puedePasarA(finalizada));
		assertTrue(confirmada.puedePasarA(cancelada));
		assertFalse(confirmada.puedePasarA(pendiente));
	}

	@Test
	void losEstadosFinalesNoCambian() {
		for (EstadoCita nuevo : EstadoCita.values()) {
			assertFalse(cancelada.puedePasarA(nuevo));
			assertFalse(finalizada.puedePasarA(nuevo));
		}
	}
}
