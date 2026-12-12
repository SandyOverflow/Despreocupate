package com.despreocupate.despreocupate.profesional;

/** Tipos de documento. La base de datos guarda "recomendación" con tilde. */
public enum TipoDocumento {
	dieta("dieta"), rutina("rutina"), informe("informe"), recomendacion("recomendación"), otro("otro");

	private final String valorBd;

	TipoDocumento(String valorBd) {
		this.valorBd = valorBd;
	}

	public String getValorBd() {
		return valorBd;
	}
}
