package ar.edu.iua.iw3.ordenes.controllers.dto;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;

/**
 * Restriccion a nivel de clase para CamionDTO/ChoferDTO/ClienteDTO/
 * ProductoDTO (OrdenRecepcionRequest): si el objeto trae `id`
 * (reutilizacion por referencia), no exige ningun otro campo - alcanza
 * con enviar unicamente {"id": ...}. Si `id` esta ausente (alta o
 * sincronizacion por externalCode, contrato de siempre), exige los
 * campos listados en `campos`, igual que antes exigian sus propios
 * @NotBlank/@NotNull por campo.
 */
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
@Constraint(validatedBy = RequeridoSiNuevoValidator.class)
public @interface RequeridoSiNuevo {
	String[] campos();

	String message() default "must not be blank";

	Class<?>[] groups() default {};

	Class<? extends Payload>[] payload() default {};
}
