package mapper;

import java.util.UUID;

import dto.CreateUserDto;
import entity.Gender;
import entity.Role;
import entity.User;
import util.LocalDateFormatter;

/* Описание (2026): маппер - переводит данные формы (CreateUserDto: всё строками, картинка - Part)
 * в сущность User (LocalDate, enum Role и Gender, путь к картинке). Вызывается после валидатора,
 * поэтому valueOf и разбор даты здесь уже не падают. */
public class CreateUserMapper implements Mapper<CreateUserDto, User> {
	private static String IMAGE_FOLDER = "users/";
	private static final CreateUserMapper INSTANCE = new CreateUserMapper();

	@Override
	public User mapFrom(CreateUserDto object) {
		return User.builder()
				.name(object.getName())
				// fix 2026: см. imagePath - было IMAGE_FOLDER + getSubmittedFileName() как есть
				.image(imagePath(object))
				.birthday(LocalDateFormatter.format(object.getBirthday()))
				.email(object.getEmail())
				.password(object.getPassword())
				.gender(Gender.valueOf(object.getGender()))
				.role(Role.valueOf(object.getRole()))
				.build();
	}

	// fix 2026: имя файла приходит от браузера и может быть любым: "../../webapps/x.jsp" выводил запись за
	// пределы папки картинок, а одинаковые имена (photo.jpg) у двух пользователей затирали чужую картинку.
	// Теперь от имени остаётся только последняя часть (без папок, в т.ч. "C:\...\" от старых браузеров),
	// а перед ней - короткий случайный префикс. Без картинки - null
	private String imagePath(CreateUserDto object) {
		if (!object.hasImage()) {
			return null;
		}
		String fileName = object.getImage().getSubmittedFileName();
		fileName = fileName.substring(Math.max(fileName.lastIndexOf('/'), fileName.lastIndexOf('\\')) + 1);
		return IMAGE_FOLDER + UUID.randomUUID().toString().substring(0, 8) + "-" + fileName;
	}

	public static CreateUserMapper getInstance() {
		return INSTANCE;
	}

}
