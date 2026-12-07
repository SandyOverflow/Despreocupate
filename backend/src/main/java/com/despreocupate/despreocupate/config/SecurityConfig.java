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
			// La API la llama nuestro propio frontend con fetch y valida el token en los servicios
			.csrf(csrf -> csrf.ignoringRequestMatchers("/api/**"))
			.authorizeHttpRequests(auth -> auth
				// Páginas públicas y recursos estáticos
				.requestMatchers("/", "/index.html", "/login.html", "/registro-*.html").permitAll()
				.requestMatchers("/css/**", "/js/**", "/img/**").permitAll()
				// Página de error de Spring
				.requestMatchers("/error").permitAll()
				// Endpoints de autenticación y API del proyecto
				.requestMatchers("/api/auth/**", "/api/paciente/**", "/api/profesional/**").permitAll()
				// Asistente de preguntas frecuentes (no usa datos del usuario)
				.requestMatchers("/api/chatbot", "/api/chatbot/**").permitAll()
				// Pantallas de paciente y profesional
				.requestMatchers("/paciente/**", "/profesional/**").permitAll()
				// Cualquier otra ruta requiere autenticación
				.anyRequest().authenticated()
			)
			// Desactivamos formLogin y httpBasic porque usamos autenticación propia por token
			.formLogin(form -> form.disable())
			.httpBasic(basic -> basic.disable());

		return http.build();
	}

	@Bean
	public PasswordEncoder passwordEncoder() {
		return new BCryptPasswordEncoder();
	}
}