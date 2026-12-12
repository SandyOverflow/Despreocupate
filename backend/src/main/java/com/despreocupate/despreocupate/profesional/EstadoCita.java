package com.despreocupate.despreocupate.profesional;

/** Estados de una cita (coinciden con el ENUM de la tabla cita) y qué cambios están permitidos. */
public enum EstadoCita {
	pendiente, confirmada, cancelada, finalizada;

	/** pendiente → confirmada o cancelada; confirmada → finalizada o cancelada; el resto son finales. */
	public boolean puedePasarA(EstadoCita nuevo) {
		return switch (this) {
			case pendiente -> nuevo == confirmada || nuevo == cancelada;
			case confirmada -> nuevo == finalizada || nuevo == cancelada;
			case cancelada, finalizada -> false;
		};
	}
}
