import java.sql.Connection;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import java.util.LinkedHashMap;
import dao.FlightDao;
import dao.TicketDao;
import dao.UserDao;
import dto.FlightDto;
import dto.TicketDto;
import entity.Flight;
import entity.Gender;
import entity.Role;
import entity.Ticket;
import entity.User;
import service.FlightService;
import service.TicketService;
import util.ConnectionManager;

/* Описание (2026): консольная проверка слоёв без сервера: соединение с базой -> DAO -> сервис (DTO).
 * В 2021 это была "тетрадь": каждый шаг закомментирован, активен только последний (сохранение пользователя).
 * В 2026 каждый шаг - отдельный метод с прежним кодом; шаг выбирается аргументом:
 *   Runner                 все шаги по порядку
 *   Runner flightService   один шаг (connection, flightDao, flightService, ticketDao, ticketService, saveUser) */
public class Runner {
	public static void main(String[] args) {
		// 2026: шаги по порядку урока
		Map<String, Runnable> steps = new LinkedHashMap<>();
		steps.put("connection", Runner::connection);
		steps.put("flightDao", Runner::flightDao);
		steps.put("flightService", Runner::flightService);
		steps.put("ticketDao", Runner::ticketDao);
		steps.put("ticketService", Runner::ticketService);
		steps.put("saveUser", Runner::saveUser);
		if (args.length == 0) {
			steps.forEach((name, step) -> {
				System.out.println("== Runner " + name + " ==");
				step.run();
			});
			return;
		}
		Runnable step = steps.get(args[0]);
		if (step == null) {
			System.err.println("Unknown step: " + args[0] + " (expected one of " + steps.keySet() + ")");
			System.exit(1);
		}
		step.run();
	}

	static void connection() {
		// fix 2026: соединение не закрывалось - теперь try-with-resources
		try (Connection connection = ConnectionManager.get()) {
			System.out.println("Успех");
		} catch (java.sql.SQLException e) {
			throw new RuntimeException(e);
		}
	}

	static void flightDao() {
		// fix 2026: getInstanse -> getInstance (опечатка исправлена в FlightDao)
		FlightDao testDao = FlightDao.getInstance();
		List<Flight> list = testDao.findAll();
		for (Flight i: list) {
			System.out.println(i);
		}
	}

	static void flightService() {
		FlightService flightService = FlightService.getInstance();
		List<FlightDto> output = flightService.findAll();
		for (FlightDto i : output) {
			System.out.println(i);
		}
	}

	static void ticketDao() {
		TicketDao ticketDao = TicketDao.getInstance();
		List<Ticket> list = ticketDao.findAllByFlightId(4L);
		for (Ticket i : list) {
			System.out.println(i);
		}
	}

	static void ticketService() {
		TicketService ticketService = TicketService.getInstance();
		List<TicketDto> list = ticketService.findAllByFlightId(5L);
		for (TicketDto i : list) {
			System.out.println(i);
		}
	}

	static void saveUser() {
		UserDao test = UserDao.getInstance();
		User user = new User();
		String str = "1986-04-08";
		DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd");
		LocalDate dateTime = LocalDate.parse(str);
		user.setBirthday(dateTime);
		user.setEmail("@jdkfjk");
		user.setGender(Gender.valueOf("MALE"));
		user.setName("Dima");
		user.setPassword("2324345");
		user.setRole(Role.valueOf("ADMIN"));
		test.save(user);
		// 2026: показать, что получилось - в том числе id, который выдала база
		System.out.println(user);
	}
}
