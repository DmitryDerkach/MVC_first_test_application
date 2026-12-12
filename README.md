# MVC_first_test_application — Model-View-Controller by hand (dmdev course, 2021)

[![Build, run and test](https://github.com/DmitryDerkach/MVC_first_test_application/actions/workflows/ci.yml/badge.svg)](https://github.com/DmitryDerkach/MVC_first_test_application/actions/workflows/ci.yml)
[![Open in GitHub Codespaces](https://github.com/codespaces/badge.svg)](https://codespaces.new/DmitryDerkach/MVC_first_test_application?quickstart=1)

> ### This is the branch `login-and-filters`: the next stage of the project
>
> It adds the work of **17–22 November 2021** that was never committed: **filters** (`CharsetFilter`, `LoggingFilter`, `UnsafeFilter` for `/admin`, `AuthorizationFilter`), **login and logout** (`LoginServlet`, `LogoutServlet`, `login.jsp`, `UserMapper`, `UserDao.findByEmailAndPassword`, `UserService.login`), `UrlPath` with the paths, and a start of **localization** (`LocaleRunner`, `translations_en_EN/ru_RU.properties`). The commits of the stage have the dates of the files; they are joined to the cleaned-up project by a merge commit.
>
> It is a branch and not a part of `master` because it **changes how the whole application behaves**: `AuthorizationFilter` lets only `/login`, `/registration` and `/images` through, and sends everyone else to the login page. The lessons below (and the "under the hood" page) describe `master`, where every page is open. Here you log in first: **`anna@example.com` / `anna2021`** (user) or `oleg@example.com` / `oleg2021` (admin) are in the demo data.
>
> `./run.sh test` (36 tests: the web tests log in once and send the session cookie, three new tests cover the login page, a wrong password and the open paths) and `./run.sh web` (the curl walk-through shows the redirect to `/login` and then logs in) work as described below. Small effects of the stage: `CharsetFilter` adds `;charset=UTF-8` to every response, also to images; `/sessions` shows the user that is already in the session; `LogoutServlet` redirects to `/login`. Not finished in 2021 and not finished now: `LocaleRunner` is a console experiment, the pages are not translated; the stage works in the course project, the filter `UnsafeFilter` (`/admin`) has no page behind it.

The web application I wrote in **November 2021** while following the **dmdev** course, right after [Http_Servlets](https://github.com/DmitryDerkach/Http_Servlets) (HTTP and the first servlets) and [JDBC](https://github.com/DmitryDerkach/JDBC) (the flight database). It builds a web application **without any framework**: a servlet is the **controller**, services and DAOs with plain JDBC are the **model**, JSP pages with JSTL are the **view** — exactly the layers that Spring MVC later generates for you. 11 commits, from 2021-11-13 to 2021-12-05; the course's final project ([FinalProjectRepository](https://github.com/DmitryDerkach/FinalProjectRepository), a pharmacy) continues from here with login, filters and roles.

In 2026 I fixed the bugs I found (including a file upload that could write anywhere on the server), finished the methods that were left as IDE stubs, made the commented-out lesson steps runnable again, added explanations to every class and packed everything into **one command**: PostgreSQL and Tomcat 9 in Docker, a fresh database on every run, and 34 JUnit tests that start a real embedded Tomcat. A GitHub Actions job runs all of it on every push (see [2026 clean-up](#2026-clean-up)).

[![The "under the hood" page: a real request, the SQL it caused, and the layers it went through](docs/images/under-the-hood.png)](https://dmitryderkach.github.io/MVC_first_test_application/)

**[MVC under the hood](https://dmitryderkach.github.io/MVC_first_test_application/)** — an interactive page that walks 19 real requests through every layer, from Tomcat's connector to the servlet, the service, the DAO, the SQL that PostgreSQL received, the JSP and back, and shows the Java class Tomcat generated from a JSP. All of it is recorded from this code by the CI on every deploy.

## Three ways to see it work

| | What you need | What you get |
|---|---|---|
| **[Codespaces](https://codespaces.new/DmitryDerkach/MVC_first_test_application?quickstart=1)** | a GitHub account | a cloud machine in the browser: PostgreSQL and Tomcat start by themselves and port 8080 opens in a new tab. The terminal has every `./run.sh` command |
| **[The page on GitHub Pages](https://dmitryderkach.github.io/MVC_first_test_application/)** | a browser | real recorded requests, responses and SQL, explained layer by layer. Nothing runs: it's a recording |
| **[Your machine](#how-to-run)** | JDK 11+ and Docker | `./run.sh` — everything below, on `localhost` |

## What's inside — the course path

The lessons are reconstructed from the commits and the code (there is no course description in the repository):

| # | Commit (2021) | Topic | Where | What it shows |
|---|---|---|---|---|
| 1 | 11-13 *Initial commit* | **Layers** | `FlightDao`, `TicketDao` → `FlightService`, `TicketService` → `FlightDto`, `TicketDto` → `FlightServlet`, `TicketServlet` | The DAO is the only place with SQL; the service turns entities into DTOs for the screen; the servlet only connects them. The first servlets still wrote HTML themselves (`/flights?view=servlet`) |
| 2 | 11-14 *Cookie + Session* | **State over stateless HTTP** | `CookieServlet`, `SessionServlet`, `UserDto` | `new Cookie(...)`, `Set-Cookie` / `Cookie` headers, `setMaxAge`; `HttpSession`, `JSESSIONID`; one servlet object for all threads (`AtomicInteger`) |
| 3 | 11-14 *Redirect testing* | **redirect, forward, include** | `DispatcherServlet` | `sendRedirect` (302 + `Location`) vs `RequestDispatcher.forward` / `include` inside the server |
| 4 | 11-15 *jsp practice*, 11-16 | **JSP** | `ContentServlet`, `content.jsp`, `header.jsp`, `footer.jsp`, `JspHelper` | Expression Language (`${requestScope.flights.size()}`), request and session scopes, `<%@include%>`, JSP hidden in `WEB-INF` and reached only through `forward` |
| 5 | 11-16 *JSTL + JSP* | **JSTL**: HTML moves out of the servlets | `flights.jsp`, `tickets.jsp` | `<c:forEach>`, `<c:if>`, `fn:toLowerCase`; the servlet now only `forward`s; a scriptlet (`<% ... %>`) replaced with tags |
| 6 | 11-17 *JSF disabled*, 11-17 | **Registration** | `RegistrationServlet` → `CreateUserDto` → `CreateUserValidator` → `CreateUserMapper` → `UserService` → `UserDao` | A form built from enums, a DTO with Lombok `@Value @Builder`, validation that collects every error, a mapper, `RETURN_GENERATED_KEYS`; errors shown on the form |
| 7 | 11-17 *DB save image + take image from DB* | **File upload** | `@MultipartConfig`, `ImageService`, `ImageServlet` (`/images/*`) | `multipart/form-data`, `Part`, the picture on disk and its path in the database, one servlet for every URL under `/images/` |
| 8 | 11-23 *Test*, 12-05 *git test* | Header with **Log out** | `header.jsp`, `flights.jsp` | The button is shown when a user is in the session. Login and logout themselves come in the final project; in 2026 a minimal `LogoutServlet` closes the 404 |

```mermaid
flowchart LR
    A["1 Layers<br/><i>DAO → Service → Servlet</i>"] --> B["2 Cookie, session<br/><i>CookieServlet, SessionServlet</i>"]
    B --> C["3 redirect / forward / include<br/><i>DispatcherServlet</i>"]
    C --> D["4 JSP + EL<br/><i>content.jsp</i>"]
    D --> E["5 JSTL<br/><i>flights.jsp, tickets.jsp</i>"]
    E --> F["6 Registration<br/><i>validator, mapper, UserDao</i>"]
    F --> G["7 File upload<br/><i>ImageService, ImageServlet</i>"]
    G --> H["8 Log out button<br/><i>header.jsp</i>"]
    classDef layers fill:#FFF4D1,stroke:#E0A100,color:#14213D
    classDef state fill:#E3EBFB,stroke:#1B4DB1,color:#14213D
    classDef view fill:#FCE4E7,stroke:#D7263D,color:#14213D
    classDef forms fill:#DFF2E7,stroke:#2E8B57,color:#14213D
    class A layers
    class B,C,H state
    class D,E view
    class F,G forms
```

The database is `flight_repository` from the PostgreSQL course — the same one my [JDBC](https://github.com/DmitryDerkach/JDBC) practice used — plus a `users` table for the registration. All comments in the code are in Russian, as I wrote them while watching the lessons; the `Описание (2026)` blocks at the top of every class explain what it does.

## Under the hood

### One request through every layer

What happens when the browser opens `http://localhost:8080/tickets?flightId=1`. Tomcat (blue) handles the network; the green, yellow and red boxes are the classes of this repository; the SQL is what PostgreSQL really received (from its log):

```mermaid
sequenceDiagram
    autonumber
    participant B as Browser
    participant T as Tomcat 9
    participant C as TicketServlet<br/>(controller)
    participant S as TicketService
    participant D as TicketDao
    participant P as PostgreSQL
    participant V as tickets.jsp<br/>(view)
    B->>T: GET /tickets?flightId=1 HTTP/1.1
    T->>T: parse the bytes into HttpServletRequest, find the servlet by @WebServlet("/tickets")
    T->>C: service(req, resp) → doGet(req, resp)
    C->>C: Long.valueOf(req.getParameter("flightId"))
    C->>S: findAllByFlightId(1)
    S->>D: findAllByFlightId(1)
    D->>P: select * from ticket where flight_id = $1 order by id  ($1 = '1')
    P-->>D: 6 rows (ResultSet)
    D-->>S: List of Ticket (entities: all columns)
    S-->>C: List of TicketDto (id, flight, seat)
    C->>V: req.setAttribute("tickets", list) + forward("/WEB-INF/jsp/tickets.jsp")
    V->>V: c:forEach over ${requestScope.tickets}, fn:toLowerCase(seatNum)
    V-->>T: HTML written to the response
    T-->>B: HTTP/1.1 200, Content-Type: text/html#59;charset=UTF-8, the HTML
```

The classes, layer by layer. Only the controller knows HTTP, only the DAO knows SQL, only the JSP knows HTML:

```mermaid
flowchart TB
    subgraph tomcat["Tomcat 9"]
        T1["Connector + mapper:<br/>bytes → HttpServletRequest,<br/>URL → servlet"]
    end
    subgraph controller["Controller"]
        C1["FlightServlet, TicketServlet,<br/>ContentServlet, RegistrationServlet,<br/>UserServlet, ImageServlet …"]
    end
    subgraph model["Model"]
        S1["service: FlightService, TicketService,<br/>UserService, ImageService"]
        V1["validator + mapper:<br/>CreateUserValidator, CreateUserMapper"]
        D1["dao: FlightDao, TicketDao, UserDao<br/>(PreparedStatement, ResultSet)"]
        E1["entity: Flight, Ticket, User<br/>dto: FlightDto, TicketDto, …"]
    end
    subgraph db["PostgreSQL 18"]
        P1["flight_repository:<br/>flight, ticket, users …"]
    end
    subgraph view["View (WEB-INF/jsp)"]
        J1["flights.jsp, tickets.jsp, content.jsp,<br/>registration.jsp, users.jsp<br/>+ header.jsp, footer.jsp"]
    end
    T1 --> C1
    C1 --> S1
    S1 --> V1
    S1 --> D1
    D1 --> P1
    D1 -.-> E1
    S1 -.-> E1
    C1 -- "forward + request attributes (DTOs)" --> J1
    classDef tomcatStyle fill:#E3EBFB,stroke:#1B4DB1,color:#14213D
    classDef controllerStyle fill:#DFF2E7,stroke:#2E8B57,color:#14213D
    classDef modelStyle fill:#FFF4D1,stroke:#E0A100,color:#14213D
    classDef dbStyle fill:#EEE6F7,stroke:#6B3FA0,color:#14213D
    classDef viewStyle fill:#FCE4E7,stroke:#D7263D,color:#14213D
    class T1 tomcatStyle
    class C1 controllerStyle
    class S1,V1,D1,E1 modelStyle
    class P1 dbStyle
    class J1 viewStyle
```

Every service and DAO is a hand-made **singleton** (`private static final FlightDao INSTANCE`, `getInstance()`), and every DAO method takes a **new connection** from `ConnectionManager` and closes it with try-with-resources. In Spring these become beans created and injected by the container, and the connections come from a pool.

### A JSP is a servlet

**What I wrote in 2021** is only the JSP — HTML with JSTL tags and `${...}` expressions (`MVC_Application_from_scratch/WebContent/WEB-INF/jsp/flights.jsp`, unchanged):

```jsp
<%@page language="java" contentType="text/html; charset=UTF-8"
    pageEncoding="UTF-8"%>
<%@taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@taglib prefix="fn" uri="http://java.sun.com/jsp/jstl/functions" %>
<html>
<head>
<meta charset="UTF-8">
<title>Flights</title>
</head>
<body>
	<%@include file="header.jsp" %>
	<h1>Список перелетов:</h1>
		<ul>
			<c:forEach var="flight" items="${requestScope.flights}">
				<li> 
					<a href="/tickets?flightId=${flight.id}">${flight.description}</a>
				</li>
			</c:forEach>
		</ul>
</body>
</html>
```

The browser never receives this file. On the first request to the page, Tomcat's JSP engine (Jasper) **turns it into a Java class by itself**, compiles it and runs it like any other servlet. Nobody writes that class by hand — it appears in Tomcat's working folder (`work/Catalina/localhost/ROOT/org/apache/jsp/WEB_002dINF/jsp/flights_jsp.java`). What became of each part of the JSP:

| In `flights.jsp` (written by me) | In `flights_jsp.java` (generated by Tomcat) |
|---|---|
| `<%@page contentType="text/html; charset=UTF-8"%>` | `response.setContentType("text/html; charset=UTF-8");` |
| plain HTML: `<h1>Список перелетов:</h1>` | `out.write("<h1>Список перелетов:</h1>");` |
| `<c:forEach var="flight" items="${requestScope.flights}">` | a method with an object of the JSTL class `ForEachTag` and a `do { ... } while` loop |
| `${flight.id}`, `${flight.description}` | `proprietaryEvaluate("${flight.id}", ...)` — Expression Language calls `getId()` |
| `<%@include file="header.jsp" %>` | the header's code pasted into the same method (the include happens before the class is generated) |

**What Tomcat generated** from it — a part of the real class, taken from the Tomcat 9 container of `./run.sh web` (shortened; `// ...` marks removed lines, the comments are mine):

```java
// generated by Tomcat (Jasper), not written by hand
public final class flights_jsp extends org.apache.jasper.runtime.HttpJspBase ... {

  // Tomcat calls this method for every request to the page - like doGet() of a servlet
  public void _jspService(final javax.servlet.http.HttpServletRequest request,
                          final javax.servlet.http.HttpServletResponse response) ... {
      // <%@page contentType=...%>
      response.setContentType("text/html; charset=UTF-8");
      // ...
      // plain HTML becomes out.write(...)
      out.write("\t<h1>Список перелетов:</h1>\r\n");
      out.write("\t\t<ul>\r\n");
      // <c:forEach> becomes a method call
      if (_jspx_meth_c_005fforEach_005f0(_jspx_page_context))
        return;
      out.write("\t\t</ul>\r\n");
  }

  private boolean _jspx_meth_c_005fforEach_005f0(...) {
      // an object of the JSTL tag class does the looping
      org.apache.taglibs.standard.tag.rt.core.ForEachTag _jspx_th_c_005fforEach_005f0 = ...;
      _jspx_th_c_005fforEach_005f0.setVar("flight");
      _jspx_th_c_005fforEach_005f0.setItems(... "${requestScope.flights}" ...);
      int _jspx_eval_c_005fforEach_005f0 = _jspx_th_c_005fforEach_005f0.doStartTag();
      if (_jspx_eval_c_005fforEach_005f0 != javax.servlet.jsp.tagext.Tag.SKIP_BODY) {
        do {
          out.write("\t\t\t\t\t<a href=\"/tickets?flightId=");
          // ${flight.id} - Expression Language, calls flight.getId()
          out.write((java.lang.String) PageContextImpl.proprietaryEvaluate("${flight.id}", ...));
          out.write('"');
          out.write('>');
          out.write((java.lang.String) PageContextImpl.proprietaryEvaluate("${flight.description}", ...));
          out.write("</a>\r\n");
          // the next element of the list, or the end of the loop
          int evalDoAfterBody = _jspx_th_c_005fforEach_005f0.doAfterBody();
          if (evalDoAfterBody != javax.servlet.jsp.tagext.BodyTag.EVAL_BODY_AGAIN)
            break;
        } while (true);
      }
      // ...
  }
}
```

The [under the hood page](https://dmitryderkach.github.io/MVC_first_test_application/) shows the JSP and the generated class side by side, recorded by the CI on every deploy.

So "the controller forwards to the view" means: one servlet calls another servlet that Tomcat wrote for you. `<%@include file="header.jsp"%>` is pasted into the page **before** this code is generated (the `<c:if>` of the header is inside `_jspService` above), while `RequestDispatcher.include` runs another resource **at request time**.

### Cookies and the session

HTTP has no memory: every request stands alone. A **cookie** is a name and value the server asks the browser to keep and send back; a **session** keeps the data on the server and uses a cookie (`JSESSIONID`) only as the key:

```mermaid
sequenceDiagram
    autonumber
    participant B as Browser
    participant C as CookieServlet / SessionServlet
    participant T as Tomcat (session store)
    B->>C: GET /cookies (no Cookie header)
    C-->>B: 200 "1" + Set-Cookie: userId=1#59; Max-Age=900
    B->>C: GET /cookies + Cookie: userId=1
    C-->>B: 200 "1" (known browser, not counted again)
    B->>C: GET /sessions (no JSESSIONID)
    C->>T: req.getSession() → a new session, setAttribute("user", UserDto)
    C-->>B: 200 + Set-Cookie: JSESSIONID=…#59; HttpOnly
    B->>T: GET /flights + Cookie: JSESSIONID=…
    T->>T: finds the session, header.jsp: ${not empty sessionScope.user} → shows "Log out"
    B->>T: POST /logout + Cookie: JSESSIONID=…
    T->>T: LogoutServlet: session.invalidate()
    T-->>B: 302 Location: /flights (no button any more)
```

Tomcat creates **one** `CookieServlet` object for all requests and calls it from many threads at once — that's why its counter is an `AtomicInteger` and not an `int`.

### Redirect, forward, include

```mermaid
flowchart TB
    subgraph redirect["redirect (2 requests)"]
        direction LR
        R1["GET /dispatcher"] --> R2["302 Location: /flights"]
        R2 --> R3["browser: GET /flights"]
        R3 --> R4["200 the flights page<br/>(address bar: /flights)"]
    end
    subgraph forward["forward (1 request)"]
        direction LR
        F1["GET /dispatcher?mode=forward"] --> F2["DispatcherServlet<br/>.forward(/flights)"]
        F2 --> F3["FlightServlet<br/>.forward(flights.jsp)"]
        F3 --> F4["200 the flights page<br/>(address bar: /dispatcher)"]
    end
    subgraph include["include (1 request)"]
        direction LR
        I1["GET /dispatcher?mode=include"] --> I2["write 'before include'"]
        I2 --> I3["include(/flights) →<br/>FlightServlet forwards to JSP:<br/>buffer cleared, response closed"]
        I3 --> I4["write 'after include' - lost"]
    end
    redirect ~~~ forward ~~~ include
    classDef red fill:#FCE4E7,stroke:#D7263D,color:#14213D
    classDef green fill:#DFF2E7,stroke:#2E8B57,color:#14213D
    classDef violet fill:#EEE6F7,stroke:#6B3FA0,color:#14213D
    class R1,R2,R3,R4 red
    class F1,F2,F3,F4 green
    class I1,I2,I3,I4 violet
```

The include case is a real lesson hidden in the 2021 code: both lines written around the include **disappear** from the answer, because `/flights` itself forwards to its JSP, and a forward clears the response buffer and closes the response. Include is meant for fragments (like the header), not for pages that forward. The 2021 comment in `FlightServlet` — *"if the try block is removed, the stream won't be closed here on a redirect"* — is about the same thing: once a resource closes the response, nothing after it gets through.

### Registration: a form with a file

```mermaid
sequenceDiagram
    autonumber
    participant B as Browser
    participant R as RegistrationServlet
    participant U as UserService
    participant V as CreateUserValidator
    participant M as CreateUserMapper
    participant D as UserDao
    participant I as ImageService
    B->>R: POST /registration (multipart/form-data: name, birthday, …, image)
    R->>R: setCharacterEncoding("UTF-8"), getParameter(...), getPart("image") → CreateUserDto
    R->>U: create(dto)
    U->>V: isValid(dto) → every error at once
    alt there are errors
        U-->>R: throw ValidationException(errors)
        R-->>B: 200 the form again, errors in red
    else the data is valid
        U->>D: findByEmail(email) - not registered yet?
        U->>M: mapFrom(dto) → User (LocalDate, Role, Gender, users/‹random›-‹file name›)
        U->>D: save(user) → insert … RETURN_GENERATED_KEYS → id
        U->>I: upload(path, part.getInputStream()) → file in the picture storage
        R-->>B: 302 Location: /users?id=‹id›
        B->>R: GET /users?id=‹id› (UserServlet → users.jsp, pictures from /images/*)
    end
```

The answer to a successful POST is a **redirect** (POST–redirect–GET): if the user reloads the next page, the browser repeats the harmless GET, not the registration. The picture is not stored in the database — only its path; `ImageServlet` reads the file from disk when the browser asks for `/images/users/…`.

### Why this matters for Spring

Spring MVC doesn't replace any of this; it writes the repetitive parts for you. A Spring Boot web application still runs on Tomcat and still has a servlet — one `DispatcherServlet` for all URLs:

```mermaid
flowchart LR
    subgraph here["This repository"]
        direction LR
        T1["Tomcat 9"] --> S1["FlightServlet<br/>@WebServlet(#quot;/flights#quot;)"]
        S1 --> FS["FlightService.getInstance()"]
        FS --> FD["FlightDao<br/>(PreparedStatement)"]
        S1 --> J1["forward to<br/>/WEB-INF/jsp/flights.jsp"]
    end
    subgraph boot["Spring MVC"]
        direction LR
        T2["embedded Tomcat"] --> DS["DispatcherServlet"]
        DS --> C2["@Controller<br/>@GetMapping(#quot;/flights#quot;)"]
        C2 --> FS2["@Service (injected)"]
        FS2 --> FD2["@Repository /<br/>JdbcTemplate, JPA"]
        C2 --> J2["return #quot;flights#quot;<br/>ViewResolver → JSP / Thymeleaf"]
    end
    classDef tomcat fill:#E3EBFB,stroke:#1B4DB1,color:#14213D
    classDef controller fill:#DFF2E7,stroke:#2E8B57,color:#14213D
    classDef model fill:#FFF4D1,stroke:#E0A100,color:#14213D
    classDef view fill:#FCE4E7,stroke:#D7263D,color:#14213D
    class T1,T2 tomcat
    class S1,DS,C2 controller
    class FS,FD,FS2,FD2 model
    class J1,J2 view
```

| | This repository (2021) | Spring MVC / Spring Boot |
|---|---|---|
| Front door | One servlet per URL: `@WebServlet("/flights")` | One `DispatcherServlet`; your methods get `@GetMapping("/flights")` |
| Request data | `Long.valueOf(req.getParameter("flightId"))`, the 400 by hand | `@RequestParam Long flightId`, conversion and 400 by Spring |
| Model for the view | `req.setAttribute("flights", ...)` | `model.addAttribute("flights", ...)` |
| Choosing the view | `req.getRequestDispatcher(JspHelper.getPath("flights")).forward(req, resp)` | `return "flights";` — a `ViewResolver` adds the prefix and suffix |
| Services and DAOs | Singletons with `getInstance()` | `@Service`, `@Repository` beans, injected by the container |
| SQL | `PreparedStatement`, `ResultSet` → entity by hand, a new connection per call | `JdbcTemplate` + `RowMapper` or Spring Data JPA, a connection pool |
| DTO ↔ entity | `FlightService` builds `FlightDto`, `CreateUserMapper` builds `User` | the same idea (often MapStruct) |
| Validation | `CreateUserValidator` → `ValidationResult` → `ValidationException` | `@Valid` + Bean Validation annotations + `BindingResult` |
| File upload | `@MultipartConfig`, `Part` | `MultipartFile` |
| Session | `req.getSession().setAttribute("user", ...)` | the same `HttpSession`; Spring Security keeps the logged-in user there |

## Repository structure

```
run.sh, run.ps1                     # 2026: one command: web / runner / test / reset / stop
docker-compose.yml                  # 2026: PostgreSQL 18 (port 5434) + Tomcat 9.0.123 (port 8080)
.devcontainer/                      # 2026: GitHub Codespaces (JDK 17 + Docker, starts ./run.sh web)
.github/workflows/ci.yml            # 2026: tests + every run.sh mode on Java 11, 17 and 21; publishes the page
site/                               # 2026: the "under the hood" page (GitHub Pages) and capture.py that records it
docs/images/                        # 2026: screenshots for this README
MVC_Application_from_scratch/
├── src/
│   ├── Runner.java                 # console check of the layers, without a server
│   ├── servlet/                    # controllers: Flight, Ticket, Content, Cookie, Session, Dispatcher,
│   │                               #   Registration, Image (+ 2026: User, Logout)
│   ├── service/                    # FlightService, TicketService, UserService, ImageService
│   ├── dao/                        # Dao<K, T>, FlightDao, TicketDao, UserDao
│   ├── entity/                     # Flight, Ticket, User + enums FlightStatus, Role, Gender
│   ├── dto/                        # FlightDto, TicketDto, UserDto, CreateUserDto (+ 2026: ReadUserDto)
│   ├── mapper/, validator/         # CreateUserMapper; CreateUserValidator, ValidationResult, Error
│   ├── exception/, util/           # ValidationException; ConnectionManager, PropertiesUtil, JspHelper, LocalDateFormatter
│   └── resources/application.properties
├── WebContent/
│   ├── index.html                  # the start page (2026: every URL, grouped by lesson; was empty)
│   └── WEB-INF/jsp/                # flights, tickets, content, registration, header, footer (+ 2026: users)
├── db/                             # 2026: 01_schema.sql, 02_data.sql (flight_repository + users)
├── pictureStorage/users/           # 2026: two demo avatars (the uploaded pictures go to target/)
├── test/                           # 2026: JUnit 5 tests (DAO on PostgreSQL, the application on an embedded Tomcat)
├── pom.xml                         # 2026: Maven WAR build (the Eclipse layout is kept)
└── mvnw, mvnw.cmd, .mvn/           # 2026: Maven Wrapper
```

## How to run

**Requirements:**

- **JDK 11 or newer** (`java -version` must work, or `JAVA_HOME` must point to a JDK);
- **Docker** with Docker Compose v2 (`docker compose`), running. On Windows/macOS start Docker Desktop first.

Nothing else: Maven, the libraries and the PostgreSQL and Tomcat images are downloaded on the first run (needs internet once).

### One command

From the repository root:

```bash
./run.sh              # Linux, macOS, Git Bash on Windows
```

```powershell
.\run.ps1             # Windows PowerShell
```

This builds the application, starts **PostgreSQL 18** and **Tomcat 9** in Docker, recreates the database (the same data every time), walks through every lesson with `curl` — including a registration with a Cyrillic name and a picture — prints the SQL the application sent, and **leaves everything running**: open **<http://localhost:8080/>** in a browser.

All commands (the same for `run.ps1`):

| Command | What it does |
|---|---|
| `./run.sh` or `./run.sh web` | build, reset the database, (re)start PostgreSQL and Tomcat, call every URL, show the SQL |
| `./run.sh runner` | reset the database and run the console `Runner`: connection, `FlightDao`, `FlightService`, `TicketDao`, `TicketService`, saving a user |
| `./run.sh runner flightService` | one step of the `Runner` (`connection`, `flightDao`, `flightService`, `ticketDao`, `ticketService`, `saveUser`) |
| `./run.sh test` | reset the database and run the JUnit tests (34), Tomcat embedded in the test |
| `./run.sh reset` | recreate the tables and the data |
| `./run.sh stop` | stop and remove the containers and the database |

Example — parts of `./run.sh web`:

```
== curl http://localhost:8080/tickets?flightId=1 ==
...
		<h1>Купленные билеты</h1>
			<ul>
					<li>a1</li>
					<li>b1</li>
...
== curl -i http://localhost:8080/dispatcher ==
HTTP/1.1 302
Location: /flights
...
== curl -i -c cookies.txt -b cookies.txt http://localhost:8080/cookies ==
HTTP/1.1 200
Set-Cookie: userId=1; Max-Age=900; Expires=Sun, 15 Nov 2026 15:24:56 GMT
...
1

== curl -c cookies.txt -b cookies.txt http://localhost:8080/sessions ==
session id: 264BD6BF5F13D57A9497A940876B7341
new session: true
user in session: UserDto(id=25, mail=test@example.com)

== curl -i -F name=<Иван Петров> -F birthday=2000-01-31 -F image=@my-avatar.png ... http://localhost:8080/registration ==
HTTP/1.1 302
Location: /users?id=3

== curl http://localhost:8080/users?id=3   (where the registration redirected) ==
		<p id="registered">Пользователь #3 зарегистрирован.</p>
...
			<li id="user-3" style="background: #fff4d1">
				<b>Иван Петров</b>, ivan@example.com,

== PostgreSQL log: the SQL the application sent for these requests ==
LOG:  execute <unnamed>: select * from flight order by id
LOG:  execute <unnamed>: select * from ticket  where flight_id = $1 order by id
DETAIL:  Parameters: $1 = '1'
...
LOG:  execute <unnamed>: select * from users where email = $1
DETAIL:  Parameters: $1 = 'ivan@example.com'
LOG:  execute <unnamed>: insert into users (name, birthday, email, password, role, gender, image) values ($1, $2, $3, $4, $5, $6, $7)
DETAIL:  Parameters: $1 = 'Иван Петров', $2 = '2000-01-31', $3 = 'ivan@example.com', $4 = 'secret', $5 = 'USER', $6 = 'MALE', $7 = 'users/8883bc7b-my-avatar.png'
LOG:  execute <unnamed>: select * from users order by id

== Tomcat is running: open http://localhost:8080/ in a browser (./run.sh stop stops it) ==
```

### In the browser

With everything running (`./run.sh web`):

| URL | Handled by | What you see |
|---|---|---|
| <http://localhost:8080/> | Tomcat's `DefaultServlet` (`WebContent/index.html`) | the start page: every URL, grouped by lesson |
| <http://localhost:8080/flights> | `FlightServlet` → `flights.jsp` | 9 flights; each links to its tickets |
| <http://localhost:8080/flights?view=servlet> | `FlightServlet` | the same list written by the servlet itself (lesson 1) |
| <http://localhost:8080/tickets?flightId=1> | `TicketServlet` → `tickets.jsp` | the seats sold on flight 1 (`&view=servlet` — without JSP) |
| <http://localhost:8080/content> | `ContentServlet` → `content.jsp` | Expression Language, header and footer |
| <http://localhost:8080/cookies> | `CookieServlet` | the number of browsers seen in the last 15 minutes |
| <http://localhost:8080/sessions> | `SessionServlet` | the session id; after it every page shows **Log out** |
| <http://localhost:8080/dispatcher> | `DispatcherServlet` | redirect to `/flights`; `?mode=forward`, `?mode=include` |
| <http://localhost:8080/registration> | `RegistrationServlet` → `registration.jsp` | the form; a successful registration opens `/users` |
| <http://localhost:8080/users> | `UserServlet` → `users.jsp` | everybody registered, with avatars |
| <http://localhost:8080/images/users/demo-anna.png> | `ImageServlet` | a picture from the storage |

![The start page: every URL of the application, grouped by lesson](docs/images/start-page.png)

The list of flights (`/flights`) after `/sessions` put a user into the session — `header.jsp` shows the **Log out** button:

![The flights page with the Log out button](docs/images/flights.png)

The registration form with mistakes — the validator reports all of them at once:

![The registration form with validation errors](docs/images/registration-errors.png)

After a registration — the new user is highlighted, the avatar comes from `ImageServlet`:

![The users page after a registration](docs/images/users.png)

### In GitHub Codespaces

Click **[Open in GitHub Codespaces](https://codespaces.new/DmitryDerkach/MVC_first_test_application?quickstart=1)**. The first start takes a few minutes (it builds a machine with JDK 17 and Docker); then `./run.sh web` runs by itself and port 8080 opens in the browser. Every command from the table works in the codespace terminal. Codespaces are free for personal accounts within GitHub's monthly quota; stop or delete the codespace when you are done.

### Without the scripts

```bash
docker compose up -d --wait db           # PostgreSQL on port 5434; creates the tables on the first start
cd MVC_Application_from_scratch
./mvnw package                           # tests + target/mvc-app.war + target/pictureStorage (Windows: .\mvnw.cmd ...)
cd ..
docker compose up -d --wait              # + Tomcat 9 with target/mvc-app/ as the ROOT application
docker compose logs db                   # every SQL statement
docker compose down -v                   # stop and delete the database
```

The console `Runner`: `cd MVC_Application_from_scratch && ./mvnw -q compile exec:java` (all steps) or `./mvnw -q compile exec:java -Dexec.args=flightService` (one step).

To deploy `MVC_Application_from_scratch/target/mvc-app.war` to **your own Tomcat 9** (Tomcat 10+ won't load it: it uses `jakarta.servlet` instead of `javax.servlet`), copy it to `webapps/ROOT.war` — the pages link to absolute paths like `/flights`, so the application must be the root one. Start Tomcat with `-Dimage.base.url=<a folder for pictures>` (a copy of `pictureStorage/`).

### Your own PostgreSQL

The settings are in `src/resources/application.properties` (`localhost:5434`, `postgres`/`postgres`). Any of them can be overridden with a system property, without editing the file: `-Ddb.url=jdbc:postgresql://localhost:5432/flight_repository -Ddb.user=... -Ddb.password=...` — for Tomcat in `CATALINA_OPTS`, for the tests `./mvnw test -Ddb.url=...`. Create the database with `db/01_schema.sql` and `db/02_data.sql`.

### From an IDE

- **IntelliJ IDEA:** *File → Open* → `MVC_Application_from_scratch/pom.xml` → *Open as Project*; enable annotation processing (Lombok) if asked. The tests and `Runner` run directly when the database is up (`./run.sh reset`). For the web application use `./run.sh web`, or a Tomcat 9 run configuration with the context path `/`.
- **Eclipse** (as in 2021): *File → Import → Maven → Existing Maven Projects*, install Lombok into Eclipse, *Run As → Run on Server* on a Tomcat 9 server with the context root `/`.

### Troubleshooting

| Problem | Fix |
|---|---|
| `docker compose` fails to connect to Docker | Start Docker Desktop (or the Docker service) and wait until it's running. |
| Port 8080 or 5434 is already in use | `TOMCAT_PORT=8081 ./run.sh web` and/or `DB_PORT=5435 ./run.sh web` (PowerShell: `$env:TOMCAT_PORT = "8081"; .\run.ps1 web`). Use the same variables for the other commands: the scripts pass the port to the tests and `Runner` too. |
| `Connection refused` in the tests or the `Runner` | The database is not running: `./run.sh reset` starts it. |
| `./run.sh: Permission denied` | `bash run.sh`, or `chmod +x run.sh MVC_Application_from_scratch/mvnw` once. |
| `.\run.ps1 cannot be loaded because running scripts is disabled` | Run it as `powershell -ExecutionPolicy Bypass -File .\run.ps1`. |
| Lombok errors (`cannot find symbol getId`) in an IDE | Enable annotation processing / install the Lombok plugin. Maven builds work without it. |

## 2026 clean-up

In 2026 I ran the original code on Tomcat 9 against the flight database and fixed what I found. Every change in the code is marked with a `// fix 2026: ...` comment (`<%-- fix 2026 --%>` in JSP), additions that are not fixes with `// 2026: ...`; class descriptions in Russian (`/* Описание (2026): ... */`) were added at the top of every class.

**Bugs fixed:**

- **The flights pages answered 500.** The enum had a typo, `SHEDULED`; the flight database (fixed in the JDBC repository) says `SCHEDULED`, and `FlightStatus.valueOf` threw for flights 7 and 8. Now `SCHEDULED`.
- **A file upload could write anywhere on the server.** The file name sent by the browser was glued to the picture folder as is: a name like `../../usr/local/tomcat/webapps/x.jpg` put the file into Tomcat's own folder (I checked it in Docker) — with a `.jsp` that would run someone else's code. Now only the last part of the name is kept, and `ImageService` refuses any path that leaves the storage, for writing and for reading.
- **Two users with the same picture name overwrote each other's picture.** Every stored name now gets a short random prefix (`users/8883bc7b-my-avatar.png`).
- **Cyrillic text from the form was garbled:** `Дмитрий` was saved as `ÐÐ¼Ð¸ÑÑÐ¸Ð¹` (the form is UTF-8, Tomcat read it as ISO-8859-1). `doPost` now calls `setCharacterEncoding("UTF-8")` first.
- **Registration crashed with 500** when no picture was chosen (`NullPointerException`, or `Is a directory` for an empty file input), for a gender or role outside the enums (`Gender.valueOf(...) == null` never worked: `valueOf` throws), for an email that was already registered (the unique constraint), and for values longer than the table's columns. All of these are now messages on the form. Empty name, email and password were accepted; a picture could be any file — now they are checked too. The picture is written to disk only after the database row is saved.
- **After a registration the browser landed on a 404:** the redirect went to `/login`, which doesn't exist in this project. It now goes to a new page `/users` with the new user highlighted.
- **The Log out button led to a 404** (`/logout` did not exist): a minimal `LogoutServlet` invalidates the session.
- **`/cookies` showed nothing:** `writer.write(int)` writes the character with that code (U+0001), not the number.
- **`/tickets` without `flightId` or with a non-number answered 500** — now 400.
- **`ImageServlet`** didn't find pictures with spaces or Cyrillic in the name (`getRequestURI()` is not decoded) and cut `/images` out of file names too (`replace`); it sent every picture as `application/octet-stream`, so a browser downloaded it instead of showing it. Now `getPathInfo()` and the real MIME type.
- **User names are HTML-escaped** on the new users page (`<c:out>`), so a name like `<script>…</script>` is shown, not run.
- **The lists came in a random order** after any update (no `order by`).
- **The DAO stubs were finished.** 13 methods were left as IDE stubs (`// TODO Auto-generated method stub`): `findById` returned `null` instead of an `Optional`, `save` / `update` / `delete` did nothing. `FlightDao`, `TicketDao` and `UserDao` now implement the whole `Dao` interface (and `UserDao.findByEmail` for the registration).
- **Dead code restored:** the first versions of `FlightServlet` and `TicketServlet` that wrote HTML themselves (`?view=servlet`), the forward and include of `DispatcherServlet` (`?mode=forward|include`), and every commented-out step of `Runner` (`./run.sh runner [step]`).
- **Personal and environment data:** the absolute path `C:\repositories\MVC_from_scratch\...` and the local database login → relative paths and the `postgres`/`postgres` container; the test address `test@gamil.com` (a real domain) → `test@example.com`. The old values stay in the Git history.
- **Pictures:** the two pictures in `pictureStorage/users/` and the one embedded into `registration.jsp` as base64 (22 KB) were images from the internet with no known author or license; they are replaced with two avatars drawn in 2026.

**One command and tests:**

- **Maven** (`pom.xml`, WAR packaging, the original Eclipse layout `src/` + `WebContent/` kept) + Maven Wrapper instead of an Eclipse project with jars copied into `WEB-INF/lib`: `lombok.jar` (1.18.22 → 1.18.48), `postgresql-42.2.18.jar` (→ 42.7.14), `jstl-1.2.jar`. Tomcat 8.5 is end-of-life; the project now runs on **Tomcat 9.0.123** (the newest line with the same `javax.servlet` API).
- **The database in the repository:** `db/01_schema.sql` and `02_data.sql` — the flight database of the JDBC repository plus the `users` table. Its 2021 script was never committed; the columns are restored from `UserDao`.
- `run.sh` / `run.ps1` with the modes `web`, `runner`, `test`, `reset`, `stop`; PostgreSQL and Tomcat in Docker (`docker-compose.yml`), the database reset before every run; PostgreSQL logs every statement, so `./run.sh web` shows the SQL behind each page.
- **JUnit 5 tests** (34): the three DAOs and the services on the real database; the whole application on an **embedded Tomcat** with real JSP compilation (every URL, the upload, the validation, the session, the path check, the escaping). I checked with mutations that the tests fail when any of the fixes is reverted (37 mutations, one per fix).
- **CI:** GitHub Actions runs the tests and every `run.sh` mode on Java 11, 17 and 21, and checks the answers with `curl`.
- **Codespaces** (`.devcontainer/`) and the **"under the hood" page** on GitHub Pages: the CI records real requests, responses, SQL and the generated JSP class from this code on every deploy (`site/capture.py`).
- `WebContent/index.html` was empty; it is now a start page with every URL. The browser tab titles said `Insert title here`.
- **Housekeeping:** removed the Eclipse project files, the leftovers of a JSF facet (`faces-config.xml`, `.tern-project`) and the jars from Git.
- **Typos fixed** in identifiers (`INSTANSE` → `INSTANCE`, `getInstanse` / `getInstace` → `getInstance`, `arrivalAirpotrCode` → `arrivalAirportCode`, `SHEDULED` → `SCHEDULED`) and in comments (`переписываеи` → `переписываем`, `Тустринг` / `Эквивалс` → `toString` / `equals`, a broken `<>` tag in a commented-out form).

The rest of the code is intentionally left as I wrote it in 2021.

### Known issues (left as-is)

- **Passwords are stored as plain text** and the login of this stage (`LoginServlet`) compares the password in the database as it is — the course adds real authentication in the final project. Don't reuse a real password in the demo.
- **No connection pool:** every DAO call opens a new database connection (the pool was a JDBC lesson). Fine for a demo, slow under load.
- The pages link to absolute paths (`/flights`, `/tickets?...`), so the application works only as the root application of Tomcat (context path `/`), as it was deployed from Eclipse.
- A successful registration doesn't log the user in, and a failed one shows an empty form again (the entered values are not kept).
- `ImageServlet` copies a picture byte by byte (`read()` / `write(int)`), slow for big files; the upload has no size limit.
- `ContentServlet` puts a map of flights into the session that no page reads; a few unused imports and variables (`formatter` in `Runner`) are still there.
- `/dispatcher?mode=include` loses the text around the include — see [Redirect, forward, include](#redirect-forward-include); it is kept as the course wrote it because it shows how forward and include interact.

## Credits

The demo avatars in `pictureStorage/users/` were drawn for this repository in 2026. The flights, tickets and passengers are the course's test data (the PostgreSQL course, practice 2); the demo users are fictional.
