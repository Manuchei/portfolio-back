package com.evagainzarain.portfolio.config;

import jakarta.servlet.http.HttpServletResponse;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
public class SecurityConfig {

	@Bean
	public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {

		http.authorizeHttpRequests(auth -> auth
				.requestMatchers(HttpMethod.GET, "/api/csrf", "/api/reportajes",
						"/api/reportajes/{reportajeId}/fotografias", "/api/reportajes/{reportajeId}/portada",
						"/api/reportajes/{reportajeId}/fotografias/{fotografiaId}/archivo", "/api/inicio",
						"/api/inicio/imagen", "/api/sobre-mi", "/api/sobre-mi/imagen", "/api/contacto")
				.permitAll().requestMatchers("/api/admin/**").hasRole("ADMIN").anyRequest().denyAll())
				.exceptionHandling(exceptions -> exceptions.authenticationEntryPoint(
						(request, response, exception) -> response.setStatus(HttpServletResponse.SC_UNAUTHORIZED)))
				.formLogin(form -> form.permitAll().successHandler(
						(request, response, authentication) -> response.setStatus(HttpServletResponse.SC_NO_CONTENT))
						.failureHandler((request, response, exception) -> response
								.setStatus(HttpServletResponse.SC_UNAUTHORIZED)))
				.logout(logout -> logout.logoutSuccessHandler(
						(request, response, authentication) -> response.setStatus(HttpServletResponse.SC_NO_CONTENT)));

		return http.build();
	}
}