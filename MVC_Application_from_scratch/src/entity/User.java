package entity;

import java.time.LocalDate;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/* Описание (2026): сущность - одна строка таблицы users. Весь код класса пишет Lombok: @Data - геттеры, сеттеры,
 * equals/hashCode, toString; @Builder - User.builder()...build(); два конструктора. */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class User {
	private Integer id;
	private String name;
	private String image;
	private LocalDate birthday;
	private String email;
	private String password;
	private Role role;
	private Gender gender;
}
