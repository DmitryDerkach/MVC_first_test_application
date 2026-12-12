package servlet;

import java.io.IOException;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;

import dto.UserDto;

/* Описание (2026): сессия - объект на сервере, который Tomcat помнит между запросами одного браузера.
 * req.getSession() при первом обращении создаёт сессию и отдаёт браузеру cookie JSESSIONID; со следующими
 * запросами браузер возвращает эту cookie, и Tomcat находит ту же сессию. Здесь в сессию кладётся тестовый
 * пользователь - после этого header.jsp на всех страницах показывает кнопку Log out. */
@WebServlet("/sessions")
public class SessionServlet extends HttpServlet{

	private static final String USER = "user";

	@Override
	protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
		HttpSession session = req.getSession();
		UserDto user = (UserDto) session.getAttribute(USER);
		if (user == null) {
			user = UserDto.builder()
					.id(25)
					// fix 2026: gamil.com (a real foreign domain, a typo) -> example.com, the domain for examples
					.email("test@example.com")
					.build();
			session.setAttribute(USER, user);
		}
		System.out.println(session.isNew());
		// 2026: ответ был пустой (isNew печатался только в лог Tomcat) - теперь то же видно и в браузере
		resp.setContentType("text/plain");
		resp.setCharacterEncoding("UTF-8");
		resp.getWriter().write("session id: " + session.getId() + "\nnew session: " + session.isNew()
				+ "\nuser in session: " + user + "\n");
	}
}
