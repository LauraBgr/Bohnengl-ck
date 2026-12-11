<%-- =====================================================================
     quiz.jsp – Kaffee-Quiz „Welcher Kaffee passt zu mir?“

     Schritt für Schritt: Pro Seite EINE Frage (quiz.jsp?frage=1 bis 5), oben ein Fortschrittsbalken.
     Jede Antwort geht per POST an das QuizServlet, das sie in der Session speichert und zur nächsten
     Frage weiterleitet. Nach der 5. Frage berechnet Java die Top 3 (Klasse KaffeeQuiz) und
     diese Seite zeigt sie an (quiz.jsp?ergebnis=1).
     Alles ohne JavaScript – die Auswahl-Karten sind Radio-Buttons, die per CSS gestaltet sind.
     ===================================================================== --%>
<%@ page contentType="text/html; charset=UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<%@ taglib prefix="b" tagdir="/WEB-INF/tags" %>
<%-- Die Fragen kommen aus der Java-Klasse KaffeeQuiz --%>
<jsp:useBean id="quiz" class="de.bohnenglueck.quiz.KaffeeQuiz" scope="application" />
<c:set var="titel" value="Kaffee-Quiz" />
<c:set var="seite" value="quiz" />
<%@ include file="/WEB-INF/jspf/kopf.jspf" %>
<c:set var="antworten" value="${sessionScope.quizAntworten}" />
<%-- Wie viele Fragen sind schon beantwortet? fn:length funktioniert auch mit einer Map (0, wenn es sie noch nicht gibt) --%>
<c:set var="beantwortet" value="${fn:length(antworten)}" />
    <div class="container quiz">
      <c:choose>
        <%-- ===================== ERGEBNIS ===================== --%>
        <c:when test="${not empty param.ergebnis and not empty sessionScope.quizErgebnis}">
          <section class="kopf">
            <h1>Dein Ergebnis. <span class="grau">Diese drei passen zu dir.</span></h1>
          </section>
          <div class="fortschritt"><span style="width: 100%"></span></div>

          <h2 class="unsichtbar">Deine drei besten Treffer</h2>
          <div class="treffer-raster">
            <c:forEach items="${sessionScope.quizErgebnis}" var="t" varStatus="status">
              <c:set var="p" value="${t.produkt}" />
              <%-- Der erste Treffer bekommt die Klasse "sieger" (größer, goldener Rahmen) --%>
              <article class="karte treffer ${status.first ? 'sieger' : ''}">
                <div class="treffer-kopf">
                  <span class="platz">${status.first ? 'Dein Match' : 'Platz ' += status.count}</span>
                  <span class="prozent">${t.prozent} %</span>
                </div>
                <a href="produkt.jsp?id=${p.id}" class="bild"><b:produktbild motiv="${p.motiv}" name="${p.name}" herkunft="${p.herkunft}" roestgrad="${p.roestgrad}" /></a>
                <div class="herkunft">${p.herkunft}</div>
                <h3><a href="produkt.jsp?id=${p.id}" class="still">${p.name}</a></h3>
                <c:if test="${p.anzahlBewertungen gt 0}"><b:sterne wert="${p.sterneGerundet}" anzahl="${p.anzahlBewertungen}" /></c:if>
                <%-- Gründe, warum die Sorte passt (aus KaffeeQuiz.berechnen) --%>
                <ul class="gruende">
                  <c:forEach items="${t.gruende}" var="g"><li>${g}</li></c:forEach>
                </ul>
                <div class="preis">ab <fmt:formatNumber value="${p.preis}" type="currency" currencySymbol="€" /></div>
                <form action="warenkorb" method="post" class="in-korb">
                  <input type="hidden" name="csrf" value="${sessionScope.csrf}">
                  <input type="hidden" name="aktion" value="hinzufuegen">
                  <input type="hidden" name="id" value="${p.id}">
                  <input type="hidden" name="menge" value="1">
                  <input type="hidden" name="zurueck" value="quiz.jsp?ergebnis=1">
                  <button type="submit" class="button breit-knopf">In den Warenkorb</button>
                </form>
              </article>
            </c:forEach>
          </div>

          <%-- Zusammenfassung der eigenen Antworten --%>
          <div class="karte info antworten-liste">
            <h3>Deine Antworten</h3>
            <ul>
              <c:forEach items="${quiz.fragen}" var="f">
                <c:forEach items="${f.antworten}" var="a">
                  <%-- antworten[f.schluessel] liest aus der Map den Wert zur Frage, z. B. antworten['milch'] --%>
                  <c:if test="${a.wert eq antworten[f.schluessel]}"><li><span class="grau">${f.text}</span>&#32;${a.titel}</li></c:if>
                </c:forEach>
              </c:forEach>
            </ul>
          </div>

          <form action="quiz" method="post" class="quiz-neu">
            <input type="hidden" name="csrf" value="${sessionScope.csrf}">
            <input type="hidden" name="neu" value="1">
            <button type="submit" class="button rahmen">Quiz neu starten</button>
            <a href="shop.jsp?kat=bohnen" class="mehr">Alle Bohnen ansehen</a>
          </form>
        </c:when>

        <%-- ===================== EINE FRAGE ===================== --%>
        <c:otherwise>
          <%-- Welche Frage? Aus der Adresse (frage=1..5), sonst 1.
               Man darf nicht vorspringen: höchstens die erste noch unbeantwortete Frage. --%>
          <c:set var="nr" value="${param.frage.matches('[1-9]') ? param.frage + 0 : 1}" />
          <c:if test="${nr gt beantwortet + 1}"><c:set var="nr" value="${beantwortet + 1}" /></c:if>
          <c:if test="${nr gt quiz.anzahl}"><c:set var="nr" value="${quiz.anzahl}" /></c:if>
          <%-- Listen beginnen bei 0, darum nr - 1 --%>
          <c:set var="frage" value="${quiz.fragen[nr - 1]}" />
          <%-- Fortschritt in Prozent, ohne Nachkommastellen (fmt:formatNumber mit var speichert das Ergebnis in einer Variable) --%>
          <fmt:formatNumber var="stand" value="${(nr - 1) * 100 / quiz.anzahl}" maxFractionDigits="0" />

          <c:if test="${nr eq 1}">
            <section class="kopf">
              <h1>Kaffee-Quiz. <span class="grau">Welche Bohne passt zu dir?</span></h1>
            </section>
          </c:if>

          <div class="quiz-karte karte">
            <div class="quiz-stand">
              <span>Frage ${nr} von ${quiz.anzahl}</span>
              <span>${stand} %</span>
            </div>
            <%-- Fortschrittsbalken: Die Breite des inneren span wird als Inline-Style aus Java-Werten berechnet --%>
            <div class="fortschritt"><span style="width: ${stand}%"></span></div>

            <h2 class="quiz-frage">${frage.text}</h2>
            <p class="grau">${frage.hinweis}</p>

            <c:if test="${not empty param.fehlt}">
              <p class="feld-fehler">Bitte wähle eine Antwort aus.</p>
            </c:if>

            <form action="quiz" method="post">
              <input type="hidden" name="csrf" value="${sessionScope.csrf}">
              <input type="hidden" name="frage" value="${nr}">
              <div class="optionen">
                <c:forEach items="${frage.antworten}" var="a">
                  <%-- Das ganze Label ist anklickbar. Die frühere Antwort ist vorausgewählt (z. B. nach „Zurück“). --%>
                  <label class="option">
                    <input type="radio" name="antwort" value="${a.wert}" required ${a.wert eq antworten[frage.schluessel] ? 'checked' : ''}>
                    <span class="option-inhalt">
                      <strong>${a.titel}</strong>
                      <small>${a.text}</small>
                    </span>
                  </label>
                </c:forEach>
              </div>
              <div class="quiz-knoepfe">
                <c:if test="${nr gt 1}"><a href="quiz.jsp?frage=${nr - 1}" class="button rahmen">Zurück</a></c:if>
                <button type="submit" class="button">${nr eq quiz.anzahl ? 'Ergebnis anzeigen' : 'Weiter'}</button>
              </div>
            </form>
          </div>
        </c:otherwise>
      </c:choose>
    </div>
    <div class="abschnitt"></div>
<%@ include file="/WEB-INF/jspf/fuss.jspf" %>
