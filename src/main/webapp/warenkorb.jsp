<%-- Warenkorb: zeigt alle Artikel aus der Session, Mengen ändern, entfernen, Summe.
     Der Warenkorb ist ein Java-Objekt (Klasse Warenkorb) in der Session: ${sessionScope.warenkorb} --%>
<%@ page contentType="text/html; charset=UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<%@ taglib prefix="b" tagdir="/WEB-INF/tags" %>
<c:set var="titel" value="Warenkorb" />
<c:set var="seite" value="warenkorb" />
<%@ include file="/WEB-INF/jspf/kopf.jspf" %>
<%-- Kurzname korb für den Warenkorb aus der Session. Alle Rechnungen (Summe, Versand, Rabatt) macht die
     Java-Klasse Warenkorb; die Seite zeigt nur an (MVC: keine Logik in der View).
     <fmt:message key="…"/> holt feste Texte aus texte.properties, <fmt:formatNumber type="currency"/> formatiert Preise. --%>
<c:set var="korb" value="${sessionScope.warenkorb}" />
    <div class="container">
      <section class="kopf">
        <h1><fmt:message key="korb.titel" /> <span class="grau"><fmt:message key="${empty korb or korb.leer ? 'korb.leer' : 'korb.fast'}" /></span></h1>
      </section>

      <c:choose>
        <%-- Leer, wenn es noch keinen Warenkorb gibt ODER keiner drin ist --%>
        <c:when test="${empty korb or korb.leer}">
          <p class="grau"><fmt:message key="korb.leer.text" /></p>
          <p><a href="shop.jsp" class="button"><fmt:message key="korb.zumshop" /></a> <a href="quiz.jsp" class="button rahmen"><fmt:message key="korb.quiz" /></a></p>
        </c:when>
        <c:otherwise>
          <h2 class="unsichtbar"><fmt:message key="korb.artikel" /></h2>
          <div class="kasse-layout">
            <div class="karte korb-liste">
              <%-- Eine Zeile pro Artikel: Bild, Name, Menge, Summe, Entfernen --%>
              <c:forEach items="${korb.positionen}" var="pos">
                <div class="korb-zeile">
                  <a href="produkt.jsp?id=${pos.produktId}" class="korb-bild"><b:produktbild motiv="${pos.motiv}" name="${pos.name}" /></a>
                  <div class="korb-name">
                    <a href="produkt.jsp?id=${pos.produktId}" class="still"><strong>${pos.name}</strong></a>
                    <span class="grau"><fmt:formatNumber value="${pos.einzelpreis}" type="currency" currencySymbol="€" />&#32;<fmt:message key="korb.proStueck" /></span>
                  </div>
                  <%-- Menge ändern: eigenes kleines Formular pro Zeile --%>
                  <form action="warenkorb" method="post" class="menge-form">
                    <input type="hidden" name="csrf" value="${sessionScope.csrf}">
                    <input type="hidden" name="aktion" value="aendern">
                    <input type="hidden" name="id" value="${pos.produktId}">
                    <label class="unsichtbar" for="m${pos.produktId}"><fmt:message key="korb.menge" /></label>
                    <input type="number" id="m${pos.produktId}" name="menge" value="${pos.menge}" min="0" max="20">
                    <button type="submit" class="link-button"><fmt:message key="korb.aendern" /></button>
                  </form>
                  <strong class="korb-summe"><fmt:formatNumber value="${pos.summe}" type="currency" currencySymbol="€" /></strong>
                  <%-- Entfernen: ✕ sieht man, der Screenreader liest „… entfernen“ (aria-label) --%>
                  <form action="warenkorb" method="post">
                    <input type="hidden" name="csrf" value="${sessionScope.csrf}">
                    <input type="hidden" name="aktion" value="entfernen">
                    <input type="hidden" name="id" value="${pos.produktId}">
                    <button type="submit" class="link-button entfernen" aria-label="<fmt:message key="korb.entfernen"><fmt:param value="${fn:escapeXml(pos.name)}" /></fmt:message>">✕</button>
                  </form>
                </div>
              </c:forEach>
            </div>

            <%-- Zusammenfassung rechts (auf dem Handy darunter) --%>
            <aside class="karte summen">
              <h3><fmt:message key="korb.zusammenfassung" /></h3>
              <table>
                <tr><td><fmt:message key="korb.zwischensumme"><fmt:param value="${korb.anzahl}" /></fmt:message></td><td><fmt:formatNumber value="${korb.warenwert}" type="currency" currencySymbol="€" /></td></tr>
                <%-- Rabattzeile nur, wenn ein gültiger Gutschein im Warenkorb liegt --%>
                <c:if test="${korb.rabatt gt 0}"><tr class="rabatt"><td><fmt:message key="korb.gutschein" /> <c:out value="${korb.gutschein.code}" /></td><td>−<fmt:formatNumber value="${korb.rabatt}" type="currency" currencySymbol="€" /></td></tr></c:if>
                <%-- Versand: ab 30 € kostenlos, sonst 4,90 € (Regel in Warenkorb.getVersand) --%>
                <tr><td><fmt:message key="korb.versand" /></td><td><c:if test="${korb.versand eq 0}"><fmt:message key="korb.kostenlos" /></c:if><c:if test="${korb.versand gt 0}"><fmt:formatNumber value="${korb.versand}" type="currency" currencySymbol="€" /></c:if></td></tr>
                <tr class="gesamt"><td><fmt:message key="korb.gesamt" /></td><td><fmt:formatNumber value="${korb.gesamtpreis}" type="currency" currencySymbol="€" /></td></tr>
                <%-- Enthaltene Mehrwertsteuer je Steuersatz (7 % Bohnen, 19 % Zubehör) --%>
                <c:set var="steuern" value="${korb.steuern}" />
                <%@ include file="/WEB-INF/jspf/steuerzeilen.jspf" %>
              </table>
              <%-- Hinweis „Noch x €, dann ist der Versand kostenlos“ --%>
              <c:if test="${korb.fehltBisVersandfrei gt 0}">
                <fmt:formatNumber var="fehlt" value="${korb.fehltBisVersandfrei}" type="currency" currencySymbol="€" />
                <p class="grau klein"><fmt:message key="korb.nochVersandfrei"><fmt:param value="${fehlt}" /></fmt:message></p>
              </c:if>
              <%-- Gutscheincode: eingeben, oder den eingelösten anzeigen und entfernen --%>
              <c:choose>
                <c:when test="${empty korb.gutschein}">
                  <form action="warenkorb" method="post" class="gutschein-form">
                    <input type="hidden" name="csrf" value="${sessionScope.csrf}">
                    <input type="hidden" name="aktion" value="gutschein">
                    <label for="gutschein-code"><fmt:message key="korb.gutscheincode" /></label>
                    <div class="zeile">
                      <input type="text" id="gutschein-code" name="code" maxlength="30" autocomplete="off" placeholder="<fmt:message key="korb.gutschein.platzhalter" />">
                      <button type="submit" class="button rahmen klein"><fmt:message key="korb.einloesen" /></button>
                    </div>
                  </form>
                </c:when>
                <c:otherwise>
                  <form action="warenkorb" method="post" class="gutschein-form">
                    <input type="hidden" name="csrf" value="${sessionScope.csrf}">
                    <input type="hidden" name="aktion" value="gutschein-weg">
                    <p class="klein"><fmt:message key="korb.gutschein" /> <strong><c:out value="${korb.gutschein.code}" /></strong> (${korb.gutschein.wert})
                      <button type="submit" class="link-button"><fmt:message key="korb.gutschein.entfernen" /></button></p>
                    <%-- Gutschein passt nicht mehr (z. B. Mindestwert unterschritten, nachdem Artikel entfernt wurden) --%>
                    <c:if test="${not empty korb.gutscheinProblem}"><p class="feld-fehler klein">${korb.gutscheinProblem}</p></c:if>
                  </form>
                </c:otherwise>
              </c:choose>
              <a href="kasse.jsp" class="button breit"><fmt:message key="korb.zurkasse" /></a>
              <a href="shop.jsp" class="mehr"><fmt:message key="korb.weiter" /></a>
            </aside>
          </div>
        </c:otherwise>
      </c:choose>
    </div>
    <div class="abschnitt"></div>
<%@ include file="/WEB-INF/jspf/fuss.jspf" %>
