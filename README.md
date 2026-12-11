# Café Bohnenglück – JSP-Version mit MySQL

Dynamische Website mit **JSP**, **JSTL**, **Servlets** und einer **MySQL-Datenbank**.

## Neu in dieser Version

| Funktion | Wo | Wie es funktioniert |
|---|---|---|
| **Kaffee-Quiz** | `quiz.jsp` | 5 Fragen, eine pro Seite mit Fortschrittsbalken. Antworten liegen in der Session, `KaffeeQuiz.java` vergibt Punkte und zeigt die Top 3 mit Prozent-Match, Gründen und „In den Warenkorb“. |
| **Workshop-Buchung** | `workshops.jsp` → `buchen.jsp` → `bezahlen.jsp` | Max. 10 Plätze pro Termin. Wählbar sind nur die freien Restplätze, volle Termine sind „ausgebucht“. Ab Kursbeginn ist ein Termin nicht mehr buchbar: `Termin.isVorbei()` prüft Datum **und** Startzeit, und `BuchenServlet` und `BezahlenServlet` prüfen das noch einmal auf dem Server. Formular mit Name, E-Mail, Telefon, Adresse und Anmerkungen. Ab 4 Personen automatisch 10 % Rabatt. Simulierte Zahlung, danach Buchungsnummer. Eine Transaktion mit `SELECT … FOR UPDATE` verhindert Überbuchung, wenn zwei Leute gleichzeitig buchen. |
| **Geschäftsführer-Bereich** | `admin/` | Login **admin / bohnenglueck**. Alle Buchungen mit allen Daten, Filter nach Termin, Kennzahlen, Auslastung, neue Workshops und Termine anlegen, Shop-Bestellungen. Geschützt durch `AdminFilter`. |
| **Shop** | `shop.jsp`, `produkt.jsp`, `warenkorb.jsp`, `kasse.jsp` | Produkte aus MySQL, Suche, Kategorie-Filter, Sortierung (Preis, Röstgrad, Bewertung, Name), Sternebewertungen, Produktseite, Warenkorb mit Mengen, Versand frei ab 30 €, simulierte Zahlung. |
| **Kundenkonto** | `konto.jsp` | Registrieren, Login, Daten ändern, Bestellhistorie und gebuchte Workshops. Passwörter als PBKDF2-Hash mit Salt. Demo-Konto: **demo@bohnenglueck.de / kaffee123** |

**Simulierte Zahlung:** Es fließt kein Geld. Testkarte `4242 4242 4242 4242`, ein Ablaufdatum in der Zukunft (z. B. `12/30`), CVC `123`. Oder PayPal mit einer beliebigen E-Mail-Adresse.

## MySQL auf dem Mac einrichten (einmalig)

1. **Homebrew installieren** (falls noch nicht da). Im Terminal prüfen mit `brew -v`. Falls „command not found“:
   ```bash
   /bin/bash -c "$(curl -fsSL https://raw.githubusercontent.com/Homebrew/install/HEAD/install.sh)"
   ```
   Am Ende zeigt der Installer zwei Befehle unter „Next steps“ an (bei Apple-Chip-Macs `echo … >> ~/.zprofile` und `eval …`). Diese kopieren und ausführen, dann ein neues Terminal öffnen.
2. **MySQL installieren und starten:**
   ```bash
   brew install mysql
   brew services start mysql
   ```
   `brew services` startet MySQL ab jetzt automatisch bei jedem Mac-Start.
3. **Datenbank einrichten** mit dem Skript `bohnenglueck.sql` (liegt in `datenbank/` und als Download daneben):
   ```bash
   mysql -u root < ~/Downloads/bohnenglueck.sql
   ```
   Das legt die Datenbank `bohnenglueck`, den Benutzer `bohnenglueck` (Passwort `bohnenglueck`), alle Tabellen und Beispieldaten an. Das Skript kann jederzeit erneut ausgeführt werden, es setzt dann alles auf den Anfangszustand zurück.
4. **Testen:** `mysql -u bohnenglueck -pbohnenglueck bohnenglueck -e "SELECT name FROM produkt;"` sollte 19 Produkte zeigen.

Hat dein MySQL-root ein Passwort, nimm `mysql -u root -p < …` und gib es ein.

**Andere Zugangsdaten?** Sie stehen in `src/main/resources/datenbank.properties` (nach dem Deployen in `webapps/bohnenglueck/WEB-INF/classes/datenbank.properties`). Der MySQL-Treiber steckt schon in der WAR-Datei, in Tomcat muss nichts kopiert werden.

## Deployen
```bash
cp "$(ls -t ~/Downloads/bohnenglueck*.war | head -1)" ~/Downloads/apache-tomcat-10.1.61/webapps/bohnenglueck.war
~/Downloads/apache-tomcat-10.1.61/bin/startup.sh
```
Dann **http://localhost:8080/bohnenglueck/** öffnen. Läuft MySQL nicht, zeigt die Website eine Fehlerseite mit diesen Schritten.

## E-Mail-Bestätigungen (optional)

Nach einer Workshop-Buchung oder Shop-Bestellung verschickt `util/Mail.java` eine Bestätigung an die eingegebene Adresse – im Hintergrund, ein Versandfehler macht die Buchung also nicht kaputt. Die Mail ist im Design der Website gestaltet (HTML mit Tabellen und Inline-Styles, Kopfbild `resources/mail/kopf.jpg` wird mitgeschickt) und enthält zusätzlich eine reine Textfassung. Mit `erlaubt=` in der Konfiguration gehen Mails nur an bestimmte Adressen – praktisch zum Testen.

1. `bohnenglueck-mail.properties.beispiel` nach `apache-tomcat-10.1.61/conf/bohnenglueck-mail.properties` kopieren.
2. Für Gmail: Bestätigung in zwei Schritten einschalten, unter https://myaccount.google.com/apppasswords ein App-Passwort erzeugen und mit der Gmail-Adresse eintragen, `aktiv=true` setzen.
3. Tomcat neu starten (`bin/shutdown.sh`, dann `bin/startup.sh`).

Ohne diese Datei läuft alles wie bisher, nur ohne Mails. Die Zugangsdaten liegen bewusst außerhalb der WAR – **die Datei nie weitergeben**. Fehler beim Versand stehen in `logs/catalina.out`.

## Aufbau (MVC)

- **Model** `de.bohnenglueck.model`: JavaBeans (Produkt, Workshop, Termin, Buchung, Bestellung, Kunde, Warenkorb …). `Kontaktdaten` ist die gemeinsame Oberklasse für Name und Adresse.
- **Datenbank** `de.bohnenglueck.db`: eine DAO-Klasse pro Tabelle, alle SQL-Befehle mit `PreparedStatement` (Schutz vor SQL-Injection). Die JSPs rufen sie per EL auf, z. B. `${produkte.suche(param.q, param.kat, param.sort)}`.
- **Controller** `de.bohnenglueck.web`: Servlets für alle Formulare (`/quiz`, `/warenkorb`, `/kasse`, `/buchen`, `/bezahlen`, `/bewerten`, `/konto`, `/admin/…`). Nach jedem POST eine Weiterleitung (Post/Redirect/Get), damit Neuladen nichts doppelt abschickt.
- **View**: die JSP-Seiten. Alles von Besuchern Eingegebene **und alle Texte aus der Datenbank, die im Admin-Bereich bearbeitet werden können** (z. B. Workshop-Namen), wird mit `c:out` oder `fn:escapeXml` ausgegeben (Schutz vor XSS). Tabellen sind barrierearm ausgezeichnet (`caption`, `scope`, `<time datetime>`, `aria-label` an den Buchen-Links).
- `de.bohnenglueck.util`: `Mail` (Bestätigungs-E-Mails), `Passwort` (Hashing), `Eingabe` (Formularprüfung auf dem Server), `Zahlung` (Simulation mit Luhn-Prüfung).
- Weiterhin **ohne JavaScript**: Quiz-Karten, Zahlungsart-Umschalter und Sterne-Auswahl sind Radio-Buttons mit CSS.

---

Dynamische Version der Website mit **JSP**, **JSTL** und ein paar **Java-Klassen**.
Design und Inhalte sind dieselben wie in der HTML-Version, aber Daten und gemeinsame Teile kommen jetzt vom Server.

## Was ist hier dynamisch?

| Wo | Was passiert |
|---|---|
| Alle Seiten | Kopf und Fuß stehen nur einmal in `WEB-INF/jspf/kopf.jspf` und `fuss.jspf` und werden per `<%@ include %>` eingefügt. Der aktive Menüpunkt wird per EL gesetzt. |
| Footer, Startseite, Kontakt | „Jetzt geöffnet“ oder „Gerade geschlossen“ wird aus der aktuellen Uhrzeit in Berlin berechnet. Das Copyright-Jahr ist immer aktuell. |
| Speisekarte | Kategorien und Gerichte kommen aus Java (`Sortiment.getSpeisekarte()`), ausgegeben mit verschachteltem `c:forEach`. |
| Shop | 19 Produkte (jetzt aus MySQL), jedes mit eigenem Foto (Bohnen mit Sortenname auf der Tüte). Preise mit `fmt:formatNumber` im deutschen Format, Röstgrad-Punkte per Schleife, Filter weiterhin nur mit CSS. |
| Startseite | „Die Neuheiten“ zeigt automatisch alle Shop-Produkte mit Etikett (Neu, Bestseller …). |
| Workshops | Termine und freie Plätze kommen aus MySQL (siehe oben). Jede Karte zeigt den nächsten **freien** Termin und verlinkt auf weitere. Die Terminliste lässt sich per `?workshop=ID` filtern (GET: nur lesend, die Adresse kann geteilt und als Lesezeichen gespeichert werden). Auslastungsbalken pro Termin, ausgebuchte Termine rot. Termine, die schon begonnen haben, werden ausgeblendet. |
| Kontakt | „Bestellen“ im Shop übergibt den Produktnamen per URL-Parameter, und die Nachricht ist schon ausgefüllt. Nach dem Absenden prüft der Server die Eingaben und zeigt eine Bestätigung (mit `c:out` gegen XSS geschützt). |
| Fehler | Eigene 404-Seite (`404.jsp`, eingestellt in `web.xml`). |

## Projektstruktur

```
website-cafe-jsp/
├── pom.xml                          Maven-Bauplan (Abhängigkeiten, .war-Datei)
└── src/main/
    ├── java/de/bohnenglueck/model/  Java-Klassen (JavaBeans)
    │   ├── Sortiment.java           Speisekarte, Team, Öffnungszeiten (Rest kommt aus MySQL)
    │   ├── Produkt.java, Kategorie.java, Workshop.java, Termin.java, Person.java
    │   └── Bilder.java              Pfade zu den Fotos
    └── webapp/
        ├── index.jsp, speisekarte.jsp, shop.jsp, workshops.jsp,
        │   kaffeewissen.jsp, ueber-uns.jsp, kontakt.jsp, 404.jsp
        ├── css/style.css            komplettes, kommentiertes Stylesheet
        ├── bilder/                  alle Fotos (lokal, quadratisch zugeschnitten)
        └── WEB-INF/
            ├── web.xml              Konfiguration (Startseite, UTF-8, 404-Seite)
            └── jspf/kopf.jspf, fuss.jspf   gemeinsamer Kopf und Fuß
```

## Voraussetzungen

- **Java 17** oder neuer
- **Apache Tomcat 10.1** oder neuer (wichtig: ab Tomcat 10 heißen die Pakete `jakarta.*` statt `javax.*`)
- **Maven** (in IntelliJ und Eclipse schon eingebaut)

## Starten

### Variante A: IntelliJ IDEA (Ultimate) oder Eclipse (Enterprise Java)
1. Den Ordner `website-cafe-jsp` als **Maven-Projekt** öffnen bzw. importieren.
2. Einen lokalen **Tomcat-Server** anlegen (IntelliJ: *Run → Edit Configurations → + → Tomcat Server → Local*; Eclipse: *Servers → New → Apache Tomcat v10.1*).
3. Als Deployment `bohnenglueck:war exploded` (IntelliJ) bzw. das Projekt (Eclipse) hinzufügen.
4. Starten und im Browser öffnen: **http://localhost:8080/bohnenglueck/**

### Variante B: Kommandozeile
```bash
cd website-cafe-jsp
mvn package                                   # erzeugt target/bohnenglueck.war
cp target/bohnenglueck.war /pfad/zu/tomcat/webapps/
/pfad/zu/tomcat/bin/startup.sh                # Windows: startup.bat
```
Danach **http://localhost:8080/bohnenglueck/** öffnen. Gestoppt wird Tomcat mit `shutdown.sh` bzw. `shutdown.bat`.

## Typische Änderungen

- **Neues Produkt oder neue Bohnensorte:** Eine Zeile `INSERT INTO produkt …` in MySQL (oder in `datenbank/bohnenglueck.sql` ergänzen und neu einspielen). Shop, Neuheiten und Quiz zeigen sie automatisch an.
- **Neuer Workshop oder Termin:** Im Admin-Bereich unter „Workshops & Termine“.
- **Admin-Passwort ändern:** Hash erzeugen mit `java -cp webapps/bohnenglueck/WEB-INF/classes de.bohnenglueck.util.Passwort NEUESPASSWORT` und in MySQL `UPDATE admin SET passwort_hash='…' WHERE benutzername='admin';`
- **Neues Gericht:** In `getSpeisekarte()` ergänzen.
- **Farben ändern:** Die Variablen ganz oben in `css/style.css` anpassen.
- **Menüpunkt ergänzen:** Nur in `WEB-INF/jspf/kopf.jspf`, dann gilt er für alle Seiten.

## Produktbilder
Alle Bilder sind **echte Fotos** und liegen lokal im Ordner `src/main/webapp/bilder/` (sie stecken also in der WAR-Datei, es wird nichts aus dem Internet geladen).
Die Fotos stammen von Unsplash (kostenlos nutzbar) und sind einheitlich zugeschnitten: Produkte quadratisch 800 × 800 px.
Den gleichen warmen Look bekommen alle Fotos über einen CSS-Filter (`img { filter: ... }` in `css/style.css`).

- Das Foto eines Produkts heißt wie sein **Motiv** in `Sortiment.java`, z. B. `"hoodie"` → `bilder/hoodie.jpg`.
- Das eigene Tag `WEB-INF/tags/produktbild.tag` gibt das Foto aus und legt per CSS ein **Etikett** darauf:
  - Bohnen (`tuete`): Etikett auf der Kaffeetüte mit Sortenname, Herkunft und Röstgrad. Eine neue Sorte bekommt automatisch ihr eigenes Etikett.
  - Abo und Gutschein: Etikett bzw. Gutscheinkarte mit dem Text aus `mitBildText(...)`.
  - Jutebeutel, Tasse, Thermoflasche, Hoodie: Bohnenglück-Logo als Druck bzw. Stickerei.
- Die Positionen der Etiketten stehen in `css/style.css`, Abschnitt 16b. Die Schrift nutzt die Einheit `cqw`, damit sie mit dem Foto mitwächst.
- Neues Produkt mit eigenem Foto: JPG (quadratisch) in `bilder/` legen und den Dateinamen ohne `.jpg` als Motiv eintragen.
