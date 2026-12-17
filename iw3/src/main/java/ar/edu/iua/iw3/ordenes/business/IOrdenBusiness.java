package ar.edu.iua.iw3.ordenes.business;

import java.math.BigDecimal;
import java.util.List;

import ar.edu.iua.iw3.business.execption.BusinessException;
import ar.edu.iua.iw3.business.execption.FoundException;
import ar.edu.iua.iw3.business.execption.NotFoundException;
import ar.edu.iua.iw3.ordenes.business.exception.InvalidActivationKeyException;
import ar.edu.iua.iw3.ordenes.business.exception.InvalidQueryParamException;
import ar.edu.iua.iw3.ordenes.business.exception.InvalidStateException;
import ar.edu.iua.iw3.ordenes.controllers.dto.DetalleHistoricoResponse;
import ar.edu.iua.iw3.ordenes.controllers.dto.HistorialEstadoResponse;
import ar.edu.iua.iw3.ordenes.controllers.dto.OrdenDetalleResponse;
import ar.edu.iua.iw3.ordenes.controllers.dto.OrdenListadoResponse;
import ar.edu.iua.iw3.ordenes.controllers.dto.ResumenTareasResponse;
import ar.edu.iua.iw3.ordenes.controllers.dto.OrdenModificacionRequest;
import ar.edu.iua.iw3.ordenes.controllers.dto.OrdenRecepcionRequest;
import ar.edu.iua.iw3.ordenes.model.Alarma;
import ar.edu.iua.iw3.ordenes.model.Orden;

public interface IOrdenBusiness {
	/**
	 * Resuelve camion/chofer/cliente/producto (por id si el DTO lo trae -
	 * reutilizacion por referencia, sin actualizar atributos -, o por
	 * externalCode si no - sincronizacion: crea o actualiza, contrato sin
	 * cambios), crea la orden en estado 1 y registra su HistorialEstado,
	 * en una unica transaccion. actor viene del contexto de seguridad,
	 * nunca del JSON. NotFoundException: el DTO trae un id que no existe.
	 */
	public Orden recibirOrden(OrdenRecepcionRequest request, String actor)
			throws FoundException, NotFoundException, BusinessException;

	/**
	 * Modifica los datos de recepcion de una orden (ampliacion del ABM,
	 * ROLE_SUPERVISOR exclusivo, verificado en el controller): fechaCargaPrevista
	 * y presetKg. Requiere que la orden exista y este en estado 1 - la misma
	 * precondicion que cualquier otro dato de recepcion todavia sin tara/
	 * activacion/telemetria asociada. No cambia el estado ni agrega una fila
	 * en HistorialEstado (esta operacion no es una transicion de estado).
	 * Bloquea la fila de la orden (mismo PESSIMISTIC_WRITE que registrarTara)
	 * para serializarse con una tara concurrente que la saque de estado 1.
	 */
	public Orden modificarOrden(Integer orderNumber, OrdenModificacionRequest request)
			throws NotFoundException, InvalidStateException, BusinessException;

	/**
	 * Elimina una orden (ampliacion del ABM, ROLE_SUPERVISOR exclusivo).
	 * Requiere que la orden exista y este en estado 1: sin tara, activacion,
	 * telemetria, cierre ni pesaje final - ninguna activida de carga ni
	 * informacion historica que deba conservarse todavia. Elimina tambien el
	 * unico HistorialEstado de esa orden (el de su creacion, la unica fila
	 * posible con la orden en estado 1) de forma explicita, no por cascada
	 * general. Misma proteccion de concurrencia (PESSIMISTIC_WRITE) que
	 * modificarOrden/registrarTara.
	 */
	public void eliminarOrden(Integer orderNumber) throws NotFoundException, InvalidStateException, BusinessException;

	/**
	 * Registra la tara (pesaje inicial), genera la clave de activacion de
	 * 5 digitos y transiciona la orden de estado 1 a estado 2, registrando
	 * esa transicion en HistorialEstado. Requiere que la orden exista y
	 * este en estado 1; bloquea la fila de la orden (PESSIMISTIC_WRITE)
	 * dentro de la transaccion para serializar taras concurrentes sobre la
	 * misma orderNumber.
	 */
	public Orden registrarTara(Integer orderNumber, BigDecimal taraKg, String actor)
			throws NotFoundException, InvalidStateException, BusinessException;

	/**
	 * Valida la clave de activacion contra la orden identificada por
	 * orderNumber (no busca por clave) y, si coincide, devuelve el preset.
	 * Requiere que la orden exista y este en estado 2. Idempotente: si ya
	 * estaba activada, vuelve a validar la clave igual, pero no sobre-
	 * escribe fechaActivacion. No modifica el estado ni agrega una fila en
	 * HistorialEstado. Misma proteccion de concurrencia que registrarTara.
	 */
	public Orden activar(Integer orderNumber, Integer clave)
			throws NotFoundException, InvalidStateException, InvalidActivationKeyException, BusinessException;

	/**
	 * Procesa una lectura de telemetria. Requiere que la orden exista,
	 * este en estado 2 y ya tenga fechaActivacion (decision del equipo,
	 * ver docs/decisiones.md). Si caudalKgH&lt;=0, masaAcumuladaKg&lt;=0
	 * o masaAcumuladaKg es estrictamente menor que la ultima masa
	 * aceptada (si existe antecedente), la lectura se descarta: no
	 * modifica snapshot ni genera DetalleCarga, y se devuelve el motivo
	 * (prioridad caudal_no_positivo &gt; masa_no_positiva &gt;
	 * masa_decreciente). Si es aceptada, actualiza el snapshot de Orden,
	 * fija fechaInicioCarga la primera vez (sin sobreescribirla despues)
	 * y agrega una fila en DetalleCarga, todo con la misma fecha/hora.
	 * Misma proteccion de concurrencia (PESSIMISTIC_WRITE) que
	 * registrarTara/activar.
	 */
	public LecturaResultado registrarLectura(Integer orderNumber, BigDecimal masaAcumuladaKg, BigDecimal densidad,
			BigDecimal temperaturaC, BigDecimal caudalKgH)
			throws NotFoundException, InvalidStateException, BusinessException;

	/**
	 * Cierre explicito de carga, transicion 2-&gt;3 (TP15). Requiere que la
	 * orden exista, este en estado 2, ya tenga fechaActivacion y al menos
	 * una lectura aceptada (fechaUltimaLectura no nula) - las dos ultimas
	 * son precondiciones adicionales de decision del equipo, ver
	 * docs/contrato-f4-cierre.md. Un cierre repetido se rechaza por el
	 * mismo chequeo de estado (la orden ya quedo en 3). fechaFinCarga se
	 * fija igual a fechaUltimaLectura, no al instante de esta llamada; ese
	 * instante real se audita por separado como fechaHora del
	 * HistorialEstado. Misma proteccion de concurrencia
	 * (PESSIMISTIC_WRITE) que registrarTara/activar/registrarLectura: no
	 * bloquea nuevas lecturas por si sola, el cierre si cambia el estado
	 * de forma que registrarLectura las rechaza despues.
	 */
	public Orden cerrarCarga(Integer orderNumber, String actor)
			throws NotFoundException, InvalidStateException, BusinessException;

	/**
	 * Pesaje final (bruto), transicion 3-&gt;4 (TP16). Requiere que la
	 * orden exista y este en estado 3; un pesaje final repetido se
	 * rechaza por el mismo chequeo de estado (la orden ya quedo en 4).
	 * Guarda pesoBrutoKg y fechaPesajeFinal (instante real de esta
	 * llamada, no derivado de otra fecha), transiciona a 4 y audita la
	 * transicion en HistorialEstado (actor, misma fecha/hora). Devuelve
	 * la conciliacion calculada en la misma operacion (TP16/TP18), con el
	 * mismo calculo que consultarConciliacion. Misma proteccion de
	 * concurrencia (PESSIMISTIC_WRITE) que registrarTara/activar/
	 * registrarLectura/cerrarCarga.
	 */
	public Conciliacion registrarPesajeFinal(Integer orderNumber, BigDecimal pesoBrutoKg, String actor)
			throws NotFoundException, InvalidStateException, BusinessException;

	/**
	 * Consulta de la conciliacion (TP17), sin escrituras. Requiere que la
	 * orden exista y este en estado 4; se puede llamar repetidas veces,
	 * siempre devuelve el mismo calculo (TP18) a partir de los valores ya
	 * persistidos (tara, pesoBrutoKg, ultima masa acumulada/temperatura/
	 * densidad/caudal del snapshot). No usa bloqueo pesimista: es una
	 * lectura simple, no participa de ninguna transicion de estado.
	 */
	public Conciliacion consultarConciliacion(Integer orderNumber)
			throws NotFoundException, InvalidStateException, BusinessException;

	/**
	 * Lista las alarmas de una orden (TP28/TP29, F6), mas recientes al
	 * final. Requiere que la orden exista; no requiere ningun estado en
	 * particular (una orden ya finalizada conserva sus alarmas). Sin
	 * bloqueo: lectura simple.
	 */
	public List<Alarma> listarAlarmas(Integer orderNumber) throws NotFoundException, BusinessException;

	/**
	 * Acepta una alarma pendiente de una orden. Requiere que la orden
	 * exista; la alarma debe existir Y pertenecer a esa orden (si no,
	 * NotFoundException - 404, sin distinguir los dos casos). Una
	 * alarma ya aceptada se rechaza con InvalidStateException (409).
	 * actor viene del contexto de seguridad, nunca del body. Bloquea la
	 * fila de la orden (mismo PESSIMISTIC_WRITE que registrarLectura)
	 * para serializarse con un disparo concurrente de una alarma nueva
	 * sobre la misma orden.
	 */
	public Alarma aceptarAlarma(Integer orderNumber, Long idAlarma, String actor, String observacion)
			throws NotFoundException, InvalidStateException, BusinessException;

	/**
	 * Listado paginado de ordenes para monitoreo (TP31, F7), sin
	 * escrituras. estado (si no es null) debe estar en [1,4]; page debe
	 * ser &gt;=0; size debe estar en [1,100] (si es null, usa el default
	 * de 20); sort tiene el formato "campo,direccion" donde campo esta en
	 * una lista explicita admitida y direccion es "asc" u "desc" (si es
	 * null, usa "orderNumber,asc"). Cualquier valor fuera de estos
	 * rangos/listas se rechaza con InvalidQueryParamException (400). El
	 * orden de resultados siempre desempata por orderNumber ascendente
	 * cuando el campo de orden no es orderNumber, para que la paginacion
	 * sea estable entre llamadas. No expone claveActivacion ni las
	 * entidades completas de camion/chofer/cliente/producto.
	 *
	 * Historial (nuevo): estados (lista separada por comas, ej. "1,2,3")
	 * tiene prioridad sobre estado si se envia; buscar filtra por numero
	 * de orden/razon social de cliente/patente/nombre de producto (contiene,
	 * sin mayusculas/minusculas); finalizadaDesde/finalizadaHasta (yyyy-MM-dd)
	 * filtran por fechaPesajeFinal, inclusive en ambos extremos. Los
	 * cuatro son opcionales y se combinan con AND.
	 */
	public OrdenListadoResponse listarOrdenes(Integer estado, String estados, Integer page, Integer size, String sort,
			String buscar, String finalizadaDesde, String finalizadaHasta) throws InvalidQueryParamException;

	/**
	 * Detalle de una orden para la vista de circuito (recepcion, tara,
	 * activacion, carga, cierre, pesaje final): datos de camion/chofer/
	 * cliente/producto, progreso y snapshot de telemetria. Sin
	 * bloqueo: lectura simple. No incluye claveActivacion ni el
	 * historico de telemetria (ver obtenerHistorico).
	 */
	public OrdenDetalleResponse obtenerDetalle(Integer orderNumber) throws NotFoundException, BusinessException;

	/**
	 * Historico de telemetria persistido de una orden (solo lecturas
	 * aceptadas), mas antiguo primero. Sin bloqueo: lectura simple.
	 */
	public List<DetalleHistoricoResponse> obtenerHistorico(Integer orderNumber)
			throws NotFoundException, BusinessException;

	/**
	 * Historial real de transiciones de estado de una orden (TP21), ya
	 * auditado por HistorialEstado en cada cambio (creacion, tara,
	 * cierre, pesaje final) - no agrega ningun registro nuevo, solo lo
	 * expone. Mas antiguo primero. Sin bloqueo: lectura simple.
	 */
	public List<HistorialEstadoResponse> obtenerHistorialEstados(Integer orderNumber)
			throws NotFoundException, BusinessException;

	/**
	 * Conteos reales para las tarjetas de tareas del panel (ver
	 * ResumenTareasResponse). Una sola consulta de agregacion sobre toda
	 * la tabla, sin bloqueo.
	 */
	public ResumenTareasResponse obtenerResumenTareas() throws BusinessException;
}
