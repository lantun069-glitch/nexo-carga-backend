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
}
