<%-- Speisekarte: Aufbau wie alle Seiten (siehe Erklärung in index.jsp).
     Besonderheit: Alle Kategorien und Gerichte kommen aus Java (Sortiment.getSpeisekarte())
     und werden mit zwei ineinander verschachtelten Schleifen ausgegeben. --%>
<%@ page contentType="text/html; charset=UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%-- Eigene Tags aus WEB-INF/tags: <b:produktbild> zeigt das passende Foto zu jedem Gericht --%>
<%@ taglib prefix="b" tagdir="/WEB-INF/tags" %>
<c:set var="titel" value="Speisekarte" />
<c:set var="seite" value="speisekarte" />
<%@ include file="/WEB-INF/jspf/kopf.jspf" %>
    <div class="container">
      <section class="kopf">
        <h1>Speisekarte. <span class="grau">Alles frisch. Alles mit Liebe.</span></h1>
      </section>

      <%-- Filter-Pillen: Auch sie werden aus der Kategorienliste erzeugt.
           Kommt eine neue Kategorie in Java dazu, erscheint automatisch eine neue Pille. --%>
      <nav class="filter" aria-label="Kategorien">
        <c:forEach items="${sortiment.speisekarte}" var="kategorie">
          <a href="#${kategorie.id}">${kategorie.titel}</a>
        </c:forEach>
        <a href="shop.jsp">Bohnen im Shop</a>
      </nav>

      <%-- Äußere Schleife: eine Überschrift und ein Raster pro Kategorie --%>
      <c:forEach items="${sortiment.speisekarte}" var="kategorie">
        <%-- Die id kommt aus Java, z. B. id="kaffee" – das Sprungziel für Links wie speisekarte.jsp#kaffee --%>
        <h2 class="kategorie-titel" id="${kategorie.id}">${kategorie.titel}</h2>
        <div class="raster">
          <%-- Innere Schleife: eine Karte pro Gericht dieser Kategorie --%>
          <c:forEach items="${kategorie.produkte}" var="p" varStatus="st">
            <article class="karte produktkarte">
              <%-- Foto des Gerichts aus dem eigenen Tag (WEB-INF/tags/produktbild.tag), Datei: bilder/<motiv>.jpg --%>
              <div class="bild"><b:produktbild motiv="${p.motiv}" name="${p.name}" /></div>
              <h3>${p.name}</h3>
              <p>${p.beschreibung}</p>
              <div class="preis"><fmt:formatNumber value="${p.preis}" type="currency" currencySymbol="€" /></div>
            </article>
          </c:forEach>
        </div>
      </c:forEach>
    </div>
    <div class="abschnitt"></div>
<%@ include file="/WEB-INF/jspf/fuss.jspf" %>
