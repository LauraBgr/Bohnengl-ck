<%-- Login für den Geschäftsführer-Bereich. Das Formular geht an das AdminServlet (/admin/login). --%>
<%@ page contentType="text/html; charset=UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%-- Schon eingeloggt? Dann direkt zur Übersicht --%>
<c:if test="${not empty sessionScope.admin}"><c:redirect url="index.jsp" /></c:if>
<c:set var="titel" value="Login" />
<%@ include file="/WEB-INF/jspf/admin-kopf.jspf" %>
    <div class="container">
      <section class="kopf">
        <h1>Intern. <span class="grau">Bitte anmelden.</span></h1>
      </section>
      <form class="karte formular schmal-form" action="login" method="post">
        <input type="hidden" name="csrf" value="${sessionScope.csrf}">
        <c:if test="${not empty loginFehler}"><p class="feld-fehler">${loginFehler}</p></c:if>
        <label for="benutzer">Benutzername</label>
        <input type="text" id="benutzer" name="benutzer" required autocomplete="username" value="<c:out value='${param.benutzer}' />">
        <label for="passwort">Passwort</label>
        <input type="password" id="passwort" name="passwort" required autocomplete="current-password">
        <button type="submit" class="button">Anmelden</button>
      </form>
    </div>
    <div class="abschnitt"></div>
<%@ include file="/WEB-INF/jspf/admin-fuss.jspf" %>
