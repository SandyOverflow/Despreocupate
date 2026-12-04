package com.despreocupate.despreocupate.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

	@Bean
	public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
		http
			// La API la llama nuestro propio frontend con fetch
			.csrf(csrf -> csrf.ignoringRequestMatchers("/api/**"))
			.authorizeHttpRequests(auth -> auth
				// Páginas públicas y recursos estáticos
				.requestMatchers("/", "/index.html", "/login.html", "/registro-*.html").permitAll()
				.requestMatchers("/css/**", "/js/**", "/img/**").permitAll()
				// Página de error de Spring (si no, un 404 sale como 403)
				.requestMatchers("/error").permitAll()
				// Registro e inicio de sesión
				.requestMatchers("/api/auth/**").permitAll()
				// De momento las pantallas de paciente y profesional siguen abiertas.
				// Cuando esté hecho el login hay que protegerlas por rol
				.requestMatchers("/paciente/**", "/profesional/**").permitAll()
				// Todo lo demás (la API) necesita haber iniciado sesión
				.anyRequest().authenticated()
			)
			// No usamos el formulario de login de Spring, tenemos el nuestro (login.html)
			.formLogin(form -> form.disable())
			.httpBasic(basic -> basic.disable());

		return http.build();
	}

	// Para guardar las contraseñas cifradas en la tabla usuario
	@Bean
	public PasswordEncoder passwordEncoder() {
		return new BCryptPasswordEncoder();
	}
}
