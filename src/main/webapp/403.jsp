<%-- 403.jsp: Wird gezeigt, wenn ein Formular ohne gültiges CSRF-Token ankommt (siehe CsrfFilter).
     Das passiert meistens harmlos: Die Seite war länger als 60 Minuten offen, die Sitzung ist abgelaufen
     und damit auch das Token. Oder eine fremde Website hat versucht, ein Formular abzuschicken. --%>
<%@ page contentType="text/html; charset=UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<c:set var="titel" value="Formular abgelaufen" />
<c:set var="seite" value="" />
<%@ include file="/WEB-INF/jspf/kopf.jspf" %>
    <section class="buehne">
      <div class="container">
        <h1><fmt:message key="fehler.403.titel" /></h1>
        <p class="unterzeile"><fmt:message key="fehler.403.text" /></p>
        <div class="links"><a href="${pageContext.request.contextPath}/index.jsp" class="mehr"><fmt:message key="fehler.startseite" /></a></div>
      </div>
    </section>
    <div class="abschnitt"></div>
<%@ include file="/WEB-INF/jspf/fuss.jspf" %>
