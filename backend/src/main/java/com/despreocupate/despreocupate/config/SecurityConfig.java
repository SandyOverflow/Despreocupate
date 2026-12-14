package com.despreocupate.despreocupate.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

	@Bean
	public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
		http
			// Sin CSRF en la API, el token se comprueba en los servicios
			.csrf(csrf -> csrf.ignoringRequestMatchers("/api/**"))
			.authorizeHttpRequests(auth -> auth
				// Páginas públicas y recursos estáticos
				.requestMatchers("/", "/index.html", "/login.html", "/registro-*.html").permitAll()
				.requestMatchers("/css/**", "/js/**", "/img/**").permitAll()
				// Página de error de Spring
				.requestMatchers("/error").permitAll()
				// Login, registro y API de cada rol
				.requestMatchers("/api/auth/**", "/api/paciente/**", "/api/profesional/**", "/api/admin/**").permitAll()
				// Chatbot (no usa datos del usuario)
				.requestMatchers("/api/chatbot", "/api/chatbot/**").permitAll()
				// Catálogo y reserva con pago
				.requestMatchers("/api/profesionales", "/api/profesionales/**", "/api/pagos/**").permitAll()
				// Mensajes, valoraciones, perfil y videollamadas
				.requestMatchers("/api/mensajes", "/api/mensajes/**", "/api/valoraciones", "/api/valoraciones/**").permitAll()
				.requestMatchers("/api/cuenta", "/api/cuenta/**", "/api/videollamada/**").permitAll()
				// Fotos de perfil (públicas)
				.requestMatchers("/api/fotos/**").permitAll()
				// Pantallas de cada rol, el rol se comprueba en sesion.js
				.requestMatchers("/paciente/**", "/profesional/**", "/admin/**").permitAll()
				.anyRequest().authenticated()
			)
			// Usamos nuestro propio login por token
			.formLogin(form -> form.disable())
			.httpBasic(basic -> basic.disable());

		return http.build();
	}

	// Gestor vacío para que Spring no cree su usuario de prueba
	@Bean
	public UserDetailsService userDetailsService() {
		return new InMemoryUserDetailsManager();
	}

	@Bean
	public PasswordEncoder passwordEncoder() {
		return new BCryptPasswordEncoder();
	}
}