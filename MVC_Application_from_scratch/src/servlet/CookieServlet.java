package servlet;

import java.io.IOException;
import java.io.PrintWriter;
import java.util.Arrays;
import java.util.concurrent.atomic.AtomicInteger;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.Cookie;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

/* Описание (2026): урок про cookie: счётчик браузеров. Если браузер не прислал cookie userId, сервер добавляет
 * её в ответ (заголовок Set-Cookie, живёт 15 минут) и увеличивает счётчик; пока cookie жива, браузер
 * присылает её с каждым запросом (заголовок Cookie), и повторно он не считается. Счётчик - поле сервлета:
 * объект один на всё приложение, запросы идут из разных потоков, поэтому AtomicInteger. */
@WebServlet("/cookies")
public class CookieServlet extends HttpServlet{

	private static final String UNIQUE_ID = "userId";
	private final AtomicInteger counter = new AtomicInteger();
	
	@Override
	protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
		Cookie[] cookies = req.getCookies();
		if(cookies == null || Arrays.stream(cookies)
				.filter(cookie -> UNIQUE_ID.equals(cookie.getName()))
				.findFirst()
				.isEmpty()) {
			Cookie cookie = new Cookie(UNIQUE_ID, "1");
			cookie.setMaxAge(15 * 60);
			resp.addCookie(cookie);
			counter.incrementAndGet();
		}
		resp.setContentType("text/html");
		try(PrintWriter writer = resp.getWriter()) {
			// fix 2026: write(int) пишет один символ с этим кодом (1 -> символ U+0001), а не число - браузер
			// показывал пустую страницу. Число нужно сначала превратить в строку
			writer.write(String.valueOf(counter.get()));
		}
	}
}
