package service;

import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.Optional;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import lombok.SneakyThrows;
import util.PropertiesUtil;

/* Описание (2026): хранилище картинок на диске. Картинки лежат не в базе, а в папке image.base.url
 * (application.properties); в таблице users хранится только относительный путь, например users/demo-anna.png.
 * upload() сохраняет загруженный файл при регистрации, get() открывает его для ImageServlet (/images/...). */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public class ImageService {

	// fix 2026: опечатка INSTANSE -> INSTANCE
	private static final ImageService INSTANCE = new ImageService();

	private final String basePath = PropertiesUtil.get("image.base.url");

	@SneakyThrows
	public void upload(String imagePath, InputStream imageContent) {
		// fix 2026: путь проверяется (см. resolve) - раньше имя файла из формы приклеивалось к папке как есть
		Path imageFullPath = resolve(imagePath)
				.orElseThrow(() -> new IllegalArgumentException("Image path outside the storage: " + imagePath));
		try (imageContent) {
			Files.createDirectories(imageFullPath.getParent());
			Files.write(imageFullPath, imageContent.readAllBytes(), StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING);
		}
	}

	// fix 2026: опечатка getInstace -> getInstance
	public static ImageService getInstance() {
		return INSTANCE;
	}
	@SneakyThrows
	public Optional<InputStream> get(String imagePath) {
		// fix 2026: путь вне хранилища - как несуществующий файл (ImageServlet ответит 404)
		Optional<Path> imageFullPath = resolve(imagePath);
		return imageFullPath.isPresent() && Files.isRegularFile(imageFullPath.get())
				? Optional.of(Files.newInputStream(imageFullPath.get()))
				: Optional.empty();
	}

	// fix 2026: защита от path traversal. Path.of(basePath, imagePath) с imagePath вида "users/../../x.jsp"
	// указывал за пределы хранилища: имя файла из формы регистрации "../../webapps/x.jsp" записывало файл
	// куда угодно на сервере (проверено на Tomcat в Docker). Теперь путь нормализуется и обязан остаться
	// внутри папки картинок; а пустой путь (папка, а не файл) не открывается
	private Optional<Path> resolve(String imagePath) {
		Path base = Path.of(basePath).toAbsolutePath().normalize();
		Path full = base.resolve(imagePath.replaceFirst("^/+", "")).normalize();
		return full.startsWith(base) && !full.equals(base) ? Optional.of(full) : Optional.empty();
	}

}
