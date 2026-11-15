package dao;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import entity.Ticket;
import util.ConnectionManager;

/* Описание (2026): DAO билетов - SQL к таблице ticket. Главный метод курса - findAllByFlightId: билеты
 * одного рейса для страницы /tickets?flightId=... Остальные методы интерфейса Dao дописаны в 2026. */
public class TicketDao implements Dao<Long, Ticket>{
	// fix 2026: опечатка INSTANSE -> INSTANCE
	private static final TicketDao INSTANCE = new TicketDao();

	// fix 2026: order by id - порядок билетов на странице больше не зависит от того, как строки лежат на диске
	public static final String FIND_ALL_BY_FLIGHT_ID = "select * from ticket "
			+ " where flight_id = ? order by id";
	// fix 2026: SQL для дописанных методов
	private static final String FIND_ALL = "select * from ticket order by id";
	private static final String FIND_BY_ID = "select * from ticket where id = ?";
	private static final String DELETE = "delete from ticket where id = ?";
	private static final String SAVE = "insert into ticket (passenger_num, passenger_name, flight_id, seat_num, cost) "
			+ "values (?, ?, ?, ?, ?)";
	private static final String UPDATE = "update ticket set passenger_num = ?, passenger_name = ?, flight_id = ?, "
			+ "seat_num = ?, cost = ? where id = ?";

	private TicketDao() {

	}

	// fix 2026: опечатка getInstanse -> getInstance
	public static TicketDao getInstance() {
		return INSTANCE;
	}

	public List<Ticket> findAllByFlightId(Long flightId) {
		try(Connection connection = ConnectionManager.get();
			PreparedStatement preparedStatement = connection.prepareStatement(FIND_ALL_BY_FLIGHT_ID)){
			preparedStatement.setObject(1, flightId);
			ResultSet resultSet = preparedStatement.executeQuery();
			List<Ticket> tickets = new ArrayList<>();
			while(resultSet.next()) {
				tickets.add(buildTicket(resultSet));
			}
			return tickets;
		} catch (SQLException e) {
			throw new RuntimeException(e);
		}
	}


	private Ticket buildTicket(ResultSet resultSet) throws SQLException {
		return new Ticket(
				resultSet.getObject("id", Long.class),
				resultSet.getObject("passenger_num", String.class),
				resultSet.getObject("passenger_name", String.class),
				resultSet.getObject("flight_id", Long.class),
				resultSet.getObject("seat_num", String.class),
				resultSet.getObject("cost", BigDecimal.class)
						 );
	}

	// fix 2026: дописано (заглушка возвращала null)
	@Override
	public List<Ticket> findAll() {
		try (Connection connection = ConnectionManager.get();
			 PreparedStatement preparedStatement = connection.prepareStatement(FIND_ALL)) {
			ResultSet resultSet = preparedStatement.executeQuery();
			List<Ticket> tickets = new ArrayList<>();
			while (resultSet.next()) {
				tickets.add(buildTicket(resultSet));
			}
			return tickets;
		} catch (SQLException e) {
			throw new RuntimeException(e);
		}
	}

	// fix 2026: заглушка возвращала null вместо Optional
	@Override
	public Optional<Ticket> findById(Long id) {
		try (Connection connection = ConnectionManager.get();
			 PreparedStatement preparedStatement = connection.prepareStatement(FIND_BY_ID)) {
			preparedStatement.setObject(1, id);
			ResultSet resultSet = preparedStatement.executeQuery();
			return resultSet.next() ? Optional.of(buildTicket(resultSet)) : Optional.empty();
		} catch (SQLException e) {
			throw new RuntimeException(e);
		}
	}

	// fix 2026: дописано (была заглушка, всегда false)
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
	public void update(Ticket entity) {
		try (Connection connection = ConnectionManager.get();
			 PreparedStatement preparedStatement = connection.prepareStatement(UPDATE)) {
			setParameters(preparedStatement, entity);
			preparedStatement.setObject(6, entity.getId());
			preparedStatement.executeUpdate();
		} catch (SQLException e) {
			throw new RuntimeException(e);
		}
	}

	// fix 2026: дописано (заглушка возвращала null); id из базы записывается в объект
	@Override
	public Ticket save(Ticket entity) {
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

	// 2026: общие параметры insert и update
	private void setParameters(PreparedStatement preparedStatement, Ticket ticket) throws SQLException {
		preparedStatement.setObject(1, ticket.getPassengerNum());
		preparedStatement.setObject(2, ticket.getPassengerName());
		preparedStatement.setObject(3, ticket.getFlightId());
		preparedStatement.setObject(4, ticket.getSeatNum());
		preparedStatement.setObject(5, ticket.getCost());
	}


}
