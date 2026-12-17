package ar.edu.iua.iw3.ordenes.business;

import ar.edu.iua.iw3.business.execption.BusinessException;
import ar.edu.iua.iw3.business.execption.FoundException;
import ar.edu.iua.iw3.business.execption.NotFoundException;
import ar.edu.iua.iw3.ordenes.business.exception.AssociatedEntityException;
import ar.edu.iua.iw3.ordenes.business.exception.InvalidQueryParamException;
import ar.edu.iua.iw3.ordenes.controllers.dto.CamionAltaRequest;
import ar.edu.iua.iw3.ordenes.controllers.dto.CamionDetalleResponse;
import ar.edu.iua.iw3.ordenes.controllers.dto.CamionListadoResponse;
import ar.edu.iua.iw3.ordenes.controllers.dto.CamionModificacionRequest;

public interface ICamionBusiness {
	/**
	 * Listado paginado de camiones, con búsqueda opcional por código
	 * externo o patente (contiene, sin distinguir mayúsculas). page
	 * debe ser &gt;=0; size entre 1 y 100 (default 20).
	 */
	CamionListadoResponse listar(String busqueda, Integer page, Integer size) throws InvalidQueryParamException;

	CamionDetalleResponse obtenerDetalle(Long id) throws NotFoundException, BusinessException;

	/**
	 * Alta nueva (ROLE_SUPERVISOR exclusivo, verificado en el
	 * controller). Rechaza con FoundException (409) si ya existe un
	 * camión con ese externalCode - nunca lo sobrescribe.
	 */
	CamionDetalleResponse crear(CamionAltaRequest request) throws FoundException, BusinessException;

	/**
	 * Modificacion (ampliacion del ABM, ROLE_SUPERVISOR exclusivo). Rechaza
	 * con FoundException (409) si el externalCode recibido ya pertenece a
	 * OTRO camion - nunca lo compara contra si mismo.
	 */
	CamionDetalleResponse modificar(Long id, CamionModificacionRequest request)
			throws NotFoundException, FoundException, BusinessException;

	/**
	 * Eliminacion (ampliacion del ABM, ROLE_SUPERVISOR exclusivo). Rechaza
	 * con AssociatedEntityException (409) si existe al menos una orden
	 * asociada a este camion - nunca elimina en cascada esas ordenes.
	 */
	void eliminar(Long id) throws NotFoundException, AssociatedEntityException, BusinessException;
}
