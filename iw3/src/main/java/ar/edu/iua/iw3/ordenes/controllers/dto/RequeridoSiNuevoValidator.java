package ar.edu.iua.iw3.ordenes.controllers.dto;

import java.lang.reflect.Field;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

/**
 * Lee `id` y los campos listados en @RequeridoSiNuevo por reflexion
 * (los DTO anidados son clases simples sin interfaz comun). Si `id` no
 * es null, valido sin mirar nada mas. Si es null, cada campo listado
 * debe existir y no ser blanco - mismo criterio que @NotBlank/@NotNull,
 * reportado por campo para que el manejo de errores existente del
 * controlador (MethodArgumentNotValidException) siga funcionando igual.
 */
public class RequeridoSiNuevoValidator implements ConstraintValidator<RequeridoSiNuevo, Object> {

	private String[] campos;

	@Override
	public void initialize(RequeridoSiNuevo anotacion) {
		this.campos = anotacion.campos();
	}

	@Override
	public boolean isValid(Object dto, ConstraintValidatorContext context) {
		if (dto == null) {
			return true;
		}
		if (leerCampo(dto, "id") != null) {
			return true;
		}

		boolean valido = true;
		context.disableDefaultConstraintViolation();
		for (String campo : campos) {
			Object valor = leerCampo(dto, campo);
			boolean campoDeTexto = esCampoDeTexto(dto, campo);
			boolean vacio = valor == null || (campoDeTexto && ((String) valor).isBlank());
			if (vacio) {
				valido = false;
				// Mismo texto que antes producian @NotBlank (String) y
				// @NotNull (el resto) por campo, para no cambiar el
				// contrato de mensajes de error.
				String mensaje = campoDeTexto ? "must not be blank" : "must not be null";
				context.buildConstraintViolationWithTemplate(mensaje).addPropertyNode(campo).addConstraintViolation();
			}
		}
		return valido;
	}

	private Object leerCampo(Object dto, String nombre) {
		try {
			Field field = dto.getClass().getDeclaredField(nombre);
			field.setAccessible(true);
			return field.get(dto);
		} catch (ReflectiveOperationException e) {
			throw new IllegalStateException("Campo inexistente para validacion: " + nombre, e);
		}
	}

	private boolean esCampoDeTexto(Object dto, String nombre) {
		try {
			return dto.getClass().getDeclaredField(nombre).getType().equals(String.class);
		} catch (NoSuchFieldException e) {
			throw new IllegalStateException("Campo inexistente para validacion: " + nombre, e);
		}
	}
}
