<%-- Passwort vergessen, Schritt 2: Der Link aus der Mail führt hierher (passwort-neu.jsp?token=…).
     Ist das Token ungültig oder abgelaufen, gibt es einen Hinweis statt des Formulars. --%>
<%@ page contentType="text/html; charset=UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<jsp:useBean id="kundeDao" class="de.bohnenglueck.db.KundeDao" scope="page" />
<c:set var="titel" value="Neues Passwort" />
<c:set var="seite" value="konto" />
<%@ include file="/WEB-INF/jspf/kopf.jspf" %>
<c:set var="gueltig" value="${kundeDao.resetGueltig(param.token)}" />
    <div class="container">
      <section class="kopf">
        <h1>Neues Passwort. <span class="grau">${gueltig ? 'Fast geschafft.' : 'Der Link funktioniert nicht.'}</span></h1>
      </section>
      <c:choose>
        <c:when test="${gueltig}">
          <form class="karte formular schmal-form" action="passwort" method="post">
            <input type="hidden" name="csrf" value="${sessionScope.csrf}">
            <input type="hidden" name="aktion" value="setzen">
            <%-- Das Token aus dem Link wird mitgeschickt; fn:escapeXml schützt vor eingeschleustem HTML --%>
            <input type="hidden" name="token" value="${fn:escapeXml(param.token)}">
            <c:if test="${not empty fehlerText}"><p class="feld-fehler" role="alert">${fehlerText}</p></c:if>
            <label for="passwort">Neues Passwort (mind. 8 Zeichen)</label>
            <input type="password" id="passwort" name="passwort" required minlength="8" autocomplete="new-password">
            <label for="passwort2">Passwort wiederholen</label>
            <input type="password" id="passwort2" name="passwort2" required minlength="8" autocomplete="new-password">
            <button type="submit" class="button">Passwort speichern</button>
          </form>
        </c:when>
        <c:otherwise>
          <div class="karte info schmal-form">
            <p>Der Link ist abgelaufen oder wurde schon benutzt. Aus Sicherheitsgründen gilt jeder Link nur eine Stunde und nur einmal.</p>
            <a href="passwort-vergessen.jsp" class="button">Neuen Link anfordern</a>
          </div>
        </c:otherwise>
      </c:choose>
    </div>
    <div class="abschnitt"></div>
<%@ include file="/WEB-INF/jspf/fuss.jspf" %>
