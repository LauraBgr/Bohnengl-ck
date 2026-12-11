<%-- 404.jsp: Eigene Fehlerseite. In web.xml ist eingestellt, dass Tomcat diese Seite zeigt,
     wenn jemand eine Adresse aufruft, die es nicht gibt (HTTP-Statuscode 404 = „Nicht gefunden“). --%>
<%@ page contentType="text/html; charset=UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<c:set var="titel" value="Seite nicht gefunden" />
<c:set var="seite" value="" />
<%@ include file="/WEB-INF/jspf/kopf.jspf" %>
    <section class="buehne">
      <div class="container">
        <h1>404.</h1>
        <p class="unterzeile"><fmt:message key="fehler.404.text" /></p>
        <div class="links"><a href="${pageContext.request.contextPath}/index.jsp" class="mehr"><fmt:message key="fehler.startseite" /></a><a href="${pageContext.request.contextPath}/shop.jsp" class="mehr"><fmt:message key="produkt.zumshop" /></a></div>
      </div>
    </section>
    <div class="abschnitt"></div>
<%@ include file="/WEB-INF/jspf/fuss.jspf" %>
