package dto;

import java.time.LocalDate;

import entity.Gender;
import entity.Role;
import lombok.Builder;
import lombok.Value;

/* Описание (2026): пользователь для показа на странице /users (добавлено в 2026). В отличие от сущности User
 * здесь нет пароля: DTO содержит только то, что нужно представлению (JSP). @Value делает класс неизменяемым
 * (private final поля, геттеры, equals/hashCode/toString), @Builder - строитель ReadUserDto.builder()... */
@Value
@Builder
public class ReadUserDto {
	Integer id;
	String name;
	LocalDate birthday;
	String email;
	String image;
	Role role;
	Gender gender;
}
