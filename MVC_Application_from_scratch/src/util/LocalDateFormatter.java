package util;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.Optional;

import lombok.experimental.UtilityClass;

/* Описание (2026): разбор и проверка даты из формы: <input type="date"> присылает её как yyyy-MM-dd. */
@UtilityClass
public class LocalDateFormatter {
	private static final String PATTERN = "yyyy-MM-dd";
	private static final DateTimeFormatter FORMATTER = DateTimeFormatter.ofPattern(PATTERN);
	
	public LocalDate format(String date) {
		return LocalDate.parse(date, FORMATTER);
	}
	
	public boolean isValid(String date) {
		try {
			return Optional.ofNullable(date)
                    .map(LocalDateFormatter::format)    // i -> format(i)
                    .isPresent();
		} catch (DateTimeParseException e) {
			return false;
		} 
	}
}
