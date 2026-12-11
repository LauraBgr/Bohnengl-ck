<%-- =====================================================================
     admin/workshops.jsp – Termine mit Auslastung, neue Termine und neue Workshops anlegen.
     Die Formulare gehen an das AdminServlet (/admin/aktion).
     ===================================================================== --%>
<%@ page contentType="text/html; charset=UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<c:set var="titel" value="Workshops & Termine" />
<c:set var="seite" value="workshops" />
<%@ include file="/WEB-INF/jspf/admin-kopf.jspf" %>
<c:set var="angebote" value="${workshops.workshops}" />
    <div class="container">
      <section class="kopf">
        <h1>Workshops. <span class="grau">Termine planen und Auslastung sehen.</span></h1>
      </section>

      <h2 class="kategorie-titel">Termine</h2>
      <div class="tabelle-scroll">
        <table class="termine admin-tabelle">
          <thead><tr><th>Datum</th><th>Workshop</th><th>Uhrzeit</th><th>Auslastung</th><th></th></tr></thead>
          <tbody>
            <c:forEach items="${workshops.alleTermine}" var="t">
              <%-- Vergangene Termine grau --%>
              <tr class="${t.vorbei ? 'vorbei' : ''}">
                <td>${t.datumText}&#32;${t.datum.year}</td>
                <td><c:out value="${t.workshop.name}" /></td>
                <td>${t.uhrzeit}</td>
                <td class="auslastung-zelle">
                  <div class="auslastung"><span style="width: ${t.auslastung}%"></span></div>
                  <span class="${t.ausgebucht ? 'voll' : 'frei'} klein">${t.gebucht}/${t.workshop.maxPersonen}${t.ausgebucht ? ' · ausgebucht' : ''}</span>
                </td>
                <td><a href="index.jsp?termin=${t.id}" class="mehr">Teilnehmende</a></td>
              </tr>
            </c:forEach>
          </tbody>
        </table>
      </div>

      <div class="zweispaltig" style="margin-top: 3rem;">
        <%-- ===== Neuer Termin ===== --%>
        <form class="karte formular" action="aktion" method="post" id="neuer-termin">
          <input type="hidden" name="csrf" value="${sessionScope.csrf}">
          <h3>Neuer Termin</h3>
          <input type="hidden" name="aktion" value="termin">
          <label for="workshop">Workshop</label>
          <select id="workshop" name="workshop">
            <c:forEach items="${angebote}" var="w">
              <option value="${w.id}" ${w.id eq param.workshop ? 'selected' : ''}><c:out value="${w.name}" /></option>
            </c:forEach>
          </select>
          <c:if test="${not empty fehler.workshop}"><small class="feld-fehler">${fehler.workshop}</small></c:if>
          <label for="datum">Datum</label>
          <%-- type="date" zeigt einen Kalender. min verhindert Daten in der Vergangenheit (Java liefert das heutige Datum). --%>
          <jsp:useBean id="heute" class="java.util.Date" />
          <fmt:formatDate var="heuteIso" value="${heute}" pattern="yyyy-MM-dd" />
          <input type="date" id="datum" name="datum" required min="${heuteIso}" value="${fn:escapeXml(param.datum)}">
          <c:if test="${not empty fehler.datum}"><small class="feld-fehler">${fehler.datum}</small></c:if>
          <div class="felder">
            <div class="feld"><label for="von">Beginn</label><input type="time" id="von" name="von" required value="${empty param.von ? '10:00' : fn:escapeXml(param.von)}"></div>
            <div class="feld"><label for="bis">Ende</label><input type="time" id="bis" name="bis" required value="${empty param.bis ? '13:00' : fn:escapeXml(param.bis)}"></div>
          </div>
          <c:if test="${not empty fehler.uhrzeit}"><small class="feld-fehler">${fehler.uhrzeit}</small></c:if>
          <button type="submit" class="button">Termin eintragen</button>
        </form>

        <%-- ===== Neuer Workshop ===== --%>
        <form class="karte formular" action="aktion" method="post" id="neuer-workshop">
          <input type="hidden" name="csrf" value="${sessionScope.csrf}">
          <h3>Neuer Workshop</h3>
          <input type="hidden" name="aktion" value="workshop">
          <label for="name">Name</label>
          <input type="text" id="name" name="name" required maxlength="100" placeholder="z. B. Cold Brew & Eiskaffee" value="${fn:escapeXml(param.name)}">
          <c:if test="${not empty fehler.name}"><small class="feld-fehler">${fehler.name}</small></c:if>
          <label for="beschreibung">Beschreibung</label>
          <textarea id="beschreibung" name="beschreibung" rows="3" required maxlength="255"><c:out value="${param.beschreibung}" /></textarea>
          <c:if test="${not empty fehler.beschreibung}"><small class="feld-fehler">${fehler.beschreibung}</small></c:if>
          <div class="felder">
            <div class="feld"><label for="dauer">Dauer</label><input type="text" id="dauer" name="dauer" required maxlength="30" placeholder="2 Stunden" value="${fn:escapeXml(param.dauer)}"></div>
            <div class="feld"><label for="level">Level</label><input type="text" id="level" name="level" required maxlength="30" placeholder="Alle Level" value="${fn:escapeXml(param.level)}"></div>
            <div class="feld"><label for="preis">Preis pro Person (€)</label><input type="number" id="preis" name="preis" required min="0" max="999" value="${fn:escapeXml(param.preis)}"></div>
            <%-- Höchstens 10 Plätze – das prüft der Browser (max), das Servlet und die Datenbank (CHECK) --%>
            <div class="feld"><label for="plaetze">Plätze (max. 10)</label><input type="number" id="plaetze" name="plaetze" required min="1" max="10" value="${empty param.plaetze ? 10 : fn:escapeXml(param.plaetze)}"></div>
          </div>
          <c:forEach items="${['dauer', 'level', 'preis', 'plaetze']}" var="f">
            <c:if test="${not empty fehler[f]}"><small class="feld-fehler">${fehler[f]}</small></c:if>
          </c:forEach>
          <button type="submit" class="button">Workshop anlegen</button>
        </form>
      </div>

      <h2 class="kategorie-titel">Alle Workshops</h2>
      <div class="raster">
        <c:forEach items="${angebote}" var="w">
          <article class="karte workshop">
            <h3><c:out value="${w.name}" /></h3>
            <p><c:out value="${w.beschreibung}" /></p>
            <ul class="pillen"><li><c:out value="${w.dauer}" /></li><li><c:out value="${w.level}" /></li><li>${w.maxPersonen} Plätze</li></ul>
            <div class="fuss"><span class="preis"><fmt:formatNumber value="${w.preis}" type="currency" currencySymbol="€" maxFractionDigits="0" /></span></div>
          </article>
        </c:forEach>
      </div>
    </div>
    <div class="abschnitt"></div>
<%@ include file="/WEB-INF/jspf/admin-fuss.jspf" %>
