package exception;

import java.util.List;

import lombok.Getter;
import validator.Error;

/* Описание (2026): исключение со списком ошибок проверки. UserService бросает его, RegistrationServlet ловит
 * и показывает ошибки на форме. RuntimeException - его не нужно объявлять в throws. */
public class ValidationException extends RuntimeException {
	@Getter
	private final List<Error> errors;
	
	public ValidationException (List<Error> errors) {
		this.errors = errors;
	}
	
}
