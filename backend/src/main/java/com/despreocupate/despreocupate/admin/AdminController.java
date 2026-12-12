package com.despreocupate.despreocupate.admin;

import java.security.Principal;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.*;

import com.despreocupate.despreocupate.comun.ApiException;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;

/** Verificación de profesionales: solo para cuentas con rol admin. */
@RestController
@RequestMapping("/api/admin")
public class AdminController {

	public record ProfesionalPendiente(int idProfesional, String nombre, String email, String especialidad,
			String numeroColegiado, String documentoAcreditativo) {
	}

	public record Verificacion(@NotNull(message = "es obligatorio") Boolean verificado) {
	}

	private final JdbcTemplate jdbc;

	public AdminController(JdbcTemplate jdbc) {
		this.jdbc = jdbc;
	}

	private void exigirAdmin(Principal usuario) {
		Integer n = jdbc.queryForObject("SELECT COUNT(*) FROM usuario WHERE email = ? AND rol = 'admin'", Integer.class,
				usuario.getName());
		if (n == null || n == 0) {
			throw new ApiException(HttpStatus.FORBIDDEN, "Solo para administradores");
		}
	}

	@GetMapping("/profesionales/pendientes")
	public List<ProfesionalPendiente> pendientes(Principal usuario) {
		exigirAdmin(usuario);
		return jdbc.query(
				"SELECT p.id_profesional, CONCAT(u.nombre, ' ', u.apellidos) AS nombre, u.email, p.especialidad, "
						+ "p.numero_colegiado, p.documento_acreditativo "
						+ "FROM profesional p JOIN usuario u ON u.id_usuario = p.id_usuario "
						+ "WHERE p.verificado = FALSE ORDER BY u.fecha_registro",
				(rs, n) -> new ProfesionalPendiente(rs.getInt("id_profesional"), rs.getString("nombre"),
						rs.getString("email"), rs.getString("especialidad"), rs.getString("numero_colegiado"),
						rs.getString("documento_acreditativo")));
	}

	@PutMapping("/profesionales/{id}/verificacion")
	public void verificar(Principal usuario, @PathVariable int id, @Valid @RequestBody Verificacion cuerpo) {
		exigirAdmin(usuario);
		int filas = jdbc.update("UPDATE profesional SET verificado = ? WHERE id_profesional = ?", cuerpo.verificado(), id);
		if (filas == 0) {
			throw new ApiException(HttpStatus.NOT_FOUND, "Profesional no encontrado");
		}
	}
}
