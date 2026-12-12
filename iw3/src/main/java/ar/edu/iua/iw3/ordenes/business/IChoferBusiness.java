package ar.edu.iua.iw3.ordenes.business;

import ar.edu.iua.iw3.business.execption.BusinessException;
import ar.edu.iua.iw3.business.execption.FoundException;
import ar.edu.iua.iw3.business.execption.NotFoundException;
import ar.edu.iua.iw3.ordenes.business.exception.InvalidQueryParamException;
import ar.edu.iua.iw3.ordenes.controllers.dto.ChoferAltaRequest;
import ar.edu.iua.iw3.ordenes.controllers.dto.ChoferDetalleResponse;
import ar.edu.iua.iw3.ordenes.controllers.dto.ChoferListadoResponse;

public interface IChoferBusiness {
	ChoferListadoResponse listar(String busqueda, Integer page, Integer size) throws InvalidQueryParamException;

	ChoferDetalleResponse obtenerDetalle(Long id) throws NotFoundException, BusinessException;

	ChoferDetalleResponse crear(ChoferAltaRequest request) throws FoundException, BusinessException;
}
