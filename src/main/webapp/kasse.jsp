<%-- Kasse, Schritt 1 von 2: Lieferadresse.
     Ist man eingeloggt, sind die Felder schon mit den Kontodaten ausgefüllt.
     Das Formular geht an das KasseServlet (/kasse), danach weiter zu bezahlen.jsp. --%>
<%@ page contentType="text/html; charset=UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%-- Leerer Warenkorb? Dann gibt es nichts zu bezahlen → zurück zum Warenkorb.
     Das muss VOR dem Kopf stehen: Eine Weiterleitung geht nur, solange noch nichts an den Browser geschickt wurde. --%>
<c:set var="korb" value="${sessionScope.warenkorb}" />
<c:if test="${empty korb or korb.leer}"><c:redirect url="warenkorb.jsp" /></c:if>
<c:set var="titel" value="Kasse" />
<c:set var="seite" value="warenkorb" />
<%@ include file="/WEB-INF/jspf/kopf.jspf" %>
<%-- Vorlage für die Adressfelder: das eingeloggte Kundenkonto (oder leer) --%>
<c:set var="vorlage" value="${sessionScope.kunde}" />
    <div class="container">
      <section class="kopf">
        <h1>Kasse. <span class="grau">Wohin dürfen wir liefern?</span></h1>
      </section>
      <ol class="schritte-leiste"><li class="fertig">Warenkorb</li><li class="aktiv">Adresse</li><li>Bezahlen</li><li>Fertig</li></ol>

      <c:if test="${empty sessionScope.kunde}">
        <p class="grau">Schon Kundin oder Kunde? <a href="konto.jsp?weiter=kasse.jsp">Melde dich an</a>, dann ist alles schon ausgefüllt, und du findest die Bestellung später in deinem Konto.</p>
      </c:if>

      <div class="kasse-layout">
        <form class="karte formular" action="kasse" method="post">
          <input type="hidden" name="csrf" value="${sessionScope.csrf}">
          <h3>Lieferadresse</h3>
          <%@ include file="/WEB-INF/jspf/kontaktfelder.jspf" %>
          <button type="submit" class="button">Weiter zum Bezahlen</button>
        </form>

        <aside class="karte summen">
          <h3>Deine Bestellung</h3>
          <ul class="mini-liste">
            <c:forEach items="${korb.positionen}" var="pos">
              <li><span>${pos.menge} × ${pos.name}</span><span><fmt:formatNumber value="${pos.summe}" type="currency" currencySymbol="€" /></span></li>
            </c:forEach>
          </ul>
          <table>
            <c:if test="${korb.rabatt gt 0}"><tr class="rabatt"><td>Gutschein <c:out value="${korb.gutschein.code}" /></td><td>−<fmt:formatNumber value="${korb.rabatt}" type="currency" currencySymbol="€" /></td></tr></c:if>
            <tr><td>Versand</td><td>${korb.versand eq 0 ? 'kostenlos' : ''}<c:if test="${korb.versand gt 0}"><fmt:formatNumber value="${korb.versand}" type="currency" currencySymbol="€" /></c:if></td></tr>
            <tr class="gesamt"><td>Gesamt</td><td><fmt:formatNumber value="${korb.gesamtpreis}" type="currency" currencySymbol="€" /></td></tr>
            <c:set var="steuern" value="${korb.steuern}" />
            <%@ include file="/WEB-INF/jspf/steuerzeilen.jspf" %>
          </table>
          <a href="warenkorb.jsp" class="mehr">Warenkorb ändern</a>
        </aside>
      </div>
    </div>
    <div class="abschnitt"></div>
<%@ include file="/WEB-INF/jspf/fuss.jspf" %>
