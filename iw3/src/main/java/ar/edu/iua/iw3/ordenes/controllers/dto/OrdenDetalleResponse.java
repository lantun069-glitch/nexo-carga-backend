package ar.edu.iua.iw3.ordenes.controllers.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Detalle completo de una orden para una vista de circuito (recepcion,
 * tara, activacion, carga, cierre, pesaje final). A proposito NO incluye
 * claveActivacion (nunca se expone fuera de la respuesta de tara, ver
 * Orden.java) ni los id internos de camion/chofer/cliente/producto -
 * solo los campos de negocio de cada uno. El historico de telemetria
 * vive en un endpoint separado (GET .../historico): este DTO es el
 * estado actual de la orden, no su serie temporal.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class OrdenDetalleResponse {
	private Integer orderNumber;
	private Integer estado;
	private LocalDateTime fechaCargaPrevista;
	private BigDecimal presetKg;
	private Integer detalleIntervaloSegundos;

	private LocalDateTime fechaRecepcion;
	private BigDecimal taraKg;
	private LocalDateTime fechaTara;
	private LocalDateTime fechaActivacion;
	private LocalDateTime fechaInicioCarga;
	private LocalDateTime fechaFinCarga;
	private BigDecimal pesoBrutoKg;
	private LocalDateTime fechaPesajeFinal;

	private BigDecimal masaAcumuladaKg;
	private BigDecimal densidad;
	private BigDecimal temperaturaC;
	private BigDecimal caudalKgH;
	private LocalDateTime fechaUltimaLectura;

	private CamionDetalle camion;
	private ChoferDetalle chofer;
	private ClienteDetalle cliente;
	private ProductoDetalle producto;

	@Getter
	@Setter
	@NoArgsConstructor
	@AllArgsConstructor
	public static class CamionDetalle {
		private String externalCode;
		private String patente;
		private String descripcion;
		private BigDecimal capacidadKg;
	}

	@Getter
	@Setter
	@NoArgsConstructor
	@AllArgsConstructor
	public static class ChoferDetalle {
		private String externalCode;
		private String nombre;
		private String apellido;
		private String documento;
	}

	@Getter
	@Setter
	@NoArgsConstructor
	@AllArgsConstructor
	public static class ClienteDetalle {
		private String externalCode;
		private String razonSocial;
		private String contacto;
	}

	@Getter
	@Setter
	@NoArgsConstructor
	@AllArgsConstructor
	public static class ProductoDetalle {
		private String externalCode;
		private String nombre;
		private String descripcion;
	}
}
