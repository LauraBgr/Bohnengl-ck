<%-- =====================================================================
     admin/produkte.jsp – alle Shop-Produkte verwalten: bearbeiten, neu anlegen, aus- und einblenden.
     Ausgeblendete Produkte sieht im Shop niemand mehr, alte Bestellungen bleiben aber vollständig.
     Bearbeiten und Anlegen: admin/produkt.jsp → AdminProduktServlet.
     ===================================================================== --%>
<%@ page contentType="text/html; charset=UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%@ taglib prefix="b" tagdir="/WEB-INF/tags" %>
<c:set var="titel" value="Produkte" />
<c:set var="seite" value="produkte" />
<%@ include file="/WEB-INF/jspf/admin-kopf.jspf" %>
<%-- Alle Produkte, auch ausgeblendete (ProduktDao.getAlleFuerAdmin) --%>
<c:set var="liste" value="${produkte.alleFuerAdmin}" />
    <div class="container">
      <section class="kopf kopf-mit-knopf">
        <h1>Produkte. <span class="grau">Was gibt es im Shop?</span></h1>
        <a href="produkt.jsp" class="button">+ Neues Produkt</a>
      </section>
      <p class="grau">${liste.size()} Produkte, davon
        <%-- Ausgeblendete zählen: c:set in der Schleife erhöht die Variable --%>
        <c:set var="aus" value="0" /><c:forEach items="${liste}" var="p"><c:if test="${not p.aktiv}"><c:set var="aus" value="${aus + 1}" /></c:if></c:forEach>
        ${aus} ausgeblendet</p>
      <div class="tabelle-scroll">
        <table class="termine admin-tabelle produkt-tabelle">
          <caption class="unsichtbar">Alle Produkte</caption>
          <thead><tr><th scope="col">Foto</th><th scope="col">Produkt</th><th scope="col">Preis</th><th scope="col">Bewertung</th><th scope="col">Status</th><th scope="col"><span class="unsichtbar">Aktionen</span></th></tr></thead>
          <tbody>
            <c:forEach items="${liste}" var="p">
              <%-- Ausgeblendete Produkte grau (Klasse vorbei) --%>
              <tr class="${p.aktiv ? '' : 'vorbei'}">
                <td class="mini-foto"><b:produktbild motiv="${p.motiv}" name="${p.name}" herkunft="${p.herkunft}" roestgrad="${p.roestgrad}" text="${p.bildText}" /></td>
                <td><strong><c:out value="${p.name}" /></strong><br>
                    <span class="grau klein">${p.kategorie eq 'bohnen' ? 'Bohnen' : p.kategorie eq 'abo' ? 'Abo & Geschenke' : p.kategorie eq 'zubehoer' ? 'Zubehör' : 'Merch'}<c:if test="${not empty p.etikett}"> · <c:out value="${p.etikett}" /></c:if></span></td>
                <td><c:out value="${p.preisZusatz eq 'ab' ? 'ab ' : ''}" /><fmt:formatNumber value="${p.preis}" type="currency" currencySymbol="€" /></td>
                <td>${p.anzahlBewertungen gt 0 ? '' : '–'}<c:if test="${p.anzahlBewertungen gt 0}"><fmt:formatNumber value="${p.sterne}" maxFractionDigits="1" /> ★ <span class="grau klein">(${p.anzahlBewertungen})</span></c:if></td>
                <td><span class="status-pille ${p.aktiv ? 'status-zugestellt' : 'status-storniert'}">${p.aktiv ? 'Im Shop' : 'Ausgeblendet'}</span></td>
                <td class="aktionen">
                  <a href="produkt.jsp?id=${p.id}" class="button rahmen klein" aria-label="<c:out value='${p.name}' /> bearbeiten">Bearbeiten</a>
                  <%-- Ein kleines Formular pro Zeile: schickt id und den neuen Zustand (aktiv=0/1) an das AdminServlet --%>
                  <form action="aktion" method="post">
                    <input type="hidden" name="csrf" value="${sessionScope.csrf}">
                    <input type="hidden" name="aktion" value="produkt-sichtbar">
                    <input type="hidden" name="id" value="${p.id}">
                    <input type="hidden" name="aktiv" value="${p.aktiv ? '0' : '1'}">
                    <button type="submit" class="link-button">${p.aktiv ? 'Ausblenden' : 'Einblenden'}</button>
                  </form>
                  <c:if test="${p.aktiv}"><a href="../produkt.jsp?id=${p.id}" class="mehr klein">Im Shop ansehen</a></c:if>
                </td>
              </tr>
            </c:forEach>
          </tbody>
        </table>
      </div>
    </div>
    <div class="abschnitt"></div>
<%@ include file="/WEB-INF/jspf/admin-fuss.jspf" %>
