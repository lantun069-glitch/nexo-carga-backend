package ar.edu.iua.iw3.ordenes.controllers.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Getter;
import lombok.Setter;

/**
 * Modificacion de los datos de recepcion de una orden (ROLE_SUPERVISOR
 * exclusivo), permitida unicamente mientras la orden este en estado 1
 * (ver OrdenBusiness.modificarOrden). Mismas reglas de campo que
 * fechaCargaPrevista/presetKg en OrdenRecepcionRequest. No incluye
 * orderNumber (identifica la orden en la URL y en el resto de los
 * endpoints del circuito; cambiarlo queda fuera de alcance), ni
 * camion/chofer/cliente/producto (camion y chofer tienen su propia
 * gestion de modificacion; cliente/producto no forman parte de este
 * ABM), ni detalleIntervaloSegundos (decision del equipo ya registrada
 * en OrdenRecepcionRequest: se fija unicamente en la recepcion).
 */
@Getter
@Setter
public class OrdenModificacionRequest {
	@NotNull
	private LocalDateTime fechaCargaPrevista;

	@NotNull
	@Positive
	@Digits(integer = 12, fraction = 3)
	private BigDecimal presetKg;
}
