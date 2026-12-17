package ar.edu.iua.iw3.ordenes.controllers;

import java.util.List;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import ar.edu.iua.iw3.business.execption.BusinessException;
import ar.edu.iua.iw3.business.execption.FoundException;
import ar.edu.iua.iw3.business.execption.NotFoundException;
import ar.edu.iua.iw3.controllers.BaseRestController;
import ar.edu.iua.iw3.controllers.Constants;
import ar.edu.iua.iw3.ordenes.business.IChoferBusiness;
import ar.edu.iua.iw3.ordenes.business.exception.AssociatedEntityException;
import ar.edu.iua.iw3.ordenes.business.exception.InvalidQueryParamException;
import ar.edu.iua.iw3.ordenes.controllers.dto.ChoferAltaRequest;
import ar.edu.iua.iw3.ordenes.controllers.dto.ChoferModificacionRequest;
import ar.edu.iua.iw3.util.CampoError;
import ar.edu.iua.iw3.util.CampoErrorMapper;
import ar.edu.iua.iw3.util.IStandartResponseBusiness;
import ar.edu.iua.iw3.util.StandartResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

/** Gestión de choferes: mismo criterio que CamionRestController. */
@RestController
@RequestMapping(Constants.URL_CHOFERES)
@Tag(description = "Gestión de choferes (consulta para ambos roles, alta para supervisor)", name = "Chofer")
public class ChoferRestController extends BaseRestController {

	@Autowired
	private IChoferBusiness choferBusiness;

	@Autowired
	private IStandartResponseBusiness response;

	@Operation(summary = "Listar/buscar choferes", description = "Búsqueda acotada y paginada por código "
			+ "externo, nombre o apellido. Requiere autenticación JWT y el rol ROLE_OPERADOR o ROLE_SUPERVISOR.")
	@GetMapping(value = "", produces = MediaType.APPLICATION_JSON_VALUE)
	@PreAuthorize("hasAnyAuthority('ROLE_OPERADOR','ROLE_SUPERVISOR')")
	public ResponseEntity<?> listar(@RequestParam(required = false) String buscar,
			@RequestParam(required = false) Integer page, @RequestParam(required = false) Integer size) {
		try {
			return new ResponseEntity<>(choferBusiness.listar(buscar, page, size), HttpStatus.OK);
		} catch (InvalidQueryParamException e) {
			return new ResponseEntity<>(response.build(HttpStatus.BAD_REQUEST, null, e.getMessage()),
					HttpStatus.BAD_REQUEST);
		}
	}

	@Operation(summary = "Detalle de un chofer", description = "Requiere autenticación JWT y el rol "
			+ "ROLE_OPERADOR o ROLE_SUPERVISOR.")
	@GetMapping(value = "/{id}", produces = MediaType.APPLICATION_JSON_VALUE)
	@PreAuthorize("hasAnyAuthority('ROLE_OPERADOR','ROLE_SUPERVISOR')")
	public ResponseEntity<?> detalle(@PathVariable Long id) {
		try {
			return new ResponseEntity<>(choferBusiness.obtenerDetalle(id), HttpStatus.OK);
		} catch (NotFoundException e) {
			return new ResponseEntity<>(response.build(HttpStatus.NOT_FOUND, null, e.getMessage()),
					HttpStatus.NOT_FOUND);
		} catch (BusinessException e) {
			return new ResponseEntity<>(
					response.build(HttpStatus.INTERNAL_SERVER_ERROR, null, "Error interno al procesar la solicitud"),
					HttpStatus.INTERNAL_SERVER_ERROR);
		}
	}

	@Operation(summary = "Alta de un chofer", description = "Rechaza con 409 si ya existe un chofer con ese "
			+ "externalCode. Requiere autenticación JWT y el rol ROLE_SUPERVISOR.")
	@PostMapping(value = "", consumes = MediaType.APPLICATION_JSON_VALUE, produces = MediaType.APPLICATION_JSON_VALUE)
	@PreAuthorize("hasAuthority('ROLE_SUPERVISOR')")
	public ResponseEntity<?> crear(@org.springframework.web.bind.annotation.RequestBody @Valid ChoferAltaRequest request) {
		try {
			return new ResponseEntity<>(choferBusiness.crear(request), HttpStatus.CREATED);
		} catch (FoundException e) {
			return new ResponseEntity<>(response.build(HttpStatus.CONFLICT, null, e.getMessage()), HttpStatus.CONFLICT);
		} catch (BusinessException e) {
			return new ResponseEntity<>(
					response.build(HttpStatus.INTERNAL_SERVER_ERROR, null, "Error interno al procesar la solicitud"),
					HttpStatus.INTERNAL_SERVER_ERROR);
		}
	}

	@Operation(summary = "Modificar un chofer", description = "Rechaza con 409 si el externalCode recibido ya "
			+ "pertenece a OTRO chofer. Requiere autenticación JWT y el rol ROLE_SUPERVISOR.")
	@PutMapping(value = "/{id}", consumes = MediaType.APPLICATION_JSON_VALUE, produces = MediaType.APPLICATION_JSON_VALUE)
	@PreAuthorize("hasAuthority('ROLE_SUPERVISOR')")
	public ResponseEntity<?> modificar(@PathVariable Long id,
			@org.springframework.web.bind.annotation.RequestBody @Valid ChoferModificacionRequest request) {
		try {
			return new ResponseEntity<>(choferBusiness.modificar(id, request), HttpStatus.OK);
		} catch (NotFoundException e) {
			return new ResponseEntity<>(response.build(HttpStatus.NOT_FOUND, null, e.getMessage()),
					HttpStatus.NOT_FOUND);
		} catch (FoundException e) {
			return new ResponseEntity<>(response.build(HttpStatus.CONFLICT, null, e.getMessage()), HttpStatus.CONFLICT);
		} catch (BusinessException e) {
			return new ResponseEntity<>(
					response.build(HttpStatus.INTERNAL_SERVER_ERROR, null, "Error interno al procesar la solicitud"),
					HttpStatus.INTERNAL_SERVER_ERROR);
		}
	}

	@Operation(summary = "Eliminar un chofer", description = "Rechaza con 409 si el chofer tiene al menos una "
			+ "orden asociada - nunca elimina esas órdenes en cascada. Requiere autenticación JWT y el rol "
			+ "ROLE_SUPERVISOR.")
	@DeleteMapping(value = "/{id}")
	@PreAuthorize("hasAuthority('ROLE_SUPERVISOR')")
	public ResponseEntity<?> eliminar(@PathVariable Long id) {
		try {
			choferBusiness.eliminar(id);
			return new ResponseEntity<>(HttpStatus.NO_CONTENT);
		} catch (NotFoundException e) {
			return new ResponseEntity<>(response.build(HttpStatus.NOT_FOUND, null, e.getMessage()),
					HttpStatus.NOT_FOUND);
		} catch (AssociatedEntityException e) {
			return new ResponseEntity<>(response.build(HttpStatus.CONFLICT, null, e.getMessage()), HttpStatus.CONFLICT);
		} catch (BusinessException e) {
			return new ResponseEntity<>(
					response.build(HttpStatus.INTERNAL_SERVER_ERROR, null, "Error interno al procesar la solicitud"),
					HttpStatus.INTERNAL_SERVER_ERROR);
		}
	}

	@ExceptionHandler(MethodArgumentNotValidException.class)
	public ResponseEntity<?> handleValidacion(MethodArgumentNotValidException e) {
		List<CampoError> errores = CampoErrorMapper.desdeBindingResult(e.getBindingResult());
		String detalle = errores.stream().map(CampoError::getMensaje).collect(Collectors.joining(" "));
		StandartResponse body = response.build(HttpStatus.BAD_REQUEST, null, detalle);
		body.setErrores(errores);
		return new ResponseEntity<>(body, HttpStatus.BAD_REQUEST);
	}

	@ExceptionHandler(HttpMessageNotReadableException.class)
	public ResponseEntity<?> handleJsonInvalido(HttpMessageNotReadableException e) {
		return new ResponseEntity<>(response.build(HttpStatus.BAD_REQUEST, null, "JSON de entrada invalido o malformado"),
				HttpStatus.BAD_REQUEST);
	}

	@ExceptionHandler(org.springframework.security.access.AccessDeniedException.class)
	public ResponseEntity<?> handleAccesoDenegado(org.springframework.security.access.AccessDeniedException e) {
		return new ResponseEntity<>(
				response.build(HttpStatus.FORBIDDEN, null, "No tiene los permisos necesarios para esta operacion"),
				HttpStatus.FORBIDDEN);
	}
}
