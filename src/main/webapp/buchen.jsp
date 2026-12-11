<%-- Workshop buchen, Schritt 1 von 2: Termin, Personenzahl und Kontaktdaten.
     Welcher Termin? Steht in der Adresse: buchen.jsp?termin=3
     Das Formular geht an das BuchenServlet (/buchen), danach weiter zu bezahlen.jsp. --%>
<%@ page contentType="text/html; charset=UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<c:set var="titel" value="Workshop buchen" />
<c:set var="seite" value="workshops" />
<%@ include file="/WEB-INF/jspf/kopf.jspf" %>
<%-- Termin aus der Datenbank holen (nur wenn termin wirklich eine Zahl ist) --%>
<c:if test="${param.termin.matches('[0-9]{1,9}')}"><c:set var="termin" value="${workshops.findeTermin(param.termin)}" /></c:if>
<%-- Vorlage für die Adressfelder: das eingeloggte Kundenkonto (oder leer) --%>
<c:set var="vorlage" value="${sessionScope.kunde}" />
    <div class="container">
      <section class="kopf">
        <h1>Buchen. <span class="grau"><c:choose><c:when test="${empty termin}">Wähle deinen Termin.</c:when><c:otherwise><c:out value="${termin.workshop.name}" /></c:otherwise></c:choose></span></h1>
      </section>
      <ol class="schritte-leiste"><li class="${empty termin ? 'aktiv' : 'fertig'}">Termin</li><li class="${empty termin ? '' : 'aktiv'}">Deine Daten</li><li>Bezahlen</li><li>Fertig</li></ol>

      <c:choose>
        <%-- ===== Noch kein Termin gewählt: Auswahlliste (nur Termine mit freien Plätzen, die noch nicht begonnen haben) ===== --%>
        <c:when test="${empty termin}">
          <form class="karte formular schmal-form" action="buchen.jsp" method="get">
            <label for="termin">Termin</label>
            <select id="termin" name="termin">
              <c:forEach items="${workshops.termine}" var="t">
                <c:if test="${not t.ausgebucht and not t.vorbei}"><option value="${t.id}">${t.datumText} · <c:out value="${t.workshop.name}" /> (${t.freiePlaetze} frei)</option></c:if>
              </c:forEach>
            </select>
            <button type="submit" class="button">Weiter</button>
          </form>
        </c:when>

        <%-- ===== Termin ist vorbei (bzw. hat schon begonnen) oder ausgebucht ===== --%>
        <c:when test="${termin.vorbei}">
          <div class="meldung fehler">
            <h3>Dieser Termin liegt in der Vergangenheit.</h3>
            <p><a href="workshops.jsp#termine">Hier findest du alle kommenden Termine.</a></p>
          </div>
        </c:when>
        <c:when test="${termin.ausgebucht}">
          <div class="meldung fehler">
            <h3>Dieser Termin ist leider ausgebucht.</h3>
            <p><a href="workshops.jsp#termine">Hier findest du alle anderen Termine.</a></p>
          </div>
        </c:when>

        <%-- ===== Buchungsformular ===== --%>
        <c:otherwise>
          <div class="kasse-layout">
            <form class="karte formular" action="buchen" method="post">
              <input type="hidden" name="csrf" value="${sessionScope.csrf}">
              <input type="hidden" name="termin" value="${termin.id}">

              <h3>Wie viele Personen?</h3>
              <%-- Auswahl nur bis zu den freien Restplätzen (höchstens 10).
                   In jeder Option steht gleich der Preis – ab 4 Personen mit 10 % Rabatt. --%>
              <label for="personen">Personen (noch ${termin.freiePlaetze}&#32;${termin.freiePlaetze eq 1 ? 'Platz' : 'Plätze'} frei)</label>
              <select id="personen" name="personen">
                <c:forEach begin="1" end="${termin.freiePlaetze}" var="n">
                  <c:set var="preis" value="${n * termin.workshop.preis * (n ge 4 ? 0.9 : 1)}" />
                  <option value="${n}" ${n eq param.personen ? 'selected' : ''}>${n}&#32;${n eq 1 ? 'Person' : 'Personen'} – <fmt:formatNumber value="${preis}" type="currency" currencySymbol="€" />${n ge 4 ? ' (inkl. 10 % Rabatt)' : ''}</option>
                </c:forEach>
              </select>
              <c:if test="${not empty fehler.personen}"><small class="feld-fehler">${fehler.personen}</small></c:if>

              <h3>Deine Daten</h3>
              <c:if test="${empty sessionScope.kunde}">
                <p class="grau klein">Du hast ein Konto? <a href="konto.jsp?weiter=buchen.jsp%3Ftermin%3D${termin.id}">Anmelden</a>, dann ist alles ausgefüllt.</p>
              </c:if>
              <%@ include file="/WEB-INF/jspf/kontaktfelder.jspf" %>

              <label for="anmerkungen">Anmerkungen (optional)</label>
              <textarea id="anmerkungen" name="anmerkungen" rows="3" maxlength="500" placeholder="z. B. Allergien, Namen der weiteren Teilnehmenden, Rechnung an Firma …"><c:out value="${param.anmerkungen}" /></textarea>

              <div class="auswahl">
                <label><input type="checkbox" name="agb" required ${not empty param.agb ? 'checked' : ''}> Ich akzeptiere die Teilnahmebedingungen (kostenlose Stornierung bis 7 Tage vorher).</label>
              </div>
              <c:if test="${not empty fehler.agb}"><small class="feld-fehler">${fehler.agb}</small></c:if>
              <button type="submit" class="button">Weiter zum Bezahlen</button>
            </form>

            <aside class="karte summen">
              <span class="eyebrow">Dein Termin</span>
              <h3><c:out value="${termin.workshop.name}" /></h3>
              <p class="grau">${termin.datumLang}<br><c:out value="${termin.uhrzeit}" /> Uhr · <c:out value="${termin.workshop.dauer}" /></p>
              <ul class="pillen"><li><c:out value="${termin.workshop.level}" /></li><li>${termin.freiePlaetze} von ${termin.workshop.maxPersonen} Plätzen frei</li></ul>
              <table>
                <tr><td>Preis pro Person</td><td><fmt:formatNumber value="${termin.workshop.preis}" type="currency" currencySymbol="€" /></td></tr>
                <tr class="rabatt"><td>Ab 4 Personen</td><td>−10 %</td></tr>
              </table>
              <p class="grau klein">Im nächsten Schritt siehst du den Endpreis und bezahlst sicher per Karte oder PayPal.</p>
              <a href="workshops.jsp#termine" class="mehr">Anderen Termin wählen</a>
            </aside>
          </div>
        </c:otherwise>
      </c:choose>
    </div>
    <div class="abschnitt"></div>
<%@ include file="/WEB-INF/jspf/fuss.jspf" %>
