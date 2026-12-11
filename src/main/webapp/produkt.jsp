<%-- Produkt-Detailseite: großes Foto, Beschreibung, In den Warenkorb, Bewertungen.
     Welches Produkt? Steht in der Adresse: produkt.jsp?id=7 --%>
<%@ page contentType="text/html; charset=UTF-8" %>
<%-- import macht die Klasse auch in der EL bekannt: ${Warenkorb.VERSANDKOSTEN} liest die Konstante aus Java,
     so steht der Versandpreis nur an EINER Stelle im Projekt --%>
<%@ page import="de.bohnenglueck.model.Warenkorb" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<%@ taglib prefix="b" tagdir="/WEB-INF/tags" %>
<%-- Das Produkt holen wir VOR dem Kopf, weil sein Name im Browser-Tab stehen soll.
     Der Kopf legt die Bean "produkte" erst später an, darum hier eine eigene (scope="page" = nur für diese Seite).
     matches('[0-9]+') prüft, ob id wirklich eine Zahl ist – sonst bleibt p leer. --%>
<jsp:useBean id="produktDao" class="de.bohnenglueck.db.ProduktDao" scope="page" />
<c:if test="${param.id.matches('[0-9]{1,9}')}"><c:set var="p" value="${produktDao.finde(param.id)}" /></c:if>
<%-- Im Admin-Bereich ausgeblendete Produkte gibt es für Besucher nicht --%>
<c:if test="${not empty p and not p.aktiv}"><c:remove var="p" /></c:if>
<c:set var="titel" value="${empty p ? 'Produkt nicht gefunden' : p.name}" />
<c:set var="seite" value="shop" />
<%@ include file="/WEB-INF/jspf/kopf.jspf" %>
    <div class="container">
      <c:choose>
        <c:when test="${empty p}">
          <section class="kopf"><h1><fmt:message key="produkt.fehlt.titel" /> <span class="grau"><fmt:message key="produkt.fehlt.text" /></span></h1></section>
          <p><a href="shop.jsp" class="button"><fmt:message key="produkt.zumshop" /></a></p>
        </c:when>
        <c:otherwise>
          <p class="brotkrumen"><a href="shop.jsp">Shop</a> › <a href="shop.jsp?kat=${p.kategorie}"><fmt:message key="shop.kat.${p.kategorie}" /></a></p>

          <div class="produkt-detail">
            <div class="karte produkt-foto">
              <b:produktbild motiv="${p.motiv}" name="${p.name}" herkunft="${p.herkunft}" roestgrad="${p.roestgrad}" text="${p.bildText}" />
            </div>
            <div>
              <c:if test="${not empty p.etikett}"><span class="eyebrow">${p.etikett}</span></c:if>
              <h1 class="produkt-titel">${p.name}</h1>
              <c:if test="${p.anzahlBewertungen gt 0}">
                <a href="#bewertungen" class="still"><b:sterne wert="${p.sterneGerundet}" anzahl="${p.anzahlBewertungen}" /></a>
              </c:if>
              <p class="produkt-preis"><c:if test="${not empty p.preisZusatz and not p.zusatzHinten}">${p.preisZusatz}&nbsp;</c:if><fmt:formatNumber value="${p.preis}" type="currency" currencySymbol="€" /><c:if test="${p.zusatzHinten}">&nbsp;${p.preisZusatz}</c:if></p>
              <%-- Pflichtangaben zum Preis: Steuer, Versand und ggf. Grundpreis pro kg (Preisangabenverordnung).
                   Wertgutscheine enthalten keine Steuer (Mehrzweckgutschein, siehe model/Steuer). --%>
              <p class="grundpreis"><c:if test="${p.grundpreis gt 0}">${p.fuellmengeGramm} g · <fmt:formatNumber value="${p.grundpreis}" type="currency" currencySymbol="€" />&nbsp;/&nbsp;kg · </c:if><c:choose><c:when test="${p.mwstSatz gt 0}">inkl. ${p.mwstSatz}&nbsp;% MwSt.</c:when><c:otherwise>keine MwSt. enthalten (Wertgutschein)</c:otherwise></c:choose>, zzgl. Versand (<fmt:formatNumber value="${Warenkorb.VERSANDKOSTEN}" type="currency" currencySymbol="€" />, ab <fmt:formatNumber value="${Warenkorb.VERSANDFREI_AB}" type="currency" currencySymbol="€" maxFractionDigits="0" /> kostenlos)</p>
              <p class="grau">${p.beschreibung}</p>

              <%-- Nur bei Bohnen: Herkunft, Röstgrad, Aromen und Zubereitung als Steckbrief --%>
              <c:if test="${p.kategorie eq 'bohnen'}">
                <dl class="steckbrief">
                  <div><dt><fmt:message key="produkt.herkunft" /></dt><dd>${p.herkunft}</dd></div>
                  <div><dt><fmt:message key="shop.roestgrad" /></dt><dd><span class="roestgrad"><c:forEach begin="1" end="5" var="i"><i class="${i le p.roestgrad ? 'voll' : ''}"></i></c:forEach></span></dd></div>
                  <%-- fn:replace macht aus "nussig,schokoladig" → "nussig, schokoladig" --%>
                  <div><dt><fmt:message key="produkt.aromen" /></dt><dd class="gross-anfang">${fn:replace(fn:replace(p.aroma, 'wuerzig', 'würzig'), ',', ', ')}</dd></div>
                  <div><dt><fmt:message key="produkt.passtzu" /></dt><dd>${fn:replace(fn:replace(fn:replace(fn:replace(fn:replace(p.zubereitung, 'espresso', 'Siebträger'), 'vollautomat', 'Vollautomat'), 'filter', 'Handfilter'), 'frenchpress', 'French Press'), ',', ', ')}</dd></div>
                  <c:if test="${p.koffeinfrei}"><div><dt><fmt:message key="produkt.koffein" /></dt><dd><fmt:message key="produkt.entkoffeiniert" /></dd></div></c:if>
                </dl>
              </c:if>

              <form action="warenkorb" method="post" class="in-korb gross">
                <input type="hidden" name="csrf" value="${sessionScope.csrf}">
                <input type="hidden" name="aktion" value="hinzufuegen">
                <input type="hidden" name="id" value="${p.id}">
                <input type="hidden" name="zurueck" value="produkt.jsp?id=${p.id}">
                <label class="unsichtbar" for="menge"><fmt:message key="produkt.menge" /></label>
                <input type="number" id="menge" name="menge" value="1" min="1" max="20">
                <button type="submit" class="button"><fmt:message key="shop.inkorb" /></button>
              </form>
              <%-- Wunschliste: Herz gefüllt, wenn das Produkt schon drauf ist. Ohne Login führt das Servlet zur Anmeldung. --%>
              <c:set var="gemerkt" value="${not empty sessionScope.kunde and wunschliste.enthaelt(sessionScope.kunde.id, p.id)}" />
              <form action="wunschliste" method="post" class="wunsch-form">
                <input type="hidden" name="csrf" value="${sessionScope.csrf}">
                <input type="hidden" name="aktion" value="${gemerkt ? 'entfernen' : 'hinzufuegen'}">
                <input type="hidden" name="id" value="${p.id}">
                <input type="hidden" name="zurueck" value="produkt.jsp?id=${p.id}">
                <button type="submit" class="link-button" aria-pressed="${gemerkt}"><fmt:message key="${gemerkt ? 'produkt.wunsch.drauf' : 'produkt.wunsch.hinzu'}" /></button>
              </form>
              <p class="grau klein"><fmt:message key="produkt.versand" /></p>
            </div>
          </div>

          <%-- ===== BEWERTUNGEN ===== --%>
          <h2 class="kategorie-titel" id="bewertungen"><fmt:message key="produkt.bewertungen" /></h2>
          <div class="zweispaltig">
            <div>
              <c:set var="liste" value="${bewertungen.fuerProdukt(p.id)}" />
              <c:if test="${empty liste}"><p class="grau"><fmt:message key="produkt.keine" /></p></c:if>
              <c:forEach items="${liste}" var="bw">
                <article class="bewertung">
                  <b:sterne wert="${bw.sterne}" />
                  <%-- Name und Text kommen von Besuchern → immer mit c:out ausgeben (XSS-Schutz) --%>
                  <p><strong><c:out value="${bw.name}" /></strong> <span class="grau">· ${bw.datum}</span></p>
                  <c:if test="${not empty bw.text}"><p class="grau"><c:out value="${bw.text}" /></p></c:if>
                </article>
              </c:forEach>
            </div>

            <form class="karte formular" action="bewerten" method="post">
              <input type="hidden" name="csrf" value="${sessionScope.csrf}">
              <h3><fmt:message key="produkt.deine" /></h3>
              <input type="hidden" name="produkt" value="${p.id}">
              <fieldset class="sterne-wahl">
                <legend><fmt:message key="produkt.sterne" /></legend>
                <%-- Trick ohne JavaScript: Die Sterne stehen im HTML von 5 bis 1 und werden per CSS
                     (flex-direction: row-reverse) umgedreht angezeigt. So kann CSS mit dem Geschwister-Selektor ~
                     den gewählten Stern UND alle links davon gold färben. --%>
                <c:forEach begin="1" end="5" var="i">
                  <c:set var="s" value="${6 - i}" />
                  <input type="radio" id="stern${s}" name="sterne" value="${s}" ${s eq 5 ? 'required' : ''}>
                  <label for="stern${s}" title="${s}&#32;${s eq 1 ? 'Stern' : 'Sterne'}">★</label>
                </c:forEach>
              </fieldset>
              <label for="bw-name"><fmt:message key="produkt.name" /></label>
              <input type="text" id="bw-name" name="name" required maxlength="60" value="${fn:escapeXml(sessionScope.kunde.vorname)}">
              <label for="bw-text"><fmt:message key="produkt.eindruck" /></label>
              <textarea id="bw-text" name="text" rows="3" maxlength="500" placeholder="<fmt:message key="produkt.eindruck.platzhalter" />"></textarea>
              <button type="submit" class="button"><fmt:message key="produkt.abschicken" /></button>
            </form>
          </div>
          <%@ include file="/WEB-INF/jspf/zuletzt.jspf" %>
        </c:otherwise>
      </c:choose>
    </div>
    <div class="abschnitt"></div>
<%@ include file="/WEB-INF/jspf/fuss.jspf" %>
