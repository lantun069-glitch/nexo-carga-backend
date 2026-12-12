package ar.edu.iua.iw3.ordenes.controllers.dto;

import java.math.BigDecimal;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Fila del listado de camiones (gestión de camiones). */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class CamionResumenResponse {
	private Long id;
	private String externalCode;
	private String patente;
	private BigDecimal capacidadKg;
}
