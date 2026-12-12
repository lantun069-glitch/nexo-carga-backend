package ar.edu.iua.iw3.util;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Un error de validacion asociado a un campo concreto del body de la
 * solicitud (TP02-TP29, tratamiento general de errores de formularios).
 * `campo` es el nombre real del campo (el mismo que usa el JSON de
 * entrada, con notacion punto para objetos anidados, ej.
 * "camion.patente") - nunca un nombre sintetico de Bean Validation.
 * `etiqueta` es el nombre visible en español para mostrar junto al
 * campo en la interfaz (ej. "Patente del camión"). `mensaje` ya viene
 * listo para mostrarse tal cual, en español, sin nombres tecnicos ni
 * texto en ingles. Ver CampoErrorMapper, que construye estas instancias
 * a partir del BindingResult real de Bean Validation (nunca reconoce
 * frases en ingles: usa el codigo de la restriccion y sus atributos).
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class CampoError {
	private String campo;
	private String etiqueta;
	private String mensaje;
}
