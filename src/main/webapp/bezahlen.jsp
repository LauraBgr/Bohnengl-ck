<%-- Bezahlen (SIMULIERT – es fließt kein echtes Geld).
     Gemeinsame Seite für Workshop-Buchungen (bezahlen.jsp?fuer=workshop) und Shop-Bestellungen (?fuer=shop).
     Oben steht die Zusammenfassung, darunter die Zahlungsart. Das Formular geht an das BezahlenServlet. --%>
<%@ page contentType="text/html; charset=UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<c:set var="workshop" value="${param.fuer eq 'workshop'}" />
<c:set var="buchung" value="${sessionScope.offeneBuchung}" />
<c:set var="bestellung" value="${sessionScope.offeneBestellung}" />
<%-- Gibt es nichts zu bezahlen (z. B. Seite direkt aufgerufen), zurück zum Anfang --%>
<c:if test="${workshop and empty buchung}"><c:redirect url="workshops.jsp" /></c:if>
<c:if test="${not workshop and empty bestellung}"><c:redirect url="warenkorb.jsp" /></c:if>
<c:set var="titel" value="Bezahlen" />
<c:set var="seite" value="${workshop ? 'workshops' : 'warenkorb'}" />
<%@ include file="/WEB-INF/jspf/kopf.jspf" %>
<%-- Der zu zahlende Betrag, je nachdem, worum es geht --%>
<c:set var="betrag" value="${workshop ? buchung.gesamtpreis : bestellung.gesamtpreis}" />
<c:set var="person" value="${workshop ? buchung : bestellung}" />
    <div class="container">
      <section class="kopf">
        <h1>Bezahlen. <span class="grau">Nur noch ein Schritt.</span></h1>
      </section>
      <ol class="schritte-leiste"><li class="fertig">${workshop ? 'Termin' : 'Warenkorb'}</li><li class="fertig">${workshop ? 'Deine Daten' : 'Adresse'}</li><li class="aktiv">Bezahlen</li><li>Fertig</li></ol>

      <div class="kasse-layout">
        <form class="karte formular" action="bezahlen" method="post">
          <input type="hidden" name="csrf" value="${sessionScope.csrf}">
          <input type="hidden" name="fuer" value="${workshop ? 'workshop' : 'shop'}">
          <h3>Zahlungsart</h3>
          <p class="demo-hinweis">Demo: Die Zahlung wird nur simuliert, es wird nichts abgebucht.
            Testkarte: <strong>4242 4242 4242 4242</strong>, ein Datum in der Zukunft, CVC <strong>123</strong>.</p>
          <c:if test="${not empty fehler.zahlungsart}"><small class="feld-fehler">${fehler.zahlungsart}</small></c:if>

          <%-- Auswahl ohne JavaScript: Die Radio-Buttons stehen VOR den Feldern. Mit dem
               Geschwister-Selektor ~ blendet CSS nur die Felder der gewählten Zahlungsart ein
               (wie beim Filter im alten Shop, siehe Abschnitt 18 in style.css). --%>
          <div class="zahlung">
            <c:set var="art" value="${empty param.zahlungsart ? 'karte' : param.zahlungsart}" />
            <input type="radio" name="zahlungsart" id="z-karte" value="karte" ${art eq 'karte' ? 'checked' : ''}>
            <input type="radio" name="zahlungsart" id="z-paypal" value="paypal" ${art eq 'paypal' ? 'checked' : ''}>
            <div class="zahlart-wahl">
              <label for="z-karte"><strong>Kreditkarte</strong><span>Visa, Mastercard, Amex</span></label>
              <label for="z-paypal"><strong>PayPal</strong><span>Schnell und sicher</span></label>
            </div>

            <div class="zahlart-felder karte-felder">
              <div class="felder">
                <div class="feld breit-ganz">
                  <label for="karte_name">Name auf der Karte</label>
                  <input type="text" id="karte_name" name="karte_name" autocomplete="cc-name" value="${fn:escapeXml(empty param.karte_name ? person.name : param.karte_name)}">
                  <c:if test="${not empty fehler.karte_name}"><small class="feld-fehler">${fehler.karte_name}</small></c:if>
                </div>
                <div class="feld breit-ganz">
                  <label for="karte_nummer">Kartennummer</label>
                  <%-- Die Kartennummer füllen wir nach einem Fehler absichtlich NICHT wieder ein --%>
                  <input type="text" id="karte_nummer" name="karte_nummer" inputmode="numeric" autocomplete="cc-number" placeholder="1234 5678 9012 3456" maxlength="23">
                  <c:if test="${not empty fehler.karte_nummer}"><small class="feld-fehler">${fehler.karte_nummer}</small></c:if>
                </div>
                <div class="feld">
                  <label for="karte_ablauf">Gültig bis</label>
                  <input type="text" id="karte_ablauf" name="karte_ablauf" autocomplete="cc-exp" placeholder="MM/JJ" maxlength="5" value="${fn:escapeXml(param.karte_ablauf)}">
                  <c:if test="${not empty fehler.karte_ablauf}"><small class="feld-fehler">${fehler.karte_ablauf}</small></c:if>
                </div>
                <div class="feld">
                  <label for="karte_cvc">CVC</label>
                  <input type="text" id="karte_cvc" name="karte_cvc" inputmode="numeric" autocomplete="cc-csc" placeholder="123" maxlength="4">
                  <c:if test="${not empty fehler.karte_cvc}"><small class="feld-fehler">${fehler.karte_cvc}</small></c:if>
                </div>
              </div>
            </div>

            <div class="zahlart-felder paypal-felder">
              <div class="feld">
                <label for="paypal_email">E-Mail deines PayPal-Kontos</label>
                <input type="email" id="paypal_email" name="paypal_email" value="${fn:escapeXml(empty param.paypal_email ? person.email : param.paypal_email)}">
                <c:if test="${not empty fehler.paypal_email}"><small class="feld-fehler">${fehler.paypal_email}</small></c:if>
              </div>
              <p class="grau klein">Nach dem Klick wirst du (simuliert) zu PayPal weitergeleitet und bestätigst dort die Zahlung.</p>
            </div>
          </div>

          <%-- Button-Lösung (§ 312j Abs. 3 BGB): Der Knopf, der den Kauf abschließt, muss eindeutig sagen,
               dass es etwas kostet – z. B. „zahlungspflichtig bestellen“. „Weiter“ oder „Bezahlen“ genügen nicht sicher. --%>
          <button type="submit" class="button">${workshop ? 'Zahlungspflichtig buchen' : 'Zahlungspflichtig bestellen'} (<fmt:formatNumber value="${betrag}" type="currency" currencySymbol="€" />)</button>
          <%-- Pflichtinformation vor dem Kauf: Widerrufsrecht (bei Workshops: Storno-Regel statt Widerruf) --%>
          <p class="grundpreis">${workshop ? 'Kostenlose Stornierung bis 48 Stunden vor Beginn. ' : ''}Hinweise zum <a href="widerruf.jsp" target="_blank" rel="noopener">Widerrufsrecht</a>.</p>
          <a href="${workshop ? 'buchen.jsp?termin=' += buchung.termin.id : 'kasse.jsp'}" class="mehr">Zurück und Angaben ändern</a>
        </form>

        <%-- Zusammenfassung --%>
        <aside class="karte summen">
          <c:choose>
            <c:when test="${workshop}">
              <h3><c:out value="${buchung.termin.workshop.name}" /></h3>
              <p class="grau">${buchung.termin.datumLang}<br>${buchung.termin.uhrzeit} Uhr</p>
              <table>
                <tr><td>${buchung.personen} × <fmt:formatNumber value="${buchung.einzelpreis}" type="currency" currencySymbol="€" /></td><td><fmt:formatNumber value="${buchung.zwischensumme}" type="currency" currencySymbol="€" /></td></tr>
                <c:if test="${buchung.rabattProzent gt 0}">
                  <tr class="rabatt"><td>Gruppenrabatt ${buchung.rabattProzent} %</td><td>−<fmt:formatNumber value="${buchung.rabatt}" type="currency" currencySymbol="€" /></td></tr>
                </c:if>
                <tr class="gesamt"><td>Gesamt</td><td><fmt:formatNumber value="${buchung.gesamtpreis}" type="currency" currencySymbol="€" /></td></tr>
                <%-- Workshops sind eine Dienstleistung: immer 19 % --%>
                <tr class="steuer"><td>enthaltene MwSt. 19 %</td><td><fmt:formatNumber value="${buchung.mwst}" type="currency" currencySymbol="€" /></td></tr>
              </table>
            </c:when>
            <c:otherwise>
              <h3>Deine Bestellung</h3>
              <ul class="mini-liste">
                <c:forEach items="${bestellung.positionen}" var="pos">
                  <li><span>${pos.menge} × ${pos.name}</span><span><fmt:formatNumber value="${pos.summe}" type="currency" currencySymbol="€" /></span></li>
                </c:forEach>
              </ul>
              <table>
                <c:if test="${not empty bestellung.gutscheinCode}"><tr class="rabatt"><td>Gutschein <c:out value="${bestellung.gutscheinCode}" /></td><td>−<fmt:formatNumber value="${bestellung.gutscheinRabatt}" type="currency" currencySymbol="€" /></td></tr></c:if>
                <tr><td>Versand</td><td>${bestellung.versand eq 0 ? 'kostenlos' : ''}<c:if test="${bestellung.versand gt 0}"><fmt:formatNumber value="${bestellung.versand}" type="currency" currencySymbol="€" /></c:if></td></tr>
                <tr class="gesamt"><td>Gesamt</td><td><fmt:formatNumber value="${bestellung.gesamtpreis}" type="currency" currencySymbol="€" /></td></tr>
                <c:set var="steuern" value="${bestellung.steuern}" />
                <%@ include file="/WEB-INF/jspf/steuerzeilen.jspf" %>
              </table>
            </c:otherwise>
          </c:choose>
          <%-- Kontaktdaten zur Kontrolle (c:out, weil es Eingaben sind) --%>
          <p class="grau klein"><strong><c:out value="${person.name}" /></strong><br><c:out value="${person.adresse}" /><br><c:out value="${person.email}" /></p>
        </aside>
      </div>
    </div>
    <div class="abschnitt"></div>
<%@ include file="/WEB-INF/jspf/fuss.jspf" %>
