<%-- =====================================================================
     admin/statistik.jsp – Kennzahlen und einfache Balkendiagramme für den Geschäftsführer.
     Die Diagramme sind HTML-Tabellen mit CSS-Balken (kein JavaScript, keine Bibliothek):
     Screenreader lesen sie wie eine Tabelle, jeder Wert steht als Text daneben, und
     title zeigt beim Darüberfahren einen Tooltip mit den Einzelheiten.
     Daten: StatistikDao (SQL mit GROUP BY) und NewsletterDao (JPA).
     ===================================================================== --%>
<%@ page contentType="text/html; charset=UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<c:set var="titel" value="Statistik" />
<c:set var="seite" value="statistik" />
<%@ include file="/WEB-INF/jspf/admin-kopf.jspf" %>
<jsp:useBean id="statistik" class="de.bohnenglueck.db.StatistikDao" scope="page" />
<jsp:useBean id="newsletterDao" class="de.bohnenglueck.db.NewsletterDao" scope="page" />
<c:set var="zahlen" value="${statistik.zahlen}" />
    <div class="container">
      <section class="kopf">
        <h1>Statistik. <span class="grau">Wie läuft das Café?</span></h1>
      </section>

      <%-- Kennzahlen als einzelne Zahlen (für eine einzelne Zahl ist eine Kachel besser als ein Diagramm) --%>
      <div class="kennzahlen-admin">
        <div class="karte"><span class="grau">Kundenkonten</span><strong>${zahlen.kunden}</strong></div>
        <div class="karte"><span class="grau">Bestellungen</span><strong>${zahlen.bestellungen}</strong></div>
        <div class="karte"><span class="grau">Workshop-Buchungen</span><strong>${zahlen.buchungen}</strong></div>
        <div class="karte"><span class="grau">Kommende Reservierungen</span><strong>${zahlen.reservierungen}</strong></div>
        <div class="karte"><span class="grau">Newsletter (bestätigt)</span><strong>${newsletterDao.anzahlBestaetigt()}</strong></div>
        <div class="karte"><span class="grau">Bewertungen zu prüfen</span><strong>${zahlen.offeneBewertungen}</strong>
          <c:if test="${zahlen.offeneBewertungen gt 0}"><a href="bewertungen.jsp" class="mehr klein">Prüfen</a></c:if></div>
      </div>

      <div class="zweispaltig">
        <%-- ===== Umsatz pro Monat (eine Datenreihe → keine Legende nötig, der Titel sagt, was es ist) ===== --%>
        <section class="karte info">
          <h2 class="kategorie-titel">Umsatz der letzten 6 Monate <span class="grau klein">(brutto, inkl. MwSt.)</span></h2>
          <table class="balken-diagramm">
            <caption class="unsichtbar">Umsatz pro Monat, Shop und Workshops zusammen</caption>
            <thead class="unsichtbar"><tr><th scope="col">Monat</th><th scope="col">Umsatz</th></tr></thead>
            <tbody>
              <c:forEach items="${statistik.umsatzProMonat}" var="m">
                <tr title="${m.text}: ${m.zusatz}">
                  <th scope="row">${m.text}</th>
                  <td>
                    <span class="balken" style="--anteil: ${m.anteil}%"></span>
                    <span class="balken-wert"><fmt:formatNumber value="${m.wert}" type="currency" currencySymbol="€" /></span>
                  </td>
                </tr>
              </c:forEach>
            </tbody>
          </table>
          <p class="grau klein">Ohne stornierte Bestellungen und Buchungen. Einzelheiten beim Darüberfahren.</p>
        </section>

        <%-- ===== Meistverkaufte Produkte ===== --%>
        <section class="karte info">
          <h2 class="kategorie-titel">Meistverkaufte Produkte</h2>
          <c:set var="top" value="${statistik.topProdukte}" />
          <c:if test="${empty top}"><p class="grau">Noch keine Bestellungen.</p></c:if>
          <table class="balken-diagramm">
            <caption class="unsichtbar">Die fünf meistverkauften Produkte nach Stückzahl</caption>
            <thead class="unsichtbar"><tr><th scope="col">Produkt</th><th scope="col">Stück</th></tr></thead>
            <tbody>
              <c:forEach items="${top}" var="p">
                <tr title="<c:out value='${p.text}' />: ${p.zusatz}">
                  <th scope="row"><c:out value="${p.text}" /></th>
                  <td>
                    <span class="balken" style="--anteil: ${p.anteil}%"></span>
                    <span class="balken-wert"><fmt:formatNumber value="${p.wert}" maxFractionDigits="0" /> Stück</span>
                  </td>
                </tr>
              </c:forEach>
            </tbody>
          </table>
        </section>
      </div>

      <%-- ===== Auslastung der kommenden Workshops (Werte in Prozent der Plätze) ===== --%>
      <section class="karte info" style="margin-top: 1.5rem;">
        <h2 class="kategorie-titel">Auslastung der kommenden Workshops</h2>
        <table class="balken-diagramm">
          <caption class="unsichtbar">Belegte Plätze je Termin in Prozent</caption>
          <thead class="unsichtbar"><tr><th scope="col">Termin</th><th scope="col">Auslastung</th></tr></thead>
          <tbody>
            <c:forEach items="${workshops.termine}" var="t">
              <tr title="${t.gebucht} von ${t.workshop.maxPersonen} Plätzen belegt">
                <th scope="row">${t.datumText} · <c:out value="${t.workshop.name}" /></th>
                <td>
                  <span class="balken" style="--anteil: ${t.auslastung}%"></span>
                  <span class="balken-wert">${t.auslastung} %</span>
                </td>
              </tr>
            </c:forEach>
          </tbody>
        </table>
      </section>
    </div>
    <div class="abschnitt"></div>
<%@ include file="/WEB-INF/jspf/admin-fuss.jspf" %>
