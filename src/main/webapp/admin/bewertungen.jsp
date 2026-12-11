<%-- =====================================================================
     admin/bewertungen.jsp – Bewertungen, die auf Freigabe warten (Schutz vor Spam).
     Bewertungen von Kunden, die das Produkt gekauft haben, erscheinen sofort und tauchen hier nicht auf
     (siehe BewertungService). Freigeben oder löschen geht an das AdminServlet.
     ===================================================================== --%>
<%@ page contentType="text/html; charset=UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%@ taglib prefix="b" tagdir="/WEB-INF/tags" %>
<c:set var="titel" value="Bewertungen" />
<c:set var="seite" value="bewertungen" />
<%@ include file="/WEB-INF/jspf/admin-kopf.jspf" %>
<jsp:useBean id="bewertungDao" class="de.bohnenglueck.db.BewertungDao" scope="page" />
<c:set var="offene" value="${bewertungDao.offene}" />
    <div class="container">
      <section class="kopf">
        <h1>Bewertungen. <span class="grau">${empty offene ? 'Alles geprüft.' : 'Was darf online?'}</span></h1>
      </section>
      <p class="grau">${offene.size()}&#32;${offene.size() eq 1 ? 'Bewertung wartet' : 'Bewertungen warten'} auf Freigabe.
        Bewertungen von angemeldeten Kunden, die das Produkt gekauft haben, sind sofort sichtbar.</p>
      <c:forEach items="${offene}" var="bw">
        <article class="karte info bewertung-pruefen">
          <p><strong><c:out value="${bw.produktName}" /></strong> · <b:sterne wert="${bw.sterne}" /></p>
          <%-- Alles, was Besucher eingegeben haben, mit c:out ausgeben (XSS-Schutz) --%>
          <p><strong><c:out value="${bw.name}" /></strong> <span class="grau">· ${bw.datum}</span></p>
          <c:if test="${not empty bw.text}"><p class="grau"><c:out value="${bw.text}" /></p></c:if>
          <div class="knopf-zeile">
            <form action="aktion" method="post">
              <input type="hidden" name="csrf" value="${sessionScope.csrf}">
              <input type="hidden" name="aktion" value="bewertung-frei">
              <input type="hidden" name="id" value="${bw.id}">
              <button type="submit" class="button klein">Freigeben</button>
            </form>
            <form action="aktion" method="post">
              <input type="hidden" name="csrf" value="${sessionScope.csrf}">
              <input type="hidden" name="aktion" value="bewertung-weg">
              <input type="hidden" name="id" value="${bw.id}">
              <button type="submit" class="link-button">Löschen</button>
            </form>
          </div>
        </article>
      </c:forEach>
    </div>
    <div class="abschnitt"></div>
<%@ include file="/WEB-INF/jspf/admin-fuss.jspf" %>
