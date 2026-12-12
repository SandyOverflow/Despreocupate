package com.despreocupate.despreocupate.profesional;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class TipoDocumentoTest {

	@Test
	void recomendacionSeGuardaConTildeComoEnLaBaseDeDatos() {
		assertEquals("recomendación", TipoDocumento.recomendacion.getValorBd());
		assertEquals("dieta", TipoDocumento.dieta.getValorBd());
	}
}
