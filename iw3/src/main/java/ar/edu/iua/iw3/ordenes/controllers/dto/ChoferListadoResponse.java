package ar.edu.iua.iw3.ordenes.controllers.dto;

import java.util.List;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Estructura de paginación explícita, mismo criterio que OrdenListadoResponse. */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class ChoferListadoResponse {
	private List<ChoferResumenResponse> content;
	private int page;
	private int size;
	private long totalElements;
	private int totalPages;
}
