package servlet;

import java.io.IOException;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import service.FlightService;
import util.JspHelper;

/* Описание (2026): контроллер списка рейсов (/flights) - "C" в MVC. Сам ничего не рисует: берёт данные
 * у FlightService (модель), кладёт их в атрибут запроса "flights" и передаёт запрос (forward) в
 * WEB-INF/jsp/flights.jsp (представление). Браузер видит один ответ и не знает про JSP.
 * 2026: /flights?view=servlet - первая версия урока, где HTML писал сам сервлет. */
@WebServlet("/flights")
public class FlightServlet extends HttpServlet {

	// fix 2026: опечатка getInstanse -> getInstance
	private final FlightService flightService = FlightService.getInstance();

	@Override
	protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
		// 2026: закомментированный код урока снова работает - /flights?view=servlet
		if ("servlet".equals(req.getParameter("view"))) {
			writeHtmlByHand(resp);
			return;
		}
		req.setAttribute("flights", flightService.findAll());
		req.getRequestDispatcher(JspHelper.getPath("flights"))
			.forward(req, resp);
	}

	private void writeHtmlByHand(HttpServletResponse resp) throws IOException {
		/*Переносим динамическую составляющую на jsp*/
		resp.setContentType("text/html");
		resp.setCharacterEncoding(StandardCharsets.UTF_8.name());
		/*Если убрать блок "трай" то при редиректе поток не будет закрыт здесь*/
		try(PrintWriter printWriter = resp.getWriter()) {
			printWriter.write("<h1>Список перелетов:</h1>");
			printWriter.write("<ul>");
			flightService.findAll().forEach(flightDto -> {
				printWriter.write(String.format("<li> \n <a href=\"/tickets?flightId=%d\">%s</a> \n </li>", flightDto.getId(), flightDto.getDescription()));
			});
			printWriter.write("</ul>");
		}
	}
}
