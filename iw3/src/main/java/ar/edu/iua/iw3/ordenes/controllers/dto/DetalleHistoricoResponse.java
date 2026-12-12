package ar.edu.iua.iw3.ordenes.controllers.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Una fila del historico de telemetria persistido (ver DetalleCarga).
 * Solo lecturas ACEPTADAS tienen fila aqui - una lectura descartada
 * nunca aparece, ni en este historico ni en ningun otro lado.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class DetalleHistoricoResponse {
	private BigDecimal masaAcumuladaKg;
	private BigDecimal densidad;
	private BigDecimal temperaturaC;
	private BigDecimal caudalKgH;
	private LocalDateTime fechaLectura;
}
