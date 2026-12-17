package ar.edu.iua.iw3.ordenes.business;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import ar.edu.iua.iw3.business.execption.NotFoundException;
import ar.edu.iua.iw3.ordenes.business.exception.InvalidStateException;
import ar.edu.iua.iw3.ordenes.controllers.dto.OrdenModificacionRequest;
import ar.edu.iua.iw3.ordenes.controllers.dto.OrdenRecepcionRequest;
import ar.edu.iua.iw3.ordenes.controllers.dto.OrdenRecepcionRequest.CamionDTO;
import ar.edu.iua.iw3.ordenes.controllers.dto.OrdenRecepcionRequest.ChoferDTO;
import ar.edu.iua.iw3.ordenes.controllers.dto.OrdenRecepcionRequest.ClienteDTO;
import ar.edu.iua.iw3.ordenes.controllers.dto.OrdenRecepcionRequest.ProductoDTO;
import ar.edu.iua.iw3.ordenes.model.Orden;
import ar.edu.iua.iw3.ordenes.model.persistence.HistorialEstadoRepository;
import ar.edu.iua.iw3.ordenes.model.persistence.OrdenRepository;

/**
 * Ampliacion del ABM: modificar/eliminar ordenes (ROLE_SUPERVISOR,
 * verificado en el controller - aca se ejercita directo contra
 * IOrdenBusiness, igual criterio que AlarmaRollbackIntegrationTest).
 * Las dos operaciones solo se permiten con la orden en estado 1; estado
 * 1 -> 2 (tara) es la misma transicion que el resto de la suite usa
 * para forzar la precondicion contraria.
 */
@SpringBootTest
class OrdenAbmIntegrationTest {

	@Autowired
	private IOrdenBusiness ordenBusiness;

	@Autowired
	private OrdenRepository ordenDAO;

	@Autowired
	private HistorialEstadoRepository historialDAO;

	@Test
	void modificarOrden_enEstado1_actualizaFechaYPreset() throws Exception {
		int orderNumber = numeroDeOrdenUnico();
		String sufijo = String.valueOf(orderNumber);
		ordenBusiness.recibirOrden(construirRequest(orderNumber, sufijo), "test-abm");

		OrdenModificacionRequest request = new OrdenModificacionRequest();
		request.setFechaCargaPrevista(LocalDateTime.of(2027, 1, 15, 10, 0));
		request.setPresetKg(new BigDecimal("20000.000"));

		Orden actualizada = ordenBusiness.modificarOrden(orderNumber, request);

		assertEquals(LocalDateTime.of(2027, 1, 15, 10, 0), actualizada.getFechaCargaPrevista());
		assertEquals(new BigDecimal("20000.000"), actualizada.getPresetKg());
		assertEquals(1, actualizada.getEstado(), "modificarOrden no debe cambiar el estado de la orden");
	}

	@Test
	void modificarOrden_fueraDeEstado1_rechazaConInvalidState() throws Exception {
		int orderNumber = numeroDeOrdenUnico();
		String sufijo = String.valueOf(orderNumber);
		ordenBusiness.recibirOrden(construirRequest(orderNumber, sufijo), "test-abm");
		ordenBusiness.registrarTara(orderNumber, new BigDecimal("12000.000"), "test-abm");

		OrdenModificacionRequest request = new OrdenModificacionRequest();
		request.setFechaCargaPrevista(LocalDateTime.of(2027, 1, 15, 10, 0));
		request.setPresetKg(new BigDecimal("20000.000"));

		assertThrows(InvalidStateException.class, () -> ordenBusiness.modificarOrden(orderNumber, request));
	}

	@Test
	void modificarOrden_inexistente_rechazaConNotFound() {
		OrdenModificacionRequest request = new OrdenModificacionRequest();
		request.setFechaCargaPrevista(LocalDateTime.of(2027, 1, 15, 10, 0));
		request.setPresetKg(new BigDecimal("20000.000"));

		assertThrows(NotFoundException.class, () -> ordenBusiness.modificarOrden(999999, request));
	}

	@Test
	void eliminarOrden_enEstado1_laBorraJuntoConSuHistorialDeCreacion() throws Exception {
		int orderNumber = numeroDeOrdenUnico();
		String sufijo = String.valueOf(orderNumber);
		ordenBusiness.recibirOrden(construirRequest(orderNumber, sufijo), "test-abm");
		Orden orden = ordenDAO.findByOrderNumber(orderNumber).orElseThrow();
		assertFalse(historialDAO.findByOrdenOrderByFechaHoraAscIdAsc(orden).isEmpty(),
				"precondicion: debe existir el historial de creacion antes de eliminar");

		ordenBusiness.eliminarOrden(orderNumber);

		assertFalse(ordenDAO.findByOrderNumber(orderNumber).isPresent(), "la orden no debe existir mas");
		assertFalse(historialDAO.findByOrdenOrderByFechaHoraAscIdAsc(orden).stream()
				.anyMatch(h -> h.getOrden().getId().equals(orden.getId())),
				"el historial de la orden eliminada tampoco debe seguir existiendo");
	}

	@Test
	void eliminarOrden_fueraDeEstado1_rechazaConInvalidState() throws Exception {
		int orderNumber = numeroDeOrdenUnico();
		String sufijo = String.valueOf(orderNumber);
		ordenBusiness.recibirOrden(construirRequest(orderNumber, sufijo), "test-abm");
		ordenBusiness.registrarTara(orderNumber, new BigDecimal("12000.000"), "test-abm");

		assertThrows(InvalidStateException.class, () -> ordenBusiness.eliminarOrden(orderNumber));
	}

	@Test
	void eliminarOrden_inexistente_rechazaConNotFound() {
		assertThrows(NotFoundException.class, () -> ordenBusiness.eliminarOrden(999998));
	}

	private int numeroDeOrdenUnico() {
		return 900000 + (int) (System.nanoTime() % 90000);
	}

	private OrdenRecepcionRequest construirRequest(int orderNumber, String sufijo) {
		OrdenRecepcionRequest request = new OrdenRecepcionRequest();
		request.setOrderNumber(orderNumber);
		request.setFechaCargaPrevista(LocalDateTime.of(2026, 11, 3, 8, 30));
		request.setPresetKg(new BigDecimal("10000.500"));

		CamionDTO camion = new CamionDTO();
		camion.setExternalCode("CAM-ABM-" + sufijo);
		camion.setPatente("ABM" + sufijo);
		camion.setCapacidadKg(new BigDecimal("12000.000"));
		request.setCamion(camion);

		ChoferDTO chofer = new ChoferDTO();
		chofer.setExternalCode("CHO-ABM-" + sufijo);
		chofer.setNombre("Test");
		chofer.setApellido("Abm");
		request.setChofer(chofer);

		ClienteDTO cliente = new ClienteDTO();
		cliente.setExternalCode("CLI-ABM-" + sufijo);
		cliente.setRazonSocial("Cliente Abm " + sufijo);
		request.setCliente(cliente);

		ProductoDTO producto = new ProductoDTO();
		producto.setExternalCode("PRD-ABM-" + sufijo);
		producto.setNombre("GLP");
		request.setProducto(producto);

		return request;
	}
}
