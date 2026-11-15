package validator;

import java.util.ArrayList;
import java.util.List;

import lombok.Getter;

/* Описание (2026): результат проверки: список ошибок; пустой список - данные верны. */
public class ValidationResult {
	@Getter
	private final List<Error> errors = new ArrayList<>();
	
	public void add(Error error) {
		this.errors.add(error);
	}
	
	public boolean isValid() {
		return errors.isEmpty();
	}
}
