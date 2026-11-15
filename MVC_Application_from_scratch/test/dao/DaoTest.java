package dao;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import dto.FlightDto;
import entity.Flight;
import entity.FlightStatus;
import entity.Gender;
import entity.Role;
import entity.Ticket;
import entity.User;
import service.FlightService;
import service.TicketService;

/* Описание (2026): тесты слоя DAO и сервисов на живой базе flight_repository (PostgreSQL в Docker на порту 5434,
 * ./run.sh test сбрасывает её перед запуском). Каждый тест, который что-то создаёт, создаёт свои строки
 * и удаляет их, поэтому исходные данные (9 рейсов, 55 билетов, 2 пользователя) остаются как были. */
@Timeout(value = 30, threadMode = Timeout.ThreadMode.SEPARATE_THREAD)
class DaoTest {

	private final FlightDao flightDao = FlightDao.getInstance();
	private final TicketDao ticketDao = TicketDao.getInstance();
	private final UserDao userDao = UserDao.getInstance();

	@Test
	void findAllReadsEveryFlightInIdOrderIncludingScheduled() {
		// an update writes a new version of the row at the end of the table: without "order by"
		// PostgreSQL would now return flight 1 last
		flightDao.update(flightDao.findById(1L).orElseThrow());
		List<Flight> flights = flightDao.findAll();
		assertEquals(9, flights.size());
		assertEquals(List.of(1L, 2L, 3L, 4L, 5L, 6L, 7L, 8L, 9L),
				flights.stream().map(Flight::getId).collect(Collectors.toList()));
		// the status in the data is SCHEDULED; the 2021 enum said SHEDULED and valueOf failed
		assertEquals(FlightStatus.SCHEDULED, flights.get(6).getStatus());
		assertEquals("MSK", flights.get(6).getArrivalAirportCode());
	}

	@Test
	void flightServiceBuildsDescriptions() {
		List<FlightDto> flights = FlightService.getInstance().findAll();
		assertEquals(new FlightDto(7L, " MNK - MSK - SCHEDULED "), flights.get(6));
	}

	@Test
	void flightDaoFindByIdUpdateSaveDelete() {
		assertEquals("MN3002", flightDao.findById(1L).orElseThrow().getFlightNum());
		assertEquals(Optional.empty(), flightDao.findById(-1L));

		Flight flight = new Flight(null, "TEST01", LocalDateTime.of(2026, 11, 15, 10, 0), "MNK",
				LocalDateTime.of(2026, 11, 15, 12, 30), "LDN", 1, FlightStatus.SCHEDULED);
		Flight saved = flightDao.save(flight);
		assertNotNull(saved.getId());
		try {
			Flight read = flightDao.findById(saved.getId()).orElseThrow();
			assertEquals(LocalDateTime.of(2026, 11, 15, 12, 30), read.getArrivalDate());

			read.setStatus(FlightStatus.CANCELLED);
			read.setArrivalAirportCode("BSL");
			flightDao.update(read);
			Flight updated = flightDao.findById(saved.getId()).orElseThrow();
			assertEquals(FlightStatus.CANCELLED, updated.getStatus());
			assertEquals("BSL", updated.getArrivalAirportCode());
		} finally {
			assertTrue(flightDao.delete(saved.getId()));
		}
		assertFalse(flightDao.delete(saved.getId()), "the second delete finds nothing");
		assertEquals(Optional.empty(), flightDao.findById(saved.getId()));
	}

	@Test
	void flightWithTicketsCannotBeDeleted() {
		// ticket.flight_id references flight.id: the database refuses, the DAO wraps the SQLException
		assertThrows(RuntimeException.class, () -> flightDao.delete(1L));
		assertTrue(flightDao.findById(1L).isPresent());
	}

	@Test
	void ticketsOfOneFlightInIdOrder() {
		ticketDao.update(ticketDao.findById(1L).orElseThrow()); // moves the row to the end of the table
		List<Ticket> tickets = ticketDao.findAllByFlightId(1L);
		assertEquals(6, tickets.size());
		assertEquals(List.of("A1", "B1", "B2", "C2", "D1", "A2"),
				tickets.stream().map(Ticket::getSeatNum).collect(Collectors.toList()));
		assertEquals(4, TicketService.getInstance().findAllByFlightId(5L).size());
		assertEquals(List.of(), ticketDao.findAllByFlightId(999L));
	}

	@Test
	void ticketDaoFindAllFindByIdUpdateSaveDelete() {
		assertEquals(55, ticketDao.findAll().size());
		assertEquals("Иван Иванов", ticketDao.findById(1L).orElseThrow().getPassengerName());

		Ticket ticket = ticketDao.save(new Ticket(null, "TEST01", "Тест Тестов", 9L, "D2", new BigDecimal("10.50")));
		try {
			assertEquals(new BigDecimal("10.50"), ticketDao.findById(ticket.getId()).orElseThrow().getCost());
			ticket.setCost(new BigDecimal("99.99"));
			ticket.setSeatNum("C1");
			ticketDao.update(ticket);
			Ticket read = ticketDao.findById(ticket.getId()).orElseThrow();
			assertEquals(new BigDecimal("99.99"), read.getCost());
			assertEquals("C1", read.getSeatNum());
		} finally {
			assertTrue(ticketDao.delete(ticket.getId()));
		}
		assertEquals(Optional.empty(), ticketDao.findById(ticket.getId()));
	}

	@Test
	void userDaoSaveFindUpdateDelete() {
		assertEquals("Анна Смирнова", userDao.findById(1).orElseThrow().getName());
		assertEquals(2, userDao.findByEmail("oleg@example.com").orElseThrow().getId());
		assertEquals(Optional.empty(), userDao.findByEmail("nobody@example.com"));

		String email = "dao-" + UUID.randomUUID() + "@example.com";
		User user = User.builder().name("Тест").birthday(LocalDate.of(2001, 2, 3)).email(email)
				.password("p").role(Role.USER).gender(Gender.FEMALE).build();
		userDao.save(user);
		assertNotNull(user.getId());
		try {
			assertTrue(userDao.findAll().stream().anyMatch(u -> u.getId().equals(user.getId())));
			User read = userDao.findById(user.getId()).orElseThrow();
			assertEquals(user, read);
			read.setRole(Role.ADMIN);
			read.setImage("users/x.png");
			userDao.update(read);
			assertEquals(read, userDao.findByEmail(email).orElseThrow());
		} finally {
			assertTrue(userDao.delete(user.getId()));
		}
		assertEquals(Optional.empty(), userDao.findById(user.getId()));
	}
}
