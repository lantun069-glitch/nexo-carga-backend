package ar.edu.iua.iw3.ordenes.controllers.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

/**
 * Modificacion de un chofer (gestion de choferes, ROLE_SUPERVISOR
 * exclusivo). Mismas reglas de campo que ChoferAltaRequest. externalCode
 * puede cambiar, pero se vuelve a validar su unicidad contra cualquier
 * OTRO chofer (ver ChoferBusiness.modificar) - nunca contra si mismo.
 */
@Getter
@Setter
public class ChoferModificacionRequest {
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
