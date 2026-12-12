package ar.edu.iua.iw3.security;

import java.io.IOException;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import com.fasterxml.jackson.databind.ObjectMapper;

import ar.edu.iua.iw3.auth.IUserBusiness;
import ar.edu.iua.iw3.auth.custom.CustomAuthenticationManager;
import ar.edu.iua.iw3.auth.filters.JWTAuthorizationFilter;
import ar.edu.iua.iw3.controllers.Constants;
import ar.edu.iua.iw3.util.IStandartResponseBusiness;

import jakarta.annotation.PostConstruct;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity(prePostEnabled = true)
public class SecurityConfiguration {
	@Bean
	PasswordEncoder bCryptPasswordEncoder() {
		return new BCryptPasswordEncoder();
	}

	@Bean
	WebMvcConfigurer corsConfigurer() {
		return new WebMvcConfigurer() {
			@Override
			public void addCorsMappings(CorsRegistry registry) {
				registry.addMapping("/**").allowedMethods("*").allowedHeaders("*").allowedOrigins("*");
			}
		};
	}

	@Autowired
	private IUserBusiness userBusiness;

	@Autowired
	private IStandartResponseBusiness response;

	// Instancia propia, no inyectada: Spring Boot 4 / Jackson 3 autoconfigura un
	// ObjectMapper de "tools.jackson.databind", no de "com.fasterxml.jackson.databind"
	// (la libreria usada por StandartResponse y el resto de la app), asi que no hay
	// un bean compatible para pedir por autowiring. Como esta clase solo serializa
	// un StandartResponse (POJO simple, sin configuracion especial), una instancia
	// local evita esa incompatibilidad de version sin tocar la config global de Jackson.
	private final ObjectMapper objectMapper = new ObjectMapper();

	@Value("${jwt.secret}")
	private String jwtSecret;

	// API pura JWT: no se usa HTTP Basic como mecanismo de autenticacion (no hay
	// ningun cliente ni test que envie credenciales via el header "Authorization:
	// Basic ..."; JWTAuthorizationFilter solo *extiende* BasicAuthenticationFilter
	// para reutilizar su posicion en la cadena de filtros, pero sobre-escribe por
	// completo doFilterInternal con su propia logica de JWT). Por eso no se llama
	// a http.httpBasic(...): ese customizer registraba BasicAuthenticationEntryPoint,
	// que agrega "WWW-Authenticate: Basic" a cualquier 401 y hace que un navegador
	// real dispare el dialogo nativo de credenciales en vez de dejar manejar el
	// error a la SPA. En su lugar, se responde el mismo contrato JSON (StandartResponse)
	// que ya usan los @ExceptionHandler de 403 en cada controller.
	@Bean
	AuthenticationEntryPoint jsonAuthenticationEntryPoint() {
		return (request, servletResponse, authException) -> {
			servletResponse.setStatus(HttpStatus.UNAUTHORIZED.value());
			servletResponse.setContentType(MediaType.APPLICATION_JSON_VALUE);
			servletResponse.setCharacterEncoding("UTF-8");
			try {
				objectMapper.writeValue(servletResponse.getWriter(), response.build(HttpStatus.UNAUTHORIZED, null,
						"No autenticado. Inicie sesión nuevamente."));
			} catch (IOException e) {
				// La respuesta ya tiene el status 401 seteado; si falla la escritura del
				// cuerpo no hay nada mas que hacer aca.
			}
		};
	}

	@PostConstruct
	void validateJwtSecret() {
		if (jwtSecret == null || jwtSecret.isBlank()) {
			throw new IllegalStateException(
					"jwt.secret (variable de entorno JWT_SECRET) no esta definido o esta vacio; no se puede iniciar la aplicacion sin una clave de firma valida.");
		}
	}

	@Bean
	AuthenticationManager authenticationManager() {
		return new CustomAuthenticationManager(bCryptPasswordEncoder(), userBusiness);
	}

	@Bean
	public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {

		// CORS: https://developer.mozilla.org/es/docs/Web/HTTP/CORS

		// CSRF: https://developer.mozilla.org/es/docs/Glossary/CSRF
		http.csrf(AbstractHttpConfigurer::disable);
		http.authorizeHttpRequests(auth -> auth.requestMatchers(HttpMethod.POST, Constants.URL_LOGIN).permitAll()

				.requestMatchers("/v3/api-docs/**").permitAll()
				.requestMatchers("/swagger-ui.html").permitAll()
				.requestMatchers("/swagger-ui/**").permitAll()

				.requestMatchers("/favicon.ico").permitAll()

				.anyRequest().authenticated());
		http.exceptionHandling(exceptions -> exceptions.authenticationEntryPoint(jsonAuthenticationEntryPoint()))
				.sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS));
		http.addFilter(new JWTAuthorizationFilter(authenticationManager(), jwtSecret));
		return http.build();

	}

}
