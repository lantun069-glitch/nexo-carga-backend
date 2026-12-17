package ar.edu.iua.iw3.ordenes.business.exception;

import lombok.Builder;
import lombok.NoArgsConstructor;

/**
 * La entidad existe pero no se puede eliminar porque otra entidad la
 * referencia (p. ej. un camion o chofer con ordenes asociadas).
 * Especifica del dominio de ordenes, mismo criterio que InvalidStateException:
 * no se modifica la taxonomia heredada de business/execption para este
 * caso nuevo. Se mapea a 409 en el controller.
 */
@NoArgsConstructor
public class AssociatedEntityException extends Exception {

	private static final long serialVersionUID = 1L;

	@Builder
	public AssociatedEntityException(String message, Throwable ex) {
		super(message, ex);
	}

	@Builder
	public AssociatedEntityException(String message) {
		super(message);
	}
}
