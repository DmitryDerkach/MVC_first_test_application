package dto;

import lombok.Builder;
import lombok.Value;

/* Описание (2026): тестовый пользователь, которого SessionServlet кладёт в сессию (урок про HttpSession). */
@Value
@Builder
public class UserDto {
	Long id;
	String mail;
}
