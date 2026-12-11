<%-- =====================================================================
     sterne.tag – zeigt eine Bewertung als 5 Sterne an, z. B. ★★★★½

     Benutzen:  <b:sterne wert="${p.sterneGerundet}" anzahl="${p.anzahlBewertungen}" />
       wert   = Sterne, auf halbe gerundet (0 bis 5)
       anzahl = Anzahl der Bewertungen (optional, wird in Klammern dahinter angezeigt)
     ===================================================================== --%>
<%@ tag pageEncoding="UTF-8" trimDirectiveWhitespaces="true" %>
<%@ attribute name="wert" required="true" type="java.lang.Double" %>
<%@ attribute name="anzahl" required="false" type="java.lang.Integer" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%-- aria-label: Screenreader lesen „4,5 von 5 Sternen“ vor statt fünf einzelne Sternzeichen --%>
<span class="sterne" aria-label="<fmt:formatNumber value='${wert}' maxFractionDigits='1' /> von 5 Sternen">
  <c:forEach begin="1" end="5" var="i">
    <%-- voll: i liegt unter dem Wert, halb: genau ein halber Stern fehlt, sonst leer --%>
    <c:choose>
      <c:when test="${i le wert}"><i class="voll">★</i></c:when>
      <c:when test="${i - 0.5 eq wert}"><i class="halb">★</i></c:when>
      <c:otherwise><i>★</i></c:otherwise>
    </c:choose>
  </c:forEach>
  <c:if test="${not empty anzahl}"><small>(${anzahl})</small></c:if>
</span>
