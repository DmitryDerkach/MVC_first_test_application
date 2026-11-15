package servlet;

import java.io.IOException;
import java.io.PrintWriter;

import javax.servlet.RequestDispatcher;
import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

/* Описание (2026): три способа передать запрос другому ресурсу (урок "Redirect testing"):
 *  - redirect: ответ 302 + заголовок Location, браузер сам делает второй запрос на /flights (новый URL в адресной строке);
 *  - forward: внутри сервера, тот же запрос и ответ отдаются /flights целиком; браузер ничего не знает;
 *  - include: ответ /flights вставляется в середину нашего ответа, после него можно писать дальше.
 * В 2021 активен был redirect, forward и include закомментированы; в 2026 они выбираются параметром:
 * /dispatcher, /dispatcher?mode=forward, /dispatcher?mode=include */
@WebServlet("/dispatcher")
public class DispatcherServlet extends HttpServlet{

	@Override
	protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
		String mode = req.getParameter("mode");
		// 2026: закомментированные варианты урока снова работают
		if ("forward".equals(mode)) {
			RequestDispatcher requestDispatcher = req.getRequestDispatcher("/flights");
				//req.setAttribute("1", "12234");
			requestDispatcher.forward(req, resp);
			return;
		}
		if ("include".equals(mode)) {
			// 2026: текст до и после include - и урок, который он показывает: в ответе его НЕТ. /flights сам делает
			// forward в flights.jsp, а forward очищает буфер ответа (пропадает "before") и после JSP закрывает
			// ответ (пропадает "after"). Поэтому include используют для фрагментов (как header.jsp), а не для
			// страниц, которые сами делают forward. Тот же эффект от try-with-resources в /flights?view=servlet:
			// закрытый writer - конец ответа (об этом комментарий 2021 года в FlightServlet)
			resp.setContentType("text/html");
			resp.setCharacterEncoding("UTF-8");
			PrintWriter writer = resp.getWriter();
			writer.write("<p>DispatcherServlet: before include</p>");
			req.getRequestDispatcher("/flights")
				.include(req, resp);
			writer.write("<p>DispatcherServlet: after include</p>");
			return;
		}

		resp.sendRedirect("/flights");
	}
}
