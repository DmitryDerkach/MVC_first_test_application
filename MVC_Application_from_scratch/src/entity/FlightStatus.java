package entity;

/* Описание (2026): статус рейса - значение колонки flight.status. FlightDao превращает строку из базы
 * в константу через FlightStatus.valueOf(...), поэтому имена констант должны совпадать с данными. */
public enum FlightStatus {
	ARRIVED,
	DEPARTED,
	CANCELLED,
	// fix 2026: опечатка SHEDULED -> SCHEDULED. В базе (исправленной в репозитории JDBC) статус SCHEDULED,
	// и valueOf("SCHEDULED") падал с IllegalArgumentException - /flights и /content отвечали 500
	SCHEDULED
}
