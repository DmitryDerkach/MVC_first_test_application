package validator;

import lombok.Value;

/* Описание (2026): одна ошибка проверки: код и сообщение. @Value(staticConstructor = "of") - неизменяемый класс
 * с фабричным методом Error.of(code, message). */
@Value(staticConstructor = "of")
public class Error {
	String code;
	String message;
}
