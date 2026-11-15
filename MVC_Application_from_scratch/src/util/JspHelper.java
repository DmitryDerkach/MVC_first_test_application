package util;

import lombok.experimental.UtilityClass;

/* Описание (2026): путь к JSP по имени: "flights" -> "/WEB-INF/jsp/flights.jsp". JSP лежат в WEB-INF, куда браузер
 * не может обратиться напрямую - только через forward из сервлета. @UtilityClass (Lombok) делает методы
 * статическими и запрещает создавать объекты класса. */
@UtilityClass
public class JspHelper {

	private static final String JSP_FORMAT = "/WEB-INF/jsp/%s.jsp";
	
	public static String getPath(String jspName) {
		return String.format(JSP_FORMAT, jspName);
	}
}
