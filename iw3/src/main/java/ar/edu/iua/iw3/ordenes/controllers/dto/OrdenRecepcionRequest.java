package ar.edu.iua.iw3.ordenes.controllers.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

/**
 * Contrato de entrada para la recepcion de una orden (F2, unidad vertical
 * unica). estado, id interno, fechaRecepcion y el actor del historial NO
 * se toman de este DTO: el servidor los genera.
 *
 * fechaCargaPrevista se asume en hora local America/Argentina/Cordoba,
 * sin offset explicito (ISO-8601 local, ej. "2026-11-03T08:30:00"). No
 * se interpreta ni convierte ninguna otra zona.
 *
 * presetKg y capacidadKg: DECIMAL(15,3) en base de datos. @Digits valida
 * que no lleguen mas de 3 decimales ni mas de 12 digitos enteros, para no
 * redondear en silencio un valor que no entra en esa precision.
 *
 * Reutilizacion por referencia (extension compatible del contrato): cada
 * DTO anidado (CamionDTO/ChoferDTO/ClienteDTO/ProductoDTO) tiene un campo
 * opcional `id`. Si se envia, el servidor RESUELVE ese registro por id y
 * lo usa TAL CUAL esta guardado - no lee ni actualiza ningun otro campo
 * del DTO con ese id (ver OrdenBusiness.resolverCamion/resolverChofer/
 * resolverCliente/resolverProducto). Si `id` esta ausente (el caso de
 * todo cliente existente de este contrato, que nunca lo conocia), el
 * comportamiento es exactamente el de antes: sincronizar por
 * externalCode (crear si falta, actualizar atributos si ya existia).
 */
@Getter
@Setter
public class OrdenRecepcionRequest {

	@NotNull
	private Integer orderNumber;

	@NotNull
	@Valid
	private CamionDTO camion;

	@NotNull
	@Valid
	private ChoferDTO chofer;

	@NotNull
	@Valid
	private ClienteDTO cliente;

	@NotNull
	@Valid
	private ProductoDTO producto;

	@NotNull
	private LocalDateTime fechaCargaPrevista;

	@NotNull
	@Positive
	@Digits(integer = 12, fraction = 3)
	private BigDecimal presetKg;

	/**
	 * Frecuencia de persistencia del detalle historico, en segundos
	 * (TP14, F6). Opcional: ausente/null = guardar cada lectura aceptada
	 * (igual que toda orden de F2-F5). Si se envia, debe ser entero > 0;
	 * @Positive por si sola ya rechaza 0 y negativos con 400 y deja pasar
	 * null (no se agrega @NotNull a proposito: este campo es opcional).
	 * Fijado solo en esta recepcion: no hay forma de modificarlo despues
	 * en esta unidad (DECISION DEL EQUIPO).
	 */
	@Positive
	private Integer detalleIntervaloSegundos;

	/**
	 * Con `id`: solo se exige `id` (reutilizacion por referencia, ver
	 * javadoc de la clase contenedora). Sin `id`: se exigen externalCode/
	 * patente/capacidadKg, igual que el contrato de siempre.
	 */
	@Getter
	@Setter
	@RequeridoSiNuevo(campos = { "externalCode", "patente", "capacidadKg" })
	public static class CamionDTO {
		private Long id;
		@Size(max = 100)
		private String externalCode;
		@Size(max = 20)
		private String patente;
		@Size(max = 255)
		private String descripcion;
		@Positive
		@Digits(integer = 12, fraction = 3)
		private BigDecimal capacidadKg;
	}

	/** Con `id`: solo se exige `id`. Sin `id`: externalCode/nombre/apellido, igual que siempre. */
	@Getter
	@Setter
	@RequeridoSiNuevo(campos = { "externalCode", "nombre", "apellido" })
	public static class ChoferDTO {
		private Long id;
		@Size(max = 100)
		private String externalCode;
		@Size(max = 100)
		private String nombre;
		@Size(max = 100)
		private String apellido;
		@Size(max = 50)
		private String documento;
	}

	/** Con `id`: solo se exige `id`. Sin `id`: externalCode/razonSocial, igual que siempre. */
	@Getter
	@Setter
	@RequeridoSiNuevo(campos = { "externalCode", "razonSocial" })
	public static class ClienteDTO {
		private Long id;
		@Size(max = 100)
		private String externalCode;
		@Size(max = 150)
		private String razonSocial;
		@Size(max = 150)
		private String contacto;
	}

	/** Con `id`: solo se exige `id`. Sin `id`: externalCode/nombre, igual que siempre. */
	@Getter
	@Setter
	@RequeridoSiNuevo(campos = { "externalCode", "nombre" })
	public static class ProductoDTO {
		private Long id;
		@Size(max = 100)
		private String externalCode;
		@Size(max = 150)
		private String nombre;
		@Size(max = 255)
		private String descripcion;
	}
}
