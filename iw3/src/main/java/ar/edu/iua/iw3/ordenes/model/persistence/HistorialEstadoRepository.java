package ar.edu.iua.iw3.ordenes.model.persistence;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import ar.edu.iua.iw3.ordenes.model.HistorialEstado;
import ar.edu.iua.iw3.ordenes.model.Orden;

@Repository
public interface HistorialEstadoRepository extends JpaRepository<HistorialEstado, Long> {
	/** Secuencia real de transiciones de una orden (TP21), de mas vieja a mas nueva. */
	List<HistorialEstado> findByOrdenOrderByFechaHoraAscIdAsc(Orden orden);

	/**
	 * Elimina el historial propio de una orden (OrdenBusiness.eliminarOrden):
	 * siempre una unica fila, la de su creacion, porque esa eliminacion solo
	 * se permite con la orden todavia en estado 1 (sin tara/cierre/pesaje
	 * final, que agregarian mas filas). No es una cascada general: borra
	 * exactamente el historial de la orden que se esta eliminando, nunca el
	 * de otra.
	 */
	void deleteByOrden(Orden orden);
}
