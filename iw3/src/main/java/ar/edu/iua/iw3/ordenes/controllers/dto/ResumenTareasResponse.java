package ar.edu.iua.iw3.ordenes.controllers.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Conteos reales para las tarjetas de tareas del panel, derivados de
 * los 4 estados existentes y de fechaActivacion/fechaInicioCarga (sin
 * ningun estado nuevo persistido). Categorias mutuamente excluyentes:
 * - pendientesTara: estado 1.
 * - pendientesActivacion: estado 2, sin fechaActivacion.
 * - activadasSinLectura: estado 2, activada, sin fechaInicioCarga.
 * - conLecturasPendienteCierre: estado 2, con fechaInicioCarga.
 * - pendientesPesajeFinal: estado 3.
 * - finalizadas: estado 4.
 * Se calculan con una sola consulta de agregacion (ver
 * OrdenRepository.calcularResumenTareas) sobre toda la tabla, no sobre
 * una pagina cargada.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class ResumenTareasResponse {
	private Long pendientesTara;
	private Long pendientesActivacion;
	private Long activadasSinLectura;
	private Long conLecturasPendienteCierre;
	private Long pendientesPesajeFinal;
	private Long finalizadas;
}
