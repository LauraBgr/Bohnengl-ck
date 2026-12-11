<%-- Workshops: Aufbau wie alle Seiten (siehe Erklärung in index.jsp).
     Dynamisch: Kurse und Termine kommen aus der MySQL-Datenbank (WorkshopDao).
     Die freien Plätze werden bei jedem Aufruf neu ausgerechnet: Plätze minus gebuchte Personen.
     Gebucht wird auf der eigenen Seite buchen.jsp (mit Adresse, Rabatt und Bezahlung).

     Drei Regeln gelten auf der ganzen Seite:
     1. Texte aus der Datenbank (Name, Beschreibung …) immer mit <c:out> ausgeben.
        c:out macht aus < > & " ' harmlose Zeichen. Trägt jemand im Admin-Bereich z. B.
        "<script>" als Workshop-Namen ein, steht es nur als Text da und wird nicht ausgeführt (XSS-Schutz).
     2. Termine, die schon begonnen haben (t.vorbei), werden nicht mehr angezeigt.
        Ob ein Termin vorbei ist, entscheidet die Java-Klasse Termin (Datum UND Startzeit).
     3. Mit workshops.jsp?workshop=2 zeigt die Tabelle nur die Termine von Workshop 2.
        Bewusst GET: Die Anfrage liest nur und ändert nichts, und die gefilterte Ansicht
        hat eine eigene Adresse (Lesezeichen, Teilen und der Zurück-Button funktionieren). --%>
<%@ page contentType="text/html; charset=UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<c:set var="titel" value="Workshops" />
<c:set var="seite" value="workshops" />
<%@ include file="/WEB-INF/jspf/kopf.jspf" %>

<%-- Termine einmal aus der Datenbank holen und in einer Variable speichern (nur EINE Abfrage) --%>
<c:set var="termine" value="${workshops.termine}" />

<%-- Filter nur übernehmen, wenn er wirklich eine Zahl ist.
     Bei ?workshop=abc würde der Zahlenvergleich weiter unten sonst einen Fehler auslösen. --%>
<c:if test="${param.workshop.matches('[0-9]{1,9}')}"><c:set var="filter" value="${param.workshop}" /></c:if>

<%-- Für den Kopfbereich: kommende Termine zählen und den ersten mit freien Plätzen merken.
     Die Termine sind nach Datum sortiert, der erste Treffer ist also der früheste. --%>
<c:set var="anzahlTermine" value="0" />
<c:forEach items="${termine}" var="t">
  <c:if test="${not t.vorbei}">
    <c:set var="anzahlTermine" value="${anzahlTermine + 1}" />
    <c:if test="${empty ersterFreier and not t.ausgebucht}"><c:set var="ersterFreier" value="${t}" /></c:if>
  </c:if>
</c:forEach>

    <div class="container">
      <section class="kopf">
        <h1>Workshops. <span class="grau">Lerne Kaffee von Profis.</span></h1>
        <div class="kopf-info">
          <div>
            <c:choose>
              <c:when test="${not empty ersterFreier}">
                <p>Nächster Termin: <strong>${ersterFreier.datumText}</strong> · <c:out value="${ersterFreier.workshop.name}" /></p>
              </c:when>
              <c:otherwise><p>Neue Termine folgen in Kürze.</p></c:otherwise>
            </c:choose>
            <a href="workshops.jsp#termine" class="mehr">Alle ${anzahlTermine}&#32;${anzahlTermine eq 1 ? 'Termin' : 'Termine'}</a>
          </div>
        </div>
      </section>

      <%-- ===== Eine Karte pro Workshop ===== --%>
      <h2 class="unsichtbar">Unsere Workshops</h2>
      <div class="raster">
        <c:forEach items="${workshops.workshops}" var="w">
          <article class="karte workshop">
            <%-- Termine dieses Workshops durchgehen:
                 naechster = erster buchbarer Termin (für Datums-Kachel und Buchen-Button)
                 buchbar   = Anzahl aller buchbaren Termine (für "+ 2 weitere Termine") --%>
            <c:remove var="naechster" />
            <c:set var="buchbar" value="0" />
            <c:forEach items="${termine}" var="t">
              <c:if test="${t.workshop.id eq w.id and not t.ausgebucht and not t.vorbei}">
                <c:set var="buchbar" value="${buchbar + 1}" />
                <c:if test="${empty naechster}"><c:set var="naechster" value="${t}" /></c:if>
              </c:if>
            </c:forEach>

            <%-- Die Überschrift über der Kachel macht klar: Das ist der nächste FREIE Termin.
                 Ein früherer Termin kann ausgebucht sein und taucht dann nur in der Tabelle auf. --%>
            <c:choose>
              <c:when test="${not empty naechster}">
                <span class="eyebrow">Nächster freier Termin</span>
                <%-- <time datetime="2026-10-31"> = das Datum zusätzlich maschinenlesbar --%>
                <div class="datum"><time datetime="${naechster.datum}"><strong>${naechster.tag}</strong><span>${naechster.monat}</span></time></div>
              </c:when>
              <c:otherwise>
                <span class="eyebrow">Termine</span>
                <div class="datum"><strong>–</strong><span>bald</span></div>
              </c:otherwise>
            </c:choose>

            <h3><c:out value="${w.name}" /></h3>
            <p><c:out value="${w.beschreibung}" /></p>
            <ul class="pillen"><li><c:out value="${w.dauer}" /></li><li><c:out value="${w.level}" /></li><li>max. ${w.maxPersonen} Personen</li></ul>

            <%-- Mehr als ein buchbarer Termin? Dann Link zur Tabelle, gefiltert auf diesen Workshop --%>
            <c:if test="${buchbar gt 1}">
              <a href="workshops.jsp?workshop=${w.id}#termine" class="mehr weitere-termine">+ ${buchbar - 1}&#32;${buchbar - 1 eq 1 ? 'weiterer Termin' : 'weitere Termine'}</a>
            </c:if>

            <div class="fuss">
              <%-- Preis pro Person inkl. 19 % MwSt. (Hinweis unter der Liste) --%>
              <span class="preis"><fmt:formatNumber value="${w.preis}" type="currency" currencySymbol="€" maxFractionDigits="0" /></span>
              <c:choose>
                <%-- Der Button führt direkt zur Buchung des nächsten freien Termins.
                     aria-label: Screenreader lesen "Barista Basics am Sa., 31.10. buchen" statt nur "Buchen".
                     fn:escapeXml ist das Gegenstück zu c:out, nur für Attribute. --%>
                <c:when test="${not empty naechster}"><a href="buchen.jsp?termin=${naechster.id}" class="button" aria-label="${fn:escapeXml(w.name)} am ${naechster.datumText} buchen">Buchen</a></c:when>
                <c:otherwise><span class="grau klein">Neue Termine folgen</span></c:otherwise>
              </c:choose>
            </div>

            <%-- Namen des gefilterten Workshops für den Hinweis über der Tabelle merken --%>
            <c:if test="${w.id eq filter}"><c:set var="filterName" value="${w.name}" /></c:if>
          </article>
        </c:forEach>
      </div>

      <%-- ===== Tabelle mit allen Terminen ===== --%>
      <h2 class="kategorie-titel" id="termine">${empty filter ? 'Alle Termine' : 'Termine'}</h2>
      <c:if test="${not empty filter}">
        <p class="filter-hinweis grau">Gefiltert: nur <strong><c:out value="${filterName}" /></strong> · <a href="workshops.jsp#termine">Alle Termine anzeigen</a></p>
      </c:if>
      <div class="tabelle-scroll">
        <table class="termine">
          <%-- Unsichtbare Beschriftung für Screenreader (Klasse .unsichtbar steht in style.css) --%>
          <caption class="unsichtbar">Kommende Workshop-Termine mit freien Plätzen</caption>
          <thead>
            <%-- scope="col": Die Überschrift gehört zur ganzen Spalte. Die letzte Spalte bekommt
                 einen unsichtbaren Namen, damit keine leere Überschrift vorgelesen wird. --%>
            <tr><th scope="col">Datum</th><th scope="col">Workshop</th><th scope="col">Uhrzeit</th><th scope="col">Plätze</th><th scope="col"><span class="unsichtbar">Aktion</span></th></tr>
          </thead>
          <tbody>
            <%-- Eine Zeile pro Termin. Übersprungen werden begonnene Termine und
                 (wenn gefiltert) Termine anderer Workshops. "zeilen" zählt mit, was übrig bleibt. --%>
            <c:set var="zeilen" value="0" />
            <c:forEach items="${termine}" var="t">
              <c:if test="${not t.vorbei and (empty filter or t.workshop.id eq filter)}">
                <c:set var="zeilen" value="${zeilen + 1}" />
                <tr>
                  <td><time datetime="${t.datum}">${t.datumText}</time></td>
                  <td><c:out value="${t.workshop.name}" /></td>
                  <td><c:out value="${t.uhrzeit}" /></td>
                  <%-- c:choose ist wie if / else if / else.
                       Der Auslastungsbalken ist derselbe wie im Admin-Bereich. Seine Breite kommt aus
                       der Datenbank, deshalb steht sie ausnahmsweise im style-Attribut. --%>
                  <c:choose>
                    <c:when test="${t.ausgebucht}">
                      <td class="voll">ausgebucht<div class="auslastung"><span style="width: 100%"></span></div></td>
                      <td></td>
                    </c:when>
                    <c:otherwise>
                      <td class="frei">${t.freiePlaetze eq 1 ? 'letzter Platz!' : t.freiePlaetze += ' frei'}<div class="auslastung"><span style="width: ${t.auslastung}%"></span></div></td>
                      <td><a href="buchen.jsp?termin=${t.id}" class="button klein" aria-label="${fn:escapeXml(t.workshop.name)} am ${t.datumText} buchen">Buchen</a></td>
                    </c:otherwise>
                  </c:choose>
                </tr>
              </c:if>
            </c:forEach>
            <c:if test="${zeilen eq 0}"><tr><td colspan="5" class="grau">Gerade sind keine Termine geplant. Schau bald wieder vorbei!</td></tr></c:if>
          </tbody>
        </table>
      </div>

      <%-- ===== Infokarten ===== --%>
      <div class="zweispaltig workshop-infos">
        <div class="karte info">
          <h3>Was ist im Preis enthalten?</h3>
          <ul>
            <li>Alle Getränke und Snacks während des Kurses</li>
            <li>Skript zum Mitnehmen</li>
            <li>250 g Bohnen deiner Wahl</li>
            <li>Teilnahme-Zertifikat</li>
            <li>19&nbsp;% MwSt. – alle Preise sind Endpreise pro Person</li>
          </ul>
        </div>
        <div>
          <div class="karte info">
            <h3>Mit Freunden oder dem Team?</h3>
            <p>Bis zu 10 Personen pro Termin. Ab 4 Personen gibt es automatisch 10 % Gruppenrabatt.</p>
          </div>
          <div class="karte info">
            <h3>Workshop verschenken?</h3>
            <p>Unsere <a href="shop.jsp?kat=abo">Gutscheine im Shop</a> gelten auch für alle Workshops.</p>
          </div>
        </div>
      </div>
    </div>
    <div class="abschnitt"></div>
<%@ include file="/WEB-INF/jspf/fuss.jspf" %>
