<%-- =====================================================================
     admin/bestellungen.jsp – Shop-Bestellungen mit Status, Filter und Blättern.
     Filter per GET: bestellungen.jsp?status=versendet&s=2  (s = Seite)
     Der Status wird mit einem kleinen Formular pro Zeile geändert (AdminServlet, aktion=status).
     Wechselt er auf „Versendet“, bekommt der Kunde automatisch eine E-Mail.
     ===================================================================== --%>
<%@ page contentType="text/html; charset=UTF-8" import="de.bohnenglueck.model.Seite, de.bohnenglueck.model.BestellStatus" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<c:set var="titel" value="Bestellungen" />
<c:set var="seite" value="bestellungen" />
<%@ include file="/WEB-INF/jspf/admin-kopf.jspf" %>
<%-- Nur bekannte Status-Werte übernehmen, alles andere = alle --%>
<c:set var="filter" value="${empty BestellStatus.aus(param.status) ? '' : param.status}" />
<c:set var="blatt" value="${bestellungen.seite(filter, Seite.nummerAus(param.s))}" />
<c:set var="anzahl" value="${bestellungen.anzahlNachStatus}" />
<c:set var="blattLink" value="bestellungen.jsp?status=${filter}&" />
    <div class="container">
      <section class="kopf">
        <h1>Bestellungen. <span class="grau">Was muss verschickt werden?</span></h1>
      </section>

      <%-- Filter-Leiste: ein Link pro Status mit Anzahl --%>
      <%-- Ein Link pro Status, mit Anzahl aus BestellungDao.getAnzahlNachStatus --%>
      <nav class="filter-leiste" aria-label="Nach Status filtern">
        <a href="bestellungen.jsp" class="${empty filter ? 'aktiv' : ''}">Alle</a>
        <c:forEach items="${BestellStatus.values()}" var="st">
          <a href="bestellungen.jsp?status=${st.schluessel}" class="${filter eq st.schluessel ? 'aktiv' : ''}">${st.bezeichnung} <span class="zaehler">${anzahl[st.schluessel]}</span></a>
        </c:forEach>
      </nav>

      <p class="grau">${blatt.gesamt}&#32;${blatt.gesamt eq 1 ? 'Bestellung' : 'Bestellungen'}</p>
      <div class="tabelle-scroll">
        <table class="termine admin-tabelle">
          <caption class="unsichtbar">Shop-Bestellungen</caption>
          <thead><tr><th scope="col">Bestellung</th><th scope="col">Kunde</th><th scope="col">Lieferadresse</th><th scope="col">Artikel</th><th scope="col">Betrag</th><th scope="col">Status</th></tr></thead>
          <tbody>
            <c:if test="${empty blatt.eintraege}"><tr><td colspan="6" class="grau">Keine Bestellungen.</td></tr></c:if>
            <c:forEach items="${blatt.eintraege}" var="be">
              <tr class="${be.status.schluessel eq 'storniert' ? 'vorbei' : ''}">
                <td><strong>${be.bestellnummer}</strong><br><span class="grau klein">${be.bestelltAmText}</span>
                    <br><a href="../rechnung?nr=${be.bestellnummer}" class="klein" target="_blank" rel="noopener">Rechnung (PDF)</a></td>
                <td><strong><c:out value="${be.name}" /></strong><br><a href="mailto:<c:out value='${be.email}' />"><c:out value="${be.email}" /></a><br><c:out value="${be.telefon}" /></td>
                <td><c:out value="${be.strasse}" />&#32;<c:out value="${be.hausnummer}" /><br><c:out value="${be.plz}" />&#32;<c:out value="${be.ort}" /></td>
                <td><c:forEach items="${be.positionen}" var="pos">${pos.menge} × <c:out value="${pos.name}" /><br></c:forEach></td>
                <td><fmt:formatNumber value="${be.gesamtpreis}" type="currency" currencySymbol="€" />
                    <br><span class="grau klein">${be.zahlungsart}<c:if test="${not empty be.gutscheinCode}"> · Gutschein <c:out value="${be.gutscheinCode}" /> (−<fmt:formatNumber value="${be.gutscheinRabatt}" type="currency" currencySymbol="€" />)</c:if></span></td>
                <td>
                  <span class="status-pille status-${be.status.schluessel}">${be.status.bezeichnung}</span>
                  <%-- Status ändern: zurueck führt nach dem Speichern auf dieselbe gefilterte Seite zurück --%>
                  <form action="aktion" method="post" class="status-form">
                    <input type="hidden" name="csrf" value="${sessionScope.csrf}">
                    <input type="hidden" name="aktion" value="status">
                    <input type="hidden" name="id" value="${be.id}">
                    <input type="hidden" name="zurueck" value="bestellungen.jsp?status=${filter}&amp;s=${blatt.nummer}">
                    <label class="unsichtbar" for="st${be.id}">Neuer Status für ${be.bestellnummer}</label>
                    <select id="st${be.id}" name="status">
                      <c:forEach items="${BestellStatus.values()}" var="st">
                        <option value="${st.schluessel}" ${st eq be.status ? 'selected' : ''}>${st.bezeichnung}</option>
                      </c:forEach>
                    </select>
                    <button type="submit" class="link-button">Ändern</button>
                  </form>
                </td>
              </tr>
            </c:forEach>
          </tbody>
        </table>
      </div>
      <%-- Seitennavigation; nutzt die Variablen blatt und blattLink von oben --%>
      <%@ include file="/WEB-INF/jspf/blaettern.jspf" %>
    </div>
    <div class="abschnitt"></div>
<%@ include file="/WEB-INF/jspf/admin-fuss.jspf" %>
