<%-- Bestätigung nach erfolgreicher (simulierter) Zahlung, mit Buchungs- bzw. Bestellnummer.
     Die Daten hat das BezahlenServlet in die Session gelegt. --%>
<%@ page contentType="text/html; charset=UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%-- Eine Seite für zwei Fälle: bestaetigung.jsp?fuer=workshop (Workshop gebucht) oder ohne Parameter (Shop-Bestellung).
     workshop ist danach true oder false und steuert unten, welcher Teil angezeigt wird. --%>
<c:set var="workshop" value="${param.fuer eq 'workshop'}" />
<c:set var="buchung" value="${sessionScope.bestaetigteBuchung}" />
<c:set var="bestellung" value="${sessionScope.bestaetigteBestellung}" />
<%-- Schutz: Wer die Seite direkt aufruft, ohne etwas gekauft zu haben, wird zur Startseite umgeleitet --%>
<c:if test="${workshop ? empty buchung : empty bestellung}"><c:redirect url="index.jsp" /></c:if>
<c:set var="titel" value="Vielen Dank" />
<c:set var="seite" value="${workshop ? 'workshops' : 'shop'}" />
<%@ include file="/WEB-INF/jspf/kopf.jspf" %>
    <div class="container">
      <%-- Überschrift: angemeldete Kunden werden mit Vornamen angesprochen (c:out schützt vor HTML im Namen) --%>
      <section class="kopf">
        <h1>Danke<c:if test="${not empty sessionScope.kunde}">, <c:out value="${sessionScope.kunde.vorname}" /></c:if>! <span class="grau">${workshop ? 'Dein Platz ist reserviert.' : 'Deine Bestellung ist unterwegs.'}</span></h1>
      </section>
      <%-- Fortschrittsleiste: alle Schritte erledigt, „Fertig“ ist der aktuelle --%>
      <ol class="schritte-leiste"><li class="fertig">${workshop ? 'Termin' : 'Warenkorb'}</li><li class="fertig">${workshop ? 'Deine Daten' : 'Adresse'}</li><li class="fertig">Bezahlen</li><li class="aktiv">Fertig</li></ol>

      <div class="karte bestaetigung">
        <c:choose>
          <%-- ===== Fall 1: Workshop-Buchung ===== --%>
          <c:when test="${workshop}">
            <span class="eyebrow">Buchungsnummer</span>
            <p class="nummer-gross">${buchung.buchungsnummer}</p>
            <h3><c:out value="${buchung.termin.workshop.name}" /></h3>
            <p class="grau">${buchung.termin.datumLang}, ${buchung.termin.uhrzeit} Uhr · Röstergasse 12, 10115 Berlin</p>
            <table class="summen-tabelle">
              <tr><td>Personen</td><td>${buchung.personen}</td></tr>
              <%-- Rabattzeile nur bei Gruppenrabatt (ab 4 Personen, Regel in Buchung.getRabattProzent) --%>
              <c:if test="${buchung.rabattProzent gt 0}"><tr class="rabatt"><td>Gruppenrabatt</td><td>${buchung.rabattProzent} % (−<fmt:formatNumber value="${buchung.rabatt}" type="currency" currencySymbol="€" />)</td></tr></c:if>
              <tr><td>Bezahlt</td><td><fmt:formatNumber value="${buchung.gesamtpreis}" type="currency" currencySymbol="€" /> per ${buchung.zahlungsart} (<c:out value="${buchung.zahlungsinfo}" />)</td></tr>
              <tr class="steuer"><td>enthaltene MwSt. 19 %</td><td><fmt:formatNumber value="${buchung.mwst}" type="currency" currencySymbol="€" /></td></tr>
            </table>
            <p>Eine Bestätigung geht an <strong><c:out value="${buchung.email}" /></strong>. Bitte sei etwa 10 Minuten vor Beginn da.</p>
            <a href="workshops.jsp" class="button">Zu den Workshops</a>
          </c:when>
          <%-- ===== Fall 2: Shop-Bestellung ===== --%>
          <c:otherwise>
            <span class="eyebrow">Bestellnummer</span>
            <p class="nummer-gross">${bestellung.bestellnummer}</p>
            <%-- Alle bestellten Artikel: c:forEach geht die Liste der Positionen durch --%>
            <ul class="mini-liste">
              <c:forEach items="${bestellung.positionen}" var="pos">
                <li><span>${pos.menge} × ${pos.name}</span><span><fmt:formatNumber value="${pos.summe}" type="currency" currencySymbol="€" /></span></li>
              </c:forEach>
            </ul>
            <table class="summen-tabelle">
              <tr><td>Bezahlt</td><td><fmt:formatNumber value="${bestellung.gesamtpreis}" type="currency" currencySymbol="€" /> per ${bestellung.zahlungsart} (<c:out value="${bestellung.zahlungsinfo}" />)</td></tr>
              <c:set var="steuern" value="${bestellung.steuern}" />
              <%@ include file="/WEB-INF/jspf/steuerzeilen.jspf" %>
              <tr><td>Lieferung an</td><td><c:out value="${bestellung.name}" />, <c:out value="${bestellung.adresse}" /></td></tr>
            </table>
            <p>Wir rösten frisch und verschicken innerhalb von 2 Werktagen. Die Bestätigung geht an <strong><c:out value="${bestellung.email}" /></strong>.</p>
            <%-- Rechnung als PDF (RechnungServlet). target=_blank: öffnet in neuem Tab --%>
            <a href="rechnung?nr=${bestellung.bestellnummer}" class="button rahmen" target="_blank" rel="noopener">Rechnung (PDF)</a>
            <a href="shop.jsp" class="button">Weiter einkaufen</a>
          </c:otherwise>
        </c:choose>
        <%-- Link ins Kundenkonto nur für angemeldete Kunden --%>
        <c:if test="${not empty sessionScope.kunde}"><a href="konto.jsp" class="mehr">In meinem Konto ansehen</a></c:if>
      </div>
    </div>
    <div class="abschnitt"></div>
<%@ include file="/WEB-INF/jspf/fuss.jspf" %>
