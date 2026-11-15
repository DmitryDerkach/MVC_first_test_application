package servlet;

import java.io.IOException;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import service.UserService;
import util.JspHelper;

/* Описание (2026): добавлено в 2026 - страница, куда ведёт регистрация (раньше редирект шёл на несуществующий
 * /login). Тот же путь, что у списка рейсов: контроллер -> UserService -> UserDao -> база, список DTO в атрибут
 * "users", forward в WEB-INF/jsp/users.jsp. Картинки на странице браузер затем запрашивает у ImageServlet.
 * /users?id=5 - подсветить только что зарегистрированного пользователя. */
@WebServlet("/users")
public class UserServlet extends HttpServlet {

	private final UserService userService = UserService.getInstance();

	@Override
	protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
		req.setAttribute("users", userService.findAll());
		req.getRequestDispatcher(JspHelper.getPath("users"))
			.forward(req, resp);
	}
}
