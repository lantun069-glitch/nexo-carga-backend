package ar.edu.iua.iw3.ordenes.business;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

import ar.edu.iua.iw3.ordenes.controllers.dto.ClienteResumenResponse;
import ar.edu.iua.iw3.ordenes.controllers.dto.ProductoResumenResponse;
import ar.edu.iua.iw3.ordenes.model.persistence.ClienteRepository;
import ar.edu.iua.iw3.ordenes.model.persistence.ProductoRepository;

@Service
public class ReferenciasBusiness implements IReferenciasBusiness {

	private static final int LIMITE_RESULTADOS = 20;

	@Autowired
	private ClienteRepository clienteDAO;

	@Autowired
	private ProductoRepository productoDAO;

	@Override
	public List<ClienteResumenResponse> buscarClientes(String busqueda) {
		String filtro = busqueda == null ? "" : busqueda;
		PageRequest tope = PageRequest.of(0, LIMITE_RESULTADOS, Sort.by("razonSocial").ascending());
		return clienteDAO.findByExternalCodeContainingIgnoreCaseOrRazonSocialContainingIgnoreCase(filtro, filtro, tope)
				.stream()
				.map(c -> new ClienteResumenResponse(c.getId(), c.getExternalCode(), c.getRazonSocial(), c.getContacto()))
				.toList();
	}

	@Override
	public List<ProductoResumenResponse> buscarProductos(String busqueda) {
		String filtro = busqueda == null ? "" : busqueda;
		PageRequest tope = PageRequest.of(0, LIMITE_RESULTADOS, Sort.by("nombre").ascending());
		return productoDAO.findByExternalCodeContainingIgnoreCaseOrNombreContainingIgnoreCase(filtro, filtro, tope)
				.stream()
				.map(p -> new ProductoResumenResponse(p.getId(), p.getExternalCode(), p.getNombre(), p.getDescripcion()))
				.toList();
	}
}
