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
 * Alta de un camión (gestión de camiones, ROLE_SUPERVISOR exclusivo).
 * Mismas reglas de campo que OrdenRecepcionRequest.CamionDTO, para que
 * un camión dado de alta aquí sea indistinguible de uno sincronizado
 * durante una recepción de orden. externalCode es la identidad real:
 * si ya existe, esta alta se rechaza (409) en vez de sobrescribirlo -
 * a diferencia de la recepción de una orden, que sí sincroniza/
 * actualiza por diseño (ver OrdenBusiness.sincronizarCamion).
 */
@Getter
@Setter
public class CamionAltaRequest {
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
