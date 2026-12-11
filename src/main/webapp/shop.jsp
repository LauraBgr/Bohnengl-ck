<%-- Shop: Aufbau wie alle Seiten (siehe Erklärung in index.jsp).
     Alle Artikel kommen jetzt aus der MySQL-Datenbank (ProduktDao).
     Suche, Filter und Sortierung sind ein normales GET-Formular: Die Auswahl steht in der Adresse,
     z. B. shop.jsp?q=kenia&kat=bohnen&sort=preis-auf. So kann man das Ergebnis auch als Link teilen. --%>
<%@ page contentType="text/html; charset=UTF-8" %>
<%@ page import="de.bohnenglueck.model.Warenkorb" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<%-- Eigene Tags aus dem Ordner WEB-INF/tags, z. B. <b:produktbild> und <b:sterne> --%>
<%@ taglib prefix="b" tagdir="/WEB-INF/tags" %>
<c:set var="titel" value="Shop" />
<c:set var="seite" value="shop" />
<%@ include file="/WEB-INF/jspf/kopf.jspf" %>
    <div class="container">
      <section class="kopf">
        <h1><fmt:message key="shop.titel" /> <span class="grau"><fmt:message key="shop.unter" /></span></h1>
        <div class="kopf-info">
          <div>
            <p><fmt:message key="shop.versandfrei" /></p>
            <a href="quiz.jsp" class="mehr"><fmt:message key="shop.quiz" /></a>
          </div>
        </div>
      </section>

      <%-- Die Kategorie-Pillen sind Links. c:url baut die Adresse und behält Suche und Sortierung bei. --%>
      <div class="filter">
        <%-- c:forTokens zerlegt einen Text am Komma. Jeder Eintrag ist "Schlüssel:Anzeigename",
             ein leerer Schlüssel bedeutet „Alle“. --%>
        <%-- Der Anzeigename kommt aus der Sprachdatei (shop.kat.alle, shop.kat.bohnen …) --%>
        <c:forTokens items=":alle,bohnen:bohnen,abo:abo,zubehoer:zubehoer,merch:merch" delims="," var="eintrag">
          <c:set var="schluessel" value="${fn:substringBefore(eintrag, ':')}" />
          <c:url value="shop.jsp" var="link">
            <c:if test="${not empty schluessel}"><c:param name="kat" value="${schluessel}" /></c:if>
            <c:if test="${not empty param.q}"><c:param name="q" value="${param.q}" /></c:if>
            <c:if test="${not empty param.sort}"><c:param name="sort" value="${param.sort}" /></c:if>
          </c:url>
          <%-- (empty param.kat ? '' : param.kat) macht aus "kein Parameter" einen leeren Text, damit der Vergleich klappt --%>
          <a href="${link}" class="${(empty param.kat ? '' : param.kat) eq schluessel ? 'aktiv' : ''}"><fmt:message key="shop.kat.${fn:substringAfter(eintrag, ':')}" /></a>
        </c:forTokens>
      </div>

      <%-- Such- und Sortierformular. method="get" hängt die Felder an die Adresse an. --%>
      <form class="suchleiste" action="shop.jsp" method="get">
        <%-- Die gewählte Kategorie unsichtbar mitschicken, damit sie beim Suchen erhalten bleibt --%>
        <c:if test="${not empty param.kat}"><input type="hidden" name="kat" value="${fn:escapeXml(param.kat)}"></c:if>
        <label class="unsichtbar" for="q"><fmt:message key="shop.suche" /></label>
        <input type="search" id="q" name="q" placeholder="<fmt:message key="shop.suche.platzhalter" />" value="${fn:escapeXml(param.q)}">
        <label class="unsichtbar" for="sort"><fmt:message key="shop.sortierung" /></label>
        <select id="sort" name="sort">
          <%-- Jede Option ist ausgewählt (selected), wenn sie dem aktuellen Parameter entspricht --%>
          <c:forTokens items="empfohlen,preis-auf,preis-ab,roest-hell,roest-dunkel,bewertung,name" delims="," var="schluessel">
            <c:set var="wert" value="${schluessel eq 'empfohlen' ? '' : schluessel}" />
            <option value="${wert}" ${(empty param.sort ? '' : param.sort) eq wert ? 'selected' : ''}><fmt:message key="shop.sort.${schluessel}" /></option>
          </c:forTokens>
        </select>
        <button type="submit" class="button"><fmt:message key="shop.anzeigen" /></button>
      </form>

      <%-- Die Datenbank sucht, filtert und sortiert. EL-Methodenaufruf mit Parametern: --%>
      <c:set var="liste" value="${produkte.suche(param.q, param.kat, param.sort)}" />

      <h2 class="unsichtbar"><fmt:message key="shop.produkte" /></h2>
      <c:if test="${empty liste}">
        <div class="meldung fehler">
          <h3><fmt:message key="shop.nichts" /></h3>
          <p><fmt:message key="shop.nichts.text"><fmt:param value="${fn:escapeXml(param.q)}" /></fmt:message> <a href="shop.jsp"><fmt:message key="shop.alle" /></a></p>
        </div>
      </c:if>

      <div class="raster">
        <c:forEach items="${liste}" var="p">
          <article class="karte produktkarte">
            <%-- Etikett nur anzeigen, wenn eins vorhanden ist --%>
            <c:if test="${not empty p.etikett}">
              <span class="etikett">${p.etikett}</span>
            </c:if>
            <%-- Foto und Name führen zur Detailseite mit allen Bewertungen --%>
            <a href="produkt.jsp?id=${p.id}" class="bild"><b:produktbild motiv="${p.motiv}" name="${p.name}" herkunft="${p.herkunft}" roestgrad="${p.roestgrad}" text="${p.bildText}" /></a>
            <c:if test="${not empty p.herkunft}">
              <div class="herkunft">${p.herkunft}</div>
            </c:if>
            <h3><a href="produkt.jsp?id=${p.id}" class="still">${p.name}</a></h3>
            <%-- Sternebewertung (eigenes Tag WEB-INF/tags/sterne.tag), nur wenn es schon Bewertungen gibt --%>
            <c:if test="${p.anzahlBewertungen gt 0}">
              <a href="produkt.jsp?id=${p.id}#bewertungen" class="still"><b:sterne wert="${p.sterneGerundet}" anzahl="${p.anzahlBewertungen}" /></a>
            </c:if>
            <p>${p.beschreibung}</p>
            <%-- Röstgrad-Punkte: Schleife von 1 bis 5. gt = größer als, le = kleiner gleich --%>
            <c:if test="${p.roestgrad gt 0}">
              <div class="roestgrad"><fmt:message key="shop.roestgrad" />
                <c:forEach begin="1" end="5" var="i"><i class="${i le p.roestgrad ? 'voll' : ''}"></i></c:forEach>
              </div>
            </c:if>
            <div class="preis"><c:if test="${not empty p.preisZusatz and not p.zusatzHinten}">${p.preisZusatz}&nbsp;</c:if><fmt:formatNumber value="${p.preis}" type="currency" currencySymbol="€" /><c:if test="${p.zusatzHinten}">&nbsp;${p.preisZusatz}</c:if></div>
            <%-- Grundpreis pro kg ist bei Ware nach Gewicht Pflicht (Preisangabenverordnung) --%>
            <c:if test="${p.grundpreis gt 0}"><div class="grundpreis">${p.fuellmengeGramm} g (<fmt:formatNumber value="${p.grundpreis}" type="currency" currencySymbol="€" />&nbsp;/&nbsp;kg)</div></c:if>
            <%-- In den Warenkorb: kleines POST-Formular an das WarenkorbServlet.
                 "zurueck" sagt dem Servlet, wohin es danach weiterleiten soll (wieder hierher, mit Filter). --%>
            <form action="warenkorb" method="post" class="in-korb">
              <input type="hidden" name="csrf" value="${sessionScope.csrf}">
              <input type="hidden" name="aktion" value="hinzufuegen">
              <input type="hidden" name="id" value="${p.id}">
              <input type="hidden" name="zurueck" value="shop.jsp${empty pageContext.request.queryString ? '' : '?'}${fn:escapeXml(pageContext.request.queryString)}">
              <%-- Hier immer 1 Stück; die Menge kann man im Warenkorb oder auf der Produktseite ändern --%>
              <input type="hidden" name="menge" value="1">
              <button type="submit" class="button breit-knopf"><fmt:message key="shop.inkorb" /></button>
            </form>
          </article>
        </c:forEach>
      </div>
      <%-- fn:length zählt die Elemente der Liste --%>
      <p class="grau" style="margin-top: 1.5rem;"><fmt:message key="shop.anzahl"><fmt:param value="${fn:length(liste)}" /></fmt:message></p>
      <%-- Pflichthinweis zu den Preisen (Preisangabenverordnung): Endpreise inkl. MwSt., Versand extra --%>
      <p class="grau klein">Alle Preise inkl. MwSt. (Kaffee 7&nbsp;%, Zubehör und Merch 19&nbsp;%), zzgl. Versand (<fmt:formatNumber value="${Warenkorb.VERSANDKOSTEN}" type="currency" currencySymbol="€" />, ab <fmt:formatNumber value="${Warenkorb.VERSANDFREI_AB}" type="currency" currencySymbol="€" maxFractionDigits="0" /> kostenlos).</p>

      <%@ include file="/WEB-INF/jspf/zuletzt.jspf" %>

      <aside class="hinweis">
        <div>
          <h2><fmt:message key="shop.abo.titel" /></h2>
          <p><fmt:message key="shop.abo.text" /></p>
        </div>
        <a href="shop.jsp?kat=abo" class="button"><fmt:message key="shop.abo.knopf" /></a>
      </aside>
    </div>
    <div class="abschnitt"></div>
<%@ include file="/WEB-INF/jspf/fuss.jspf" %>
