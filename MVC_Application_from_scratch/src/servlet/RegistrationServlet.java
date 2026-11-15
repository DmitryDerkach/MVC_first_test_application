package servlet;

import java.io.IOException;
import java.util.List;

import javax.servlet.ServletException;
import javax.servlet.annotation.MultipartConfig;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import dto.CreateUserDto;
import entity.Gender;
import entity.Role;
import exception.ValidationException;
import service.UserService;
import util.JspHelper;

/* Описание (2026): контроллер регистрации. GET - показать форму (роли и полы для выпадающего списка и радиокнопок
 * кладутся в атрибуты запроса). POST - форма multipart/form-data (@MultipartConfig: текстовые поля и файл
 * в одном запросе): поля -> CreateUserDto -> UserService.create. Ошибки проверки - снова форма с сообщениями;
 * успех - redirect (POST-redirect-GET: обновление страницы не отправит форму второй раз). */
@MultipartConfig(fileSizeThreshold = 1024 * 1024)
@WebServlet("/registration")
public class RegistrationServlet extends HttpServlet{

	private final UserService userService = UserService.getInstance();
	
	@Override
	protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
		req.setAttribute("roles", List.of(Role.values()));
		req.setAttribute("genders", List.of(Gender.values()));
		req.getRequestDispatcher(JspHelper.getPath("registration"))
				.forward(req, resp); 
	}
	
	@Override
	protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
		// fix 2026: браузер шлёт форму в UTF-8, а Tomcat без явной кодировки читает параметры как ISO-8859-1:
		// имя "Дмитрий" сохранялось в базу как "ÐÐ¼Ð¸ÑÑÐ¸Ð¹". Кодировку нужно задать до первого getParameter/getPart
		req.setCharacterEncoding("UTF-8");
		CreateUserDto userDto = CreateUserDto.builder()
				.name(req.getParameter("name"))
				.image(req.getPart("image"))
				.birthday(req.getParameter("birthday"))
				.email(req.getParameter("email"))
				.password(req.getParameter("password"))
				.role(req.getParameter("role"))
				.gender(req.getParameter("gender"))
				.build();
		try {
			Integer id = userService.create(userDto);
			// fix 2026: редирект вёл на /login, а страницы входа в этом проекте нет (её курс делает в финальном
			// проекте) - пользователь после регистрации видел 404. Теперь - список пользователей с новым
			resp.sendRedirect("/users?id=" + id);
		} catch (ValidationException e) {
			req.setAttribute("errors", e.getErrors());
			doGet(req, resp);
		}

		
	}
	
}
