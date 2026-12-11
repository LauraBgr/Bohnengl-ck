<%-- =====================================================================
     admin/index.jsp – Übersicht aller Workshop-Buchungen für die Geschäftsführung.
     Zeigt ALLE Daten jeder Buchung (Kontakt, Adresse, Anmerkungen, Zahlung).
     Filter nach Termin per GET-Parameter: index.jsp?termin=3
     Geschützt durch den AdminFilter: Ohne Login landet man auf login.jsp.
     ===================================================================== --%>
<%@ page contentType="text/html; charset=UTF-8" import="de.bohnenglueck.model.Seite" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<c:set var="titel" value="Buchungen" />
<c:set var="seite" value="buchungen" />
<%@ include file="/WEB-INF/jspf/admin-kopf.jspf" %>
<%-- Gewählter Termin aus der Adresse, 0 = alle --%>
<c:set var="terminId" value="${param.termin.matches('[0-9]{1,9}') ? param.termin + 0 : 0}" />
<c:set var="blatt" value="${buchungen.seite(terminId, Seite.nummerAus(param.s))}" />
<c:set var="blattLink" value="index.jsp?termin=${terminId}&" />
<c:set var="alleTermine" value="${workshops.alleTermine}" />
<c:set var="zahlen" value="${buchungen.kennzahlen()}" />
    <div class="container">
      <section class="kopf">
        <h1>Buchungen. <span class="grau">Wer kommt zu welchem Workshop?</span></h1>
      </section>

      <%-- Kennzahlen für alle kommenden Termine (aus BuchungDao.kennzahlen(): [Anzahl, Personen, Umsatz]) --%>
      <div class="kennzahlen-admin">
        <div class="karte"><span class="grau">Buchungen (kommende Termine)</span><strong><fmt:formatNumber value="${zahlen[0]}" maxFractionDigits="0" /></strong></div>
        <div class="karte"><span class="grau">Teilnehmende</span><strong><fmt:formatNumber value="${zahlen[1]}" maxFractionDigits="0" /></strong></div>
        <div class="karte"><span class="grau">Umsatz</span><strong><fmt:formatNumber value="${zahlen[2]}" type="currency" currencySymbol="€" /></strong></div>
      </div>

      <%-- Filter: Termin auswählen. Das Formular schickt per GET ?termin=... an diese Seite. --%>
      <form class="suchleiste" action="index.jsp" method="get">
        <label class="unsichtbar" for="termin">Termin</label>
        <select id="termin" name="termin">
          <option value="0">Alle Termine</option>
          <c:forEach items="${alleTermine}" var="t">
            <option value="${t.id}" ${t.id eq terminId ? 'selected' : ''}>${t.datumText}&#32;${t.datum.year} · <c:out value="${t.workshop.name}" /> (${t.gebucht}/${t.workshop.maxPersonen})</option>
          </c:forEach>
        </select>
        <button type="submit" class="button">Filtern</button>
      </form>

      <%-- Bei gewähltem Termin: Auslastung als Balken --%>
      <c:forEach items="${alleTermine}" var="t">
        <c:if test="${t.id eq terminId}">
          <div class="karte info">
            <h3><c:out value="${t.workshop.name}" /> · ${t.datumLang}, ${t.uhrzeit} Uhr</h3>
            <div class="auslastung"><span style="width: ${t.auslastung}%"></span></div>
            <p>${t.gebucht} von ${t.workshop.maxPersonen} Plätzen belegt · ${t.freiePlaetze} frei</p>
          </div>
        </c:if>
      </c:forEach>

      <p class="grau">${blatt.gesamt}&#32;${blatt.gesamt eq 1 ? 'Buchung' : 'Buchungen'} (stornierte sind grau)</p>
      <div class="tabelle-scroll">
        <table class="termine admin-tabelle">
          <thead>
            <tr>
              <th>Buchung</th><th>Termin</th><th>Pers.</th><th>Name &amp; Kontakt</th><th>Adresse</th>
              <th>Anmerkungen</th><th>Betrag</th><th>Zahlung</th><th><span class="unsichtbar">Aktionen</span></th>
            </tr>
          </thead>
          <tbody>
            <c:if test="${empty blatt.eintraege}"><tr><td colspan="9" class="grau">Keine Buchungen.</td></tr></c:if>
            <c:forEach items="${blatt.eintraege}" var="bu">
              <tr class="${bu.storniert ? 'vorbei' : ''}">
                <td><strong>${bu.buchungsnummer}</strong><br><span class="grau klein">${bu.gebuchtAmText}</span>
                    <br><span class="klein ${empty bu.kundeId ? 'grau' : 'frei'}">${empty bu.kundeId ? 'Gast' : 'Kundenkonto'}</span>
                    <c:if test="${bu.storniert}"><br><span class="status-pille status-storniert">Storniert</span></c:if></td>
                <td>${bu.termin.datumText}&#32;${bu.termin.datum.year}<br><span class="grau klein"><c:out value="${bu.termin.workshop.name}" /><br>${bu.termin.uhrzeit}</span></td>
                <td>${bu.personen}</td>
                <%-- Alles, was Kunden eingegeben haben, mit c:out ausgeben (XSS-Schutz – auch im Admin-Bereich!) --%>
                <td><strong><c:out value="${bu.name}" /></strong><br>
                    <a href="mailto:<c:out value='${bu.email}' />"><c:out value="${bu.email}" /></a><br>
                    <c:out value="${bu.telefon}" /></td>
                <td><c:out value="${bu.strasse}" />&#32;<c:out value="${bu.hausnummer}" /><br><c:out value="${bu.plz}" />&#32;<c:out value="${bu.ort}" /></td>
                <td class="anmerkung"><c:out value="${bu.anmerkungen}" /></td>
                <td><fmt:formatNumber value="${bu.gesamtpreis}" type="currency" currencySymbol="€" />
                    <c:if test="${bu.rabattProzent gt 0}"><br><span class="grau klein">inkl. ${bu.rabattProzent} % Rabatt</span></c:if></td>
                <td>${bu.zahlungsart}<br><span class="grau klein"><c:out value="${bu.zahlungsinfo}" /></span></td>
                <td>
                  <c:if test="${not bu.storniert and not bu.termin.vorbei}">
                    <%-- Der Geschäftsführer darf jederzeit stornieren (Kunden nur bis 48 h vorher) --%>
                    <form action="aktion" method="post">
                      <input type="hidden" name="csrf" value="${sessionScope.csrf}">
                      <input type="hidden" name="aktion" value="storno-buchung">
                      <input type="hidden" name="id" value="${bu.id}">
                      <input type="hidden" name="zurueck" value="index.jsp?termin=${terminId}&amp;s=${blatt.nummer}">
                      <button type="submit" class="link-button" aria-label="Buchung ${bu.buchungsnummer} stornieren">Stornieren</button>
                    </form>
                  </c:if>
                </td>
              </tr>
            </c:forEach>
          </tbody>
        </table>
      </div>
      <%@ include file="/WEB-INF/jspf/blaettern.jspf" %>
    </div>
    <div class="abschnitt"></div>
<%@ include file="/WEB-INF/jspf/admin-fuss.jspf" %>
