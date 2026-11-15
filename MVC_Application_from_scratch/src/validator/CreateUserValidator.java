package validator;

import java.util.Arrays;

import dto.CreateUserDto;
import entity.Gender;
import entity.Role;
import util.LocalDateFormatter;

/* Описание (2026): проверка формы регистрации до любых действий с базой. Все найденные ошибки
 * собираются в ValidationResult (а не первая попавшаяся), чтобы форма показала их все сразу.
 * Код ошибки (invalid.birthday) - для программы, сообщение (Birthday is invalid) - для человека. */
public class CreateUserValidator implements Validator<CreateUserDto>{

	private static CreateUserValidator INSTANCE = new CreateUserValidator();

	@Override
	public ValidationResult isValid(CreateUserDto object) {
		ValidationResult validationResult = new ValidationResult();
		// fix 2026: пустые имя, email и пароль проходили проверку и сохранялись в базу пустыми строками
		if (isBlank(object.getName())) {
			validationResult.add(Error.of("invalid.name", "Name is required"));
		}
		if (!LocalDateFormatter.isValid(object.getBirthday())) {
			validationResult.add(Error.of("invalid.birthday", "Birthday is invalid"));
		}
		if (isBlank(object.getEmail()) || !object.getEmail().contains("@")) {
			validationResult.add(Error.of("invalid.email", "Email is invalid"));
		}
		if (isBlank(object.getPassword())) {
			validationResult.add(Error.of("invalid.password", "Password is required"));
		}
		// fix 2026: длиннее колонки таблицы (varchar(124) / varchar(32)) - insert падал с ошибкой 500
		if (isLongerThan(object.getName(), 124) || isLongerThan(object.getEmail(), 124)
				|| isLongerThan(object.getPassword(), 32)) {
			validationResult.add(Error.of("invalid.length", "Name and email must be at most 124 characters, password at most 32"));
		}
		// fix 2026: Gender.valueOf никогда не возвращает null - для неизвестного значения (gender=OTHER) он бросает
		// IllegalArgumentException, и вместо сообщения на форме был ответ 500. Роль не проверялась совсем
		// (role=ROOT -> 500 в маппере)
		if (!isEnumValue(Gender.values(), object.getGender())) {
			validationResult.add(Error.of("invalid.gender", "Gender is invalid"));
		}
		if (!isEnumValue(Role.values(), object.getRole())) {
			validationResult.add(Error.of("invalid.role", "Role is invalid"));
		}
		// fix 2026: принимался любой файл; теперь только картинки (по Content-Type, который прислал браузер)
		if (object.hasImage() && (object.getImage().getContentType() == null
				|| !object.getImage().getContentType().startsWith("image/"))) {
			validationResult.add(Error.of("invalid.image", "Image must be a picture"));
		}
		return validationResult;
	}

	private static boolean isBlank(String value) {
		return value == null || value.isBlank();
	}

	private static boolean isLongerThan(String value, int max) {
		return value != null && value.length() > max;
	}

	private static boolean isEnumValue(Enum<?>[] values, String value) {
		return value != null && Arrays.stream(values).anyMatch(constant -> constant.name().equals(value));
	}

	public static CreateUserValidator getInstance() {
		return INSTANCE;
	}

}
