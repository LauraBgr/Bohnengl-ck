<%-- Kaffeewissen: Aufbau wie alle Seiten (siehe Erklärung in index.jsp). Diese Seite ist rein statisch: reines HTML ist in einer JSP erlaubt --%>
<%@ page contentType="text/html; charset=UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<c:set var="titel" value="Kaffeewissen" />
<c:set var="seite" value="kaffeewissen" />
<%@ include file="/WEB-INF/jspf/kopf.jspf" %>
    <!-- Container begrenzt die Breite und zentriert den Inhalt -->
    <div class="container">
      <!-- Seitenkopf mit großer Überschrift -->
      <section class="kopf">
        <h1>Kaffeewissen. <span class="grau">Alles, was du über Kaffee wissen willst.</span></h1>
      </section>

      <!-- Inhaltsverzeichnis: Anker-Links zu den Abschnitten. aria-label beschreibt die Navigation für Screenreader -->
      <nav class="filter" aria-label="Inhalt">
        <a href="#methoden">Brühmethoden</a><a href="#anleitung">Anleitung Handfilter</a><a href="#roestung">Röstgrade</a><a href="#glossar">Glossar</a><a href="#faq">FAQ</a>
      </nav>

      <!-- ===== BRÜHMETHODEN ===== -->
      <h2 class="kategorie-titel" id="methoden">Brühmethoden im Vergleich</h2>
      <div class="raster">
        <!-- Info-Karten (kein Link, daher <article> statt <a>) -->
        <article class="karte workshop">
          <h3>Handfilter</h3>
          <p>Klar, fein und aromatisch. Zeigt die Fruchtigkeit heller Röstungen am besten.</p>
          <ul class="pillen"><li>Mahlgrad mittel</li><li>3–4 Minuten</li><li>60 g/l</li></ul>
        </article>
        <article class="karte workshop">
          <h3>French Press</h3>
          <p>Vollmundig und kräftig, weil das Kaffeemehl direkt im Wasser zieht.</p>
          <ul class="pillen"><li>Mahlgrad grob</li><li>4 Minuten</li><li>65 g/l</li></ul>
        </article>
        <article class="karte workshop">
          <h3>Espresso</h3>
          <p>Konzentriert mit Crema. Wird mit 9 bar Druck in etwa 25 Sekunden gebrüht.</p>
          <ul class="pillen"><li>Mahlgrad fein</li><li>25–30 Sekunden</li><li>18 g pro Shot</li></ul>
        </article>
        <article class="karte workshop">
          <h3>Cold Brew</h3>
          <p>Kalt angesetzt, mild und süßlich. Ideal für den Sommer.</p>
          <ul class="pillen"><li>Mahlgrad grob</li><li>12–16 Stunden</li><li>100 g/l</li></ul>
        </article>
      </div>

      <!-- ===== ANLEITUNG =====
           <section> mit Klasse "artikel" begrenzt die Textbreite für bessere Lesbarkeit -->
      <section class="artikel">
        <h2 class="kategorie-titel" id="anleitung">Schritt für Schritt: Handfilter</h2>
        <p>Du brauchst: Handfilter, Papierfilter, 15 g frisch gemahlenen Kaffee, 250 ml Wasser mit ca. 94 °C und eine Waage.</p>
        <!-- <ol> = geordnete (nummerierte) Liste. Die Nummern im Kreis erzeugt ein CSS-Counter -->
        <ol class="schritte">
          <li><strong>Filter spülen.</strong> Papierfilter mit heißem Wasser ausspülen, so verschwindet der Papiergeschmack.</li>
          <li><strong>Kaffee einfüllen.</strong> 15 g mittelfein gemahlenen Kaffee in den Filter geben und leicht rütteln.</li>
          <li><strong>Blooming.</strong> Mit 30 ml Wasser angießen und 30 Sekunden warten. Der Kaffee „blüht“ auf und gibt Gas ab.</li>
          <li><strong>Aufgießen.</strong> Das restliche Wasser langsam in Kreisen aufgießen, bis 250 ml erreicht sind.</li>
          <li><strong>Genießen.</strong> Nach etwa 3 Minuten ist alles durchgelaufen. Kurz abkühlen lassen, dann schmeckst du mehr.</li>
        </ol>
      </section>

      <!-- ===== RÖSTGRADE ===== -->
      <section class="artikel">
        <h2 class="kategorie-titel" id="roestung">Röstgrade erklärt</h2>
        <p>Je länger Bohnen geröstet werden, desto dunkler, bitterer und schokoladiger werden sie. Helle Röstungen schmecken fruchtiger und haben mehr Säure.</p>
        <!-- Leeres <div>, das nur per CSS-Verlauf als Farbbalken sichtbar wird -->
        <div class="roest-balken"></div>
        <div class="roest-legende"><span>Hell: fruchtig</span><span>Mittel: ausgewogen</span><span>Dunkel: kräftig</span></div>
      </section>

      <!-- ===== GLOSSAR =====
           <dl> = Definitionsliste. Jedes <div> enthält einen Begriff (<dt>) und seine Erklärung (<dd>) -->
      <h2 class="kategorie-titel" id="glossar">Kleines Kaffee-Glossar</h2>
      <dl class="glossar">
        <div><dt>Arabica</dt><dd>Die bekannteste Kaffeepflanze: aromatisch, mit feiner Säure und weniger Koffein.</dd></div>
        <div><dt>Robusta</dt><dd>Robuster und koffeinreicher, sorgt im Espresso für Crema und Kraft.</dd></div>
        <div><dt>Crema</dt><dd>Die haselnussbraune Schaumschicht auf einem frischen Espresso.</dd></div>
        <div><dt>Washed</dt><dd>Aufbereitung, bei der das Fruchtfleisch abgewaschen wird. Ergibt klare, saubere Aromen.</dd></div>
        <div><dt>Natural</dt><dd>Die Kirsche trocknet mit der Bohne. Ergibt süße, fruchtige Aromen.</dd></div>
        <div><dt>Specialty Coffee</dt><dd>Kaffee, der bei einer professionellen Verkostung mindestens 80 von 100 Punkten erreicht.</dd></div>
      </dl>

      <!-- ===== FAQ =====
           <details> ist zugeklappt, ein Klick auf <summary> klappt es auf – eingebaut im Browser, ganz ohne JavaScript -->
      <section class="artikel faq">
        <h2 class="kategorie-titel" id="faq">Häufige Fragen</h2>
        <details>
          <summary>Wie lange sind Kaffeebohnen haltbar?</summary>
          <p>Am besten schmecken sie 1 bis 6 Wochen nach der Röstung. Luftdicht, dunkel und kühl lagern, aber nicht im Kühlschrank.</p>
        </details>
        <details>
          <summary>Soll ich Bohnen kaufen oder gemahlenen Kaffee?</summary>
          <p>Ganze Bohnen! Gemahlener Kaffee verliert sein Aroma schon nach wenigen Minuten. Wir mahlen dir aber gerne passend für deine Methode.</p>
        </details>
        <details>
          <summary>Welche Bohne passt zu mir?</summary>
          <p>Magst du es fruchtig, probiere Äthiopien oder Kenia. Trinkst du Kaffee mit Milch, passen Brasilien oder unsere Glücksbohne. Noch einfacher: Mach unser <a href="quiz.jsp">Kaffee-Quiz</a>, dann zeigen wir dir deine drei passenden Sorten.</p>
        </details>
        <details>
          <summary>Wie viel Koffein hat eine Tasse?</summary>
          <p>Ein Espresso hat etwa 60 bis 80 mg, eine große Tasse Filterkaffee ungefähr 100 bis 140 mg.</p>
        </details>
      </section>
    </div>
    <!-- Leerer Abschnitt als Abstand zum Footer -->
    <div class="abschnitt"></div>
<%@ include file="/WEB-INF/jspf/fuss.jspf" %>
