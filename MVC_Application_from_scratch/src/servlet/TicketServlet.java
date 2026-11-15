package servlet;

import java.io.IOException;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import service.TicketService;
import util.JspHelper;

/* Описание (2026): контроллер страницы билетов одного рейса (/tickets?flightId=1). Берёт параметр из URL,
 * просит у TicketService список TicketDto, кладёт его в атрибут запроса "tickets" и делает forward на
 * WEB-INF/jsp/tickets.jsp - HTML пишет уже JSP. Ссылки на эту страницу строит flights.jsp.
 * 2026: /tickets?flightId=1&view=servlet - первая версия урока, где HTML писал сам сервлет. */
@WebServlet("/tickets")
public class TicketServlet extends HttpServlet{

	private final TicketService ticketService = TicketService.getInstance();

	@Override
	protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
		// fix 2026: Long.valueOf(null) или Long.valueOf("abc") бросали NumberFormatException - ответ 500.
		// Неверный запрос - это ошибка клиента: 400 Bad Request
		Long flightId;
		try {
			flightId = Long.valueOf(req.getParameter("flightId"));
		} catch (NumberFormatException e) {
			resp.sendError(HttpServletResponse.SC_BAD_REQUEST, "flightId must be a number, e.g. /tickets?flightId=1");
			return;
		}
		// 2026: закомментированный код урока снова работает - /tickets?flightId=1&view=servlet
		if ("servlet".equals(req.getParameter("view"))) {
			writeHtmlByHand(flightId, resp);
			return;
		}
		req.setAttribute("tickets", ticketService.findAllByFlightId(flightId));
		req.getRequestDispatcher(JspHelper.getPath("tickets"))
			.forward(req, resp);
	}

	private void writeHtmlByHand(Long flightId, HttpServletResponse resp) throws IOException {
		/*Этот код нам больше не нужен, т.к. работаем через JSP, перенаправляя наш запрос*/
		resp.setContentType("text/html");
		resp.setCharacterEncoding(StandardCharsets.UTF_8.name());

		try(PrintWriter printWriter = resp.getWriter()){
			printWriter.write("<h1>Купленные билеты</h1>");
			printWriter.write("<ul>");
			ticketService.findAllByFlightId(flightId).forEach(ticketDto -> printWriter.write(
					String.format("<li> \n %s \n </li>", ticketDto.getSeatNum())));
			printWriter.write("</ul>");
		}

	}

}
