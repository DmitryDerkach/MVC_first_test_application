package servlet;

import java.io.IOException;
import java.io.InputStream;

import javax.servlet.ServletException;
import javax.servlet.ServletOutputStream;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import lombok.SneakyThrows;
import service.ImageService;
import util.UrlPath;

/* Описание (2026): отдаёт картинки пользователей с диска. Маппинг "/images/*" - один сервлет на все URL,
 * которые начинаются с /images/: /images/users/demo-anna.png -> файл users/demo-anna.png в папке
 * image.base.url. Картинки лежат вне WebContent, поэтому их не может отдать стандартный DefaultServlet. */
@WebServlet(UrlPath.IMAGES + "/*")
public class ImageServlet  extends HttpServlet{

	// fix 2026: опечатка getInstace -> getInstance
	private final ImageService imageService = ImageService.getInstance();

	@Override
	protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
		// fix 2026: было requestUri.replace("/images", ""). getRequestURI() не декодирован (пробел и кириллица
		// в имени файла приходят как %20 и %D0%...) - такие картинки не находились; а replace убирал
		// "/images" везде, и users/images.png превращался в users/.png. getPathInfo() - это уже
		// декодированная часть URL после /images
		String imagePath = req.getPathInfo() == null ? "" : req.getPathInfo();

		imageService.get(imagePath)
			.ifPresentOrElse(image -> {
				// fix 2026: application/octet-stream заставлял браузер скачивать картинку, открытую по ссылке;
				// тип по расширению файла (image/png, image/jpeg) Tomcat знает сам
				String mimeType = getServletContext().getMimeType(imagePath);
				resp.setContentType(mimeType != null ? mimeType : "application/octet-stream");
				writeImage(image, resp);
			},() -> resp.setStatus(404));
	}
	@SneakyThrows
	private void writeImage(InputStream image, HttpServletResponse resp) {
		try(image; ServletOutputStream outputStream = resp.getOutputStream()) {
			 int currentByte;
			 while ((currentByte = image.read()) != -1) {
				 outputStream.write(currentByte);
			 }
		}

	}
}
