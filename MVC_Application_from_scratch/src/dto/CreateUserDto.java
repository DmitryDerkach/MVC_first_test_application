package dto;

import javax.servlet.http.Part;

import lombok.Builder;
import lombok.Value;

/* Описание (2026): данные формы регистрации "как пришли" - все поля строками, картинка - Part
 * (часть multipart-запроса). Lombok: @Value - неизменяемый класс с геттерами, @Builder - строитель,
 * которым RegistrationServlet собирает объект из req.getParameter(...) и req.getPart("image"). */
@Value
@Builder
public class CreateUserDto {
	String name;
	String birthday;
	Part image;
	String email;
	String password;
	String role;
	String gender;

	// 2026: выбран ли файл в форме. Если поле файла пустое, браузер всё равно присылает часть "image"
	// с пустым именем и нулевым размером; без поля в запросе getPart вернёт null
	public boolean hasImage() {
		return image != null && image.getSize() > 0
				&& image.getSubmittedFileName() != null && !image.getSubmittedFileName().isBlank();
	}
}
