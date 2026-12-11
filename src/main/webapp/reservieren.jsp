<%-- =====================================================================
     reservieren.jsp – Tisch reservieren, in zwei Schritten und ganz ohne JavaScript:
       1. Datum und Personenzahl wählen (Formular per GET an diese Seite)
       2. Freie Uhrzeit anklicken und Kontaktdaten eingeben (POST an ReservierungServlet /reservieren)
     Welche Uhrzeiten frei sind, berechnet ReservierungDao.freieZeiten aus Tischen und Reservierungen.
     Nach dem Absenden: reservieren.jsp?fertig=1 zeigt die Bestätigung.
     ===================================================================== --%>
<%@ page contentType="text/html; charset=UTF-8" import="de.bohnenglueck.model.Reservierung" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<c:set var="titel" value="Tisch reservieren" />
<c:set var="seite" value="reservieren" />
<%@ include file="/WEB-INF/jspf/kopf.jspf" %>
<%-- Eingaben aus Schritt 1 prüfen: gültiges Datum im erlaubten Zeitraum und 1–8 Personen --%>
<%-- Statische Methoden der importierten Klasse Reservierung direkt in EL aufrufen (page import oben) --%>
<c:set var="tag" value="${Reservierung.datumAus(param.datum)}" />
<c:set var="personen" value="${param.personen.matches('[1-8]') ? param.personen + 0 : 2}" />
<c:set var="tagOk" value="${not empty tag and tag.toString() ge Reservierung.getHeute() and tag.toString() le Reservierung.getLetzterTag()}" />
<c:set var="vorlage" value="${sessionScope.kunde}" />
    <div class="container">
      <section class="kopf">
        <h1><fmt:message key="res.titel" /> <span class="grau"><fmt:message key="res.unter" /></span></h1>
      </section>

      <c:choose>
        <%-- ===== Bestätigung ===== --%>
        <c:when test="${not empty param.fertig and not empty sessionScope.neueReservierung}">
          <c:set var="r" value="${sessionScope.neueReservierung}" />
          <div class="karte bestaetigung schmal-form">
            <span class="eyebrow"><fmt:message key="res.nummer" /></span>
            <p class="nummer-gross">${r.nummer}</p>
            <p><strong>${r.datumLang}, ${r.uhrzeitText} Uhr</strong><br>${r.personen}&#32;${r.personen eq 1 ? 'Person' : 'Personen'} · <c:out value="${r.tischName}" /></p>
            <p class="grau"><fmt:message key="res.bestaetigt"><fmt:param value="${fn:escapeXml(r.email)}" /></fmt:message></p>
            <c:if test="${not empty sessionScope.kunde}"><a href="konto.jsp" class="mehr"><fmt:message key="res.imKonto" /></a></c:if>
          </div>
          <%-- Nur einmal anzeigen: beim Neuladen ist die Bestätigung weg --%>
          <c:remove var="neueReservierung" scope="session" />
        </c:when>

        <c:otherwise>
          <h2 class="unsichtbar"><fmt:message key="res.schritte" /></h2>
          <%-- ===== Schritt 1: Datum und Personen =====
               Ohne JavaScript: Absenden lädt die Seite mit ?datum=…&personen=… neu, der Server zeigt die Zeiten.
               Mit JavaScript (js/reservieren.js): Die Zeiten kommen sofort per Ajax vom REST-Service. --%>
          <form class="karte formular schmal-form" action="reservieren.jsp" method="get" id="schritt1">
            <h3><fmt:message key="res.schritt1" /></h3>
            <div class="felder">
              <div class="feld">
                <label for="datum"><fmt:message key="res.datum" /></label>
                <input type="date" id="datum" name="datum" required min="${Reservierung.getHeute()}" max="${Reservierung.getLetzterTag()}" value="${tagOk ? tag : ''}">
              </div>
              <div class="feld">
                <label for="personen"><fmt:message key="res.personen" /></label>
                <select id="personen" name="personen">
                  <c:forEach begin="1" end="8" var="i"><option value="${i}" ${i eq personen ? 'selected' : ''}>${i}</option></c:forEach>
                </select>
              </div>
            </div>
            <p class="grau klein"><fmt:message key="res.zeiten" /></p>
            <button type="submit" class="button"><fmt:message key="res.anzeigen" /></button>
          </form>

          <c:if test="${not empty param.datum and not tagOk}">
            <p class="feld-fehler schmal-form"><fmt:message key="res.datumFalsch"><fmt:param value="${Reservierung.MAX_TAGE_VORAUS}" /></fmt:message></p>
          </c:if>

          <%-- ===== Schritt 2: Uhrzeit und Kontaktdaten =====
               Wird immer ausgegeben, aber mit hidden versteckt, solange es keine freien Zeiten gibt.
               So kann das JavaScript das Formular einfach einblenden und die Zeit-Pillen austauschen. --%>
          <%-- Freie Uhrzeiten aus der Datenbank (ReservierungDao.freieZeiten) – nur, wenn ein gültiger Tag gewählt ist --%>
          <c:set var="zeiten" value="${tagOk ? reservierungen.freieZeiten(tag, personen) : null}" />
          <%-- aria-live: Screenreader lesen Änderungen hier automatisch vor (z. B. „14 freie Zeiten“) --%>
          <p id="zeiten-status" class="unsichtbar" aria-live="polite"></p>
          <p id="keine-zeiten" class="karte info schmal-form" ${tagOk and empty zeiten ? '' : 'hidden'}><fmt:message key="res.nichtsFrei" /></p>
                <form class="karte formular schmal-form" action="reservieren" method="post" style="margin-top: 2rem;" id="schritt2" data-sprache="de-DE" data-laden="<fmt:message key="res.js.laden" />" data-gefunden="<fmt:message key="res.js.gefunden" />" data-nichts="<fmt:message key="res.js.nichts" />" data-legende="<fmt:message key="res.freieZeiten" />" data-person="<fmt:message key="res.person" />" ${tagOk and not empty zeiten ? '' : 'hidden'}>
                  <input type="hidden" name="csrf" value="${sessionScope.csrf}">
                  <input type="hidden" name="datum" value="${tagOk ? tag : ''}" id="feld-datum">
                  <input type="hidden" name="personen" value="${personen}" id="feld-personen">
                  <h3><fmt:message key="res.schritt2" /></h3>
                  <fieldset class="rahmenlos">
                    <legend class="grau klein" id="zeiten-legende"><c:if test="${tagOk}"><fmt:parseDate value="${tag}" pattern="yyyy-MM-dd" var="tagDatum" /><fmt:formatDate var="tagText" value="${tagDatum}" pattern="EEEE, d. MMMM" /><fmt:message key="res.person" var="personenText"><fmt:param value="${personen}" /></fmt:message><fmt:message key="res.freieZeiten"><fmt:param value="${tagText}" /><fmt:param value="${personenText}" /></fmt:message></c:if></legend>
                    <%-- Radio-Buttons als Zeit-Pillen (CSS, Abschnitt Reservierung) --%>
                    <div class="zeit-wahl" id="zeit-wahl">
                      <c:forEach items="${zeiten}" var="z">
                        <input type="radio" id="z${z.hour}${z.minute}" name="uhrzeit" value="${z}" required ${param.uhrzeit eq z.toString() ? 'checked' : ''}>
                        <label for="z${z.hour}${z.minute}">${z}</label>
                      </c:forEach>
                    </div>
                  </fieldset>
                  <c:if test="${not empty fehler.uhrzeit}"><small class="feld-fehler">${fehler.uhrzeit}</small></c:if>
                  <c:if test="${not empty fehler.personen}"><small class="feld-fehler">${fehler.personen}</small></c:if>

                  <h3><fmt:message key="res.schritt3" /></h3>
                  <div class="felder">
                    <div class="feld">
                      <label for="vorname"><fmt:message key="res.vorname" /></label>
                      <input type="text" id="vorname" name="vorname" required maxlength="60" autocomplete="given-name" value="${fn:escapeXml(empty param.vorname ? vorlage.vorname : param.vorname)}">
                      <c:if test="${not empty fehler.vorname}"><small class="feld-fehler">${fehler.vorname}</small></c:if>
                    </div>
                    <div class="feld">
                      <label for="nachname"><fmt:message key="res.nachname" /></label>
                      <input type="text" id="nachname" name="nachname" required maxlength="60" autocomplete="family-name" value="${fn:escapeXml(empty param.nachname ? vorlage.nachname : param.nachname)}">
                      <c:if test="${not empty fehler.nachname}"><small class="feld-fehler">${fehler.nachname}</small></c:if>
                    </div>
                    <div class="feld">
                      <label for="email"><fmt:message key="res.email" /></label>
                      <input type="email" id="email" name="email" required maxlength="120" autocomplete="email" value="${fn:escapeXml(empty param.email ? vorlage.email : param.email)}">
                      <c:if test="${not empty fehler.email}"><small class="feld-fehler">${fehler.email}</small></c:if>
                    </div>
                    <div class="feld">
                      <label for="telefon"><fmt:message key="res.telefon" /></label>
                      <input type="tel" id="telefon" name="telefon" required maxlength="40" autocomplete="tel" value="${fn:escapeXml(empty param.telefon ? vorlage.telefon : param.telefon)}">
                      <c:if test="${not empty fehler.telefon}"><small class="feld-fehler">${fehler.telefon}</small></c:if>
                    </div>
                  </div>
                  <label for="anmerkungen"><fmt:message key="res.anmerkungen" /></label>
                  <textarea id="anmerkungen" name="anmerkungen" rows="2" maxlength="300" placeholder="<fmt:message key="res.anmerkungen.platzhalter" />"><c:out value="${param.anmerkungen}" /></textarea>
                  <button type="submit" class="button"><fmt:message key="res.absenden" /></button>
                  <c:if test="${empty sessionScope.kunde}"><p class="grau klein"><a href="konto.jsp?weiter=reservieren.jsp"><fmt:message key="res.konto" /></a></p></c:if>
                </form>
        </c:otherwise>
      </c:choose>
    </div>
    <div class="abschnitt"></div>
    <%-- defer: Das Skript läuft erst, wenn die Seite fertig aufgebaut ist --%>
    <script src="${pageContext.request.contextPath}/js/reservieren.js" defer></script>
<%@ include file="/WEB-INF/jspf/fuss.jspf" %>
