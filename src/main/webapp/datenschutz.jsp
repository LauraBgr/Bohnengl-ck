<%-- =====================================================================
     datenschutz.jsp – Datenschutzerklärung (Informationspflicht nach Art. 13 DSGVO).
     Beschreibt, welche Daten die Anwendung WIRKLICH speichert – das ist hier am Code überprüfbar:
     Tabellen in datenbank/bohnenglueck.sql, Cookies im ZuletztAngesehenFilter und in der web.xml.
     Bohnenglück ist fiktiv; die Erklärung ist ein Beispiel und keine Rechtsberatung.
     ===================================================================== --%>
<%@ page contentType="text/html; charset=UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<c:set var="titel" value="Datenschutz" />
<c:set var="seite" value="datenschutz" />
<%@ include file="/WEB-INF/jspf/kopf.jspf" %>
    <div class="container rechtstext">
      <section class="kopf">
        <h1>Datenschutz. <span class="grau">Was mit deinen Daten passiert.</span></h1>
      </section>
      <p class="hinweis-box">Beispiel-Datenschutzerklärung für das fiktive Café Bohnenglück (Studienprojekt).
        Sie beschreibt, was diese Anwendung tatsächlich speichert.</p>

      <h2>Verantwortlich</h2>
      <p>Café Bohnenglück GmbH (fiktiv), Röstergasse 12, 10115 Berlin, hallo@bohnenglueck.example – siehe <a href="impressum.jsp">Impressum</a>.</p>

      <h2>Welche Daten wir speichern</h2>
      <ul>
        <li><strong>Bestellungen, Workshop-Buchungen und Reservierungen:</strong> Name, Anschrift, E-Mail, Telefon und
          die bestellten Leistungen – zur Abwicklung des Vertrags (Art. 6 Abs. 1 lit. b DSGVO). Rechnungsdaten bewahren
          wir wegen der steuerlichen Aufbewahrungspflicht auf.</li>
        <li><strong>Kundenkonto:</strong> deine Kontaktdaten, Wunschliste und Bestellhistorie. Das Passwort speichern wir
          nur als PBKDF2-Hash, nie im Klartext. Du kannst dein Konto jederzeit selbst löschen
          (<a href="konto.jsp#loeschen">Konto löschen</a>); Bestellungen bleiben danach ohne Bezug zu dir als Beleg erhalten.</li>
        <li><strong>Newsletter:</strong> deine E-Mail-Adresse, erst nachdem du den Link in der Bestätigungsmail
          angeklickt hast (Double-Opt-in, Einwilligung nach Art. 6 Abs. 1 lit. a DSGVO). Abmelden geht über den Link in jeder Mail.</li>
        <li><strong>Bewertungen:</strong> der Name, den du angibst, Sterne und Text – öffentlich auf der Produktseite.</li>
        <li><strong>Kontaktformular:</strong> Die Nachricht wird nur angezeigt, nicht gespeichert.</li>
        <li><strong>Server-Protokoll:</strong> Der Webserver (Apache Tomcat) protokolliert Aufrufe mit IP-Adresse und Uhrzeit,
          um Fehler und Angriffe zu erkennen (berechtigtes Interesse, Art. 6 Abs. 1 lit. f DSGVO).</li>
      </ul>

      <h2>Cookies</h2>
      <ul>
        <li><strong>JSESSIONID</strong> – technisch notwendig: hält Warenkorb und Anmeldung zusammen. Wird beim Schließen des Browsers gelöscht.</li>
        <li><strong>zuletzt</strong> – merkt sich bis zu 30 Tage, welche Produkte du zuletzt angesehen hast, und enthält nur Produktnummern.</li>
      </ul>
      <p>Tracking, Werbung oder Analyse-Dienste setzen wir nicht ein. Schriften liegen auf unserem eigenen Server,
        es werden keine Daten an Google Fonts übertragen.</p>

      <h2>E-Mails</h2>
      <p>Bestätigungen verschicken wir über den Mail-Server unseres E-Mail-Anbieters.</p>

      <h2>Deine Rechte</h2>
      <p>Du hast das Recht auf Auskunft, Berichtigung, Löschung, Einschränkung der Verarbeitung, Datenübertragbarkeit
        und Widerspruch sowie auf Beschwerde bei einer Datenschutz-Aufsichtsbehörde, in Berlin bei der
        Berliner Beauftragten für Datenschutz und Informationsfreiheit.</p>
    </div>
    <div class="abschnitt"></div>
<%@ include file="/WEB-INF/jspf/fuss.jspf" %>
