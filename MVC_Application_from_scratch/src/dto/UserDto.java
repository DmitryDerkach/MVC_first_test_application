package dto;

import java.time.LocalDate;

import entity.Gender;
import entity.Role;
import lombok.Builder;
import lombok.Value;

/* Описание (2026): тестовый пользователь, которого SessionServlet кладёт в сессию (урок про HttpSession). */
@Value
@Builder
public class UserDto {
	Integer id;
	String name;
	LocalDate birthday;
	String email;
	String image;
	Role role;
	Gender gender;
}
