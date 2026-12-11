<%-- =====================================================================
     admin/reservierungen.jsp – Tischreservierungen eines Tages (Standard: heute).
     Tag wählen per GET: reservierungen.jsp?datum=2026-11-07
     Oben eine Belegungsübersicht: pro Tisch die reservierten Zeiten.
     ===================================================================== --%>
<%@ page contentType="text/html; charset=UTF-8" import="java.time.LocalDate" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<c:set var="titel" value="Reservierungen" />
<c:set var="seite" value="reservierungen" />
<%@ include file="/WEB-INF/jspf/admin-kopf.jspf" %>
<%-- Datum aus der Adresse nur übernehmen, wenn es das Format JJJJ-MM-TT hat, sonst heute --%>
<c:set var="tag" value="${param.datum.matches('[0-9]{4}-[0-9]{2}-[0-9]{2}') ? LocalDate.parse(param.datum) : LocalDate.now()}" />
<c:set var="liste" value="${reservierungen.fuerTag(tag)}" />
    <div class="container">
      <section class="kopf">
        <h1>Reservierungen. <span class="grau">Wer sitzt wann wo?</span></h1>
      </section>

      <form class="suchleiste" action="reservierungen.jsp" method="get">
        <a href="reservierungen.jsp?datum=${tag.minusDays(1)}" class="button rahmen klein" aria-label="Vorheriger Tag">‹</a>
        <label class="unsichtbar" for="datum">Tag</label>
        <input type="date" id="datum" name="datum" value="${tag}">
        <button type="submit" class="button">Anzeigen</button>
        <a href="reservierungen.jsp?datum=${tag.plusDays(1)}" class="button rahmen klein" aria-label="Nächster Tag">›</a>
      </form>

      <%-- Kennzahlen: stornierte Reservierungen zählen nicht mit --%>
      <c:set var="aktive" value="0" /><c:set var="gaeste" value="0" />
      <c:forEach items="${liste}" var="r"><c:if test="${not r.storniert}"><c:set var="aktive" value="${aktive + 1}" /><c:set var="gaeste" value="${gaeste + r.personen}" /></c:if></c:forEach>
      <div class="kennzahlen-admin">
        <div class="karte"><span class="grau">Reservierungen</span><strong>${aktive}</strong></div>
        <div class="karte"><span class="grau">Gäste</span><strong>${gaeste}</strong></div>
      </div>

      <%-- Belegung pro Tisch --%>
      <h2 class="kategorie-titel">Belegung</h2>
      <div class="raster belegung">
        <%-- Für jeden Tisch die belegten Zeiten des Tages --%>
        <c:forEach items="${reservierungen.tische}" var="t">
          <div class="karte">
            <strong><c:out value="${t.name}" /></strong> <span class="grau klein">${t.plaetze} Plätze · <c:out value="${t.bereich}" /></span>
            <ul class="pillen">
              <c:set var="leer" value="${true}" />
              <c:forEach items="${liste}" var="r">
                <c:if test="${r.tischId eq t.id and not r.storniert}"><li>${r.uhrzeitText}–${r.bisText}</li><c:set var="leer" value="${false}" /></c:if>
              </c:forEach>
              <c:if test="${leer}"><li>frei</li></c:if>
            </ul>
          </div>
        </c:forEach>
      </div>

      <h2 class="kategorie-titel">Alle Reservierungen am <fmt:parseDate value="${tag}" pattern="yyyy-MM-dd" var="tagDatum" /><fmt:formatDate value="${tagDatum}" pattern="EEEE, d. MMMM yyyy" /></h2>
      <div class="tabelle-scroll">
        <%-- Alle Reservierungen des Tages mit Kontaktdaten (Eingaben der Gäste immer mit c:out) --%>
        <table class="termine admin-tabelle">
          <caption class="unsichtbar">Reservierungen des Tages</caption>
          <thead><tr><th scope="col">Uhrzeit</th><th scope="col">Tisch</th><th scope="col">Pers.</th><th scope="col">Name &amp; Kontakt</th><th scope="col">Anmerkungen</th><th scope="col">Status</th></tr></thead>
          <tbody>
            <c:if test="${empty liste}"><tr><td colspan="6" class="grau">Keine Reservierungen an diesem Tag.</td></tr></c:if>
            <c:forEach items="${liste}" var="r">
              <tr class="${r.storniert ? 'vorbei' : ''}">
                <td><strong>${r.uhrzeitText}</strong>–${r.bisText}<br><span class="grau klein">${r.nummer}</span></td>
                <td><c:out value="${r.tischName}" /></td>
                <td>${r.personen}</td>
                <td><strong><c:out value="${r.name}" /></strong><br><a href="mailto:<c:out value='${r.email}' />"><c:out value="${r.email}" /></a><br><c:out value="${r.telefon}" />
                    <br><span class="klein ${empty r.kundeId ? 'grau' : 'frei'}">${empty r.kundeId ? 'Gast' : 'Kundenkonto'}</span></td>
                <td class="anmerkung"><c:out value="${r.anmerkungen}" /></td>
                <td>
                  <c:choose>
                    <c:when test="${r.storniert}"><span class="status-pille status-storniert">Storniert</span></c:when>
                    <c:otherwise>
                      <span class="status-pille status-zugestellt">Bestätigt</span>
                      <c:if test="${not r.vorbei}">
                        <form action="aktion" method="post">
                          <input type="hidden" name="csrf" value="${sessionScope.csrf}">
                          <input type="hidden" name="aktion" value="storno-reservierung">
                          <input type="hidden" name="id" value="${r.id}">
                          <input type="hidden" name="zurueck" value="reservierungen.jsp?datum=${tag}">
                          <button type="submit" class="link-button" aria-label="Reservierung ${r.nummer} stornieren">Stornieren</button>
                        </form>
                      </c:if>
                    </c:otherwise>
                  </c:choose>
                </td>
              </tr>
            </c:forEach>
          </tbody>
        </table>
      </div>
    </div>
    <div class="abschnitt"></div>
<%@ include file="/WEB-INF/jspf/admin-fuss.jspf" %>
