<%@taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@taglib prefix="fmt" uri="http://java.sun.com/jsp/jstl/fmt" %>

<html>
<head>
    <title>Login</title>
</head>
<body>
    <form action="${pageContext.request.contextPath}/login" method="post">
        <label for="emailId">Email:
            <input type="text" name="email" id="emailId" value="${param.email}" required>
        </label>
        <br>
        <label for="passwordId">Password:
            <input type="password" name="password" id="passwordId" required>
        </label>
        <br>
        <button type="submit">Login</button>
        <a href="${pageContext.request.contextPath}/registration">
            <button type="button">Registration</button>
        </a>
        <c:if test="${param.error !=null}">
            <div style="color: red">
                <span>Email or password is not correct.</span>
            </div>
        </c:if>
    </form>
</body>
</html>