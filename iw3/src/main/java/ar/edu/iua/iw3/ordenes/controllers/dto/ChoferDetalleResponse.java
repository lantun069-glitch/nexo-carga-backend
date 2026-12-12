package ar.edu.iua.iw3.ordenes.controllers.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Detalle de un chofer (gestión de choferes). */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class ChoferDetalleResponse {
	private Long id;
	private String externalCode;
	private String nombre;
	private String apellido;
	private String documento;
}
