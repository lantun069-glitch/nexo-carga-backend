package ar.edu.iua.iw3.ordenes.controllers;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import ar.edu.iua.iw3.controllers.BaseRestController;
import ar.edu.iua.iw3.controllers.Constants;
import ar.edu.iua.iw3.ordenes.business.IReferenciasBusiness;
import ar.edu.iua.iw3.util.IStandartResponseBusiness;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

/**
 * Búsqueda acotada de clientes/productos ya existentes, exclusiva
 * para alimentar el selector del asistente de nueva orden (paso 1).
 * No es una pantalla de gestión (sin paginación completa, sin alta,
 * sin detalle): el tope de resultados está fijo en ReferenciasBusiness.
 * Ambos roles pueden consultar, igual que el resto de la API de
 * lectura del circuito.
 */
@RestController
@Tag(description = "Búsqueda acotada de clientes/productos para el asistente de nueva orden", name = "Referencias")
public class ReferenciasRestController extends BaseRestController {

	@Autowired
	private IReferenciasBusiness referenciasBusiness;

	@Autowired
	private IStandartResponseBusiness response;

	@Operation(summary = "Buscar clientes existentes", description = "Hasta 20 resultados por código externo "
			+ "o razón social. Requiere autenticación JWT y el rol ROLE_OPERADOR o ROLE_SUPERVISOR.")
	@GetMapping(value = Constants.URL_CLIENTES, produces = MediaType.APPLICATION_JSON_VALUE)
	@PreAuthorize("hasAnyAuthority('ROLE_OPERADOR','ROLE_SUPERVISOR')")
	public ResponseEntity<?> buscarClientes(@RequestParam(required = false) String buscar) {
		return new ResponseEntity<>(referenciasBusiness.buscarClientes(buscar), HttpStatus.OK);
	}

	@Operation(summary = "Buscar productos existentes", description = "Hasta 20 resultados por código externo "
			+ "o nombre. Requiere autenticación JWT y el rol ROLE_OPERADOR o ROLE_SUPERVISOR.")
	@GetMapping(value = Constants.URL_PRODUCTOS_ORDEN, produces = MediaType.APPLICATION_JSON_VALUE)
	@PreAuthorize("hasAnyAuthority('ROLE_OPERADOR','ROLE_SUPERVISOR')")
	public ResponseEntity<?> buscarProductos(@RequestParam(required = false) String buscar) {
		return new ResponseEntity<>(referenciasBusiness.buscarProductos(buscar), HttpStatus.OK);
	}

	@ExceptionHandler(org.springframework.security.access.AccessDeniedException.class)
	public ResponseEntity<?> handleAccesoDenegado(org.springframework.security.access.AccessDeniedException e) {
		return new ResponseEntity<>(
				response.build(HttpStatus.FORBIDDEN, null, "No tiene los permisos necesarios para esta operacion"),
				HttpStatus.FORBIDDEN);
	}
}
