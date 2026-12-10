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
			// La API la llama nuestro propio frontend con fetch y valida el token en los servicios
			.csrf(csrf -> csrf.ignoringRequestMatchers("/api/**"))
			.authorizeHttpRequests(auth -> auth
				// Páginas públicas y recursos estáticos
				.requestMatchers("/", "/index.html", "/login.html", "/registro-*.html").permitAll()
				.requestMatchers("/css/**", "/js/**", "/img/**").permitAll()
				// Página de error de Spring
				.requestMatchers("/error").permitAll()
				// Endpoints de autenticación y API del proyecto
				.requestMatchers("/api/auth/**", "/api/paciente/**", "/api/profesional/**", "/api/admin/**").permitAll()
				// Asistente de preguntas frecuentes (no usa datos del usuario)
				.requestMatchers("/api/chatbot", "/api/chatbot/**").permitAll()
				// Catálogo público de profesionales y reserva con pago (la reserva comprueba el token en PagoService)
				.requestMatchers("/api/profesionales", "/api/profesionales/**", "/api/pagos/**").permitAll()
				// Mensajes, valoraciones, opciones del perfil y videollamadas (cada servicio comprueba el token)
				.requestMatchers("/api/mensajes", "/api/mensajes/**", "/api/valoraciones", "/api/valoraciones/**").permitAll()
				.requestMatchers("/api/cuenta", "/api/cuenta/**", "/api/videollamada/**").permitAll()
				// Fotos de perfil: son públicas, igual que la foto de una red social
				.requestMatchers("/api/fotos/**").permitAll()
				// Pantallas de paciente, profesional y administración (cada una comprueba el rol con sesion.js)
				.requestMatchers("/paciente/**", "/profesional/**", "/admin/**").permitAll()
				// Cualquier otra ruta requiere autenticación
				.anyRequest().authenticated()
			)
			// Desactivamos formLogin y httpBasic porque usamos autenticación propia por token
			.formLogin(form -> form.disable())
			.httpBasic(basic -> basic.disable());

		return http.build();
	}

	// Los usuarios están en nuestra tabla "usuario" y el login lo hace AuthService.
	// Declarar este gestor vacío evita que Spring cree su usuario de prueba por defecto
	// (el de "Using generated security password" que salía en la consola).
	@Bean
	public UserDetailsService userDetailsService() {
		return new InMemoryUserDetailsManager();
	}

	@Bean
	public PasswordEncoder passwordEncoder() {
		return new BCryptPasswordEncoder();
	}
}