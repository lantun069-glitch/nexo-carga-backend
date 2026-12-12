package ar.edu.iua.iw3.ordenes.controllers.dto;

import java.math.BigDecimal;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Detalle de un camión (gestión de camiones). */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class CamionDetalleResponse {
	private Long id;
	private String externalCode;
	private String patente;
	private String descripcion;
	private BigDecimal capacidadKg;
}
