package ar.edu.iua.iw3.ordenes.controllers.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Una fila del historial real de transiciones de estado de una orden
 * (TP21), persistido por HistorialEstado en cada cambio (ver
 * OrdenBusiness.recibirOrden/registrarTara/cerrarCarga/
 * registrarPesajeFinal) - no es un evento inventado ni derivado de las
 * fechas de hito de Orden. fechaHora llega con offset explicito (igual
 * criterio que OrdenResumenResponse, no como AlarmaResponse). observacion
 * puede ser null: ninguna transicion actual la completa todavia.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class HistorialEstadoResponse {
	private Integer estadoNuevo;
	private String fechaHora;
	private String usuarioOProceso;
	private String observacion;
}
