package com.despreocupate.despreocupate.profesional;

import java.time.LocalDate;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.despreocupate.despreocupate.comun.ApiException;
import com.despreocupate.despreocupate.profesional.ProfesionalDtos.*;

/**
 * Lógica de la zona de profesional. Cada método recibe el correo de quien ha iniciado sesión
 * y solo devuelve o modifica datos de ese profesional.
 */
@Service
public class ProfesionalService {

	private final JdbcTemplate jdbc;

	public ProfesionalService(JdbcTemplate jdbc) {
		this.jdbc = jdbc;
	}

	/** Id del profesional que corresponde al correo, o 403 si esa cuenta no es de un profesional. */
	int idProfesional(String email) {
		List<Integer> ids = jdbc.queryForList(
				"SELECT p.id_profesional FROM profesional p JOIN usuario u ON u.id_usuario = p.id_usuario WHERE u.email = ?",
				Integer.class, email);
		if (ids.isEmpty()) {
			throw new ApiException(HttpStatus.FORBIDDEN, "Esta cuenta no es de un profesional");
		}
		return ids.get(0);
	}

	public Resumen resumen(String email) {
		int idPro = idProfesional(email);
		String nombre = jdbc.queryForObject(
				"SELECT CONCAT(u.nombre, ' ', u.apellidos) FROM profesional p JOIN usuario u ON u.id_usuario = p.id_usuario WHERE p.id_profesional = ?",
				String.class, idPro);
		int citasHoy = jdbc.queryForObject(
				"SELECT COUNT(*) FROM cita WHERE id_profesional = ? AND fecha = CURDATE() AND estado IN ('pendiente','confirmada')",
				Integer.class, idPro);
		int pacientes = jdbc.queryForObject(
				"SELECT COUNT(DISTINCT id_paciente) FROM cita WHERE id_profesional = ?", Integer.class, idPro);
		int sinLeer = jdbc.queryForObject(
				"SELECT COUNT(*) FROM mensaje WHERE id_profesional = ? AND emisor = 'paciente' AND leido = FALSE",
				Integer.class, idPro);
		Double media = jdbc.queryForObject("SELECT AVG(puntuacion) FROM valoracion WHERE id_profesional = ?",
				Double.class, idPro);
		return new Resumen(nombre, citasHoy, pacientes, sinLeer, media == null ? null : Math.round(media * 10) / 10.0);
	}

	/** Citas entre dos fechas, ambas incluidas. Si falta alguna se usa el día de hoy. */
	public List<CitaVista> citas(String email, LocalDate desde, LocalDate hasta) {
		int idPro = idProfesional(email);
		LocalDate d = desde != null ? desde : LocalDate.now();
		LocalDate h = hasta != null ? hasta : d;
		if (h.isBefore(d)) {
			throw new ApiException(HttpStatus.BAD_REQUEST, "La fecha final es anterior a la inicial");
		}
		if (d.plusDays(62).isBefore(h)) {
			throw new ApiException(HttpStatus.BAD_REQUEST, "El intervalo no puede superar dos meses");
		}
		return jdbc.query(
				"SELECT c.id_cita, c.fecha, c.hora, c.id_paciente, CONCAT(u.nombre, ' ', u.apellidos) AS paciente, "
						+ "c.estado, c.tipo, c.observaciones "
						+ "FROM cita c JOIN paciente pa ON pa.id_paciente = c.id_paciente "
						+ "JOIN usuario u ON u.id_usuario = pa.id_usuario "
						+ "WHERE c.id_profesional = ? AND c.fecha BETWEEN ? AND ? ORDER BY c.fecha, c.hora",
				(rs, n) -> new CitaVista(rs.getInt("id_cita"), rs.getDate("fecha").toLocalDate().toString(),
						rs.getTime("hora").toLocalTime().toString().substring(0, 5), rs.getInt("id_paciente"),
						rs.getString("paciente"), rs.getString("estado"), rs.getString("tipo"),
						rs.getString("observaciones")),
				idPro, java.sql.Date.valueOf(d), java.sql.Date.valueOf(h));
	}

	@Transactional
	public void cambiarEstado(String email, int idCita, EstadoCita nuevo) {
		int idPro = idProfesional(email);
		List<String> actual = jdbc.queryForList("SELECT estado FROM cita WHERE id_cita = ? AND id_profesional = ?",
				String.class, idCita, idPro);
		if (actual.isEmpty()) {
			// También se usa para citas de otro profesional: no se revela que existen
			throw new ApiException(HttpStatus.NOT_FOUND, "Cita no encontrada");
		}
		EstadoCita antes = EstadoCita.valueOf(actual.get(0));
		if (!antes.puedePasarA(nuevo)) {
			throw new ApiException(HttpStatus.CONFLICT, "No se puede pasar una cita de " + antes + " a " + nuevo);
		}
		jdbc.update("UPDATE cita SET estado = ? WHERE id_cita = ?", nuevo.name(), idCita);
	}

	public List<PacienteVista> pacientes(String email) {
		int idPro = idProfesional(email);
		return jdbc.query(
				"SELECT pa.id_paciente, CONCAT(u.nombre, ' ', u.apellidos) AS nombre, MAX(c.fecha) AS ultima, COUNT(*) AS total "
						+ "FROM cita c JOIN paciente pa ON pa.id_paciente = c.id_paciente "
						+ "JOIN usuario u ON u.id_usuario = pa.id_usuario "
						+ "WHERE c.id_profesional = ? GROUP BY pa.id_paciente, u.nombre, u.apellidos ORDER BY nombre",
				(rs, n) -> new PacienteVista(rs.getInt("id_paciente"), rs.getString("nombre"),
						rs.getDate("ultima").toLocalDate().toString(), rs.getInt("total")),
				idPro);
	}

	/** Un profesional solo puede ver el historial de pacientes con los que tiene alguna cita. */
	private void comprobarRelacion(int idPro, int idPaciente) {
		int n = jdbc.queryForObject("SELECT COUNT(*) FROM cita WHERE id_profesional = ? AND id_paciente = ?",
				Integer.class, idPro, idPaciente);
		if (n == 0) {
			throw new ApiException(HttpStatus.NOT_FOUND, "Paciente no encontrado");
		}
	}

	public HistorialVista historial(String email, int idPaciente) {
		int idPro = idProfesional(email);
		comprobarRelacion(idPro, idPaciente);
		String paciente = jdbc.queryForObject(
				"SELECT CONCAT(u.nombre, ' ', u.apellidos) FROM paciente pa JOIN usuario u ON u.id_usuario = pa.id_usuario WHERE pa.id_paciente = ?",
				String.class, idPaciente);
		List<HistorialVista> filas = jdbc.query(
				"SELECT id_historial, antecedentes, objetivos, observaciones_generales FROM historial_bienestar WHERE id_paciente = ?",
				(rs, n) -> new HistorialVista(idPaciente, paciente, rs.getString("antecedentes"),
						rs.getString("objetivos"), rs.getString("observaciones_generales"), List.of()),
				idPaciente);
		if (filas.isEmpty()) {
			return new HistorialVista(idPaciente, paciente, null, null, null, List.of());
		}
		HistorialVista h = filas.get(0);
		List<DocumentoVista> docs = jdbc.query(
				"SELECT d.id_documento, d.titulo, d.contenido, d.fecha_creacion, d.tipo_documento, "
						+ "CONCAT(u.nombre, ' ', u.apellidos) AS profesional "
						+ "FROM documento d JOIN historial_bienestar h ON h.id_historial = d.id_historial "
						+ "JOIN profesional p ON p.id_profesional = d.id_profesional "
						+ "JOIN usuario u ON u.id_usuario = p.id_usuario "
						+ "WHERE h.id_paciente = ? ORDER BY d.fecha_creacion DESC, d.id_documento DESC",
				(rs, n) -> new DocumentoVista(rs.getInt("id_documento"), rs.getString("titulo"),
						rs.getString("contenido"),
						rs.getDate("fecha_creacion") == null ? null : rs.getDate("fecha_creacion").toLocalDate().toString(),
						rs.getString("tipo_documento"), rs.getString("profesional")),
				idPaciente);
		return new HistorialVista(idPaciente, paciente, h.antecedentes(), h.objetivos(), h.observacionesGenerales(), docs);
	}

	@Transactional
	public DocumentoVista crearDocumento(String email, int idPaciente, NuevoDocumento nuevo) {
		int idPro = idProfesional(email);
		comprobarRelacion(idPro, idPaciente);
		List<Integer> hist = jdbc.queryForList("SELECT id_historial FROM historial_bienestar WHERE id_paciente = ?",
				Integer.class, idPaciente);
		if (hist.isEmpty()) {
			jdbc.update("INSERT INTO historial_bienestar (id_paciente, fecha_actualizacion) VALUES (?, CURDATE())", idPaciente);
			hist = jdbc.queryForList("SELECT id_historial FROM historial_bienestar WHERE id_paciente = ?",
					Integer.class, idPaciente);
		}
		int idHistorial = hist.get(0);
		jdbc.update("INSERT INTO documento (id_historial, id_profesional, titulo, contenido, fecha_creacion, tipo_documento) "
				+ "VALUES (?, ?, ?, ?, CURDATE(), ?)",
				idHistorial, idPro, nuevo.titulo().trim(), nuevo.contenido(), nuevo.tipo().getValorBd());
		jdbc.update("UPDATE historial_bienestar SET fecha_actualizacion = CURDATE() WHERE id_historial = ?", idHistorial);
		Integer idDoc = jdbc.queryForObject("SELECT MAX(id_documento) FROM documento WHERE id_historial = ? AND id_profesional = ?",
				Integer.class, idHistorial, idPro);
		return new DocumentoVista(idDoc, nuevo.titulo().trim(), nuevo.contenido(), LocalDate.now().toString(),
				nuevo.tipo().getValorBd(), null);
	}

	public ValoracionesRespuesta valoraciones(String email) {
		int idPro = idProfesional(email);
		List<ValoracionVista> lista = jdbc.query(
				"SELECT v.id_valoracion, CONCAT(u.nombre, ' ', LEFT(u.apellidos, 1), '.') AS paciente, v.puntuacion, v.comentario, v.fecha "
						+ "FROM valoracion v JOIN paciente pa ON pa.id_paciente = v.id_paciente "
						+ "JOIN usuario u ON u.id_usuario = pa.id_usuario "
						+ "WHERE v.id_profesional = ? ORDER BY v.fecha DESC, v.id_valoracion DESC",
				(rs, n) -> new ValoracionVista(rs.getInt("id_valoracion"), rs.getString("paciente"),
						rs.getInt("puntuacion"), rs.getString("comentario"),
						rs.getDate("fecha") == null ? null : rs.getDate("fecha").toLocalDate().toString()),
				idPro);
		Double media = lista.isEmpty() ? null
				: Math.round(lista.stream().mapToInt(ValoracionVista::puntuacion).average().orElse(0) * 10) / 10.0;
		return new ValoracionesRespuesta(media, lista.size(), lista);
	}
}
