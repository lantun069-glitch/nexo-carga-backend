package ar.edu.iua.iw3.ordenes.controllers.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

/**
 * Alta de un chofer (gestión de choferes, ROLE_SUPERVISOR exclusivo).
 * Mismas reglas de campo que OrdenRecepcionRequest.ChoferDTO.
 * externalCode es la identidad real: si ya existe, esta alta se
 * rechaza (409) en vez de sobrescribirlo.
 */
@Getter
@Setter
public class ChoferAltaRequest {
	@NotBlank
	@Size(max = 100)
	private String externalCode;

	@NotBlank
	@Size(max = 100)
	private String nombre;

	@NotBlank
	@Size(max = 100)
	private String apellido;

	@Size(max = 50)
	private String documento;
}
