<%-- Kundenkonto.
     Nicht eingeloggt: Anmelden oder neues Konto anlegen.
     Eingeloggt: eigene Daten, Workshop-Buchungen und Bestellhistorie aus der Datenbank.
     Alle Formulare gehen an das KontoServlet (/konto), das Feld "aktion" sagt, was passieren soll. --%>
<%@ page contentType="text/html; charset=UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<%@ taglib prefix="b" tagdir="/WEB-INF/tags" %>
<c:set var="titel" value="Mein Konto" />
<c:set var="seite" value="konto" />
<%@ include file="/WEB-INF/jspf/kopf.jspf" %>
<c:set var="kunde" value="${sessionScope.kunde}" />
    <div class="container">
      <c:choose>
        <%-- ===================== NICHT EINGELOGGT ===================== --%>
        <c:when test="${empty kunde}">
          <section class="kopf">
            <h1>Mein Konto. <span class="grau">Bestellungen und Workshops an einem Ort.</span></h1>
          </section>
          <h2 class="unsichtbar">Anmelden oder registrieren</h2>
          <div class="zweispaltig">
            <form class="karte formular" action="konto" method="post">
              <input type="hidden" name="csrf" value="${sessionScope.csrf}">
              <h3>Anmelden</h3>
              <input type="hidden" name="aktion" value="login">
              <%-- Nach dem Login zurück zur Seite, von der man kam (z. B. Kasse). Das Servlet prüft das Ziel. --%>
              <input type="hidden" name="zurueck" value="${fn:escapeXml(param.weiter)}">
              <c:if test="${not empty loginFehler}"><p class="feld-fehler">${loginFehler}</p></c:if>
              <label for="login-email">E-Mail</label>
              <input type="email" id="login-email" name="email" required autocomplete="username" value="${empty param.neu ? fn:escapeXml(param.email) : ''}">
              <label for="login-passwort">Passwort</label>
              <input type="password" id="login-passwort" name="passwort" required autocomplete="current-password">
              <button type="submit" class="button">Anmelden</button>
              <a href="passwort-vergessen.jsp" class="mehr">Passwort vergessen?</a>
              <p class="grau klein">Zum Ausprobieren: demo@bohnenglueck.de / kaffee123</p>
            </form>

            <form class="karte formular" action="konto" method="post">
              <input type="hidden" name="csrf" value="${sessionScope.csrf}">
              <h3>Neu hier? Konto anlegen</h3>
              <input type="hidden" name="aktion" value="registrieren">
              <input type="hidden" name="zurueck" value="${fn:escapeXml(param.weiter)}">
              <p class="grau klein">Mit Konto sind deine Daten bei der nächsten Bestellung schon ausgefüllt, und du siehst alle Bestellungen und Workshops.</p>
              <%-- Gemeinsame Adressfelder; nach einem Fehler stehen die Eingaben wieder drin --%>
              <%@ include file="/WEB-INF/jspf/kontaktfelder.jspf" %>
              <div class="felder">
                <div class="feld">
                  <label for="passwort">Passwort (mind. 8 Zeichen)</label>
                  <input type="password" id="passwort" name="passwort" required minlength="8" autocomplete="new-password">
                  <c:if test="${not empty fehler.passwort}"><small class="feld-fehler">${fehler.passwort}</small></c:if>
                </div>
                <div class="feld">
                  <label for="passwort2">Passwort wiederholen</label>
                  <input type="password" id="passwort2" name="passwort2" required minlength="8" autocomplete="new-password">
                  <c:if test="${not empty fehler.passwort2}"><small class="feld-fehler">${fehler.passwort2}</small></c:if>
                </div>
              </div>
              <button type="submit" class="button">Konto anlegen</button>
            </form>
          </div>
        </c:when>

        <%-- ===================== EINGELOGGT ===================== --%>
        <c:otherwise>
          <section class="kopf">
            <h1>Hallo, <c:out value="${kunde.vorname}" />. <span class="grau">Schön, dass du da bist.</span></h1>
            <form action="konto" method="post">
              <input type="hidden" name="csrf" value="${sessionScope.csrf}">
              <input type="hidden" name="aktion" value="logout">
              <button type="submit" class="button rahmen">Abmelden</button>
            </form>
          </section>

          <h2 class="unsichtbar">Meine Daten und Verlauf</h2>
          <div class="konto-layout">
            <%-- Meine Daten: Anzeige oder (mit ?bearbeiten=1) Formular zum Ändern --%>
            <div class="karte info">
              <h3>Meine Daten</h3>
              <c:choose>
                <c:when test="${not empty param.bearbeiten}">
                  <form class="formular ohne-rand" action="konto" method="post">
                    <input type="hidden" name="csrf" value="${sessionScope.csrf}">
                    <input type="hidden" name="aktion" value="speichern">
                    <c:set var="vorlage" value="${kunde}" />
                    <c:set var="ohneEmail" value="${true}" />
                    <%@ include file="/WEB-INF/jspf/kontaktfelder.jspf" %>
                    <button type="submit" class="button">Speichern</button>
                    <a href="konto.jsp" class="mehr">Abbrechen</a>
                  </form>
                </c:when>
                <c:otherwise>
                  <p><c:out value="${kunde.name}" /><br><c:out value="${kunde.adresse}" /><br><c:out value="${kunde.email}" /><br><c:out value="${kunde.telefon}" /></p>
                  <a href="konto.jsp?bearbeiten=1" class="mehr">Daten ändern</a>
                </c:otherwise>
              </c:choose>
            </div>

            <div>
              <%-- ===== Workshop-Buchungen ===== --%>
              <h2 class="kategorie-titel">Meine Workshops</h2>
              <c:set var="meineBuchungen" value="${buchungen.fuerKunde(kunde.id)}" />
              <c:if test="${empty meineBuchungen}"><p class="grau">Noch keine Workshops gebucht. <a href="workshops.jsp">Jetzt entdecken</a></p></c:if>
              <c:forEach items="${meineBuchungen}" var="bu">
                <article class="karte verlauf ${bu.storniert ? 'storniert' : ''}">
                  <div class="datum"><strong>${bu.termin.tag}</strong><span>${bu.termin.monat}</span></div>
                  <div class="verlauf-text">
                    <strong><c:out value="${bu.termin.workshop.name}" /></strong>
                    <span class="grau">${bu.termin.datumLang}, ${bu.termin.uhrzeit} Uhr · ${bu.personen}&#32;${bu.personen eq 1 ? 'Person' : 'Personen'}</span>
                    <span class="grau klein">Buchung ${bu.buchungsnummer}<c:if test="${bu.termin.vorbei and not bu.storniert}"> · abgeschlossen</c:if></span>
                    <c:choose>
                      <c:when test="${bu.storniert}"><span class="status-pille status-storniert">Storniert</span></c:when>
                      <%-- Stornieren nur bis 48 Stunden vor Beginn (Buchung.isStornierbar) --%>
                      <c:when test="${bu.stornierbar}">
                        <form action="konto" method="post">
                          <input type="hidden" name="csrf" value="${sessionScope.csrf}">
                          <input type="hidden" name="aktion" value="storno-buchung">
                          <input type="hidden" name="id" value="${bu.id}">
                          <button type="submit" class="link-button klein">Buchung stornieren</button>
                        </form>
                      </c:when>
                      <c:when test="${not bu.termin.vorbei}"><span class="grau klein">Stornieren nur bis 48 Stunden vorher möglich.</span></c:when>
                    </c:choose>
                  </div>
                  <strong class="verlauf-preis"><fmt:formatNumber value="${bu.gesamtpreis}" type="currency" currencySymbol="€" /></strong>
                </article>
              </c:forEach>

              <%-- ===== Bestellhistorie ===== --%>
              <h2 class="kategorie-titel">Meine Bestellungen</h2>
              <c:set var="meineBestellungen" value="${bestellungen.fuerKunde(kunde.id)}" />
              <c:if test="${empty meineBestellungen}"><p class="grau">Noch keine Bestellungen. <a href="shop.jsp">Zum Shop</a></p></c:if>
              <c:forEach items="${meineBestellungen}" var="be">
                <%-- <details> klappt die Positionen auf und zu, ganz ohne JavaScript --%>
                <details class="karte verlauf-details">
                  <summary>
                    <span><strong>${be.bestellnummer}</strong><span class="grau"> · ${be.bestelltAmText} · ${be.anzahl} Artikel</span>
                      <span class="status-pille status-${be.status.schluessel}">${be.status.bezeichnung}</span></span>
                    <strong><fmt:formatNumber value="${be.gesamtpreis}" type="currency" currencySymbol="€" /></strong>
                  </summary>
                  <div class="verlauf-positionen">
                    <c:forEach items="${be.positionen}" var="pos">
                      <div class="korb-zeile kompakt">
                        <a href="produkt.jsp?id=${pos.produktId}" class="korb-bild"><b:produktbild motiv="${pos.motiv}" name="${pos.name}" /></a>
                        <span>${pos.menge} × <a href="produkt.jsp?id=${pos.produktId}">${pos.name}</a></span>
                        <span><fmt:formatNumber value="${pos.summe}" type="currency" currencySymbol="€" /></span>
                      </div>
                    </c:forEach>
                    <c:if test="${be.status.schritt gt 0}">
                      <ol class="schritte-leiste klein" aria-label="Bestellstatus">
                        <c:forEach items="${['Eingegangen', 'In Bearbeitung', 'Versendet', 'Zugestellt']}" var="schritt" varStatus="st">
                          <li class="${st.count lt be.status.schritt ? 'fertig' : st.count eq be.status.schritt ? 'aktiv' : ''}">${schritt}</li>
                        </c:forEach>
                      </ol>
                    </c:if>
                    <p class="grau klein">Bezahlt per ${be.zahlungsart}<c:if test="${not empty be.gutscheinCode}"> · Gutschein <c:out value="${be.gutscheinCode}" /> (−<fmt:formatNumber value="${be.gutscheinRabatt}" type="currency" currencySymbol="€" />)</c:if> · Lieferung an <c:out value="${be.adresse}" /></p>
                    <a href="rechnung?nr=${be.bestellnummer}" class="mehr" target="_blank" rel="noopener">Rechnung als PDF</a>
                  </div>
                </details>
              </c:forEach>

              <%-- ===== Tischreservierungen ===== --%>
              <h2 class="kategorie-titel">Meine Reservierungen</h2>
              <c:set var="meineReservierungen" value="${reservierungen.fuerKunde(kunde.id)}" />
              <c:if test="${empty meineReservierungen}"><p class="grau">Noch keine Reservierungen. <a href="reservieren.jsp">Tisch reservieren</a></p></c:if>
              <c:forEach items="${meineReservierungen}" var="r">
                <article class="karte verlauf ${r.storniert ? 'storniert' : ''}">
                  <div class="datum"><strong>${r.tag}</strong><span>${r.monat}</span></div>
                  <div class="verlauf-text">
                    <strong>${r.uhrzeitText} Uhr · ${r.personen}&#32;${r.personen eq 1 ? 'Person' : 'Personen'}</strong>
                    <span class="grau">${r.datumLang} · <c:out value="${r.tischName}" /></span>
                    <span class="grau klein">Reservierung ${r.nummer}</span>
                    <c:choose>
                      <c:when test="${r.storniert}"><span class="status-pille status-storniert">Storniert</span></c:when>
                      <c:when test="${r.stornierbar}">
                        <form action="konto" method="post">
                          <input type="hidden" name="csrf" value="${sessionScope.csrf}">
                          <input type="hidden" name="aktion" value="storno-reservierung">
                          <input type="hidden" name="id" value="${r.id}">
                          <button type="submit" class="link-button klein">Reservierung stornieren</button>
                        </form>
                      </c:when>
                    </c:choose>
                  </div>
                </article>
              </c:forEach>

              <%-- ===== Wunschliste ===== --%>
              <h2 class="kategorie-titel">Meine Wunschliste</h2>
              <c:set var="gemerkt" value="${wunschliste.fuerKunde(kunde.id)}" />
              <c:if test="${empty gemerkt}"><p class="grau">Noch nichts gemerkt. Auf jeder Produktseite gibt es dafür „Auf die Wunschliste“.</p></c:if>
              <div class="korb-liste">
                <c:forEach items="${gemerkt}" var="p">
                  <div class="korb-zeile kompakt">
                    <a href="produkt.jsp?id=${p.id}" class="korb-bild"><b:produktbild motiv="${p.motiv}" name="${p.name}" herkunft="${p.herkunft}" roestgrad="${p.roestgrad}" text="${p.bildText}" /></a>
                    <span><a href="produkt.jsp?id=${p.id}"><c:out value="${p.name}" /></a><br><span class="grau klein"><fmt:formatNumber value="${p.preis}" type="currency" currencySymbol="€" /></span></span>
                    <span class="wunsch-aktionen">
                      <form action="warenkorb" method="post">
                        <input type="hidden" name="csrf" value="${sessionScope.csrf}">
                        <input type="hidden" name="aktion" value="hinzufuegen">
                        <input type="hidden" name="id" value="${p.id}">
                        <input type="hidden" name="zurueck" value="konto.jsp">
                        <button type="submit" class="button klein">In den Warenkorb</button>
                      </form>
                      <form action="wunschliste" method="post">
                        <input type="hidden" name="csrf" value="${sessionScope.csrf}">
                        <input type="hidden" name="aktion" value="entfernen">
                        <input type="hidden" name="id" value="${p.id}">
                        <input type="hidden" name="zurueck" value="konto.jsp">
                        <button type="submit" class="link-button klein" aria-label="<c:out value='${p.name}' /> von der Wunschliste entfernen">Entfernen</button>
                      </form>
                    </span>
                  </div>
                </c:forEach>
              </div>

              <%-- ===== Konto löschen (DSGVO) ===== --%>
              <h2 class="kategorie-titel" id="loeschen">Konto löschen</h2>
              <%-- details/summary: klappt das Formular erst auf Klick auf, damit niemand aus Versehen löscht --%>
              <details class="karte verlauf-details">
                <summary><span>Ich möchte mein Konto löschen</span></summary>
                <form class="formular ohne-rand" action="konto" method="post">
                  <input type="hidden" name="csrf" value="${sessionScope.csrf}">
                  <input type="hidden" name="aktion" value="loeschen">
                  <p class="grau klein">Gelöscht werden dein Konto, deine Wunschliste und deine Anmeldedaten.
                    Bestellungen und Buchungen müssen wir als Rechnungsbelege aufbewahren; sie sind danach keinem Konto mehr zugeordnet.</p>
                  <label for="loeschen-passwort">Zur Bestätigung: dein Passwort</label>
                  <input type="password" id="loeschen-passwort" name="passwort" required autocomplete="current-password">
                  <label class="haken"><input type="checkbox" name="bestaetigt" required> Ja, mein Konto endgültig löschen</label>
                  <button type="submit" class="button rahmen">Konto löschen</button>
                </form>
              </details>
            </div>
          </div>
        </c:otherwise>
      </c:choose>
    </div>
    <div class="abschnitt"></div>
<%@ include file="/WEB-INF/jspf/fuss.jspf" %>
