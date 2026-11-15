-- База перелётов flight_repository для MVC-приложения (добавлено в 2026).
-- В 2021 база уже была создана вручную на практиках курса PostgreSQL (dmdev) и JDBC, поэтому скриптов в
-- репозитории не было. Здесь та же база, что в https://github.com/DmitryDerkach/JDBC (JDBC_Practice/db),
-- плюс таблица users для регистрации (в конце файла). Таблицы лежат в схеме public, как в 2021.
-- Файл можно запускать повторно: таблицы пересоздаются, данные сбрасываются (./run.sh reset).
-- При первом старте контейнера docker-entrypoint-initdb.d выполняет 01_schema.sql, затем 02_data.sql.

set client_min_messages to warning; -- без NOTICE при повторном запуске
drop table if exists users, info, ticket, flight, seat, aircraft, airport cascade;

--Задание 1
--Создать базу данных перелетов flight_repository со следующими таблицами:
--1)airpot
--code
--country
--city
--2)aircraft
--id
--model
--3)seat
--aircraft_id
--seat_num
--4)flight
--id
--flight_num
--departure_date
--departure_airport_code
--aircraft_id
--status
--5)ticket
--id
--passenger_num
--passenger_name
--flight_id
--seat_num
--cost
create table airport
(
--code трехсимвольный уникальный код, т.е. длинна фиксирована, значит ис-
--пользуем char
code char(3) primary key,
country varchar(256) not null,
city varchar(256) not null
);

create table aircraft
(
id serial primary key,
model varchar(256) not null
);

create table seat
(
aircraft_id int references aircraft(id),
seat_num varchar(4) not null,
primary key (aircraft_id,
seat_num)
);

create table flight
(
id bigserial primary key,
flight_num varchar(16) not null,
departure_date timestamp not null,
--Как уже писалось выше, любой аэропорт, как отбытия так и прибытия характе-
--ризуется уникальным 3-ех значным кодом
departure_airport_code char(3) references airport(code) not null,
arrival_date timestamp not null,
arrival_airport_code char(3) references airport(code) not null,
aircraft_id int references aircraft(id) not null,
status varchar (32) not null
);

create table ticket
(
id bigserial primary key,
passenger_num varchar(32) not null,
passenger_name varchar(128) not null,
flight_id bigint references flight(id) not null,
seat_num varchar (4) not null,
--тип нумерик может указывать на вещественную часть. Наша запись означает, что
--число может состоять из 8 символов, 2 из которых будут символами после запя-
--той
coast numeric(8,
2) not null
);
--Из-за невнимательности пришлось переименовать колонку
alter table ticket
rename coast to cost;

--Урок JDBC про BLOB: картинка самолёта хранится прямо в таблице (в 2021 колонка добавлялась вручную)
alter table aircraft
add column image bytea;

-- 2026: таблица пользователей для регистрации (RegistrationServlet -> UserService -> UserDao).
-- Её скрипт в 2021 не сохранился: колонки восстановлены по запросам UserDao, типы и ограничения - как
-- в остальных таблицах курса. role и gender хранятся строками - именами enum Role и Gender,
-- image - путь к картинке внутри папки pictureStorage (например users/demo-anna.png).
create table users
(
id serial primary key,
name varchar(124) not null,
birthday date not null,
email varchar(124) not null unique,
password varchar(32) not null,
role varchar(32) not null,
gender varchar(16) not null,
image varchar(124)
);
