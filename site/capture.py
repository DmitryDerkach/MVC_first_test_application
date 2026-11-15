"""2026: records real HTTP exchanges for the "under the hood" page (site/index.html).

Needs ./run.sh web to have run (Tomcat on port 8080, PostgreSQL with log_statement=all, a fresh database).
Sends every request over a plain TCP socket and saves, for each one:
  - the exact bytes of the request and the response (a binary body is replaced by a short note);
  - the SQL statements PostgreSQL received while the request was handled (from the container log);
and, once, the Java source that Tomcat's Jasper generated from WEB-INF/jsp/flights.jsp.
Everything goes to site/captures.js. The GitHub Pages job in .github/workflows/ci.yml runs it on every deploy,
so the page always shows what the current code does.

Usage: python3 site/capture.py [tomcat_port]
"""
import datetime
import json
import os
import pathlib
import re
import socket
import subprocess
import sys
import time
import uuid

HERE = pathlib.Path(__file__).resolve().parent
ROOT = HERE.parent
PORT = int(sys.argv[1]) if len(sys.argv) > 1 else 8080
AGENT = "User-Agent: capture.py (mvc-from-scratch)\r\n"
APP_LOG_PREFIX = "[PostgreSQL JDBC Driver] "
JSP_SOURCE = "/usr/local/tomcat/work/Catalina/localhost/ROOT/org/apache/jsp/WEB_002dINF/jsp/flights_jsp.java"


def exchange(request: bytes) -> bytes:
    """Sends the raw request and reads until the server closes the connection."""
    with socket.create_connection(("localhost", PORT), timeout=10) as sock:
        sock.sendall(request)
        chunks = []
        while True:
            chunk = sock.recv(65536)
            if not chunk:
                return b"".join(chunks)
            chunks.append(chunk)


def get(path, extra=""):
    return (f"GET {path} HTTP/1.1\r\nHost: localhost:{PORT}\r\n{AGENT}"
            f"Accept: */*\r\n{extra}Connection: close\r\n\r\n").encode()


def post(path, extra=""):
    return (f"POST {path} HTTP/1.1\r\nHost: localhost:{PORT}\r\n{AGENT}{extra}"
            f"Content-Length: 0\r\nConnection: close\r\n\r\n").encode()


def multipart(fields, image=None):
    """A registration form as a browser sends it. Returns (request bytes, the same request for display)."""
    boundary = "----capture" + uuid.uuid4().hex[:16]
    parts, shown = [], []
    for name, value in fields:
        part = f"--{boundary}\r\nContent-Disposition: form-data; name=\"{name}\"\r\n\r\n{value}\r\n".encode()
        parts.append(part)
        shown.append(part)
    if image:
        file_name, content = image
        head = (f"--{boundary}\r\nContent-Disposition: form-data; name=\"image\"; filename=\"{file_name}\"\r\n"
                f"Content-Type: image/png\r\n\r\n").encode()
        parts.append(head + content + b"\r\n")
        shown.append(head + f"[{len(content)} bytes of a PNG picture]".encode() + b"\r\n")
    end = f"--{boundary}--\r\n".encode()
    body, shown_body = b"".join(parts) + end, b"".join(shown) + end
    head = (f"POST /registration HTTP/1.1\r\nHost: localhost:{PORT}\r\n{AGENT}"
            f"Content-Type: multipart/form-data; boundary={boundary}\r\nContent-Length: {len(body)}\r\n"
            f"Connection: close\r\n\r\n").encode()
    return head + body, head + shown_body


def compose(*args):
    return subprocess.run(["docker", "compose", *args], cwd=ROOT, capture_output=True, text=True,
                          encoding="utf-8", errors="replace", timeout=120).stdout


def db_log():
    return compose("logs", "--no-log-prefix", "db").splitlines()


def sql_since(lines_before):
    """SQL that the application sent after the first lines_before lines of the database log."""
    time.sleep(0.4)  # PostgreSQL writes its log asynchronously
    out = []
    for line in db_log()[lines_before:]:
        if line.startswith(APP_LOG_PREFIX):
            text = line[len(APP_LOG_PREFIX):]
            text = re.sub(r"^LOG:\s+execute <unnamed>: ", "", text)
            text = re.sub(r"^DETAIL:\s+Parameters: ", "  -- parameters: ", text)
            out.append(text)
    return out


def shown_response(response: bytes) -> str:
    head, _, body = response.partition(b"\r\n\r\n")
    if b"content-type: image/" in head.lower():
        return (head + b"\r\n\r\n").decode() + f"[{len(body)} bytes of the PNG file]"
    return response.decode("utf-8", errors="replace")


def commit():
    sha = os.environ.get("GITHUB_SHA")
    if sha:
        return sha[:7]
    try:
        return subprocess.run(["git", "rev-parse", "--short", "HEAD"], cwd=ROOT, capture_output=True,
                              text=True, timeout=10).stdout.strip()
    except (OSError, subprocess.SubprocessError):
        return ""


def cookie_from(response: bytes, name: str) -> str:
    match = re.search(rb"Set-Cookie: (" + name.encode() + rb"=[^;\r\n]+)", response)
    return match.group(1).decode() if match else ""


def main():
    avatar = (ROOT / "MVC_Application_from_scratch" / "pictureStorage" / "users" / "demo-oleg.png").read_bytes()
    scenarios = []
    state = {}

    def record(sid, group, title, handler, request, shown=None):
        before = len(db_log())
        response = exchange(request)
        scenarios.append({
            "id": sid, "group": group, "title": title, "handler": handler,
            "request": (shown or request).decode("utf-8", errors="replace"),
            "response": shown_response(response),
            "sql": sql_since(before),
        })
        status_line = response.split(b"\r\n", 1)[0].decode()
        print(f"{sid:16} {status_line}")
        return response

    record("flights", "layers", "GET /flights - the list of flights", "FlightServlet -> flights.jsp", get("/flights"))
    record("tickets", "layers", "GET /tickets?flightId=1 - tickets of one flight", "TicketServlet -> tickets.jsp",
           get("/tickets?flightId=1"))
    record("flights-servlet", "layers", "GET /flights?view=servlet - HTML written by the servlet itself",
           "FlightServlet (no JSP)", get("/flights?view=servlet"))
    record("content", "layers", "GET /content - Expression Language", "ContentServlet -> content.jsp", get("/content"))
    record("tickets-bad", "layers", "GET /tickets?flightId=abc - a wrong parameter", "TicketServlet -> 400",
           get("/tickets?flightId=abc"))

    first = record("cookies-new", "state", "GET /cookies - a new browser", "CookieServlet", get("/cookies"))
    record("cookies-back", "state", "GET /cookies - the same browser comes back with its cookie", "CookieServlet",
           get("/cookies", f"Cookie: {cookie_from(first, 'userId')}\r\n"))
    session = record("sessions", "state", "GET /sessions - a user goes into the session", "SessionServlet",
                     get("/sessions"))
    state["session"] = cookie_from(session, "JSESSIONID")
    record("flights-session", "state", "GET /flights with the session cookie - the header shows Log out",
           "FlightServlet -> flights.jsp (+ header.jsp)", get("/flights", f"Cookie: {state['session']}\r\n"))
    record("logout", "state", "POST /logout - the session is removed", "LogoutServlet",
           post("/logout", f"Cookie: {state['session']}\r\n"))

    record("redirect", "dispatch", "GET /dispatcher - redirect", "DispatcherServlet: sendRedirect", get("/dispatcher"))
    record("forward", "dispatch", "GET /dispatcher?mode=forward", "DispatcherServlet -> forward -> FlightServlet -> JSP",
           get("/dispatcher?mode=forward"))
    record("include", "dispatch", "GET /dispatcher?mode=include", "DispatcherServlet -> include -> FlightServlet -> JSP",
           get("/dispatcher?mode=include"))

    record("register-form", "register", "GET /registration - the form", "RegistrationServlet.doGet -> registration.jsp",
           get("/registration"))
    request, shown = multipart([("name", "Мария Иванова"), ("birthday", "1999-12-31"), ("email", "maria@example.com"),
                                ("password", "secret"), ("role", "USER"), ("gender", "FEMALE")],
                               ("my-avatar.png", avatar))
    registered = record("register", "register", "POST /registration - a valid form with a picture",
                        "RegistrationServlet.doPost -> UserService -> UserDao + ImageService", request, shown)
    location = re.search(rb"Location: (\S+)", registered).group(1).decode()
    request, shown = multipart([("name", "Петр"), ("birthday", "31.12.1999"), ("email", "maria@example.com"),
                                ("password", "secret"), ("role", "USER"), ("gender", "OTHER")])
    record("register-error", "register", "POST /registration - a form with mistakes",
           "RegistrationServlet.doPost -> CreateUserValidator -> registration.jsp", request, shown)
    users = record("users", "register", f"GET {location} - where the registration redirected",
                   "UserServlet -> users.jsp", get(location))
    image = re.search(rb'id="user-\d+" style[^>]*>\s*(?:<%--.*?--%>\s*)?<img src="(/images/[^"]+)"', users, re.S)
    record("image", "register", "GET the uploaded picture", "ImageServlet (/images/*)",
           get(image.group(1).decode() if image else "/images/users/demo-anna.png"))
    record("missing", "register", "GET /login - no servlet for this URL", "Tomcat -> 404", get("/login"))

    jsp_java = compose("exec", "-T", "tomcat", "cat", JSP_SOURCE)
    data = {
        "captured_at": datetime.datetime.now(datetime.timezone.utc).strftime("%Y-%m-%d %H:%M UTC"),
        "where": "GitHub Actions" if os.environ.get("GITHUB_ACTIONS") else "a local run",
        "commit": commit(),
        "scenarios": scenarios,
        "jsp_java": jsp_java,
    }
    out = HERE / "captures.js"
    out.write_text("// generated by site/capture.py - real requests, responses and SQL, do not edit by hand\n"
                   "window.CAPTURES = " + json.dumps(data, ensure_ascii=False, indent=1) + ";\n",
                   encoding="utf-8", newline="\n")
    print(f"saved {len(scenarios)} exchanges, {sum(len(s['sql']) for s in scenarios)} SQL lines and "
          f"{len(jsp_java.splitlines())} lines of flights_jsp.java to {out}")


if __name__ == "__main__":
    main()
