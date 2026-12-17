package ar.edu.iua.iw3.ordenes.business;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import ar.edu.iua.iw3.business.execption.FoundException;
import ar.edu.iua.iw3.business.execption.NotFoundException;
import ar.edu.iua.iw3.ordenes.business.exception.AssociatedEntityException;
import ar.edu.iua.iw3.ordenes.controllers.dto.CamionAltaRequest;
import ar.edu.iua.iw3.ordenes.controllers.dto.CamionDetalleResponse;
import ar.edu.iua.iw3.ordenes.controllers.dto.CamionModificacionRequest;
import ar.edu.iua.iw3.ordenes.controllers.dto.ChoferAltaRequest;
import ar.edu.iua.iw3.ordenes.controllers.dto.ChoferDetalleResponse;
import ar.edu.iua.iw3.ordenes.controllers.dto.ChoferModificacionRequest;
import ar.edu.iua.iw3.ordenes.controllers.dto.OrdenRecepcionRequest;
import ar.edu.iua.iw3.ordenes.controllers.dto.OrdenRecepcionRequest.CamionDTO;
import ar.edu.iua.iw3.ordenes.controllers.dto.OrdenRecepcionRequest.ChoferDTO;
import ar.edu.iua.iw3.ordenes.controllers.dto.OrdenRecepcionRequest.ClienteDTO;
import ar.edu.iua.iw3.ordenes.controllers.dto.OrdenRecepcionRequest.ProductoDTO;

/**
 * Ampliacion del ABM: modificar/eliminar camiones y choferes
 * (ROLE_SUPERVISOR, verificado en el controller - aca se ejercita
 * directo contra ICamionBusiness/IChoferBusiness). La restriccion de
 * integridad referencial (no se puede eliminar un camion/chofer con
 * ordenes asociadas) se verifica dandolo de alta, usandolo en una
 * orden real via IOrdenBusiness.recibirOrden, e intentando eliminarlo.
 */
@SpringBootTest
class ReferenciasAbmIntegrationTest {

	@Autowired
	private ICamionBusiness camionBusiness;

	@Autowired
	private IChoferBusiness choferBusiness;

	@Autowired
	private IOrdenBusiness ordenBusiness;

	@Test
	void modificarCamion_actualizaDatos() throws Exception {
		String sufijo = sufijoUnico();
		CamionDetalleResponse creado = camionBusiness.crear(camionAlta("CAM-MOD-" + sufijo, "MOD" + sufijo));

		CamionModificacionRequest request = new CamionModificacionRequest();
		request.setExternalCode("CAM-MOD-" + sufijo);
		request.setPatente("NEW" + sufijo);
		request.setDescripcion("Descripcion actualizada");
		request.setCapacidadKg(new BigDecimal("15000.000"));

		CamionDetalleResponse actualizado = camionBusiness.modificar(creado.getId(), request);

		assertEquals("NEW" + sufijo, actualizado.getPatente());
		assertEquals("Descripcion actualizada", actualizado.getDescripcion());
		assertEquals(new BigDecimal("15000.000"), actualizado.getCapacidadKg());
	}

	@Test
	void modificarCamion_externalCodeDeOtroCamion_rechazaConFound() throws Exception {
		String sufijo = sufijoUnico();
		camionBusiness.crear(camionAlta("CAM-A-" + sufijo, "AAA" + sufijo));
		CamionDetalleResponse b = camionBusiness.crear(camionAlta("CAM-B-" + sufijo, "BBB" + sufijo));

		CamionModificacionRequest request = new CamionModificacionRequest();
		request.setExternalCode("CAM-A-" + sufijo); // ya usado por otro camion
		request.setPatente("BBB" + sufijo);
		request.setCapacidadKg(new BigDecimal("12000.000"));

		assertThrows(FoundException.class, () -> camionBusiness.modificar(b.getId(), request));
	}

	@Test
	void modificarCamion_mismoExternalCode_noSeRechazaASiMismo() throws Exception {
		String sufijo = sufijoUnico();
		CamionDetalleResponse creado = camionBusiness.crear(camionAlta("CAM-SELF-" + sufijo, "SLF" + sufijo));

		CamionModificacionRequest request = new CamionModificacionRequest();
		request.setExternalCode("CAM-SELF-" + sufijo); // mismo code, no debe ser "duplicado"
		request.setPatente("SLF2" + sufijo);
		request.setCapacidadKg(new BigDecimal("12000.000"));

		CamionDetalleResponse actualizado = camionBusiness.modificar(creado.getId(), request);
		assertEquals("SLF2" + sufijo, actualizado.getPatente());
	}

	@Test
	void eliminarCamion_sinOrdenesAsociadas_loElimina() throws Exception {
		String sufijo = sufijoUnico();
		CamionDetalleResponse creado = camionBusiness.crear(camionAlta("CAM-DEL-" + sufijo, "DEL" + sufijo));

		camionBusiness.eliminar(creado.getId());

		assertThrows(NotFoundException.class, () -> camionBusiness.obtenerDetalle(creado.getId()));
	}

	@Test
	void eliminarCamion_conOrdenAsociada_rechazaConAssociatedEntity() throws Exception {
		String sufijo = sufijoUnico();
		CamionDetalleResponse camion = camionBusiness.crear(camionAlta("CAM-ASOC-" + sufijo, "ASC" + sufijo));
		ChoferDetalleResponse chofer = choferBusiness.crear(choferAlta("CHO-ASOC-" + sufijo));
		ordenBusiness.recibirOrden(construirOrdenRequest(numeroDeOrdenUnico(), sufijo, camion.getId(), chofer.getId()),
				"test-abm");

		assertThrows(AssociatedEntityException.class, () -> camionBusiness.eliminar(camion.getId()));
	}

	@Test
	void modificarChofer_actualizaDatos() throws Exception {
		String sufijo = sufijoUnico();
		ChoferDetalleResponse creado = choferBusiness.crear(choferAlta("CHO-MOD-" + sufijo));

		ChoferModificacionRequest request = new ChoferModificacionRequest();
		request.setExternalCode("CHO-MOD-" + sufijo);
		request.setNombre("NombreNuevo");
		request.setApellido("ApellidoNuevo");
		request.setDocumento("12345678");

		ChoferDetalleResponse actualizado = choferBusiness.modificar(creado.getId(), request);

		assertEquals("NombreNuevo", actualizado.getNombre());
		assertEquals("ApellidoNuevo", actualizado.getApellido());
		assertEquals("12345678", actualizado.getDocumento());
	}

	@Test
	void eliminarChofer_conOrdenAsociada_rechazaConAssociatedEntity() throws Exception {
		String sufijo = sufijoUnico();
		CamionDetalleResponse camion = camionBusiness.crear(camionAlta("CAM-CHASOC-" + sufijo, "CHA" + sufijo));
		ChoferDetalleResponse chofer = choferBusiness.crear(choferAlta("CHO-CHASOC-" + sufijo));
		ordenBusiness.recibirOrden(construirOrdenRequest(numeroDeOrdenUnico(), sufijo, camion.getId(), chofer.getId()),
				"test-abm");

		assertThrows(AssociatedEntityException.class, () -> choferBusiness.eliminar(chofer.getId()));
	}

	@Test
	void eliminarChofer_sinOrdenesAsociadas_loElimina() throws Exception {
		String sufijo = sufijoUnico();
		ChoferDetalleResponse creado = choferBusiness.crear(choferAlta("CHO-DEL-" + sufijo));

		choferBusiness.eliminar(creado.getId());

		assertThrows(NotFoundException.class, () -> choferBusiness.obtenerDetalle(creado.getId()));
	}

	private String sufijoUnico() {
		return String.valueOf(System.nanoTime());
	}

	private int numeroDeOrdenUnico() {
		return 900000 + (int) (System.nanoTime() % 90000);
	}

	private CamionAltaRequest camionAlta(String externalCode, String patente) {
		CamionAltaRequest request = new CamionAltaRequest();
		request.setExternalCode(externalCode);
		request.setPatente(patente);
		request.setCapacidadKg(new BigDecimal("12000.000"));
		return request;
	}

	private ChoferAltaRequest choferAlta(String externalCode) {
		ChoferAltaRequest request = new ChoferAltaRequest();
		request.setExternalCode(externalCode);
		request.setNombre("Test");
		request.setApellido("Abm");
		return request;
	}

	private OrdenRecepcionRequest construirOrdenRequest(int orderNumber, String sufijo, Long camionId, Long choferId) {
		OrdenRecepcionRequest request = new OrdenRecepcionRequest();
		request.setOrderNumber(orderNumber);
		request.setFechaCargaPrevista(LocalDateTime.of(2026, 11, 3, 8, 30));
		request.setPresetKg(new BigDecimal("10000.500"));

		CamionDTO camion = new CamionDTO();
		camion.setId(camionId);
		request.setCamion(camion);

		ChoferDTO chofer = new ChoferDTO();
		chofer.setId(choferId);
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
