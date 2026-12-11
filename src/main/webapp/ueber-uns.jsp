<%-- Über uns: Aufbau wie alle Seiten (siehe Erklärung in index.jsp) --%>
<%@ page contentType="text/html; charset=UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<c:set var="titel" value="Über uns" />
<c:set var="seite" value="ueber-uns" />
<%@ include file="/WEB-INF/jspf/kopf.jspf" %>
    <!-- ===== BÜHNE 1 =====
         Großer, zentrierter Bereich wie bei Apple-Produktseiten -->
    <section class="buehne">
      <div class="container">
        <!-- Hauptüberschrift der Seite -->
        <h1>Bohnenglück.</h1>
        <!-- Unterzeile in größerer Schrift -->
        <p class="unterzeile">Aus einer Garage wurde ein Lieblingsort.</p>
        <!-- Anker-Links zu Abschnitten weiter unten (#geschichte und #team) -->
        <div class="links"><a href="#geschichte" class="mehr">Unsere Geschichte</a><a href="#team" class="mehr">Das Team</a></div>
        <!-- Großes Foto im 16:9-Format, es fährt beim Laden per CSS-Animation (@keyframes) hoch -->
        <img class="foto" src="bilder/cafe-innen.jpg" alt="Innenraum des Cafés" loading="lazy">
      </div>
    </section>

    <!-- ===== BÜHNE 2 =====
         Gleiche Bühne in Schwarz. id="geschichte" ist das Ziel des Links oben -->
    <section class="buehne dunkel" id="geschichte">
      <div class="container">
        <h2>Geröstet. Nicht gestresst.</h2>
        <p class="unterzeile grau">Seit 2018 rösten wir in kleinen Mengen, mit viel Zeit und noch mehr Liebe.</p>
        <div class="links"><a href="speisekarte.jsp#bohnen" class="mehr">Unsere Bohnen</a></div>
        <img class="foto" src="bilder/aufguss.jpg" alt="Kaffee wird von Hand aufgegossen" loading="lazy">
      </div>
    </section>

    <!-- ===== KENNZAHLEN =====
         Vier Zahlen im CSS-Grid, mit Farbverlauf im Text -->
    <section class="container">
      <div class="zahlen">
        <!-- <strong> = wichtiger Text (fett); <span> = neutrales Element für die Beschreibung -->
        <div><strong>2018</strong><span>erste Röstung in der Garage</span></div>
        <div><strong>3</strong><span>Partnerfarmen weltweit</span></div>
        <div><strong>120 kg</strong><span>frisch geröstet pro Woche</span></div>
        <div><strong>∞</strong><span>Liebe in jeder Tasse</span></div>
      </div>
    </section>

    <!-- ===== TEAM ===== -->
    <section class="abschnitt grau-bg" id="team">
      <div class="container">
        <h2 class="abschnitt-titel">Das Team. <span class="grau">Die Menschen hinter dem Tresen.</span></h2>
      </div>
      <!-- Team-Karten im wischbaren Karussell -->
      <div class="karussell">
        <%-- DYNAMISCH: Eine Karte pro Person aus der Team-Liste (getTeam() in Sortiment.java) --%>
        <c:forEach items="${sortiment.team}" var="person">
          <div class="karte karte-klein">
            <img class="portrait" src="${person.bild}" alt="${person.name}" loading="lazy">
            <h3>${person.name}</h3>
            <p>${person.text}</p>
          </div>
        </c:forEach>
      </div>
    </section>
<%@ include file="/WEB-INF/jspf/fuss.jspf" %>
