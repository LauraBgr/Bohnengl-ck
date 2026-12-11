<%-- =====================================================================
     produktbild.tag – Produktfoto für JEDES Produkt (Shop, Speisekarte, Startseite).

     Einbinden:  <%@ taglib prefix="b" tagdir="/WEB-INF/tags" %>
     Benutzen:   <b:produktbild motiv="hoodie" name="Hoodie" />

     Das Foto liegt lokal im Ordner bilder/ und heißt wie das Motiv, z. B. bilder/hoodie.jpg.
     So lädt nichts aus dem Internet, und alle Fotos sind gleich zugeschnitten (quadratisch, 800 × 800).

     Auf manche Fotos legt CSS ein Etikett oder einen Aufdruck (Klassen in css/style.css, Abschnitt 16b):
       tuete       → Etikett auf der Kaffeetüte mit Sortenname, Herkunft und Röstgrad
       abo         → Etikett „Kaffee-Abo“ auf der Kraftpapier-Tüte
       gutschein   → Gutschein-Karte mit Betrag
       jutebeutel, tasse, thermobecher, hoodie → Bohnenglück-Logo als Druck bzw. Stickerei
     Der Name kommt aus Java – eine neue Bohnensorte bekommt also automatisch ihr eigenes Etikett.
     ===================================================================== --%>
<%@ tag pageEncoding="UTF-8" trimDirectiveWhitespaces="true" %>
<%@ attribute name="motiv" required="true" %>
<%@ attribute name="name" required="false" %>
<%@ attribute name="herkunft" required="false" %>
<%@ attribute name="roestgrad" required="false" type="java.lang.Integer" %>
<%-- text = Beschriftung auf manchen Motiven (z. B. auf dem Abo-Etikett oder dem Gutschein) --%>
<%@ attribute name="text" required="false" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>

<%-- Der Rahmen "foto" ist position: relative – darin werden die Etiketten mit position: absolute platziert.
     Die Zusatzklasse (z. B. "foto-tuete") wählt in CSS die passende Position. --%>
<div class="foto foto-${motiv}">
  <%-- pageContext.request.contextPath = Anfang der Adresse, z. B. "/bohnenglueck". So stimmt der Pfad auf jeder Seite.
       alt = Ersatztext für Screenreader; c:out schützt vor Sonderzeichen im Namen. --%>
  <img src="${pageContext.request.contextPath}/bilder/${motiv}.jpg" alt="<c:out value='${name}' />" loading="lazy">

  <c:choose>
    <%-- ===== Bohnen: Etikett auf der Tüte ===== --%>
    <c:when test="${motiv eq 'tuete'}">
      <div class="etikett-tuete">
        <span class="marke">Bohnenglück</span>
        <span class="sorte"><c:out value="${name}" /></span>
        <c:if test="${not empty herkunft}"><span class="klein"><c:out value="${herkunft}" /></span></c:if>
        <%-- Röstgrad als fünf Punkte, wie auf der Shop-Karte --%>
        <c:if test="${roestgrad gt 0}">
          <span class="punkte"><c:forEach begin="1" end="5" var="i"><i class="${i le roestgrad ? 'voll' : ''}"></i></c:forEach></span>
        </c:if>
        <span class="klein">250 g · ganze Bohne</span>
      </div>
    </c:when>

    <%-- ===== Abo: Etikett auf der Kraftpapier-Tüte ===== --%>
    <c:when test="${motiv eq 'abo'}">
      <div class="etikett-tuete etikett-abo">
        <span class="marke">Bohnenglück</span>
        <span class="sorte">Kaffee-Abo</span>
        <span class="klein"><c:out value="${text}" /></span>
      </div>
    </c:when>

    <%-- ===== Gutschein: Karte mit Betrag vor den Geschenken ===== --%>
    <c:when test="${motiv eq 'gutschein'}">
      <div class="gutschein-karte">
        <span class="marke">Bohnenglück</span>
        <span class="sorte">Gutschein</span>
        <span class="klein"><c:out value="${text}" /></span>
      </div>
    </c:when>

    <%-- ===== Merch und Tasse: nur das Logo als Aufdruck ===== --%>
    <c:when test="${motiv eq 'jutebeutel' or motiv eq 'tasse' or motiv eq 'thermobecher' or motiv eq 'hoodie'}">
      <div class="aufdruck">
        <%-- Kleine Kaffeebohne aus zwei CSS-Formen (siehe .bohne in style.css) --%>
        <span class="bohne"></span>
        <span class="marke">Bohnenglück</span>
        <%-- Unterzeile nur auf dem großen Jutebeutel --%>
        <c:if test="${motiv eq 'jutebeutel'}"><span class="klein">Kaffeerösterei · Berlin</span></c:if>
      </div>
    </c:when>
  </c:choose>
</div>
