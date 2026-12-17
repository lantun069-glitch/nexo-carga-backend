package ar.edu.iua.iw3.ordenes.business;

import ar.edu.iua.iw3.business.execption.BusinessException;
import ar.edu.iua.iw3.business.execption.FoundException;
import ar.edu.iua.iw3.business.execption.NotFoundException;
import ar.edu.iua.iw3.ordenes.business.exception.AssociatedEntityException;
import ar.edu.iua.iw3.ordenes.business.exception.InvalidQueryParamException;
import ar.edu.iua.iw3.ordenes.controllers.dto.ChoferAltaRequest;
import ar.edu.iua.iw3.ordenes.controllers.dto.ChoferDetalleResponse;
import ar.edu.iua.iw3.ordenes.controllers.dto.ChoferListadoResponse;
import ar.edu.iua.iw3.ordenes.controllers.dto.ChoferModificacionRequest;

public interface IChoferBusiness {
	ChoferListadoResponse listar(String busqueda, Integer page, Integer size) throws InvalidQueryParamException;

	ChoferDetalleResponse obtenerDetalle(Long id) throws NotFoundException, BusinessException;

	ChoferDetalleResponse crear(ChoferAltaRequest request) throws FoundException, BusinessException;

	/**
	 * Modificacion (ampliacion del ABM, ROLE_SUPERVISOR exclusivo). Rechaza
	 * con FoundException (409) si el externalCode recibido ya pertenece a
	 * OTRO chofer - nunca lo compara contra si mismo.
	 */
	ChoferDetalleResponse modificar(Long id, ChoferModificacionRequest request)
			throws NotFoundException, FoundException, BusinessException;

	/**
	 * Eliminacion (ampliacion del ABM, ROLE_SUPERVISOR exclusivo). Rechaza
	 * con AssociatedEntityException (409) si existe al menos una orden
	 * asociada a este chofer - nunca elimina en cascada esas ordenes.
	 */
	void eliminar(Long id) throws NotFoundException, AssociatedEntityException, BusinessException;
}
