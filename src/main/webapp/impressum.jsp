<%-- =====================================================================
     impressum.jsp – Anbieterkennzeichnung. Jede geschäftliche Website in Deutschland braucht ein Impressum
     (§ 5 Digitale-Dienste-Gesetz). Pflicht sind u. a. Name, Anschrift, schnelle Kontaktmöglichkeit und
     ggf. Registereintrag und Umsatzsteuer-Identifikationsnummer.
     Bohnenglück ist fiktiv – alle Angaben sind erfunden und als solche gekennzeichnet.
     Reine Textseite: keine Logik, nur HTML im gemeinsamen Rahmen (kopf.jspf / fuss.jspf).
     ===================================================================== --%>
<%@ page contentType="text/html; charset=UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<c:set var="titel" value="Impressum" />
<c:set var="seite" value="impressum" />
<%@ include file="/WEB-INF/jspf/kopf.jspf" %>
    <div class="container rechtstext">
      <section class="kopf">
        <h1>Impressum. <span class="grau">Wer hinter Bohnenglück steht.</span></h1>
      </section>
      <p class="hinweis-box">Café Bohnenglück ist ein <strong>fiktives Unternehmen</strong> aus einem Studienprojekt
        im Modul Webtechnologien an der PFH Göttingen. Alle Angaben auf dieser Seite sind erfunden.</p>

      <h2>Angaben nach § 5 DDG</h2>
      <p>Café Bohnenglück GmbH (fiktiv)<br>Röstergasse 12<br>10115 Berlin</p>
      <p>Vertreten durch die Geschäftsführung (fiktiv)</p>

      <h2>Kontakt</h2>
      <p>Telefon: 030 1234567 (fiktiv)<br>E-Mail: hallo@bohnenglueck.example<br>
        Oder über unser <a href="kontakt.jsp">Kontaktformular</a>.</p>

      <h2>Register und Steuern</h2>
      <p>Handelsregister: Amtsgericht Berlin-Charlottenburg, HRB 000000 (fiktiv)<br>
        Steuernummer: 37/123/45678 (fiktiv, steht auch auf den Rechnungen)<br>
        Eine Umsatzsteuer-Identifikationsnummer ist für ein echtes Unternehmen anzugeben, falls vorhanden.</p>

      <h2>Verbraucherstreitbeilegung</h2>
      <p>Wir sind nicht bereit und nicht verpflichtet, an Streitbeilegungsverfahren vor einer
        Verbraucherschlichtungsstelle teilzunehmen.</p>
    </div>
    <div class="abschnitt"></div>
<%@ include file="/WEB-INF/jspf/fuss.jspf" %>
