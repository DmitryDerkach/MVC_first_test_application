package validator;

/* Описание (2026): общий контракт валидатора: проверить объект и вернуть все найденные ошибки. */
public interface Validator<T> {
	ValidationResult isValid(T object);
}
