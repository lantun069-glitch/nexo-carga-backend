package ar.edu.iua.iw3.util;

import java.util.List;

import org.apache.commons.lang3.exception.ExceptionUtils;
import org.springframework.http.HttpStatus;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonInclude;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@NoArgsConstructor
@AllArgsConstructor
@Getter
@Setter
public class StandartResponse {

	private String message;

	/**
	 * Errores de validacion asociados a un campo concreto (tratamiento
	 * general de errores de formularios), ausente (null, no serializado)
	 * para cualquier error que no venga de Bean Validation - nunca una
	 * lista vacia como sustituto de "sin este detalle". Ver CampoError/
	 * CampoErrorMapper.
	 */
	@JsonInclude(JsonInclude.Include.NON_NULL)
	private List<CampoError> errores;

	@JsonIgnore
	private Throwable ex;

	@JsonIgnore
	private HttpStatus httpStatus;

	public int getCode() {
		return httpStatus.value(); 
	}
	
	@JsonIgnore
	private boolean devInfoEnabled; 
	
	public String getDevInfo() {
		if(devInfoEnabled) {
			if(ex!=null) {
				return ExceptionUtils.getStackTrace(ex);
			} else {
				return "No stack trace";
			}
		} else {
			return null;
		}
	}
	
	public String getMessage() {
		if(message!=null)
			return message;
		if (ex!=null)
			return ex.getMessage();
		return null;
	}
}
