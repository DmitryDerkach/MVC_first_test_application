# 2026: one-command run of the MVC application (Windows PowerShell). Needs JDK 11+ and Docker.
#   .\run.ps1                  the same as .\run.ps1 web
#   .\run.ps1 web              build the application, start PostgreSQL + Tomcat 9 in Docker with a fresh database,
#                              walk through every lesson with curl, show the SQL the application sent,
#                              and leave everything running: open http://localhost:8080/ in a browser
#   .\run.ps1 runner [step]    the console Runner (layers without a server): all steps, or one of
#                              connection, flightDao, flightService, ticketDao, ticketService, saveUser
#   .\run.ps1 test             JUnit tests: DAO and services on the database, servlets and JSP on an embedded Tomcat
#   .\run.ps1 reset            recreate the tables and the data (01_schema.sql + 02_data.sql)
#   .\run.ps1 stop             stop and remove the containers and the database
# The database is reset before web, runner and test, so the output is the same every time.
# $env:TOMCAT_PORT = "8081" before .\run.ps1 web uses another port if 8080 is taken.
param(
    [string]$Command = "web",
    [string]$Step = ""
)
# No $ErrorActionPreference = "Stop": Windows PowerShell 5.1 would treat docker's progress output on stderr
# as an error. Each step's exit code is checked instead.
$script:code = 0

function Invoke-Step([scriptblock]$Block) {
    if ($script:code -ne 0) { return }
    & $Block
    $script:code = $LASTEXITCODE
}

function Write-Title([string]$Text) {
    Write-Host ""
    Write-Host "== $Text ==" -ForegroundColor Cyan
}

function Invoke-Curl([string[]]$CurlArgs) {
    Write-Title ("curl " + ($CurlArgs -join " "))
    Invoke-Step { curl.exe -sS @CurlArgs }
    Write-Host ""
}

function Reset-Database {
    Invoke-Step { docker compose up -d --wait db }
    Invoke-Step { docker compose exec -T db psql -q -v ON_ERROR_STOP=1 -U postgres -d flight_repository `
        -f /docker-entrypoint-initdb.d/01_schema.sql -f /docker-entrypoint-initdb.d/02_data.sql }
    if ($script:code -eq 0) {
        $dbPort = if ($env:DB_PORT) { $env:DB_PORT } else { "5434" }
        Write-Host "Database flight_repository is reset (port $dbPort)"
    }
}

function Invoke-Maven([string[]]$MavenArgs) {
    Push-Location MVC_Application_from_scratch
    try { Invoke-Step { .\mvnw.cmd -B -q @MavenArgs } } finally { Pop-Location }
}

$port = if ($env:TOMCAT_PORT) { $env:TOMCAT_PORT } else { "8080" }
$url = "http://localhost:$port"
# programs outside Docker (the tests, Runner) reach the database on the published port
$dbUrl = "-Ddb.url=jdbc:postgresql://localhost:" + $(if ($env:DB_PORT) { $env:DB_PORT } else { "5434" }) + "/flight_repository"

# Java, curl and psql print UTF-8; let the console decode it as UTF-8 too (restored at the end)
$originalEncoding = [Console]::OutputEncoding
try { [Console]::OutputEncoding = New-Object System.Text.UTF8Encoding $false } catch { }

# run from the repository folder, and return the caller to their folder at the end
Push-Location $PSScriptRoot
$tmp = Join-Path ([IO.Path]::GetTempPath()) ("mvc-from-scratch-" + [Guid]::NewGuid().ToString("N"))
try {
    switch ($Command) {
        "web" {
            # uploaded avatars of earlier runs go away together with their users
            Remove-Item -Recurse -Force MVC_Application_from_scratch\target\pictureStorage -ErrorAction SilentlyContinue
            Invoke-Maven @("package", "-DskipTests")
            # fresh containers: the logs below then hold only this run (the data lives in a volume and is reset next)
            Invoke-Step { docker compose up -d --force-recreate --wait }
            Reset-Database
            if ($script:code -ne 0) { break }
            New-Item -ItemType Directory $tmp | Out-Null
            $jar = Join-Path $tmp "cookies.txt"

            Invoke-Curl @("$url/flights")
            Invoke-Curl @("$url/tickets?flightId=1")
            Invoke-Curl @("-i", "$url/dispatcher")
            Invoke-Curl @("$url/dispatcher?mode=include")
            Invoke-Curl @("-i", "-c", $jar, "-b", $jar, "$url/cookies")
            Invoke-Curl @("-i", "-c", $jar, "-b", $jar, "$url/cookies")
            Invoke-Curl @("-c", $jar, "-b", $jar, "$url/sessions")
            Write-Title "curl -b cookies.txt $url/flights   (the session has a user now: the header shows Log out)"
            curl.exe -sS -b $jar "$url/flights" | Select-String -Pattern '<form|<button|</form' | ForEach-Object { $_.Line }

            # "Ivan Petrov" in Cyrillic: this script is ASCII-only (Windows PowerShell 5.1 reads scripts without a BOM
            # as ANSI), and curl.exe would turn Cyrillic arguments into "??????" - so the name is built from character
            # codes and sent from a UTF-8 file
            $name = (-join [char[]](0x418, 0x432, 0x430, 0x43D)) + " " + (-join [char[]](0x41F, 0x435, 0x442, 0x440, 0x43E, 0x432))
            $nameFile = Join-Path $tmp "name.txt"
            [IO.File]::WriteAllText($nameFile, $name, (New-Object System.Text.UTF8Encoding $false))
            Write-Title "curl -i -F name=<$name> -F birthday=2000-01-31 -F image=@my-avatar.png ... $url/registration"
            $answer = curl.exe -sS -i -F "name=<$nameFile" -F birthday=2000-01-31 -F email=ivan@example.com -F password=secret `
                -F role=USER -F gender=MALE `
                -F "image=@MVC_Application_from_scratch/pictureStorage/users/demo-oleg.png;filename=my-avatar.png;type=image/png" `
                "$url/registration"
            $answer | Select-String -Pattern '^(HTTP|location)' | ForEach-Object { $_.Line }
            $location = ($answer | Select-String -Pattern '^[Ll]ocation: (.+)$' | ForEach-Object { $_.Matches[0].Groups[1].Value.Trim() }) | Select-Object -First 1
            Write-Title "curl $url$location   (where the registration redirected)"
            curl.exe -sS "$url$location" | Select-String -Pattern '<li|<b>|<p id' | ForEach-Object { $_.Line }

            Write-Title "PostgreSQL log: the SQL the application sent for these requests"
            docker compose logs --no-log-prefix db |
                Where-Object { $_.StartsWith('[PostgreSQL JDBC Driver]') -and $_ -match 'execute|DETAIL' } |
                ForEach-Object { $_.Replace('[PostgreSQL JDBC Driver] ', '') }
            Write-Title "Tomcat is running: open $url/ in a browser (.\run.ps1 stop stops it)"
        }
        "runner" {
            Reset-Database
            Invoke-Maven @("compile")
            if ($Step) { Invoke-Maven @("exec:java", $dbUrl, "-Dexec.args=$Step") } else { Invoke-Maven @("exec:java", $dbUrl) }
        }
        "test" {
            Reset-Database
            Push-Location MVC_Application_from_scratch
            try { Invoke-Step { .\mvnw.cmd -B test $dbUrl } } finally { Pop-Location }
        }
        "reset" {
            Reset-Database
        }
        "stop" {
            Invoke-Step { docker compose down -v }
        }
        default {
            Write-Host "Unknown command: $Command (expected: web, runner [step], test, reset, stop)"
            $script:code = 1
        }
    }
} finally {
    Remove-Item -Recurse -Force $tmp -ErrorAction SilentlyContinue
    Pop-Location
    try { [Console]::OutputEncoding = $originalEncoding } catch { }
}
exit $script:code
