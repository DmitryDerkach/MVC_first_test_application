#!/usr/bin/env bash
# 2026: one-command run of the MVC application (Linux, macOS, Git Bash on Windows). Needs JDK 11+ and Docker.
#   ./run.sh                  the same as ./run.sh web
#   ./run.sh web              build the application, start PostgreSQL + Tomcat 9 in Docker with a fresh database,
#                             walk through every lesson with curl, show the SQL the application sent,
#                             and leave everything running: open http://localhost:8080/ in a browser
#   ./run.sh runner [step]    the console Runner (layers without a server): all steps, or one of
#                             connection, flightDao, flightService, ticketDao, ticketService, saveUser
#   ./run.sh test             JUnit tests: DAO and services on the database, servlets and JSP on an embedded Tomcat
#   ./run.sh reset            recreate the tables and the data (01_schema.sql + 02_data.sql)
#   ./run.sh stop             stop and remove the containers and the database
# The database is reset before web, runner and test, so the output is the same every time.
# TOMCAT_PORT=8081 ./run.sh web uses another port if 8080 is taken.
set -euo pipefail
cd "$(dirname "$0")"

PORT="${TOMCAT_PORT:-8080}"
URL="http://localhost:$PORT"
APP=MVC_Application_from_scratch
# programs outside Docker (the tests, Runner) reach the database on the published port
DB_URL="jdbc:postgresql://localhost:${DB_PORT:-5434}/flight_repository"

# Git Bash would rewrite container paths (/docker-entrypoint-initdb.d) into Windows paths; docker commands only
docker_cmd() { MSYS_NO_PATHCONV=1 docker "$@"; }

build() { (cd "$APP" && ./mvnw -B -q "$@"); }

title() { printf '\n\033[1;36m== %s ==\033[0m\n' "$*"; }

show() {
  title "curl $*"
  curl -sS "$@"
  echo
}

reset_db() {
  docker_cmd compose up -d --wait db
  docker_cmd compose exec -T db psql -q -v ON_ERROR_STOP=1 -U postgres -d flight_repository \
    -f /docker-entrypoint-initdb.d/01_schema.sql -f /docker-entrypoint-initdb.d/02_data.sql
  echo "Database flight_repository is reset (port ${DB_PORT:-5434})"
}

web() {
  # uploaded avatars of earlier runs go away together with their users
  rm -rf "$APP/target/pictureStorage"
  build package -DskipTests
  # fresh containers: the logs below then hold only this run (the data lives in a volume and is reset next)
  docker_cmd compose up -d --force-recreate --wait
  reset_db
  local jar tmp
  tmp="$(mktemp -d)"
  jar="$tmp/cookies.txt"
  trap 'rm -rf "$tmp"' RETURN

  # login stage: AuthorizationFilter sends everyone without a session to /login, only /login, /registration
  # and /images are open. First an anonymous request, then the login of a demo user (02_data.sql)
  show -i "$URL/flights"
  show -i -c "$jar" -b "$jar" -d "email=anna@example.com" -d "password=anna2021" "$URL/login"
  show -b "$jar" "$URL/flights"
  show -b "$jar" "$URL/tickets?flightId=1"
  show -i -b "$jar" "$URL/dispatcher"
  show -b "$jar" "$URL/dispatcher?mode=include"
  show -i -c "$jar" -b "$jar" "$URL/cookies"
  show -i -c "$jar" -b "$jar" "$URL/cookies"
  show -b "$jar" "$URL/sessions"
  title "curl -b cookies.txt $URL/flights   (the session has the logged-in user: the header shows Log out)"
  curl -sS -b "$jar" "$URL/flights" | grep -A2 '<form'
  # the name goes through a file: curl on Windows would turn a Cyrillic command-line argument into "??????"
  printf '%s' 'Иван Петров' > "$tmp/name.txt"
  title "curl -i -F name=<Иван Петров> -F birthday=2000-01-31 -F image=@my-avatar.png ... $URL/registration"
  local answer location
  answer="$(curl -sS -i -F "name=<$tmp/name.txt" -F birthday=2000-01-31 -F email=ivan@example.com -F password=secret \
    -F role=USER -F gender=MALE -F "image=@$APP/pictureStorage/users/demo-oleg.png;filename=my-avatar.png;type=image/png" \
    "$URL/registration")"
  printf '%s\n' "$answer" | grep -iE '^(HTTP|location)'
  location="$(printf '%s\n' "$answer" | tr -d '\r' | sed -n 's/^[Ll]ocation: //p')"
  title "curl $URL$location   (where the registration redirected)"
  curl -sS -b "$jar" "$URL$location" | grep -E '<li|<b>|<p id' || true
  title "PostgreSQL log: the SQL the application sent for these requests"
  docker_cmd compose logs --no-log-prefix db | grep -F '[PostgreSQL JDBC Driver]' | grep -E 'execute|DETAIL' \
    | sed -e 's/^\[PostgreSQL JDBC Driver\] //' || true
  title "Tomcat is running: open $URL/ in a browser (./run.sh stop stops it)"
}

runner() {
  reset_db
  build compile
  if [ $# -gt 0 ]; then
    build exec:java -Ddb.url="$DB_URL" -Dexec.args="$1"
  else
    build exec:java -Ddb.url="$DB_URL"
  fi
}

case "${1:-web}" in
  web)    web ;;
  runner) shift; runner "$@" ;;
  test)   reset_db; (cd "$APP" && ./mvnw -B test -Ddb.url="$DB_URL") ;;
  reset)  reset_db ;;
  stop)   docker_cmd compose down -v ;;
  *)
    echo "Unknown command: $1 (expected: web, runner [step], test, reset, stop)" >&2
    exit 1
    ;;
esac
