<%@ page language="java" contentType="text/html; charset=UTF-8"
    pageEncoding="UTF-8"%>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core"%>
<%-- 2026: страница пользователей - сюда ведёт регистрация (UserServlet кладёт список ReadUserDto в атрибут
     "users"). Имена и email ввёл пользователь, поэтому они выводятся через c:out: он экранирует < > & " ',
     и имя вида <script>...</script> показывается как текст, а не выполняется. ${...} без c:out не экранирует --%>
<!DOCTYPE html>
<html>
<head>
<meta charset="UTF-8">
<title>Users</title>
</head>
<body>
	<%@include file="header.jsp" %>
	<h1>Пользователи</h1>
	<c:if test="${not empty param.id}">
		<p id="registered">Пользователь #<c:out value="${param.id}"/> зарегистрирован.</p>
	</c:if>
	<ul>
		<c:forEach var="user" items="${requestScope.users}">
			<li id="user-${user.id}"<c:if test="${user.id == param.id}"> style="background: #fff4d1"</c:if>>
				<c:choose>
					<c:when test="${not empty user.image}">
						<%-- имя файла тоже пришло от пользователя: кавычка в нём закрыла бы атрибут src --%>
						<img src="/images/<c:out value="${user.image}"/>" alt="" width="48" height="48">
					</c:when>
					<c:otherwise>(no image)</c:otherwise>
				</c:choose>
				<b><c:out value="${user.name}"/></b>, <c:out value="${user.email}"/>,
				${user.birthday}, ${user.role}, ${user.gender}
			</li>
		</c:forEach>
	</ul>
	<p><a href="/registration">Register another user</a></p>
</body>
</html>
