<%-- =====================================================================
     admin/gutscheine.jsp – Gutscheincodes anlegen, sehen wie oft sie eingelöst wurden, deaktivieren.
     Die Formulare gehen an das AdminServlet (/admin/aktion).
     ===================================================================== --%>
<%@ page contentType="text/html; charset=UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<c:set var="titel" value="Gutscheine" />
<c:set var="seite" value="gutscheine" />
<%@ include file="/WEB-INF/jspf/admin-kopf.jspf" %>
    <div class="container">
      <section class="kopf">
        <h1>Gutscheine. <span class="grau">Rabattcodes für den Shop.</span></h1>
      </section>

      <div class="tabelle-scroll">
        <table class="termine admin-tabelle">
          <caption class="unsichtbar">Alle Gutscheincodes</caption>
          <thead><tr><th scope="col">Code</th><th scope="col">Rabatt</th><th scope="col">Mindestwert</th><th scope="col">Gültig bis</th><th scope="col">Eingelöst</th><th scope="col">Status</th></tr></thead>
          <tbody>
            <%-- Alle Gutscheine (GutscheinDao.getAlle), aktive zuerst --%>
            <c:forEach items="${gutscheine.alle}" var="g">
              <tr class="${g.aktiv ? '' : 'vorbei'}">
                <td><strong class="code"><c:out value="${g.code}" /></strong></td>
                <td>${g.wert}</td>
                <td>${g.mindestwert gt 0 ? '' : '–'}<c:if test="${g.mindestwert gt 0}"><fmt:formatNumber value="${g.mindestwert}" type="currency" currencySymbol="€" /></c:if></td>
                <td>${g.gueltigBisText}</td>
                <%-- Eingelöst / Höchstzahl (ohne Höchstzahl nur die Zahl) --%>
                <td>${g.eingeloest}${empty g.maxEinloesungen ? '' : ' / '}${g.maxEinloesungen}</td>
                <td>
                  <span class="status-pille ${g.aktiv ? 'status-zugestellt' : 'status-storniert'}">${g.aktiv ? 'Aktiv' : 'Deaktiviert'}</span>
                  <form action="aktion" method="post" class="inline-form">
                    <input type="hidden" name="csrf" value="${sessionScope.csrf}">
                    <input type="hidden" name="aktion" value="gutschein-aktiv">
                    <input type="hidden" name="code" value="${fn:escapeXml(g.code)}">
                    <input type="hidden" name="aktiv" value="${g.aktiv ? '0' : '1'}">
                    <button type="submit" class="link-button">${g.aktiv ? 'Deaktivieren' : 'Aktivieren'}</button>
                  </form>
                </td>
              </tr>
            </c:forEach>
          </tbody>
        </table>
      </div>

      <%-- Neuer Gutschein. Nach einem Fehler stehen die Eingaben über param.… wieder in den Feldern. --%>
      <form class="karte formular schmal-form" action="aktion" method="post" style="margin-top: 3rem;">
        <input type="hidden" name="csrf" value="${sessionScope.csrf}">
        <input type="hidden" name="aktion" value="gutschein">
        <h3>Neuer Gutschein</h3>
        <label for="code">Code</label>
        <input type="text" id="code" name="code" required maxlength="30" pattern="[A-Za-z0-9]{4,30}" placeholder="z. B. SOMMER20" value="${fn:escapeXml(param.code)}">
        <c:if test="${not empty fehler.code}"><small class="feld-fehler">${fehler.code}</small></c:if>
        <fieldset class="rahmenlos">
          <legend class="klein grau">Art des Rabatts</legend>
          <label class="haken"><input type="radio" name="art" value="prozent" ${param.art ne 'betrag' ? 'checked' : ''}> Prozent</label>
          <label class="haken"><input type="radio" name="art" value="betrag" ${param.art eq 'betrag' ? 'checked' : ''}> fester Betrag in €</label>
        </fieldset>
        <div class="felder">
          <div class="feld">
            <label for="wert">Wert (z. B. 10 oder 5,00)</label>
            <input type="text" id="wert" name="wert" required inputmode="decimal" value="${fn:escapeXml(param.wert)}">
            <c:if test="${not empty fehler.wert}"><small class="feld-fehler">${fehler.wert}</small></c:if>
          </div>
          <div class="feld">
            <label for="mindestwert">Mindest-Warenwert in € (optional)</label>
            <input type="text" id="mindestwert" name="mindestwert" inputmode="decimal" placeholder="0" value="${fn:escapeXml(param.mindestwert)}">
          </div>
          <div class="feld">
            <label for="gueltig_bis">Gültig bis (optional)</label>
            <input type="date" id="gueltig_bis" name="gueltig_bis" value="${fn:escapeXml(param.gueltig_bis)}">
            <c:if test="${not empty fehler.gueltig_bis}"><small class="feld-fehler">${fehler.gueltig_bis}</small></c:if>
          </div>
          <div class="feld">
            <label for="max">Höchstens so oft einlösbar (optional)</label>
            <input type="number" id="max" name="max" min="1" max="100000" value="${fn:escapeXml(param.max)}">
          </div>
        </div>
        <button type="submit" class="button">Gutschein anlegen</button>
      </form>
    </div>
    <div class="abschnitt"></div>
<%@ include file="/WEB-INF/jspf/admin-fuss.jspf" %>
