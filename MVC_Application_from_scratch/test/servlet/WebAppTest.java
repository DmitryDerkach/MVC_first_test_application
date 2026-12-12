package servlet;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import org.apache.catalina.Context;
import org.apache.catalina.WebResourceRoot;
import org.apache.catalina.startup.Tomcat;
import org.apache.catalina.webresources.DirResourceSet;
import org.apache.catalina.webresources.FileResourceSet;
import org.apache.catalina.webresources.StandardRoot;
import org.apache.tomcat.util.scan.StandardJarScanner;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import dao.UserDao;
import entity.User;

/* Описание (2026): всё веб-приложение на настоящем Tomcat 9 - встроенном (embedded), том же, что Spring Boot
 * запускает внутри своего приложения. Сайт собирается как WAR: WebContent - корень (index.html, WEB-INF/jsp,
 * web.xml), target/classes - WEB-INF/classes, jstl-1.2.jar - WEB-INF/lib (из него Jasper берёт теги c: и fn:).
 * JSP компилируются по-настоящему. База - та же flight_repository (порт 5434), картинки - target/test-pictures.
 * Docker для Tomcat не нужен, для базы - нужен (./run.sh test поднимает и сбрасывает её). */
@Timeout(value = 60, threadMode = Timeout.ThreadMode.SEPARATE_THREAD)
class WebAppTest {

	private static final Path PICTURES = Path.of(System.getProperty("image.base.url"));
	private static Tomcat tomcat;
	private static String baseUrl;
	// login stage: the session cookie of a logged-in demo user; the tests send it unless they bring their own cookie
	private static String loginCookie;
	// no redirects are followed: the tests look at the 302 answers themselves
	private static final HttpClient client = HttpClient.newHttpClient();

	@BeforeAll
	static void startTomcat() throws Exception {
		// the picture storage of the tests: an empty folder + the two demo avatars of 02_data.sql
		deleteRecursively(PICTURES);
		Files.createDirectories(PICTURES.resolve("users"));
		try (Stream<Path> demo = Files.list(Path.of("pictureStorage", "users"))) {
			for (Path file : (Iterable<Path>) demo::iterator) {
				Files.copy(file, PICTURES.resolve("users").resolve(file.getFileName()));
			}
		}

		tomcat = new Tomcat();
		tomcat.setBaseDir(Files.createDirectories(Path.of("target", "tomcat")).toString());
		tomcat.setPort(0); // any free port
		tomcat.getConnector();
		Context context = tomcat.addWebapp("", new File("WebContent").getAbsolutePath());
		WebResourceRoot resources = new StandardRoot(context);
		resources.addPreResources(new DirResourceSet(resources, "/WEB-INF/classes",
				new File("target/classes").getAbsolutePath(), "/"));
		// JSTL as in the WAR: a jar in WEB-INF/lib, where Jasper looks for tag libraries (TLD files)
		File jstl = new File(javax.servlet.jsp.jstl.core.Config.class.getProtectionDomain().getCodeSource().getLocation().toURI());
		resources.addPreResources(new FileResourceSet(resources, "/WEB-INF/lib/jstl-1.2.jar", jstl.getAbsolutePath(), "/"));
		context.setResources(resources);
		// the test classpath has many jars (JUnit, Tomcat itself): don't scan them for TLDs and annotations
		((StandardJarScanner) context.getJarScanner()).setScanClassPath(false);
		tomcat.start();
		baseUrl = "http://localhost:" + tomcat.getConnector().getLocalPort();
		// login stage: AuthorizationFilter lets only /login, /registration and /images through without a logged-in user
		loginCookie = login("anna@example.com", "anna2021");
	}

	@AfterAll
	static void stopTomcat() throws Exception {
		tomcat.stop();
		tomcat.destroy();
	}

	// ---------- HTTP helpers ----------

	/** POST /login with the form fields; returns the session cookie ("JSESSIONID=...") of the new session. */
	private static String login(String email, String password) throws Exception {
		HttpResponse<String> response = loginRequest(email, password);
		assertEquals(302, response.statusCode());
		assertEquals("/flights", response.headers().firstValue("Location").map(l -> l.replaceFirst("^https?://[^/]+", "")).orElse(""));
		return response.headers().firstValue("Set-Cookie").orElseThrow().split(";")[0];
	}

	private static HttpResponse<String> loginRequest(String email, String password) throws Exception {
		String body = "email=" + URLEncoder.encode(email, StandardCharsets.UTF_8)
				+ "&password=" + URLEncoder.encode(password, StandardCharsets.UTF_8);
		HttpRequest request = HttpRequest.newBuilder(URI.create(baseUrl + "/login"))
				.header("Content-Type", "application/x-www-form-urlencoded")
				.POST(HttpRequest.BodyPublishers.ofString(body)).build();
		return client.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
	}

	private static boolean hasCookie(String... headers) {
		for (int i = 0; i < headers.length; i += 2) {
			if (headers[i].equalsIgnoreCase("Cookie")) {
				return true;
			}
		}
		return false;
	}

	private static HttpResponse<String> get(String path, String... headers) throws Exception {
		HttpRequest.Builder builder = HttpRequest.newBuilder(URI.create(baseUrl + path));
		if (headers.length > 0) {
			builder.headers(headers);
		}
		if (!hasCookie(headers)) {
			builder.header("Cookie", loginCookie);
		}
		return client.send(builder.build(), HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
	}

	private static HttpResponse<String> post(String path, String... headers) throws Exception {
		HttpRequest.Builder builder = HttpRequest.newBuilder(URI.create(baseUrl + path))
				.POST(HttpRequest.BodyPublishers.noBody());
		if (headers.length > 0) {
			builder.headers(headers);
		}
		if (!hasCookie(headers)) {
			builder.header("Cookie", loginCookie);
		}
		return client.send(builder.build(), HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
	}

	/** A multipart/form-data body as a browser sends it: text fields, then the file part (or none). */
	private static final class Form {
		private final String boundary = "----test" + UUID.randomUUID().toString().replace("-", "");
		private final ByteArrayOutputStream body = new ByteArrayOutputStream();

		Form field(String name, String value) {
			write("--" + boundary + "\r\nContent-Disposition: form-data; name=\"" + name + "\"\r\n\r\n" + value + "\r\n");
			return this;
		}

		Form file(String fileName, String contentType, byte[] content) {
			write("--" + boundary + "\r\nContent-Disposition: form-data; name=\"image\"; filename=\"" + fileName
					+ "\"\r\nContent-Type: " + contentType + "\r\n\r\n");
			body.writeBytes(content);
			write("\r\n");
			return this;
		}

		HttpResponse<String> send() throws Exception {
			write("--" + boundary + "--\r\n");
			HttpRequest request = HttpRequest.newBuilder(URI.create(baseUrl + "/registration"))
					.header("Content-Type", "multipart/form-data; boundary=" + boundary)
					.POST(HttpRequest.BodyPublishers.ofByteArray(body.toByteArray()))
					.build();
			return client.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
		}

		private void write(String text) {
			body.writeBytes(text.getBytes(StandardCharsets.UTF_8));
		}
	}

	/** A valid registration form with a unique email; the tests change one field at a time. */
	private static Form validForm(String email) {
		return new Form().field("name", "Иван Тестов").field("birthday", "2000-01-31").field("email", email)
				.field("password", "secret").field("role", "USER").field("gender", "MALE");
	}

	private static String uniqueEmail() {
		return "test-" + UUID.randomUUID() + "@example.com";
	}

	private static byte[] png() throws Exception {
		return Files.readAllBytes(Path.of("pictureStorage", "users", "demo-anna.png"));
	}

	private static int count(String text, String part) {
		return text.split(Pattern.quote(part), -1).length - 1;
	}

	private static String cookie(HttpResponse<?> response, String name) {
		return response.headers().allValues("Set-Cookie").stream()
				.filter(c -> c.startsWith(name + "="))
				.map(c -> c.substring(0, c.indexOf(';')))
				.findFirst().orElse("");
	}

	private static void deleteRecursively(Path path) throws Exception {
		if (Files.exists(path)) {
			try (Stream<Path> files = Files.walk(path)) {
				files.sorted((a, b) -> b.compareTo(a)).forEach(p -> p.toFile().delete());
			}
		}
	}

	// ---------- the start page and lessons 1-5: layers, JSP, JSTL ----------

	@Test
	void startPageIsServed() throws Exception {
		HttpResponse<String> response = get("/");
		assertEquals(200, response.statusCode());
		assertTrue(response.body().contains("<h1>MVC from scratch</h1>"));
	}

	@Test
	void flightsPageListsAllFlightsInOrder() throws Exception {
		HttpResponse<String> response = get("/flights");
		assertEquals(200, response.statusCode(), response.body());
		assertEquals("text/html;charset=UTF-8", response.headers().firstValue("Content-Type").orElse(""));
		String body = response.body();
		assertTrue(body.contains("<h1>Список перелетов:</h1>"), body);
		assertEquals(9, count(body, "<a href=\"/tickets?flightId="), body);
		assertTrue(body.contains("<a href=\"/tickets?flightId=7\"> MNK - MSK - SCHEDULED </a>"), body);
		assertTrue(body.indexOf("flightId=1\"") < body.indexOf("flightId=9\""), "order by id");
	}

	@Test
	void flightsPageWrittenByTheServletItself() throws Exception {
		String body = get("/flights?view=servlet").body();
		assertTrue(body.startsWith("<h1>Список перелетов:</h1><ul>"), body);
		assertEquals(9, count(body, "<li>"), body);
		assertFalse(body.contains("<html>"), "no JSP involved");
	}

	@Test
	void ticketsOfFlightOne() throws Exception {
		String body = get("/tickets?flightId=1").body();
		assertTrue(body.contains("<h1>Купленные билеты</h1>"), body);
		assertEquals(6, count(body, "<li>"), body);
		assertTrue(body.contains("<li>a1</li>"), "fn:toLowerCase: " + body);
		String byHand = get("/tickets?flightId=1&view=servlet").body();
		assertTrue(byHand.startsWith("<h1>Купленные билеты</h1><ul><li> \n A1 \n </li>"), byHand);
	}

	@Test
	void ticketsOfAFlightWithoutTicketsShowNoHeading() throws Exception {
		HttpResponse<String> response = get("/tickets?flightId=999");
		assertEquals(200, response.statusCode());
		assertFalse(response.body().contains("Купленные билеты"), "c:if hides the list");
	}

	@Test
	void ticketsWithoutANumericFlightIdAre400() throws Exception {
		assertEquals(400, get("/tickets").statusCode());
		assertEquals(400, get("/tickets?flightId=abc").statusCode());
	}

	@Test
	void contentPageUsesExpressionLanguage() throws Exception {
		String body = get("/content").body();
		assertTrue(body.contains("<p>Size: 9</p>"), body);
		assertTrue(body.contains("<p>Id: 1 </p>"), body);
		assertTrue(body.contains("<p>Id 2: 2 </p>"), body);
		assertTrue(body.contains("<h1>Footer. Низ</h1>"), body);
	}

	// ---------- lesson 2: cookies and the session ----------

	@Test
	void cookieServletCountsNewVisitorsAsANumber() throws Exception {
		HttpResponse<String> first = get("/cookies");
		String userId = cookie(first, "userId");
		assertEquals("userId=1", userId);
		int visitors = Integer.parseInt(first.body()); // was a single control character before the fix
		HttpResponse<String> again = get("/cookies", "Cookie", userId + "; " + loginCookie);
		assertEquals("", cookie(again, "userId"), "a returning browser gets no new cookie");
		assertEquals(visitors, Integer.parseInt(again.body()), "and is not counted again");
		assertEquals(visitors + 1, Integer.parseInt(get("/cookies").body()), "a browser without the cookie is new");
	}

	@Test
	void sessionKeepsTheUserAndLogoutRemovesIt() throws Exception {
		// login stage: the session with the user is created by the login, /sessions only shows what is in it
		String session = login("oleg@example.com", "oleg2021");
		HttpResponse<String> sessions = get("/sessions", "Cookie", session);
		assertTrue(sessions.body().contains("new session: false"), sessions.body());
		assertTrue(sessions.body().contains("oleg@example.com"), sessions.body());

		assertTrue(get("/flights", "Cookie", session).body().contains("<button type=\"submit\">Log out</button>"));
		HttpResponse<String> anonymous = get("/flights", "Cookie", "JSESSIONID=no-such-session");
		assertEquals(302, anonymous.statusCode(), "no session - AuthorizationFilter sends the browser to the login page");
		assertEquals("/login", anonymous.headers().firstValue("Location").map(l -> l.replaceFirst("^https?://[^/]+", "")).orElse(""));

		HttpResponse<String> logout = post("/logout", "Cookie", session);
		assertEquals(302, logout.statusCode());
		assertEquals("/login", logout.headers().firstValue("Location").map(l -> l.replaceFirst("^https?://[^/]+", "")).orElse(""));
		assertEquals(302, get("/flights", "Cookie", session).statusCode(), "the session is gone");
	}

	@Test
	void loginPageAndWrongPassword() throws Exception {
		HttpResponse<String> page = get("/login", "Cookie", "JSESSIONID=no-such-session");
		assertEquals(200, page.statusCode(), "the login page is open without a session");
		assertTrue(page.body().contains("name=\"password\""), page.body());

		HttpResponse<String> wrong = loginRequest("anna@example.com", "wrong");
		assertEquals(302, wrong.statusCode());
		assertTrue(wrong.headers().firstValue("Location").orElse("").endsWith("/login?error&email=anna@example.com"));
		assertEquals("", cookie(wrong, "JSESSIONID"), "a failed login creates no session");
	}

	@Test
	void registrationAndImagesAreOpenWithoutALogin() throws Exception {
		assertEquals(200, get("/registration", "Cookie", "JSESSIONID=no-such-session").statusCode());
		assertEquals(404, get("/images/users/missing.png", "Cookie", "JSESSIONID=no-such-session").statusCode());
	}

	// ---------- lesson 3: redirect, forward, include ----------

	@Test
	void dispatcherRedirectsByDefault() throws Exception {
		HttpResponse<String> response = get("/dispatcher");
		assertEquals(302, response.statusCode());
		assertEquals("/flights", response.headers().firstValue("Location").orElse(""));
		assertEquals("", response.body());
	}

	@Test
	void dispatcherForwardAnswersWithTheFlightsPage() throws Exception {
		HttpResponse<String> response = get("/dispatcher?mode=forward");
		assertEquals(200, response.statusCode());
		assertEquals(9, count(response.body(), "<a href=\"/tickets?flightId="));
	}

	@Test
	void dispatcherIncludeOfAPageThatForwardsLosesTheTextAround() throws Exception {
		String body = get("/dispatcher?mode=include").body();
		assertEquals(9, count(body, "<a href=\"/tickets?flightId="));
		// /flights forwards to its JSP: forward clears the buffer and closes the response
		assertFalse(body.contains("before include"), body);
		assertFalse(body.contains("after include"), body);
	}

	// ---------- lessons 6-7: registration and upload ----------

	@Test
	void registrationFormListsRolesAndGenders() throws Exception {
		String body = get("/registration").body();
		assertTrue(body.contains("enctype=\"multipart/form-data\""), body);
		assertTrue(body.contains("<option value=USER>USER</option>"), body);
		assertTrue(body.contains("<option value=ADMIN>ADMIN</option>"), body);
		assertTrue(body.contains("<input type=\"radio\" name=\"gender\" value=FEMALE>FEMALE"), body);
		assertFalse(body.contains("base64"), "the embedded picture is gone");
	}

	@Test
	void registrationSavesTheUserWithCyrillicNameAndImage() throws Exception {
		String email = uniqueEmail();
		HttpResponse<String> response = validForm(email).file("my avatar.png", "image/png", png()).send();
		assertEquals(302, response.statusCode(), response.body());
		User user = UserDao.getInstance().findByEmail(email).orElseThrow();
		assertEquals("/users?id=" + user.getId(), response.headers().firstValue("Location").orElse(""));
		assertEquals("Иван Тестов", user.getName(), "UTF-8 form fields");
		assertTrue(user.getImage().matches("users/[0-9a-f]{8}-my avatar\\.png"), user.getImage());
		assertArrayEquals(png(), Files.readAllBytes(PICTURES.resolve(user.getImage())));

		String page = get("/users?id=" + user.getId()).body();
		assertTrue(page.contains("Пользователь #" + user.getId() + " зарегистрирован."), page);
		assertTrue(page.contains("<b>Иван Тестов</b>, " + email), page);
		assertTrue(page.contains("<img src=\"/images/" + user.getImage() + "\""), page);

		// the browser asks for the picture with the space URL-encoded
		HttpResponse<byte[]> image = client.send(HttpRequest.newBuilder(URI.create(
				baseUrl + "/images/" + user.getImage().replace(" ", "%20"))).build(), HttpResponse.BodyHandlers.ofByteArray());
		assertEquals(200, image.statusCode());
		// login stage: CharsetFilter sets the character encoding of every response, so "image/png;charset=UTF-8"
		assertTrue(image.headers().firstValue("Content-Type").orElse("").startsWith("image/png"));
		assertArrayEquals(png(), image.body());
	}

	@Test
	void twoUsersWithTheSameFileNameKeepTheirOwnPictures() throws Exception {
		byte[] other = Files.readAllBytes(Path.of("pictureStorage", "users", "demo-oleg.png"));
		String first = uniqueEmail();
		String second = uniqueEmail();
		validForm(first).file("photo.png", "image/png", png()).send();
		validForm(second).file("photo.png", "image/png", other).send();
		String firstImage = UserDao.getInstance().findByEmail(first).orElseThrow().getImage();
		String secondImage = UserDao.getInstance().findByEmail(second).orElseThrow().getImage();
		assertFalse(firstImage.equals(secondImage));
		assertArrayEquals(png(), Files.readAllBytes(PICTURES.resolve(firstImage)));
		assertArrayEquals(other, Files.readAllBytes(PICTURES.resolve(secondImage)));
	}

	@Test
	void registrationWithoutAPictureWorks() throws Exception {
		String email = uniqueEmail();
		HttpResponse<String> noPart = validForm(email).send();
		assertEquals(302, noPart.statusCode(), noPart.body());
		assertEquals(null, UserDao.getInstance().findByEmail(email).orElseThrow().getImage());

		// an empty file input: the browser still sends the part, with an empty file name
		String email2 = uniqueEmail();
		HttpResponse<String> emptyFile = validForm(email2).file("", "application/octet-stream", new byte[0]).send();
		assertEquals(302, emptyFile.statusCode(), emptyFile.body());
		assertEquals(null, UserDao.getInstance().findByEmail(email2).orElseThrow().getImage());
		assertTrue(get("/users").body().contains("(no image)"));

		// a file with a name but no bytes is not a picture either
		String email3 = uniqueEmail();
		assertEquals(302, validForm(email3).file("empty.png", "image/png", new byte[0]).send().statusCode());
		assertEquals(null, UserDao.getInstance().findByEmail(email3).orElseThrow().getImage());
	}

	@Test
	void aFileNameWithFoldersCannotLeaveThePictureStorage() throws Exception {
		Path outside = PICTURES.getParent().resolve("evil.png");
		Files.deleteIfExists(outside);
		String email = uniqueEmail();
		HttpResponse<String> response = validForm(email).file("../../evil.png", "image/png", png()).send();
		assertEquals(302, response.statusCode(), response.body());
		assertFalse(Files.exists(outside), "written outside the storage");
		String image = UserDao.getInstance().findByEmail(email).orElseThrow().getImage();
		assertTrue(image.matches("users/[0-9a-f]{8}-evil\\.png"), image);
		assertTrue(Files.exists(PICTURES.resolve(image)));

		// whatever folders the name had, only one level is left under users/
		String nested = uniqueEmail();
		validForm(nested).file("a/b/../c/photo.png", "image/png", png()).send();
		String nestedImage = UserDao.getInstance().findByEmail(nested).orElseThrow().getImage();
		assertTrue(nestedImage.matches("users/[0-9a-f]{8}-photo\\.png"), nestedImage);
	}

	@Test
	void validationErrorsAreShownOnTheForm() throws Exception {
		assertFormError(new Form().field("name", "A").field("birthday", "31.01.2000").field("email", uniqueEmail())
				.field("password", "p").field("role", "USER").field("gender", "MALE"), "Birthday is invalid");
		assertFormError(new Form().field("name", "A").field("birthday", "2000-01-31").field("email", uniqueEmail())
				.field("password", "p").field("role", "USER"), "Gender is invalid");
		assertFormError(new Form().field("name", "A").field("birthday", "2000-01-31").field("email", uniqueEmail())
				.field("password", "p").field("role", "USER").field("gender", "OTHER"), "Gender is invalid");
		assertFormError(new Form().field("name", "A").field("birthday", "2000-01-31").field("email", uniqueEmail())
				.field("password", "p").field("role", "ROOT").field("gender", "MALE"), "Role is invalid");
		assertFormError(new Form().field("name", " ").field("birthday", "2000-01-31").field("email", "")
				.field("password", "").field("role", "USER").field("gender", "MALE"),
				"Name is required", "Email is invalid", "Password is required");
		assertFormError(validForm(uniqueEmail()).file("notes.txt", "text/plain", "hello".getBytes()), "Image must be a picture");
		assertFormError(new Form().field("name", "N".repeat(125)).field("birthday", "2000-01-31").field("email", uniqueEmail())
				.field("password", "p").field("role", "USER").field("gender", "MALE"),
				"Name and email must be at most 124 characters, password at most 32");
	}

	@Test
	void theSameEmailCannotRegisterTwice() throws Exception {
		String email = uniqueEmail();
		assertEquals(302, validForm(email).send().statusCode());
		long filesBefore = countFiles();
		assertFormError(validForm(email).file("again.png", "image/png", png()), "Email is already registered");
		assertEquals(filesBefore, countFiles(), "no picture is stored for a refused registration");
	}

	private static void assertFormError(Form form, String... messages) throws Exception {
		HttpResponse<String> response = form.send();
		assertEquals(200, response.statusCode(), response.body());
		assertTrue(response.body().contains("<div style =\"color: red\">"), response.body());
		for (String message : messages) {
			assertTrue(response.body().contains("<span>" + message + "</span>"), message + " in " + response.body());
		}
	}

	private static long countFiles() throws Exception {
		try (Stream<Path> files = Files.walk(PICTURES)) {
			return files.filter(Files::isRegularFile).count();
		}
	}

	@Test
	void usersPageEscapesWhatUsersTyped() throws Exception {
		HttpResponse<String> registered = new Form().field("name", "<script>alert(1)</script>")
				.field("birthday", "2000-01-31").field("email", uniqueEmail()).field("password", "p")
				.field("role", "USER").field("gender", "MALE").send();
		assertEquals(302, registered.statusCode(), registered.body());
		// a quote in the stored file name would close the src attribute
		UserDao.getInstance().save(User.builder().name("Quote").birthday(java.time.LocalDate.of(2000, 1, 1))
				.email(uniqueEmail()).password("p").role(entity.Role.USER).gender(entity.Gender.MALE)
				.image("users/a\" onerror=\"alert(2).png").build());
		String page = get("/users").body();
		assertTrue(page.contains("<b>&lt;script&gt;alert(1)&lt;/script&gt;</b>"), page);
		assertFalse(page.contains("<script>alert(1)"), page);
		assertTrue(page.contains("<img src=\"/images/users/a&#034; onerror=&#034;alert(2).png\""), page);
	}

	@Test
	void imagesServletServesDemoAvatarsAndAnswers404Otherwise() throws Exception {
		HttpResponse<byte[]> demo = client.send(HttpRequest.newBuilder(URI.create(baseUrl + "/images/users/demo-anna.png")).build(),
				HttpResponse.BodyHandlers.ofByteArray());
		assertEquals(200, demo.statusCode());
		assertTrue(demo.headers().firstValue("Content-Type").orElse("").startsWith("image/png"));
		assertArrayEquals(png(), demo.body());
		assertEquals(404, get("/images/users/missing.png").statusCode());
		assertEquals(404, get("/images/users/").statusCode(), "a folder is not a picture");
		assertEquals(404, get("/images").statusCode());
	}

	@Test
	void imageNamedImagesIsFound() throws Exception {
		// requestURI.replace("/images", "") also removed "/images" from the file name
		Files.write(PICTURES.resolve("users").resolve("images.png"), png());
		assertEquals(200, get("/images/users/images.png").statusCode());
	}

	@Test
	void usersPageListsTheDemoUsers() throws Exception {
		String page = get("/users").body();
		assertTrue(page.contains("<b>Анна Смирнова</b>, anna@example.com"), page);
		assertTrue(page.contains("<img src=\"/images/users/demo-oleg.png\""), page);
		assertFalse(page.contains("anna2021"), "no passwords in the DTO");
	}

	@Test
	void unknownPathIs404() throws Exception {
		assertEquals(404, get("/missing").statusCode());
			}
}
