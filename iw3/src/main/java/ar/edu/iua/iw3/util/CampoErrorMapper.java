package ar.edu.iua.iw3.util;

import java.util.List;
import java.util.Map;

import org.springframework.validation.BindingResult;
import org.springframework.validation.FieldError;

import jakarta.validation.ConstraintViolation;

/**
 * Traduce los errores de Bean Validation (MethodArgumentNotValidException)
 * de cualquier controlador a una lista de CampoError en español,
 * reutilizable por todos los controladores de la API (tratamiento
 * general de errores de formularios - ver cada *RestController,
 * handleValidacion). Nunca reconoce frases del mensaje en ingles:
 * usa fe.getCode() (el nombre de la restriccion, ej. "NotNull",
 * "Digits", "Size" - estable, no depende del idioma) y los atributos
 * reales de la restriccion (min/max/integer/fraction/value), obtenidos
 * via FieldError.unwrap(ConstraintViolation.class) - nunca parseando
 * el texto del mensaje por defecto de Hibernate Validator.
 *
 * Los campos no mapeados explicitamente en ETIQUETAS se convierten de
 * camelCase a palabras separadas (respuesta segura ante un campo
 * nuevo que todavia no se agrego al mapa, en vez de mostrar el nombre
 * tecnico tal cual).
 */
public final class CampoErrorMapper {

	private CampoErrorMapper() {
	}

	/**
	 * Nombre real de campo (con notacion punto para objetos anidados) a
	 * etiqueta visible en español. Cubre los DTO de entrada validados de
	 * toda la API (OrdenRecepcionRequest anidados, TaraRequest,
	 * ActivacionRequest, LecturaRequest, PesajeFinalRequest,
	 * AceptacionAlarmaRequest, ConfiguracionAlarmaRequest,
	 * CamionAltaRequest, ChoferAltaRequest). Las claves sin punto sirven
	 * tanto para esos DTO de alta independiente como de fallback.
	 */
	private static final Map<String, String> ETIQUETAS = Map.ofEntries(
			Map.entry("orderNumber", "Número de orden"),
			Map.entry("fechaCargaPrevista", "Fecha de carga prevista"),
			Map.entry("presetKg", "Preset (kg)"),
			Map.entry("detalleIntervaloSegundos", "Intervalo de almacenamiento (segundos)"),
			Map.entry("camion.externalCode", "Código externo del camión"),
			Map.entry("camion.patente", "Patente del camión"),
			Map.entry("camion.descripcion", "Descripción del camión"),
			Map.entry("camion.capacidadKg", "Capacidad del camión (kg)"),
			Map.entry("chofer.externalCode", "Código externo del chofer"),
			Map.entry("chofer.nombre", "Nombre del chofer"),
			Map.entry("chofer.apellido", "Apellido del chofer"),
			Map.entry("chofer.documento", "Documento del chofer"),
			Map.entry("cliente.externalCode", "Código externo del cliente"),
			Map.entry("cliente.razonSocial", "Razón social del cliente"),
			Map.entry("cliente.contacto", "Contacto del cliente"),
			Map.entry("producto.externalCode", "Código externo del producto"),
			Map.entry("producto.nombre", "Nombre del producto"),
			Map.entry("producto.descripcion", "Descripción del producto"),
			Map.entry("taraKg", "Tara (kg)"),
			Map.entry("clave", "Clave de activación"),
			Map.entry("masaAcumuladaKg", "Masa acumulada (kg)"),
			Map.entry("densidad", "Densidad"),
			Map.entry("temperaturaC", "Temperatura (°C)"),
			Map.entry("caudalKgH", "Caudal (kg/h)"),
			Map.entry("pesoBrutoKg", "Peso bruto (kg)"),
			Map.entry("observacion", "Observación"),
			Map.entry("umbralTemperaturaC", "Umbral de temperatura (°C)"),
			Map.entry("destinatarios", "Destinatarios"),
			Map.entry("externalCode", "Código externo"),
			Map.entry("patente", "Patente"),
			Map.entry("descripcion", "Descripción"),
			Map.entry("capacidadKg", "Capacidad (kg)"),
			Map.entry("nombre", "Nombre"),
			Map.entry("apellido", "Apellido"),
			Map.entry("documento", "Documento"));

	/**
	 * Campos sinteticos de Bean Validation (de una restriccion a nivel de
	 * propiedad booleana, ej. isDestinatariosValido()) que no coinciden
	 * con ningun campo real del JSON - se normalizan al campo real para
	 * que el frontend pueda asociar el error al control correcto.
	 */
	private static final Map<String, String> NORMALIZAR_CAMPO = Map.of("destinatariosValido", "destinatarios");

	public static List<CampoError> desdeBindingResult(BindingResult bindingResult) {
		return bindingResult.getFieldErrors().stream().map(CampoErrorMapper::aCampoError).toList();
	}

	private static CampoError aCampoError(FieldError fe) {
		String campo = NORMALIZAR_CAMPO.getOrDefault(fe.getField(), fe.getField());
		String etiqueta = ETIQUETAS.getOrDefault(campo, etiquetaDeReserva(campo));
		return new CampoError(campo, etiqueta, construirMensaje(etiqueta, fe));
	}

	private static String construirMensaje(String etiqueta, FieldError fe) {
		String codigo = fe.getCode();
		if (codigo == null) {
			return fe.getDefaultMessage();
		}
		Map<String, Object> atributos = atributosDeRestriccion(fe);
		switch (codigo) {
			case "NotNull":
			case "NotBlank":
			case "NotEmpty":
			case "RequeridoSiNuevo":
				return etiqueta + " es un dato obligatorio.";
			case "Positive":
				return etiqueta + " debe ser mayor que 0.";
			case "PositiveOrZero":
				return etiqueta + " no puede ser negativo.";
			case "Digits": {
				Object enteros = atributos.get("integer");
				Object decimales = atributos.get("fraction");
				return etiqueta + " admite como máximo " + enteros + " dígitos enteros y " + decimales
						+ " decimales.";
			}
			case "Size": {
				Object min = atributos.get("min");
				Object max = atributos.get("max");
				if (min instanceof Number n && n.intValue() > 0) {
					return etiqueta + " debe tener entre " + min + " y " + max + " caracteres.";
				}
				return etiqueta + " admite como máximo " + max + " caracteres.";
			}
			case "Min":
				return etiqueta + " debe ser mayor o igual a " + atributos.get("value") + ".";
			case "Max":
				return etiqueta + " debe ser menor o igual a " + atributos.get("value") + ".";
			case "Email":
				return etiqueta + " debe ser una dirección de correo válida.";
			default:
				// Restriccion con mensaje propio ya en español explicito en
				// la propia anotacion (ej. @AssertTrue de
				// ConfiguracionAlarmaRequest.isDestinatariosValido): se usa
				// tal cual, nunca se le antepone la etiqueta para no leerse
				// dos veces el mismo campo en la misma frase.
				return fe.getDefaultMessage();
		}
	}

	@SuppressWarnings("unchecked")
	private static Map<String, Object> atributosDeRestriccion(FieldError fe) {
		try {
			ConstraintViolation<?> violacion = fe.unwrap(ConstraintViolation.class);
			return (Map<String, Object>) violacion.getConstraintDescriptor().getAttributes();
		} catch (IllegalArgumentException e) {
			// La restriccion no es de Bean Validation (no deberia pasar
			// para MethodArgumentNotValidException, pero no se asume): sin
			// atributos, los casos Digits/Size/Min/Max mostrarian "null" -
			// se degrada al mensaje por defecto en vez de arriesgar eso.
			return Map.of();
		}
	}

	/** Nunca un nombre tecnico sin espacios: ultimo recurso para un campo que todavia no se agrego a ETIQUETAS. */
	private static String etiquetaDeReserva(String campo) {
		String hoja = campo.contains(".") ? campo.substring(campo.lastIndexOf('.') + 1) : campo;
		StringBuilder sb = new StringBuilder();
		for (int i = 0; i < hoja.length(); i++) {
			char c = hoja.charAt(i);
			if (Character.isUpperCase(c) && i > 0) {
				sb.append(' ');
			}
			sb.append(Character.toLowerCase(c));
		}
		String resultado = sb.toString();
		return Character.toUpperCase(resultado.charAt(0)) + resultado.substring(1);
	}
}
