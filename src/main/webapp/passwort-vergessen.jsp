<%-- Passwort vergessen, Schritt 1: E-Mail-Adresse eingeben.
     Das PasswortServlet (/passwort) schickt einen Link mit Token, falls es ein Konto mit der Adresse gibt.
     Die Antwort ist absichtlich immer gleich, damit niemand herausfinden kann, wer bei uns ein Konto hat. --%>
<%@ page contentType="text/html; charset=UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<c:set var="titel" value="Passwort vergessen" />
<c:set var="seite" value="konto" />
<%@ include file="/WEB-INF/jspf/kopf.jspf" %>
    <div class="container">
      <section class="kopf">
        <h1>Passwort vergessen? <span class="grau">Kein Problem.</span></h1>
      </section>
      <form class="karte formular schmal-form" action="passwort" method="post">
        <input type="hidden" name="csrf" value="${sessionScope.csrf}">
        <input type="hidden" name="aktion" value="anfordern">
        <p class="grau">Gib die E-Mail-Adresse deines Kontos ein. Wir schicken dir einen Link, mit dem du ein neues Passwort festlegen kannst.</p>
        <label for="email">E-Mail</label>
        <input type="email" id="email" name="email" required maxlength="120" autocomplete="email">
        <button type="submit" class="button">Link anfordern</button>
        <a href="konto.jsp" class="mehr">Zurück zur Anmeldung</a>
      </form>
    </div>
    <div class="abschnitt"></div>
<%@ include file="/WEB-INF/jspf/fuss.jspf" %>
