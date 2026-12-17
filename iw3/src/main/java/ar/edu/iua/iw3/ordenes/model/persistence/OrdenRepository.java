package ar.edu.iua.iw3.ordenes.model.persistence;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import ar.edu.iua.iw3.ordenes.model.Camion;
import ar.edu.iua.iw3.ordenes.model.Chofer;
import ar.edu.iua.iw3.ordenes.model.Orden;
import jakarta.persistence.LockModeType;

@Repository
public interface OrdenRepository extends JpaRepository<Orden, Long> {
	boolean existsByOrderNumber(Integer orderNumber);

	/** Integridad referencial (ABM de camiones/choferes): impide eliminar un camion/chofer con ordenes asociadas. */
	boolean existsByCamion(Camion camion);

	boolean existsByChofer(Chofer chofer);

	/**
	 * Lectura simple, sin bloqueo: para consultarConciliacion (TP17), que
	 * no escribe nada y no necesita serializarse con tara/activacion/
	 * lectura/cierre/pesaje final.
	 */
	Optional<Orden> findByOrderNumber(Integer orderNumber);

	/**
	 * Bloqueo pesimista de escritura sobre la fila de la orden, para
	 * serializar tara/activacion concurrentes de la misma orderNumber
	 * dentro de la transaccion que la invoca. No se usa @Version: la
	 * proteccion de concurrencia de esta unidad es exclusivamente este
	 * bloqueo (decision del equipo, ver docs/decisiones.md).
	 */
	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("select o from Orden o where o.orderNumber = :orderNumber")
	Optional<Orden> findByOrderNumberForUpdate(@Param("orderNumber") Integer orderNumber);

	/**
	 * Cuenta para la paginacion del listado de monitoreo (TP31, F7).
	 * estado=null => sin filtro (cuenta todas). El listado en si
	 * (OrdenBusiness.listarOrdenes) usa una consulta JPQL separada con
	 * ORDER BY dinamico validado contra una lista explicita de campos -
	 * no se puede expresar un ORDER BY dinamico en una @Query estatica,
	 * por eso vive en la capa de negocio con EntityManager, no aqui.
	 */
	@Query("SELECT COUNT(o) FROM Orden o WHERE (:estado IS NULL OR o.estado = :estado)")
	long contarPorEstado(@Param("estado") Integer estado);

	/**
	 * Conteos del panel de tareas (ver ResumenTareasResponse), en una sola
	 * consulta de agregacion sobre toda la tabla - nunca sobre una pagina
	 * cargada. Las seis categorias son mutuamente excluyentes entre si.
	 */
	@Query("SELECT NEW ar.edu.iua.iw3.ordenes.controllers.dto.ResumenTareasResponse("
			+ "SUM(CASE WHEN o.estado = 1 THEN 1 ELSE 0 END), "
			+ "SUM(CASE WHEN o.estado = 2 AND o.fechaActivacion IS NULL THEN 1 ELSE 0 END), "
			+ "SUM(CASE WHEN o.estado = 2 AND o.fechaActivacion IS NOT NULL AND o.fechaInicioCarga IS NULL THEN 1 ELSE 0 END), "
			+ "SUM(CASE WHEN o.estado = 2 AND o.fechaInicioCarga IS NOT NULL THEN 1 ELSE 0 END), "
			+ "SUM(CASE WHEN o.estado = 3 THEN 1 ELSE 0 END), "
			+ "SUM(CASE WHEN o.estado = 4 THEN 1 ELSE 0 END)) "
			+ "FROM Orden o")
	ar.edu.iua.iw3.ordenes.controllers.dto.ResumenTareasResponse calcularResumenTareas();
}
