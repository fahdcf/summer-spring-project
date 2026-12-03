package com.b2bvista.backend.infrastructure.security;

import java.util.List;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.http.HttpMethod;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.jwt.BadJwtException;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtDecoders;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.server.resource.web.BearerTokenAuthenticationEntryPoint;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

	private static final String ISSUER_URI_PROPERTY = "spring.security.oauth2.resourceserver.jwt.issuer-uri";
	private static final String JWK_SET_URI_PROPERTY = "spring.security.oauth2.resourceserver.jwt.jwk-set-uri";

	@Bean
	SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
		var authenticationEntryPoint = new BearerTokenAuthenticationEntryPoint();

		return http
			.csrf(AbstractHttpConfigurer::disable)
			.cors(Customizer.withDefaults())
			.formLogin(AbstractHttpConfigurer::disable)
			.httpBasic(AbstractHttpConfigurer::disable)
			.sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
			.exceptionHandling(exception -> exception.authenticationEntryPoint(authenticationEntryPoint))
			.authorizeHttpRequests(authorize -> authorize
				.requestMatchers(
					"/actuator/health",
					"/actuator/info",
					"/swagger-ui/**",
					"/v3/api-docs/**"
				).permitAll()
				.requestMatchers(HttpMethod.GET, "/api/v1/marketplace/**").permitAll()
				.requestMatchers("/api/v1/**").authenticated()
				.anyRequest().permitAll()
			)
			.oauth2ResourceServer(oauth2 -> oauth2
				.authenticationEntryPoint(authenticationEntryPoint)
				.jwt(Customizer.withDefaults())
			)
			.build();
	}

	@Bean
	CorsConfigurationSource corsConfigurationSource(
			@Value("${APP_FRONTEND_ORIGIN:http://localhost:3000}") String frontendOrigin) {
		var configuration = new CorsConfiguration();
		configuration.setAllowedOrigins(List.of(frontendOrigin));
		configuration.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
		configuration.setAllowedHeaders(List.of("Authorization", "Content-Type", "Idempotency-Key"));
		configuration.setExposedHeaders(List.of("Location"));
		configuration.setAllowCredentials(true);

		var source = new UrlBasedCorsConfigurationSource();
		source.registerCorsConfiguration("/api/**", configuration);
		return source;
	}

	@Bean
	JwtDecoder jwtDecoder(Environment environment) {
		var issuerUri = textOrNull(environment.getProperty(ISSUER_URI_PROPERTY));
		var jwkSetUri = textOrNull(environment.getProperty(JWK_SET_URI_PROPERTY));

		if (jwkSetUri != null) {
			var jwtDecoder = NimbusJwtDecoder.withJwkSetUri(jwkSetUri).build();
			if (issuerUri != null) {
				jwtDecoder.setJwtValidator(JwtValidators.createDefaultWithIssuer(issuerUri));
			}
			return jwtDecoder;
		}

		if (issuerUri != null) {
			return JwtDecoders.fromIssuerLocation(issuerUri);
		}

		return token -> {
			throw new BadJwtException(
				"JWT validation is not configured. TODO: set Clerk issuer-uri or jwk-set-uri in application.yml."
			);
		};
	}

	private String textOrNull(String value) {
		if (value == null || value.isBlank()) {
			return null;
		}
		return value.trim();
	}
}
