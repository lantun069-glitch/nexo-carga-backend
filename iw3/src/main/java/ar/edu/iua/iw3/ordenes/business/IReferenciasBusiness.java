package ar.edu.iua.iw3.ordenes.business;

import java.util.List;

import ar.edu.iua.iw3.ordenes.controllers.dto.ClienteResumenResponse;
import ar.edu.iua.iw3.ordenes.controllers.dto.ProductoResumenResponse;

/**
 * Búsqueda acotada de clientes/productos (selector del asistente de
 * nueva orden). No pagina ni devuelve toda la base: siempre un tope
 * fijo de resultados (ver LIMITE_RESULTADOS en la implementación).
 * Sin alta: la "opción de ingresar uno nuevo" del asistente se cubre
 * con el contrato ya existente de recepción de orden (sincroniza por
 * externalCode), no con un endpoint nuevo.
 */
public interface IReferenciasBusiness {
	List<ClienteResumenResponse> buscarClientes(String busqueda);

	List<ProductoResumenResponse> buscarProductos(String busqueda);
}
