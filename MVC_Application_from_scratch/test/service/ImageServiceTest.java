package service;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;

import org.junit.jupiter.api.Test;

/* Описание (2026): хранилище картинок без сервера и базы. Папка - image.base.url из pom.xml (target/test-pictures).
 * Главное - путь из запроса не может выйти за пределы этой папки ни при записи, ни при чтении. */
class ImageServiceTest {

	private static final Path PICTURES = Path.of(System.getProperty("image.base.url"));
	private final ImageService imageService = ImageService.getInstance();

	private static InputStream bytes(String text) {
		return new ByteArrayInputStream(text.getBytes(StandardCharsets.UTF_8));
	}

	@Test
	void uploadsAndReadsAPictureInsideTheStorage() throws Exception {
		imageService.upload("users/service-test.png", bytes("picture"));
		assertEquals("picture", Files.readString(PICTURES.resolve("users/service-test.png")));
		try (InputStream image = imageService.get("/users/service-test.png").orElseThrow()) {
			assertArrayEquals("picture".getBytes(StandardCharsets.UTF_8), image.readAllBytes());
		}
	}

	@Test
	void refusesToWriteOutsideTheStorage() throws Exception {
		Path outside = PICTURES.getParent().resolve("outside.txt");
		Files.deleteIfExists(outside);
		assertThrows(IllegalArgumentException.class, () -> imageService.upload("users/../../outside.txt", bytes("x")));
		assertFalse(Files.exists(outside));
	}

	@Test
	void doesNotReadOutsideTheStorageOrFolders() throws Exception {
		assertTrue(Files.exists(Path.of("pom.xml")));
		assertEquals(Optional.empty(), imageService.get("../../pom.xml"));
		assertEquals(Optional.empty(), imageService.get("/users/../../../pom.xml"));
		Files.createDirectories(PICTURES.resolve("users"));
		assertEquals(Optional.empty(), imageService.get("/users"));
		assertEquals(Optional.empty(), imageService.get(""));
		assertEquals(Optional.empty(), imageService.get("/users/missing.png"));
	}
}
