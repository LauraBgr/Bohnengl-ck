<%-- Kontakt: Aufbau wie alle Seiten (siehe Erklärung in index.jsp).
     Dynamisch:
       - Kommt man über „Bestellen“ aus dem Shop, steht der Produktname schon in der Nachricht
         (URL-Parameter, z. B. kontakt.jsp?produkt=Kenia+AA+Nyeri).
       - Nach dem Absenden wertet die Seite das Formular aus und zeigt eine Bestätigung.
       - Der Öffnungsstatus wird live berechnet. --%>
<%@ page contentType="text/html; charset=UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<fmt:requestEncoding value="UTF-8" />
<c:set var="titel" value="Kontakt" />
<c:set var="seite" value="kontakt" />
<%@ include file="/WEB-INF/jspf/kopf.jspf" %>
    <div class="container">
      <section class="kopf">
        <h1>Kontakt. <span class="grau">Wir freuen uns auf dich.</span></h1>
        <div class="kopf-info">
          <span class="status ${sortiment.geoeffnet ? 'offen' : ''}">${sortiment.geoeffnet ? 'Jetzt geöffnet' : 'Gerade geschlossen'}</span>
        </div>
      </section>

      <%-- Ist ein Produkt in der URL angegeben, wird das Anliegen automatisch auf „Bestellung“ gesetzt --%>
      <c:set var="istBestellung" value="${not empty param.produkt or param.anlass eq 'Bestellung'}" />

      <%-- ===== FORMULAR AUSWERTEN (nur nach dem Absenden, also bei POST) ===== --%>
      <c:if test="${pageContext.request.method eq 'POST'}">
        <c:choose>
          <%-- Serverseitige Prüfung: Auch wenn jemand das required im HTML umgeht, prüft hier der Server noch einmal --%>
          <c:when test="${empty param.name or empty param.email or empty param.nachricht}">
            <div class="meldung fehler">
              <h3>Da fehlt noch etwas.</h3>
              <p>Bitte fülle Name, E-Mail und Nachricht aus.</p>
            </div>
          </c:when>
          <c:otherwise>
            <%-- Erfolgreich: Bestätigung mit den eingegebenen Daten. c:out schützt vor eingeschleustem HTML (XSS) --%>
            <div class="meldung erfolg">
              <h3>Danke, <c:out value="${param.name}" />!</h3>
              <p>Deine Nachricht zum Thema „<c:out value="${param.anlass}" />“ ist angekommen.
                 Wir antworten dir an <c:out value="${param.email}" />, meistens innerhalb von 24 Stunden.</p>
            </div>
          </c:otherwise>
        </c:choose>
      </c:if>

      <div class="zweispaltig">
        <%-- action="kontakt.jsp" = die Daten gehen an diese Seite zurück --%>
        <form class="karte formular" action="kontakt.jsp" method="post">
          <input type="hidden" name="csrf" value="${sessionScope.csrf}">
          <h2 class="abschnitt-titel">${istBestellung ? 'Bestellung anfragen' : 'Schreib uns'}</h2>
          <label for="name">Name</label>
          <%-- value füllt das Feld wieder aus, falls die Seite nach einem Fehler neu lädt --%>
          <input type="text" id="name" name="name" placeholder="Dein Name" value="<c:out value='${param.name}' />">
          <label for="email">E-Mail</label>
          <input type="email" id="email" name="email" placeholder="du@beispiel.de" value="<c:out value='${param.email}' />">
          <label for="anlass">Anliegen</label>
          <select id="anlass" name="anlass">
            <%-- Die passende Option wird mit "selected" vorausgewählt --%>
            <option ${param.anlass eq 'Tisch reservieren' ? 'selected' : ''}>Tisch reservieren</option>
            <option ${istBestellung ? 'selected' : ''}>Bestellung</option>
            <option ${param.anlass eq 'Barista-Workshop' ? 'selected' : ''}>Barista-Workshop</option>
            <option ${param.anlass eq 'Allgemeine Frage' ? 'selected' : ''}>Allgemeine Frage</option>
          </select>
          <label for="nachricht">Nachricht</label>
          <%-- Vorbelegung: entweder der bisher eingegebene Text oder ein Satz mit dem Produkt aus dem Shop --%>
          <textarea id="nachricht" name="nachricht" rows="4" placeholder="Wie können wir helfen?"><c:choose><c:when test="${not empty param.nachricht}"><c:out value="${param.nachricht}" /></c:when><c:when test="${not empty param.produkt}">Ich möchte gerne „<c:out value="${param.produkt}" />“ bestellen.</c:when></c:choose></textarea>
          <p class="grundpreis">Hinweise zum Umgang mit deinen Daten: <a href="datenschutz.jsp">Datenschutz</a></p>
          <button type="submit" class="button">Absenden</button>
        </form>

        <div>
          <div class="karte info">
            <h3>Besuch uns</h3>
            <p>Röstergasse 12<br>10115 Berlin</p>
          </div>
          <div class="karte info">
            <h3>Schreib oder ruf an</h3>
            <p>030 123 456 78<br><a href="mailto:hallo@bohnenglueck.de">hallo@bohnenglueck.de</a></p>
          </div>
          <div class="karte info">
            <h3>Öffnungszeiten</h3>
            <table class="oeffnungszeiten">
              <tr><td>Montag – Freitag</td><td>7:00 – 19:00</td></tr>
              <tr><td>Samstag</td><td>9:00 – 18:00</td></tr>
              <tr><td>Sonntag</td><td>9:00 – 18:00</td></tr>
            </table>
          </div>
        </div>
      </div>
    </div>
    <div class="abschnitt"></div>
<%@ include file="/WEB-INF/jspf/fuss.jspf" %>
