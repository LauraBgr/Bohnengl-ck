<%-- =====================================================================
     index.jsp – Startseite
     Aufbau JEDER Seite in diesem Projekt:
       1. page-Direktive und Taglibs (Bibliotheken) einbinden
       2. Variablen titel und seite setzen
       3. gemeinsamen Kopf einfügen (kopf.jspf)
       4. eigener Inhalt der Seite
       5. gemeinsamen Fuß einfügen (fuss.jspf)
     ===================================================================== --%>
<%-- page-Direktive: Der Server schickt die Seite als HTML in UTF-8 an den Browser --%>
<%@ page contentType="text/html; charset=UTF-8" %>
<%-- taglib-Direktiven: JSTL-Bibliotheken einbinden.
     prefix="c" = Kern-Tags (c:forEach, c:if, c:set ...), prefix="fmt" = Formatierung (Zahlen, Währung) --%>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%-- Eigene Tags aus WEB-INF/tags (Produktfotos mit Bohnenglück-Etikett) --%>
<%@ taglib prefix="b" tagdir="/WEB-INF/tags" %>
<%-- c:set legt eine Variable an, die der Kopf (kopf.jspf) für Titel und aktiven Menüpunkt liest --%>
<c:set var="titel" value="Store" />
<c:set var="seite" value="store" />
<%-- Statisches Einfügen: Der Inhalt von kopf.jspf wird an dieser Stelle in die Seite kopiert --%>
<%@ include file="/WEB-INF/jspf/kopf.jspf" %>
    <!-- ===== HERO =====
         Großer Einstiegsbereich mit Foto über die ganze Breite.
         Das Foto ist im CSS als Hintergrundbild eingebunden (.hero), darüber liegt ein dunkler Verlauf. -->
    <section class="hero">
      <!-- hero-inhalt fährt beim Laden per CSS-Animation weich nach oben -->
      <div class="container hero-inhalt">
        <!-- Kleine goldene Überzeile -->
        <span class="eyebrow">Specialty Coffee · Berlin</span>
        <!-- <em> betont ein Wort (kursiv), im CSS zusätzlich in Gold. <br> = Zeilenumbruch -->
        <h1>Kaffee, <em>meisterhaft</em><br>geröstet.</h1>
        <p>Frisch geröstete Bohnen, hausgemachte Kuchen und ein Ort zum Ankommen, mitten in der Stadt.</p>
        <!-- Zwei Buttons: der goldene Haupt-Button und ein zweiter mit der Zusatzklasse "rahmen" -->
        <a href="speisekarte.jsp" class="button">Zur Speisekarte</a>
        <a href="kontakt.jsp" class="button rahmen">Tisch reservieren</a>
      </div>
    </section>

    <!-- Container begrenzt die Breite auf max. 1024px und zentriert den Inhalt -->
    <div class="container">
      <!-- <section> = thematischer Abschnitt. Hier: Überschrift links, Hilfe-Box rechts (Flexbox) -->
      <section class="kopf">
        <!-- <h2>, weil die Hauptüberschrift (<h1>) jetzt im Hero steht. Nur ein <h1> pro Seite! -->
        <h2 class="abschnitt-titel">Store. <span class="grau">Die beste Art, Kaffee zu genießen.</span></h2>
        <!-- Kleine Hilfe-Box mit rundem Foto und Link -->
        <div class="kopf-info">
          <!-- <img> bindet ein Bild ein: src = Bildadresse, alt = Ersatztext für Screenreader oder wenn das Bild nicht lädt.
               loading="lazy" lädt das Bild erst, wenn es in die Nähe des sichtbaren Bereichs kommt. -->
          <div class="avatar"><b:produktbild motiv="espresso" name="Espresso" /></div>
          <div>
            <%-- DYNAMISCH: Je nach Uhrzeit „Jetzt geöffnet“ oder „Gerade geschlossen“ --%>
            <p><span class="status ${sortiment.geoeffnet ? 'offen' : ''}">${sortiment.geoeffnet ? 'Jetzt geöffnet' : 'Gerade geschlossen'}</span></p>
            <!-- Die Klasse "mehr" fügt per CSS automatisch ein „ ›“ hinter den Text -->
            <a href="kontakt.jsp" class="mehr">Frag einen Barista</a>
          </div>
        </div>
      </section>

      <!-- Kategorie-Leiste: eine zweite Navigation, daher aria-label zur Unterscheidung für Screenreader.
           Auf dem Handy kann man sie seitlich wischen (overflow-x: auto im CSS). -->
      <nav class="kategorien" aria-label="Kategorien">
        <!-- Jede Kategorie ist ein Link mit rundem Bild (<div class="rund">) und Beschriftung.
             Das Bild ist nur Schmuck (alt=""), denn der Text daneben sagt schon, wohin der Link führt. -->
        <a href="speisekarte.jsp#kaffee" class="kategorie"><div class="rund"><b:produktbild motiv="espresso" name="" /></div>Espresso</a>
        <a href="speisekarte.jsp#kaffee" class="kategorie"><div class="rund"><b:produktbild motiv="handfilter" name="" /></div>Filter</a>
        <a href="speisekarte.jsp#kaffee" class="kategorie"><div class="rund"><b:produktbild motiv="icedlatte" name="" /></div>Cold Brew</a>
        <a href="speisekarte.jsp#fruehstueck" class="kategorie"><div class="rund"><b:produktbild motiv="croissant" name="" /></div>Frühstück</a>
        <a href="speisekarte.jsp#kuchen" class="kategorie"><div class="rund"><b:produktbild motiv="kaesekuchen" name="" /></div>Kuchen</a>
        <a href="shop.jsp" class="kategorie"><div class="rund"><b:produktbild motiv="tuete" name="" /></div>Bohnen</a>
        <a href="workshops.jsp" class="kategorie"><div class="rund"><b:produktbild motiv="cappuccino" name="" /></div>Workshops</a>
      </nav>
    </div>

    <!-- ===== NEUHEITEN =====
         Zwei Klassen: "abschnitt" für Abstände, "grau-bg" für den hellgrauen Hintergrund -->
    <section class="abschnitt grau-bg">
      <div class="container">
        <!-- <h2> = Überschrift zweiter Ebene für diesen Abschnitt -->
        <h2 class="abschnitt-titel">Die Neuheiten. <span class="grau">Frisch aus der Rösterei.</span></h2>
      </div>
      <!-- Das Karussell: Karten stehen nebeneinander und lassen sich seitlich scrollen.
           Mit scroll-snap im CSS rasten sie ein, ganz ohne JavaScript. -->
      <div class="karussell">
        <%-- ===== DYNAMISCH: Neuheiten aus der Datenbank =====
             ${produkte.neuheiten} ruft getNeuheiten() im ProduktDao auf: alle Produkte mit Etikett (z. B. „Neu“ oder „Bestseller“).
             c:forEach läuft durch die Liste. items = die Liste, var = Name für das aktuelle Element,
             varStatus liefert z. B. status.index (0, 1, 2 ...). --%>
        <c:forEach items="${produkte.neuheiten}" var="p" varStatus="status">
            <%-- Jede zweite Karte bekommt die Klasse "dunkel": index % 2 = Rest beim Teilen durch 2 --%>
            <a href="produkt.jsp?id=${p.id}" class="karte karte-gross ${status.index % 2 == 1 ? 'dunkel' : ''}">
              <span class="eyebrow">${p.etikett}</span>
              <h3>${p.name}</h3>
              <p>${p.beschreibung}</p>
              <%-- Produktfoto (Bohnen = Kaffeetüte mit aufgedrucktem Sortennamen) --%>
              <div class="produkt"><b:produktbild motiv="${p.motiv}" name="${p.name}" herkunft="${p.herkunft}" roestgrad="${p.roestgrad}" text="${p.bildText}" /></div>
              <%-- fmt:formatNumber mit type="currency" formatiert die Zahl als Euro-Betrag, z. B. 12,90 € --%>
              <p class="grau"><c:if test="${not empty p.preisZusatz and not p.zusatzHinten}">${p.preisZusatz}&nbsp;</c:if><fmt:formatNumber value="${p.preis}" type="currency" currencySymbol="€" /><c:if test="${p.zusatzHinten}">&nbsp;${p.preisZusatz}</c:if></p>
            </a>
        </c:forEach>
      </div>
    </section>

    <!-- ===== KAFFEE-QUIZ ===== Hinweisbox mit Link zum Quiz -->
    <div class="container">
      <aside class="hinweis">
        <div>
          <h2>Welcher Kaffee passt zu dir?</h2>
          <p>5 kurze Fragen, und wir zeigen dir deine drei perfekten Sorten.</p>
        </div>
        <a href="quiz.jsp" class="button">Zum Kaffee-Quiz</a>
      </aside>
    </div>

    <!-- ===== VORTEILE =====
         Zweites Karussell mit kleinen Info-Karten -->
    <section class="abschnitt">
      <div class="container">
        <h2 class="abschnitt-titel">Der Bohnenglück Unterschied. <span class="grau">Noch mehr Gründe, vorbeizukommen.</span></h2>
      </div>
      <div class="karussell">
        <!-- Eine kleine Karte. Sie ist ein <div> und kein Link, weil sie nur informiert -->
        <div class="karte karte-klein"><div class="nummer">01</div><h3>Jede Woche frisch geröstet.</h3><p>Kleine Chargen, schonend geröstet, direkt bei uns im Laden.</p></div>
        <div class="karte karte-klein"><div class="nummer">02</div><h3>Fair gehandelt.</h3><p>Direkter Handel mit Kaffeefarmen in Äthiopien und Kolumbien.</p></div>
        <div class="karte karte-klein"><div class="nummer">03</div><h3>Pflanzlich ohne Aufpreis.</h3><p>Hafer, Mandel oder Soja: Deine Milch, dein Kaffee.</p></div>
        <div class="karte karte-klein"><div class="nummer">04</div><h3>Zum Arbeiten gemacht.</h3><p>Schnelles WLAN, Steckdosen an jedem Platz und ruhige Ecken.</p></div>
      </div>
    </section>
<%@ include file="/WEB-INF/jspf/fuss.jspf" %>
