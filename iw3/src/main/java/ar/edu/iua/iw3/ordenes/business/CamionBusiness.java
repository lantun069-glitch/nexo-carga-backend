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
import ar.edu.iua.iw3.ordenes.controllers.dto.CamionAltaRequest;
import ar.edu.iua.iw3.ordenes.controllers.dto.CamionDetalleResponse;
import ar.edu.iua.iw3.ordenes.controllers.dto.CamionListadoResponse;
import ar.edu.iua.iw3.ordenes.controllers.dto.CamionModificacionRequest;
import ar.edu.iua.iw3.ordenes.controllers.dto.CamionResumenResponse;
import ar.edu.iua.iw3.ordenes.model.Camion;
import ar.edu.iua.iw3.ordenes.model.persistence.CamionRepository;
import ar.edu.iua.iw3.ordenes.model.persistence.OrdenRepository;
import lombok.extern.slf4j.Slf4j;

/**
 * Gestión de camiones (consulta para ambos roles, alta exclusiva de
 * ROLE_SUPERVISOR - verificado en el controller con @PreAuthorize,
 * igual criterio que el resto de la API). Reutiliza la misma entidad
 * Camion y el mismo CamionRepository que ya usa la recepción de
 * órdenes (OrdenBusiness.sincronizarCamion): no hay una entidad ni un
 * repositorio paralelo para esto.
 */
@Service
@Slf4j
public class CamionBusiness implements ICamionBusiness {

	private static final int SIZE_DEFAULT = 20;

	@Autowired
	private CamionRepository camionDAO;

	@Autowired
	private OrdenRepository ordenDAO;

	@Override
	public CamionListadoResponse listar(String busqueda, Integer page, Integer size) throws InvalidQueryParamException {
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
		Page<Camion> pagina = camionDAO.findByExternalCodeContainingIgnoreCaseOrPatenteContainingIgnoreCase(filtro,
				filtro, pageable);

		CamionListadoResponse resp = new CamionListadoResponse();
		resp.setContent(pagina.getContent().stream()
				.map(c -> new CamionResumenResponse(c.getId(), c.getExternalCode(), c.getPatente(), c.getCapacidadKg()))
				.toList());
		resp.setPage(paginaReal);
		resp.setSize(tamanioReal);
		resp.setTotalElements(pagina.getTotalElements());
		resp.setTotalPages(pagina.getTotalPages());
		return resp;
	}

	@Override
	public CamionDetalleResponse obtenerDetalle(Long id) throws NotFoundException, BusinessException {
		try {
			Camion c = camionDAO.findById(id)
					.orElseThrow(() -> NotFoundException.builder().message("No existe un camión con id=" + id).build());
			return new CamionDetalleResponse(c.getId(), c.getExternalCode(), c.getPatente(), c.getDescripcion(),
					c.getCapacidadKg());
		} catch (NotFoundException e) {
			throw e;
		} catch (Exception e) {
			log.error(e.getMessage(), e);
			throw BusinessException.builder().ex(e).build();
		}
	}

	@Override
	public CamionDetalleResponse crear(CamionAltaRequest request) throws FoundException, BusinessException {
		try {
			// Chequeo temprano (igual criterio que OrdenBusiness.recibirOrden
			// para orderNumber): la restriccion unica de BD sobre
			// external_code cubre ademas la colision concurrente, ver el
			// catch de abajo.
			if (camionDAO.findByExternalCode(request.getExternalCode()).isPresent()) {
				throw FoundException.builder()
						.message("Ya existe un camión con externalCode=" + request.getExternalCode()).build();
			}

			Camion c = new Camion();
			c.setExternalCode(request.getExternalCode());
			c.setPatente(request.getPatente());
			c.setDescripcion(request.getDescripcion());
			c.setCapacidadKg(request.getCapacidadKg());

			try {
				c = camionDAO.save(c);
			} catch (DataIntegrityViolationException e) {
				throw FoundException.builder()
						.message("Ya existe un camión con externalCode=" + request.getExternalCode()).build();
			}

			return new CamionDetalleResponse(c.getId(), c.getExternalCode(), c.getPatente(), c.getDescripcion(),
					c.getCapacidadKg());
		} catch (FoundException e) {
			throw e;
		} catch (Exception e) {
			log.error(e.getMessage(), e);
			throw BusinessException.builder().ex(e).build();
		}
	}

	@Override
	public CamionDetalleResponse modificar(Long id, CamionModificacionRequest request)
			throws NotFoundException, FoundException, BusinessException {
		try {
			Camion c = camionDAO.findById(id)
					.orElseThrow(() -> NotFoundException.builder().message("No existe un camión con id=" + id).build());

			// Unicidad contra cualquier OTRO camion (nunca contra si mismo):
			// mismo criterio que el chequeo temprano de crear(), pero
			// excluyendo este id.
			boolean duplicado = camionDAO.findByExternalCode(request.getExternalCode())
					.filter(otro -> !otro.getId().equals(id)).isPresent();
			if (duplicado) {
				throw FoundException.builder()
						.message("Ya existe un camión con externalCode=" + request.getExternalCode()).build();
			}

			c.setExternalCode(request.getExternalCode());
			c.setPatente(request.getPatente());
			c.setDescripcion(request.getDescripcion());
			c.setCapacidadKg(request.getCapacidadKg());

			try {
				c = camionDAO.save(c);
			} catch (DataIntegrityViolationException e) {
				throw FoundException.builder()
						.message("Ya existe un camión con externalCode=" + request.getExternalCode()).build();
			}

			return new CamionDetalleResponse(c.getId(), c.getExternalCode(), c.getPatente(), c.getDescripcion(),
					c.getCapacidadKg());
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
			Camion c = camionDAO.findById(id)
					.orElseThrow(() -> NotFoundException.builder().message("No existe un camión con id=" + id).build());

			if (ordenDAO.existsByCamion(c)) {
				throw AssociatedEntityException.builder()
						.message("No se puede eliminar el camión id=" + id + ": tiene órdenes asociadas").build();
			}

			camionDAO.delete(c);
		} catch (NotFoundException | AssociatedEntityException e) {
			throw e;
		} catch (Exception e) {
			log.error(e.getMessage(), e);
			throw BusinessException.builder().ex(e).build();
		}
	}
}
