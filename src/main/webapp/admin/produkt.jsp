<%-- =====================================================================
     admin/produkt.jsp – ein Produkt anlegen (ohne ?id) oder bearbeiten (?id=7).
     Das Formular geht an den AdminProduktServlet (/admin/produkt).
     enctype="multipart/form-data" ist nötig, damit der Browser auch eine Bilddatei mitschicken kann.
     ===================================================================== --%>
<%@ page contentType="text/html; charset=UTF-8" import="de.bohnenglueck.model.Bilder" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<%@ taglib prefix="b" tagdir="/WEB-INF/tags" %>
<c:set var="seite" value="produkte" />
<jsp:useBean id="produktDao" class="de.bohnenglueck.db.ProduktDao" scope="page" />
<%-- Vorlage für die Felder: nach einem Fehler die Eingaben (Request-Attribut "eingabe"),
     sonst das gespeicherte Produkt (?id=…), sonst leer (neues Produkt) --%>
<c:choose>
  <c:when test="${not empty eingabe}"><c:set var="v" value="${eingabe}" /></c:when>
  <c:when test="${param.id.matches('[0-9]{1,9}')}"><c:set var="v" value="${produktDao.finde(param.id)}" /></c:when>
</c:choose>
<c:set var="neu" value="${empty v or v.id eq 0}" />
<c:set var="titel" value="${neu ? 'Neues Produkt' : 'Produkt bearbeiten'}" />
<%@ include file="/WEB-INF/jspf/admin-kopf.jspf" %>
    <div class="container">
      <p class="brotkrumen"><a href="produkte.jsp">Produkte</a> › ${neu ? 'Neu' : 'Bearbeiten'}</p>
      <section class="kopf">
        <h1>${neu ? 'Neues Produkt.' : 'Bearbeiten.'} <span class="grau"><c:out value="${neu ? 'Ab in den Shop.' : v.name}" /></span></h1>
      </section>

      <%-- Ein Formular für Neu und Bearbeiten; hidden id = 0 bedeutet „neu“ --%>
      <%-- Das CSRF-Token steht zusätzlich in der Adresse (?csrf=…): Ist ein Foto zu groß, kann Tomcat den Formularinhalt
           nicht lesen – das Token aus der Adresse kommt trotzdem an, und der Servlet zeigt eine verständliche Meldung. --%>
      <form class="karte formular produkt-formular" action="produkt?csrf=${sessionScope.csrf}" method="post" enctype="multipart/form-data">
        <input type="hidden" name="csrf" value="${sessionScope.csrf}">
        <input type="hidden" name="id" value="${neu ? 0 : v.id}">
        <c:if test="${not empty fehler}"><p class="feld-fehler" role="alert">Bitte prüfe die markierten Felder.</p></c:if>

        <div class="felder">
          <div class="feld">
            <label for="kategorie">Kategorie</label>
            <select id="kategorie" name="kategorie" required>
              <c:forEach items="${['bohnen', 'abo', 'zubehoer', 'merch']}" var="k" varStatus="st">
                <option value="${k}" ${v.kategorie eq k ? 'selected' : ''}>${['Bohnen', 'Abo & Geschenke', 'Zubehör', 'Merch'][st.index]}</option>
              </c:forEach>
            </select>
            <c:if test="${not empty fehler.kategorie}"><small class="feld-fehler">${fehler.kategorie}</small></c:if>
          </div>
          <div class="feld">
            <label for="name">Name</label>
            <input type="text" id="name" name="name" required maxlength="100" value="${fn:escapeXml(v.name)}">
            <c:if test="${not empty fehler.name}"><small class="feld-fehler">${fehler.name}</small></c:if>
          </div>
        </div>

        <label for="beschreibung">Beschreibung</label>
        <textarea id="beschreibung" name="beschreibung" rows="2" required maxlength="255"><c:out value="${v.beschreibung}" /></textarea>
        <c:if test="${not empty fehler.beschreibung}"><small class="feld-fehler">${fehler.beschreibung}</small></c:if>

        <div class="felder">
          <div class="feld">
            <label for="preis">Preis in € (z. B. 12,90)</label>
            <%-- Dezimalzahl mit Komma: als Text mit Muster statt type="number", das in manchen Browsern nur Punkte erlaubt --%>
            <%-- Preis im deutschen Format (12,90) ins Feld schreiben, ohne Tausenderpunkt --%>
            <fmt:formatNumber var="preisText" value="${v.preis}" minFractionDigits="2" maxFractionDigits="2" groupingUsed="false" />
            <input type="text" id="preis" name="preis" required inputmode="decimal" pattern="[0-9]{1,4}([,.][0-9]{1,2})?" value="${empty v ? '' : preisText}">
            <c:if test="${not empty fehler.preis}"><small class="feld-fehler">${fehler.preis}</small></c:if>
          </div>
          <div class="feld">
            <label for="preis_zusatz">Preiszusatz (optional)</label>
            <select id="preis_zusatz" name="preis_zusatz">
              <option value="" ${empty v.preisZusatz ? 'selected' : ''}>keiner</option>
              <option value="ab" ${v.preisZusatz eq 'ab' ? 'selected' : ''}>„ab“ vor dem Preis</option>
              <option value="/ Monat" ${v.preisZusatz eq '/ Monat' ? 'selected' : ''}>„/ Monat“ nach dem Preis</option>
            </select>
          </div>
          <div class="feld">
            <label for="etikett">Etikett (optional)</label>
            <input type="text" id="etikett" name="etikett" maxlength="30" placeholder="z. B. Neu, Bestseller" value="${fn:escapeXml(v.etikett)}">
            <small class="grau">Produkte mit Etikett erscheinen auf der Startseite unter „Die Neuheiten“.</small>
          </div>
          <div class="feld">
            <label for="bild_text">Text auf dem Foto (optional)</label>
            <input type="text" id="bild_text" name="bild_text" maxlength="60" placeholder="nur bei Abo und Gutschein" value="${fn:escapeXml(v.bildText)}">
          </div>
        </div>

        <%-- ===== Foto ===== --%>
        <fieldset class="rahmenlos">
          <legend>Foto</legend>
          <div class="foto-wahl">
            <c:if test="${not empty v.motiv}">
              <div class="mini-foto gross-vorschau"><b:produktbild motiv="${v.motiv}" name="${v.name}" herkunft="${v.herkunft}" roestgrad="${v.roestgrad}" text="${v.bildText}" /></div>
            </c:if>
            <div class="feld">
              <label for="motiv">Vorhandenes Foto</label>
              <%-- Vorhandene Fotos aus dem Ordner bilder/ (Bilder.motive) – oder unten eine Datei hochladen --%>
              <select id="motiv" name="motiv">
                <c:if test="${fn:startsWith(v.motiv, 'upload/')}"><option value="${v.motiv}" selected>eigenes hochgeladenes Foto</option></c:if>
                <c:forEach items="${Bilder.motive(pageContext.servletContext)}" var="m">
                  <option value="${m}" ${v.motiv eq m ? 'selected' : ''}>${m}${m eq 'tuete' ? ' (Kaffeetüte mit Etikett)' : ''}</option>
                </c:forEach>
              </select>
              <label for="foto">… oder neues Foto hochladen (JPG/PNG, höchstens 5 MB)</label>
              <input type="file" id="foto" name="foto" accept="image/jpeg,image/png">
              <small class="grau">Das Foto wird automatisch quadratisch zugeschnitten (800 × 800 px).</small>
              <c:if test="${not empty fehler.foto}"><small class="feld-fehler">${fehler.foto}</small></c:if>
            </div>
          </div>
        </fieldset>

        <%-- ===== Nur für Bohnen: Angaben für Etikett und Kaffee-Quiz ===== --%>
        <fieldset class="rahmenlos">
          <legend>Nur bei Bohnen (für Etikett und Kaffee-Quiz)</legend>
          <div class="felder">
            <div class="feld">
              <label for="herkunft">Herkunft</label>
              <input type="text" id="herkunft" name="herkunft" maxlength="60" placeholder="z. B. Äthiopien" value="${fn:escapeXml(v.herkunft)}">
            </div>
            <div class="feld">
              <label for="roestgrad">Röstgrad</label>
              <select id="roestgrad" name="roestgrad">
                <c:forEach begin="0" end="5" var="i"><option value="${i}" ${v.roestgrad eq i ? 'selected' : ''}>${i eq 0 ? 'keine Angabe' : i}${i eq 1 ? ' (hell)' : i eq 5 ? ' (dunkel)' : ''}</option></c:forEach>
              </select>
              <c:if test="${not empty fehler.roestgrad}"><small class="feld-fehler">${fehler.roestgrad}</small></c:if>
            </div>
          </div>
          <div class="felder">
            <fieldset class="rahmenlos feld">
              <legend class="klein grau">Aromen</legend>
              <%-- Checkboxen: fn:contains prüft, ob das Aroma schon im Text „nussig,schokoladig“ steht --%>
              <c:forEach items="${['fruchtig', 'schokoladig', 'nussig', 'wuerzig']}" var="a">
                <label class="haken"><input type="checkbox" name="aroma" value="${a}" ${fn:contains(v.aroma, a) ? 'checked' : ''}> ${a eq 'wuerzig' ? 'würzig' : a}</label>
              </c:forEach>
            </fieldset>
            <fieldset class="rahmenlos feld">
              <legend class="klein grau">Passt zu</legend>
              <c:forEach items="${['espresso', 'vollautomat', 'filter', 'frenchpress']}" var="z" varStatus="st">
                <label class="haken"><input type="checkbox" name="zubereitung" value="${z}" ${fn:contains(v.zubereitung, z) ? 'checked' : ''}> ${['Siebträger', 'Vollautomat', 'Handfilter', 'French Press'][st.index]}</label>
              </c:forEach>
            </fieldset>
          </div>
          <label class="haken"><input type="checkbox" name="koffeinfrei" ${v.koffeinfrei ? 'checked' : ''}> entkoffeiniert</label>
        </fieldset>

        <div class="knopf-zeile">
          <button type="submit" class="button">${neu ? 'Produkt anlegen' : 'Änderungen speichern'}</button>
          <a href="produkte.jsp" class="mehr">Abbrechen</a>
        </div>
      </form>
    </div>
    <div class="abschnitt"></div>
<%@ include file="/WEB-INF/jspf/admin-fuss.jspf" %>
