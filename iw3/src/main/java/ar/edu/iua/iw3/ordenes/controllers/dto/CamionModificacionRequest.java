package ar.edu.iua.iw3.ordenes.controllers.dto;

import java.math.BigDecimal;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

/**
 * Modificacion de un camion (gestion de camiones, ROLE_SUPERVISOR
 * exclusivo). Mismas reglas de campo que CamionAltaRequest. externalCode
 * puede cambiar, pero se vuelve a validar su unicidad contra cualquier
 * OTRO camion (ver CamionBusiness.modificar) - nunca contra si mismo.
 */
@Getter
@Setter
public class CamionModificacionRequest {
	@NotBlank
	@Size(max = 100)
	private String externalCode;

	@NotBlank
	@Size(max = 20)
	private String patente;

	@Size(max = 255)
	private String descripcion;

	@NotNull
	@Positive
	@Digits(integer = 12, fraction = 3)
	private BigDecimal capacidadKg;
}
