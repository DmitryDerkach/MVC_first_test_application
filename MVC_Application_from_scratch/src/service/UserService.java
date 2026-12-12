package service;

import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

import dao.UserDao;
import dto.CreateUserDto;
import dto.ReadUserDto;
import dto.UserDto;
import entity.User;
import exception.ValidationException;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import lombok.SneakyThrows;
import mapper.CreateUserMapper;
import mapper.UserMapper;
import validator.CreateUserValidator;
import validator.Error;
import validator.ValidationResult;

/* Описание (2026): бизнес-логика регистрации. Порядок шагов: проверить данные формы (Validator) ->
 * превратить DTO в сущность (Mapper) -> сохранить в базу (DAO) -> сохранить картинку на диск (ImageService).
 * Ошибки проверки уходят наверх как ValidationException, и RegistrationServlet показывает их на форме. */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public class UserService {
	// fix 2026: папка users/ задавалась и здесь, и в CreateUserMapper; теперь путь к картинке вычисляет
	// только маппер, а сервис берёт его из сущности (раньше файл и запись в базе могли разойтись)
	private final static UserService INSTANCE = new UserService();

	private final CreateUserValidator createUserValidator = CreateUserValidator.getInstance();
	private final UserDao userDao = UserDao.getInstance();
	private final CreateUserMapper createUserMapper = CreateUserMapper.getInstance();
	// fix 2026: опечатка getInstace -> getInstance
	private final ImageService imageService = ImageService.getInstance();
	private final UserMapper userMapper = UserMapper.getInstance();

	public Optional<UserDto> login(String email, String password) {
		return userDao.findByEmailAndPassword(email, password)
				.map(userMapper::mapFrom);
	}

	@SneakyThrows
	public Integer create(CreateUserDto userDto) {
		ValidationResult validationResult = createUserValidator.isValid(userDto);
		if (!validationResult.isValid()) {
			throw new ValidationException(validationResult.getErrors());
		}
		// fix 2026: email в таблице уникален - повторная регистрация падала в insert с ошибкой 500
		// (а картинка к этому моменту уже была записана). Теперь это обычная ошибка на форме
		if (userDao.findByEmail(userDto.getEmail()).isPresent()) {
			throw new ValidationException(List.of(Error.of("invalid.email.exists", "Email is already registered")));
		}
		User userEntity = createUserMapper.mapFrom(userDto);
		// fix 2026: сначала база, потом файл - если insert не прошёл, на диске не остаётся лишней картинки.
		// Картинка необязательна: без неё был NullPointerException (getImage() == null) или
		// "Is a directory" (пустое имя файла, когда в форме ничего не выбрано)
		userDao.save(userEntity);
		if (userEntity.getImage() != null) {
			imageService.upload(userEntity.getImage(), userDto.getImage().getInputStream());
		}
		return userEntity.getId();
	};

	// 2026: список пользователей для страницы /users (куда теперь ведёт регистрация). Сервлету отдаются
	// DTO без пароля - так же, как FlightService отдаёт FlightDto, а не Flight
	public List<ReadUserDto> findAll() {
		return userDao.findAll().stream()
				.map(user -> ReadUserDto.builder()
						.id(user.getId())
						.name(user.getName())
						.birthday(user.getBirthday())
						.email(user.getEmail())
						.image(user.getImage())
						.role(user.getRole())
						.gender(user.getGender())
						.build())
				.collect(Collectors.toList());
	}

	public static UserService getInstance() {
		return INSTANCE;
	}

}
