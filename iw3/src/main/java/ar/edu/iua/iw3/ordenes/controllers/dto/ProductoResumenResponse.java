package ar.edu.iua.iw3.ordenes.controllers.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Fila de búsqueda de productos (selector del asistente de nueva orden). */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class ProductoResumenResponse {
	private Long id;
	private String externalCode;
	private String nombre;
	private String descripcion;
}
