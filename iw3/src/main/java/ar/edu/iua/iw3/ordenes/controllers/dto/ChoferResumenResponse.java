package ar.edu.iua.iw3.ordenes.controllers.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Fila del listado de choferes (gestión de choferes). */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class ChoferResumenResponse {
	private Long id;
	private String externalCode;
	private String nombre;
	private String apellido;
}
