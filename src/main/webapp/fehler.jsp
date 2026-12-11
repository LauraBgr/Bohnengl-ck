<%-- Fehlerseite für unerwartete Fehler (eingestellt in web.xml).
     Häufigster Fall: Die MySQL-Datenbank läuft nicht oder ist noch nicht eingerichtet.
     isErrorPage="true" gibt Zugriff auf den Fehler: ${pageContext.exception} --%>
<%@ page contentType="text/html; charset=UTF-8" isErrorPage="true" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<c:set var="titel" value="Fehler" />
<c:set var="seite" value="" />
<%@ include file="/WEB-INF/jspf/kopf.jspf" %>
<%-- Fehler sind oft ineinander verpackt (getCause()). Wir sammeln die Texte der ganzen Kette in "kette"
     und schauen dann, ob ein Datenbank-Fehler dabei ist. --%>
<c:set var="f" value="${pageContext.exception}" />
<c:forEach begin="1" end="6">
  <c:if test="${not empty f}">
    <c:set var="kette" value="${kette} → ${f}" />
    <c:set var="f" value="${f.cause}" />
  </c:if>
</c:forEach>
<c:set var="dbFehler" value="${fn:contains(kette, 'DatenbankFehler') or fn:contains(kette, 'SQLException') or fn:contains(kette, 'Communications')}" />
    <div class="container">
      <section class="kopf">
        <h1>Hoppla. <span class="grau">${dbFehler ? 'Problem mit der Datenbank.' : 'Da ist etwas schiefgelaufen.'}</span></h1>
      </section>
      <c:choose>
        <c:when test="${dbFehler}">
          <div class="karte info artikel">
            <h3>Meistens hilft das hier</h3>
            <ol class="schritte">
              <li><strong>Läuft MySQL?</strong> Im Terminal: <code>brew services start mysql</code></li>
              <li><strong>Ist die Datenbank eingerichtet?</strong> Einmalig das Skript ausführen: <code>mysql -u root &lt; ~/Downloads/bohnenglueck.sql</code></li>
              <li><strong>Stimmen die Zugangsdaten?</strong> Sie stehen in <code>META-INF/context.xml</code> der Anwendung bzw. nach dem Deployen in <code>conf/Catalina/localhost/bohnenglueck.xml</code> (Standard: bohnenglueck / bohnenglueck).</li>
              <li>Danach diese Seite neu laden.</li>
            </ol>
          </div>
        </c:when>
        <c:otherwise>
          <p class="grau">Bitte versuch es gleich noch einmal oder geh zurück zur <a href="${pageContext.request.contextPath}/index.jsp">Startseite</a>.</p>
        </c:otherwise>
      </c:choose>
      <%-- Technische Details zum Nachschauen (hilfreich beim Entwickeln) --%>
      <details class="faq"><summary>Technische Details</summary><p><code><c:out value="${kette}" /></code></p></details>
    </div>
    <div class="abschnitt"></div>
<%@ include file="/WEB-INF/jspf/fuss.jspf" %>
