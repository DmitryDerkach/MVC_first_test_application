package dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import entity.Flight;
import entity.FlightStatus;
import util.ConnectionManager;

/* Описание (2026): DAO (Data Access Object) рейсов - единственное место, где живёт SQL к таблице flight.
 * Каждый метод берёт новое соединение у ConnectionManager, выполняет PreparedStatement и превращает строки
 * ResultSet в объекты Flight (buildFlight). Синглтон: один объект на всё приложение (getInstance()).
 * Сервисы и сервлеты не знают про SQL - они работают с Flight и FlightDto. */
public class FlightDao implements Dao<Long, Flight> {

	// fix 2026: опечатка INSTANSE -> INSTANCE
	private static final FlightDao INSTANCE = new FlightDao();
	// fix 2026: без order by PostgreSQL возвращает строки в порядке хранения на диске, и после
	// обновления рейса список на /flights перемешивался - теперь всегда по id
	private static final String FIND_ALL = "select * from flight order by id";
	// fix 2026: SQL для дописанных методов (в 2021 здесь были заглушки "TODO Auto-generated method stub")
	private static final String FIND_BY_ID = "select * from flight where id = ?";
	private static final String DELETE = "delete from flight where id = ?";
	private static final String SAVE = "insert into flight (flight_num, departure_date, departure_airport_code, "
			+ "arrival_date, arrival_airport_code, aircraft_id, status) values (?, ?, ?, ?, ?, ?, ?)";
	private static final String UPDATE = "update flight set flight_num = ?, departure_date = ?, "
			+ "departure_airport_code = ?, arrival_date = ?, arrival_airport_code = ?, aircraft_id = ?, status = ? "
			+ "where id = ?";

	private FlightDao() {

	}

	@Override
	public List<Flight> findAll() {
		try(Connection connection = ConnectionManager.get();
			PreparedStatement preparedStatement = connection.prepareStatement(FIND_ALL)) {
			ResultSet resultSet = preparedStatement.executeQuery();
			// fix 2026: new ArrayList() без <> - "сырой" тип, компилятор предупреждал (unchecked)
			List<Flight> flights = new ArrayList<>();
			while (resultSet.next()) {
				flights.add(buildFlight(resultSet));
			}
			return flights;
		} catch (SQLException e) {
			throw new RuntimeException(e);
		}
	}

	private Flight buildFlight(ResultSet resultSet) throws SQLException {
		return new Flight(
				resultSet.getObject("id", Long.class),
				resultSet.getObject("flight_num", String.class),
				resultSet.getObject("departure_date", Timestamp.class).toLocalDateTime(),
				resultSet.getObject("departure_airport_code", String.class),
				resultSet.getObject("arrival_date", Timestamp.class).toLocalDateTime(),
				resultSet.getObject("arrival_airport_code", String.class),
				resultSet.getObject("aircraft_id", Integer.class),
				FlightStatus.valueOf(resultSet.getObject("status", String.class))
				);
	}



	// fix 2026: опечатка getInstanse -> getInstance (как у TicketService и UserDao)
	public static FlightDao getInstance() {
		return INSTANCE;
	}

	// fix 2026: заглушка возвращала null вместо Optional - любой вызов падал бы с NullPointerException
	@Override
	public Optional<Flight> findById(Long id) {
		try (Connection connection = ConnectionManager.get();
			 PreparedStatement preparedStatement = connection.prepareStatement(FIND_BY_ID)) {
			preparedStatement.setObject(1, id);
			ResultSet resultSet = preparedStatement.executeQuery();
			return resultSet.next() ? Optional.of(buildFlight(resultSet)) : Optional.empty();
		} catch (SQLException e) {
			throw new RuntimeException(e);
		}
	}

	// fix 2026: дописано (была заглушка, всегда false). Рейс с билетами удалить нельзя: ticket.flight_id
	// ссылается на flight.id, PostgreSQL отклонит delete (нарушение внешнего ключа)
	@Override
	public boolean delete(Long id) {
		try (Connection connection = ConnectionManager.get();
			 PreparedStatement preparedStatement = connection.prepareStatement(DELETE)) {
			preparedStatement.setObject(1, id);
			return preparedStatement.executeUpdate() > 0;
		} catch (SQLException e) {
			throw new RuntimeException(e);
		}
	}

	// fix 2026: дописано (была пустая заглушка)
	@Override
	public void update(Flight entity) {
		try (Connection connection = ConnectionManager.get();
			 PreparedStatement preparedStatement = connection.prepareStatement(UPDATE)) {
			setParameters(preparedStatement, entity);
			preparedStatement.setObject(8, entity.getId());
			preparedStatement.executeUpdate();
		} catch (SQLException e) {
			throw new RuntimeException(e);
		}
	}

	// fix 2026: дописано (заглушка возвращала null). id, который выдала база (bigserial), записывается в объект
	@Override
	public Flight save(Flight entity) {
		try (Connection connection = ConnectionManager.get();
			 PreparedStatement preparedStatement = connection.prepareStatement(SAVE, Statement.RETURN_GENERATED_KEYS)) {
			setParameters(preparedStatement, entity);
			preparedStatement.executeUpdate();
			ResultSet generatedKeys = preparedStatement.getGeneratedKeys();
			generatedKeys.next();
			entity.setId(generatedKeys.getObject("id", Long.class));
			return entity;
		} catch (SQLException e) {
			throw new RuntimeException(e);
		}
	}

	// 2026: общие параметры insert и update (в том же порядке, что колонки в SAVE и UPDATE)
	private void setParameters(PreparedStatement preparedStatement, Flight flight) throws SQLException {
		preparedStatement.setObject(1, flight.getFlightNum());
		preparedStatement.setObject(2, Timestamp.valueOf(flight.getDepartureDate()));
		preparedStatement.setObject(3, flight.getDepartureAirportCode());
		preparedStatement.setObject(4, Timestamp.valueOf(flight.getArrivalDate()));
		preparedStatement.setObject(5, flight.getArrivalAirportCode());
		preparedStatement.setObject(6, flight.getAircraftId());
		preparedStatement.setObject(7, flight.getStatus().name());
	}

}
