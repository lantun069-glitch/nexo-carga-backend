package ar.edu.iua.iw3.auth.controller;

import java.util.ArrayList;
import java.util.Date;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AccountExpiredException;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.AuthenticationServiceException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.CredentialsExpiredException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.LockedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.auth0.jwt.JWT;
import com.auth0.jwt.algorithms.Algorithm;

import ar.edu.iua.iw3.auth.User;
import ar.edu.iua.iw3.auth.custom.CustomAuthenticationManager;
import ar.edu.iua.iw3.auth.events.UserEvent;
import ar.edu.iua.iw3.auth.filters.AuthConstants;
import ar.edu.iua.iw3.controllers.BaseRestController;
import ar.edu.iua.iw3.controllers.Constants;
import ar.edu.iua.iw3.util.IStandartResponseBusiness;
//import ar.edu.iw3.auth.event.UserEvent;
import jakarta.servlet.http.HttpServletRequest;

@RestController
public class AuthRestController extends BaseRestController {
	@Autowired
	private AuthenticationManager authManager;
	@Autowired
	private IStandartResponseBusiness response;
	
	@Autowired
	private ApplicationEventPublisher applicationEventPublisher;

	@Value("${jwt.secret}")
	private String jwtSecret;


	
	// Sin "produces" fijo: el exito devuelve un String (token JWT en texto
	// plano, via StringHttpMessageConverter) y el error devuelve un
	// StandartResponse (JSON, via Jackson). Fijar aca "produces=TEXT_PLAIN"
	// rompia la serializacion del cuerpo de error (HttpMessageNotWritableException),
	// lo que forzaba un redespacho interno a /error que volvia a pasar por el
	// filtro de seguridad sin autenticacion y devolvia un mensaje generico en
	// vez del mensaje real de credenciales incorrectas.
	@PostMapping(value = Constants.URL_LOGIN)
	public ResponseEntity<?> loginExternalOnlyToken(@RequestParam String username, @RequestParam String password, HttpServletRequest request) {
		Authentication auth = null;
		try {
			auth = authManager.authenticate(((CustomAuthenticationManager) authManager).authWrap(username, password));
		} catch (AuthenticationServiceException e0) {
			// Mensaje fijo en español: e0.getMessage() es un mensaje interno
			// de Spring Security en ingles, no pensado para mostrarse en la
			// interfaz (tratamiento general de errores de formularios).
			return new ResponseEntity<>(
					response.build(HttpStatus.INTERNAL_SERVER_ERROR, e0,
							"No se pudo verificar la identidad en este momento. Intente nuevamente más tarde."),
					HttpStatus.INTERNAL_SERVER_ERROR);
		} catch (AuthenticationException e) {
			// BadCredentialsException cubre tanto "usuario no encontrado" (mensaje que
			// repite el username recibido, ver UserBusiness.load) como "contraseña
			// incorrecta": en ambos casos se devuelve el mismo mensaje generico para
			// no revelar si el usuario existe. Otras subclases (cuenta vencida/
			// bloqueada/deshabilitada) usan mensajes fijos que no filtran datos del
			// intento de login - mismo criterio de siempre, solo traducidos: antes
			// quedaba el texto en ingles de Spring Security (ej. "User account is
			// locked"), no pensado para mostrarse en la interfaz.
			String mensaje;
			if (e instanceof BadCredentialsException) {
				mensaje = "Usuario o contraseña incorrectos.";
			} else if (e instanceof DisabledException) {
				mensaje = "El usuario está deshabilitado.";
			} else if (e instanceof LockedException) {
				mensaje = "El usuario está bloqueado.";
			} else if (e instanceof AccountExpiredException) {
				mensaje = "La cuenta de usuario venció.";
			} else if (e instanceof CredentialsExpiredException) {
				mensaje = "La contraseña venció.";
			} else {
				mensaje = "No se pudo iniciar sesión.";
			}
			return new ResponseEntity<>(response.build(HttpStatus.UNAUTHORIZED, e, mensaje), HttpStatus.UNAUTHORIZED);
		}

		User user = (User) auth.getPrincipal();
		String token = JWT.create().withSubject(user.getUsername())
				.withClaim("internalId", user.getIdUser())
				.withClaim("roles", new ArrayList<String>(user.getAuthoritiesStr()))
				.withClaim("email", user.getEmail())
				.withClaim("version", "1.0.0")
				.withExpiresAt(new Date(System.currentTimeMillis() + AuthConstants.EXPIRATION_TIME))
				.sign(Algorithm.HMAC512(jwtSecret.getBytes()));

		applicationEventPublisher.publishEvent(new UserEvent(user, request, UserEvent.TypeEvent.LOGIN));

		return new ResponseEntity<String>(token, HttpStatus.OK);
	}
}
