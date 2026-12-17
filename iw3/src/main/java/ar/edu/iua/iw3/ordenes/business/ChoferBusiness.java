package ar.edu.iua.iw3.ordenes.business;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

import ar.edu.iua.iw3.business.execption.BusinessException;
import ar.edu.iua.iw3.business.execption.FoundException;
import ar.edu.iua.iw3.business.execption.NotFoundException;
import ar.edu.iua.iw3.ordenes.business.exception.AssociatedEntityException;
import ar.edu.iua.iw3.ordenes.business.exception.InvalidQueryParamException;
import ar.edu.iua.iw3.ordenes.controllers.dto.ChoferAltaRequest;
import ar.edu.iua.iw3.ordenes.controllers.dto.ChoferDetalleResponse;
import ar.edu.iua.iw3.ordenes.controllers.dto.ChoferListadoResponse;
import ar.edu.iua.iw3.ordenes.controllers.dto.ChoferModificacionRequest;
import ar.edu.iua.iw3.ordenes.controllers.dto.ChoferResumenResponse;
import ar.edu.iua.iw3.ordenes.model.Chofer;
import ar.edu.iua.iw3.ordenes.model.persistence.ChoferRepository;
import ar.edu.iua.iw3.ordenes.model.persistence.OrdenRepository;
import lombok.extern.slf4j.Slf4j;

/** Gestión de choferes, mismo criterio que CamionBusiness. */
@Service
@Slf4j
public class ChoferBusiness implements IChoferBusiness {

	private static final int SIZE_DEFAULT = 20;

	@Autowired
	private ChoferRepository choferDAO;

	@Autowired
	private OrdenRepository ordenDAO;

	@Override
	public ChoferListadoResponse listar(String busqueda, Integer page, Integer size) throws InvalidQueryParamException {
		int paginaReal = page == null ? 0 : page;
		int tamanioReal = size == null ? SIZE_DEFAULT : size;
		if (paginaReal < 0) {
			throw InvalidQueryParamException.builder().message("page debe ser mayor o igual a 0").build();
		}
		if (tamanioReal < 1 || tamanioReal > 100) {
			throw InvalidQueryParamException.builder().message("size debe estar entre 1 y 100, recibido: " + size)
					.build();
		}

		PageRequest pageable = PageRequest.of(paginaReal, tamanioReal, Sort.by("externalCode").ascending());
		String filtro = busqueda == null ? "" : busqueda;
		Page<Chofer> pagina = choferDAO
				.findByExternalCodeContainingIgnoreCaseOrNombreContainingIgnoreCaseOrApellidoContainingIgnoreCase(
						filtro, filtro, filtro, pageable);

		ChoferListadoResponse resp = new ChoferListadoResponse();
		resp.setContent(pagina.getContent().stream()
				.map(c -> new ChoferResumenResponse(c.getId(), c.getExternalCode(), c.getNombre(), c.getApellido()))
				.toList());
		resp.setPage(paginaReal);
		resp.setSize(tamanioReal);
		resp.setTotalElements(pagina.getTotalElements());
		resp.setTotalPages(pagina.getTotalPages());
		return resp;
	}

	@Override
	public ChoferDetalleResponse obtenerDetalle(Long id) throws NotFoundException, BusinessException {
		try {
			Chofer c = choferDAO.findById(id)
					.orElseThrow(() -> NotFoundException.builder().message("No existe un chofer con id=" + id).build());
			return new ChoferDetalleResponse(c.getId(), c.getExternalCode(), c.getNombre(), c.getApellido(),
					c.getDocumento());
		} catch (NotFoundException e) {
			throw e;
		} catch (Exception e) {
			log.error(e.getMessage(), e);
			throw BusinessException.builder().ex(e).build();
		}
	}

	@Override
	public ChoferDetalleResponse crear(ChoferAltaRequest request) throws FoundException, BusinessException {
		try {
			if (choferDAO.findByExternalCode(request.getExternalCode()).isPresent()) {
				throw FoundException.builder()
						.message("Ya existe un chofer con externalCode=" + request.getExternalCode()).build();
			}

			Chofer c = new Chofer();
			c.setExternalCode(request.getExternalCode());
			c.setNombre(request.getNombre());
			c.setApellido(request.getApellido());
			c.setDocumento(request.getDocumento());

			try {
				c = choferDAO.save(c);
			} catch (DataIntegrityViolationException e) {
				throw FoundException.builder()
						.message("Ya existe un chofer con externalCode=" + request.getExternalCode()).build();
			}

			return new ChoferDetalleResponse(c.getId(), c.getExternalCode(), c.getNombre(), c.getApellido(),
					c.getDocumento());
		} catch (FoundException e) {
			throw e;
		} catch (Exception e) {
			log.error(e.getMessage(), e);
			throw BusinessException.builder().ex(e).build();
		}
	}

	@Override
	public ChoferDetalleResponse modificar(Long id, ChoferModificacionRequest request)
			throws NotFoundException, FoundException, BusinessException {
		try {
			Chofer c = choferDAO.findById(id)
					.orElseThrow(() -> NotFoundException.builder().message("No existe un chofer con id=" + id).build());

			// Unicidad contra cualquier OTRO chofer (nunca contra si mismo).
			boolean duplicado = choferDAO.findByExternalCode(request.getExternalCode())
					.filter(otro -> !otro.getId().equals(id)).isPresent();
			if (duplicado) {
				throw FoundException.builder()
						.message("Ya existe un chofer con externalCode=" + request.getExternalCode()).build();
			}

			c.setExternalCode(request.getExternalCode());
			c.setNombre(request.getNombre());
			c.setApellido(request.getApellido());
			c.setDocumento(request.getDocumento());

			try {
				c = choferDAO.save(c);
			} catch (DataIntegrityViolationException e) {
				throw FoundException.builder()
						.message("Ya existe un chofer con externalCode=" + request.getExternalCode()).build();
			}

			return new ChoferDetalleResponse(c.getId(), c.getExternalCode(), c.getNombre(), c.getApellido(),
					c.getDocumento());
		} catch (NotFoundException | FoundException e) {
			throw e;
		} catch (Exception e) {
			log.error(e.getMessage(), e);
			throw BusinessException.builder().ex(e).build();
		}
	}

	@Override
	public void eliminar(Long id) throws NotFoundException, AssociatedEntityException, BusinessException {
		try {
			Chofer c = choferDAO.findById(id)
					.orElseThrow(() -> NotFoundException.builder().message("No existe un chofer con id=" + id).build());

			if (ordenDAO.existsByChofer(c)) {
				throw AssociatedEntityException.builder()
						.message("No se puede eliminar el chofer id=" + id + ": tiene órdenes asociadas").build();
			}

			choferDAO.delete(c);
		} catch (NotFoundException | AssociatedEntityException e) {
			throw e;
		} catch (Exception e) {
			log.error(e.getMessage(), e);
			throw BusinessException.builder().ex(e).build();
		}
	}
}
