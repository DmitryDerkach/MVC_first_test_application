package servlet;

import java.io.IOException;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;

import util.UrlPath;

/* Описание (2026): добавлено в 2026. Кнопка Log out из header.jsp (появилась в коммите 2021-12-05) отправляла
 * POST /logout, а такого сервлета в проекте не было - ответ 404. Вход (LoginServlet) появился позже, в ноябре 2021; выход просто удаляет сессию (invalidate): Tomcat забывает все её атрибуты,
 * в том числе "user", и кнопка пропадает. Затем redirect на страницу входа. */
@WebServlet("/logout")
public class LogoutServlet extends HttpServlet {

	@Override
	protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
		// getSession(false): не создавать новую сессию, если её и так нет
		HttpSession session = req.getSession(false);
		if (session != null) {
			session.invalidate();
		}
		resp.sendRedirect(UrlPath.LOGIN);
	}
}
