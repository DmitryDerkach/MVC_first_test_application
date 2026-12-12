package dao;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import entity.Gender;
import entity.Role;
import entity.User;
import lombok.SneakyThrows;
import util.ConnectionManager;

/* Описание (2026): DAO пользователей - SQL к таблице users. В курсе был только save(): регистрация
 * сохраняет пользователя и узнаёт его id через RETURN_GENERATED_KEYS. @SneakyThrows (Lombok) позволяет
 * не писать try/catch для SQLException: компилятор считает его непроверяемым. Остальные методы дописаны в 2026. */
public class UserDao implements Dao<Integer, User> {

	// fix 2026: опечатка INSTANSE -> INSTANCE
	private static final UserDao INSTANCE = new UserDao();

	private static final String SAVE_SQL = "insert into users ("
			+ "name, birthday, email, password, role, gender, image) values ("
			+ "?, ?, ?, ?, ?, ?, ?)";
	// fix 2026: SQL для дописанных методов
	private static final String FIND_ALL_SQL = "select * from users order by id";
	private static final String FIND_BY_ID_SQL = "select * from users where id = ?";
	private static final String FIND_BY_EMAIL_SQL = "select * from users where email = ?";
	private static final String DELETE_SQL = "delete from users where id = ?";
	private static final String UPDATE_SQL = "update users set name = ?, birthday = ?, email = ?, password = ?, "
			+ "role = ?, gender = ?, image = ? where id = ?";

	// stage "login" (2021-11-17): the query of the login form
	private static final String FIND_BY_EMAIL_AND_PASSWORD_SQL = "select * from users where email = ? and password = ?";

	@SneakyThrows
	public Optional<User> findByEmailAndPassword(String email, String password) {
		try (var connection = ConnectionManager.get();
				var preparedStatement = connection.prepareStatement(FIND_BY_EMAIL_AND_PASSWORD_SQL)) {
			preparedStatement.setObject(1, email);
			preparedStatement.setObject(2, password);
			var resultSet = preparedStatement.executeQuery();
			User user = null;
			if (resultSet.next()) {
				user = buildUser(resultSet);
			}
			return Optional.ofNullable(user);
		}
	}

	// fix 2026: дописано (заглушка возвращала null). Нужен странице /users
	@Override
	@SneakyThrows
	public List<User> findAll() {
		try (Connection connection = ConnectionManager.get();
			 PreparedStatement preparedStatement = connection.prepareStatement(FIND_ALL_SQL)) {
			ResultSet resultSet = preparedStatement.executeQuery();
			List<User> users = new ArrayList<>();
			while (resultSet.next()) {
				users.add(buildUser(resultSet));
			}
			return users;
		}
	}

	// fix 2026: заглушка возвращала null вместо Optional
	@Override
	@SneakyThrows
	public Optional<User> findById(Integer id) {
		try (Connection connection = ConnectionManager.get();
			 PreparedStatement preparedStatement = connection.prepareStatement(FIND_BY_ID_SQL)) {
			preparedStatement.setObject(1, id);
			ResultSet resultSet = preparedStatement.executeQuery();
			return resultSet.next() ? Optional.of(buildUser(resultSet)) : Optional.empty();
		}
	}

	// 2026: поиск по email - регистрация проверяет, что такого пользователя ещё нет
	// (колонка email уникальна, и повторный insert падал с ошибкой 500)
	@SneakyThrows
	public Optional<User> findByEmail(String email) {
		try (Connection connection = ConnectionManager.get();
			 PreparedStatement preparedStatement = connection.prepareStatement(FIND_BY_EMAIL_SQL)) {
			preparedStatement.setObject(1, email);
			ResultSet resultSet = preparedStatement.executeQuery();
			return resultSet.next() ? Optional.of(buildUser(resultSet)) : Optional.empty();
		}
	}

	// fix 2026: дописано (была заглушка, всегда false)
	@Override
	@SneakyThrows
	public boolean delete(Integer id) {
		try (Connection connection = ConnectionManager.get();
			 PreparedStatement preparedStatement = connection.prepareStatement(DELETE_SQL)) {
			preparedStatement.setObject(1, id);
			return preparedStatement.executeUpdate() > 0;
		}
	}

	// fix 2026: дописано (была пустая заглушка)
	@Override
	@SneakyThrows
	public void update(User entity) {
		try (Connection connection = ConnectionManager.get();
			 PreparedStatement preparedStatement = connection.prepareStatement(UPDATE_SQL)) {
			setParameters(preparedStatement, entity);
			preparedStatement.setObject(8, entity.getId());
			preparedStatement.executeUpdate();
		}
	}

	@Override
	@SneakyThrows
	public User save(User entity) {
		try(Connection connection = ConnectionManager.get();
			PreparedStatement preparedStatement = connection.prepareStatement(SAVE_SQL, Statement.RETURN_GENERATED_KEYS)) {
			// 2026: семь setObject, что были здесь, вынесены в setParameters - их же использует update()
			setParameters(preparedStatement, entity);

			preparedStatement.executeUpdate();
			ResultSet generatedKeys = preparedStatement.getGeneratedKeys();
			generatedKeys.next();
			entity.setId(generatedKeys.getObject("id", Integer.class));
			return entity;
		}
	}

	private void setParameters(PreparedStatement preparedStatement, User entity) throws java.sql.SQLException {
		preparedStatement.setObject(1, entity.getName());
		preparedStatement.setObject(2, entity.getBirthday());
		preparedStatement.setObject(3, entity.getEmail());
		preparedStatement.setObject(4, entity.getPassword());
		preparedStatement.setObject(5, entity.getRole().toString());
		preparedStatement.setObject(6, entity.getGender().toString());
		preparedStatement.setObject(7, entity.getImage());
	}

	// 2026: строка таблицы users -> User (для дописанных методов поиска)
	private User buildUser(ResultSet resultSet) throws java.sql.SQLException {
		return User.builder()
				.id(resultSet.getObject("id", Integer.class))
				.name(resultSet.getObject("name", String.class))
				.birthday(resultSet.getObject("birthday", java.sql.Date.class).toLocalDate())
				.email(resultSet.getObject("email", String.class))
				.password(resultSet.getObject("password", String.class))
				.role(Role.valueOf(resultSet.getObject("role", String.class)))
				.gender(Gender.valueOf(resultSet.getObject("gender", String.class)))
				.image(resultSet.getObject("image", String.class))
				.build();
	}

	public static UserDao getInstance() {
		return INSTANCE;
	}
}
