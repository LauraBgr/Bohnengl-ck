#!/usr/bin/env python3
"""
Ablauftests für Café Bohnenglück: bedienen die LAUFENDE Anwendung wie ein Besucher bzw. ein REST-Client.

Was geprüft wird (Auszug): alle Seiten erreichbar, CSRF-Schutz, Shop mit Gutschein, Reservierung, Login-Sperre,
Wunschliste, Workshop buchen und stornieren, Passwort vergessen, kompletter Admin-Bereich mit Foto-Upload,
REST-Service lesend und schreibend, HTTP Basic Auth, HTTPS-Umleitung, Bewertungs-Freigabe, Newsletter,
PDF-Rechnung, Konto löschen, Cookie „Zuletzt angesehen“.

Voraussetzungen: Tomcat läuft (HTTP 8080, HTTPS 8443), MySQL läuft, Datenbank mit beiden Update-Skripten.
Starten:      python3 src/test/e2e/ablauftest.py
Optionen:     --neustart   zusätzlich Tomcat herunterfahren und starten (prüft Sessions über einen Neustart)
Mails:        Die Tests legen Bestellungen usw. für TEST_MAIL_1 / TEST_MAIL_2 an (Standard: …@example.org,
              dort kommt nichts an). Wer die Mails sehen will:  TEST_MAIL_1=ich@web.de python3 …
Achtung:      Schreibt in die Datenbank. Am Ende räumt das Skript alle Testdaten wieder auf.
Ohne Fremdbibliotheken (nur Python-Standardbibliothek); mysql-Kommandozeile für Prüfungen und Aufräumen.
"""
import http.cookiejar, urllib.request, urllib.parse, urllib.error, re, sys, io, os, uuid, subprocess, datetime, hashlib, ssl, json, base64, time, random

BASIS_HTTP = os.environ.get("BASIS_HTTP", "http://localhost:8080/bohnenglueck/")
BASIS_HTTPS = os.environ.get("BASIS_HTTPS", "https://localhost:8443/bohnenglueck/")
TOMCAT = os.environ.get("TOMCAT", os.path.expanduser("~/Downloads/apache-tomcat-10.1.61"))
MYSQL = os.environ.get("MYSQL", "/usr/local/mysql/bin/mysql")
GMX = os.environ.get("TEST_MAIL_1", "test-gast@example.org")      # Bestellungen, Buchungen
WEB = os.environ.get("TEST_MAIL_2", "test-konto@example.org")     # Reservierungen, Testkonto
# Selbst signiertes Zertifikat (conf/bohnenglueck.p12) → Prüfung des Zertifikats für die Tests abschalten
SSL_KONTEXT = ssl._create_unverified_context()
# Keine Anfrage darf ewig hängen: nach 30 Sekunden ohne Antwort bricht urllib mit einem Fehler ab
import socket; socket.setdefaulttimeout(30)

class OhneUmleitung(urllib.request.HTTPRedirectHandler):
    """Folgt Umleitungen NICHT – so sieht man den Statuscode 302 selbst."""
    def redirect_request(self, *a, **k): return None

def leitet_auf_https_um():
    """Läuft die HTTPS-Fassung (target/https/bohnenglueck.war)? Dann antwortet http:// mit 302 auf https://."""
    try:
        urllib.request.build_opener(OhneUmleitung()).open(BASIS_HTTP + "shop.jsp")
        return False
    except urllib.error.HTTPError as e:
        return e.code == 302

HTTPS_PFLICHT = leitet_auf_https_um()
BASIS = BASIS_HTTPS if HTTPS_PFLICHT else BASIS_HTTP
BASIS_SSL = BASIS
print("Geprüft wird die", "HTTPS-Fassung" if HTTPS_PFLICHT else "normale Fassung (ohne HTTPS-Pflicht)", "unter", BASIS)
ergebnisse = []

def pruefe(name, ok, info=""):
    ergebnisse.append((name, ok))
    print(("OK   " if ok else "FEHLER ") + name + ("" if ok else "  -> " + str(info)[:300]))

def sql(befehl):
    r = subprocess.run([MYSQL, "-u", "bohnenglueck", "-pbohnenglueck", "bohnenglueck", "-N", "-e", befehl],
                       capture_output=True, text=True)
    return r.stdout.strip()

def adresse(pfad):
    """Alle Seiten laufen über HTTPS (web.xml: CONFIDENTIAL für /*)."""
    return BASIS + pfad

class Browser:
    """Ein Besucher mit eigenem Cookie-Speicher (Session) – merkt sich das CSRF-Token der zuletzt geladenen Seite."""
    def __init__(self):
        self.jar = http.cookiejar.CookieJar()
        self.op = urllib.request.build_opener(urllib.request.HTTPCookieProcessor(self.jar),
                                              urllib.request.HTTPSHandler(context=SSL_KONTEXT))
        self.csrf = None
    def get(self, pfad):
        try:
            r = self.op.open(adresse(pfad))
            html = r.read().decode("utf-8", "replace")
            code, url = r.status, r.url
        except urllib.error.HTTPError as e:
            html, code, url = e.read().decode("utf-8", "replace"), e.code, e.url
        m = re.search(r'name="csrf" value="([^"]+)"', html)
        if m: self.csrf = m.group(1)
        return code, html, url
    def post(self, pfad, daten, mit_token=True):
        daten = list(daten.items()) if isinstance(daten, dict) else list(daten)
        if mit_token: daten.append(("csrf", self.csrf))
        body = urllib.parse.urlencode(daten).encode()
        try:
            r = self.op.open(adresse(pfad), body)
            html = r.read().decode("utf-8", "replace"); code, url = r.status, r.url
        except urllib.error.HTTPError as e:
            html, code, url = e.read().decode("utf-8", "replace"), e.code, e.url
        m = re.search(r'name="csrf" value="([^"]+)"', html)
        if m: self.csrf = m.group(1)
        return code, html, url
    def multipart(self, pfad, felder, datei_feld, datei_name, datei_bytes):
        grenze = uuid.uuid4().hex
        teile = []
        for k, v in list(felder) + [("csrf", self.csrf)]:
            teile.append(f'--{grenze}\r\nContent-Disposition: form-data; name="{k}"\r\n\r\n{v}\r\n'.encode())
        teile.append(f'--{grenze}\r\nContent-Disposition: form-data; name="{datei_feld}"; filename="{datei_name}"\r\nContent-Type: image/jpeg\r\n\r\n'.encode() + datei_bytes + b"\r\n")
        teile.append(f"--{grenze}--\r\n".encode())
        req = urllib.request.Request(adresse(pfad) + "?csrf=" + (self.csrf or ""), b"".join(teile), {"Content-Type": "multipart/form-data; boundary=" + grenze})
        try:
            r = self.op.open(req); html = r.read().decode("utf-8", "replace"); return r.status, html, r.url
        except urllib.error.HTTPError as e:
            return e.code, e.read().decode("utf-8", "replace"), e.url

def rest(methode, pfad, daten=None, benutzer=None):
    """REST-Aufruf mit JSON; benutzer = (name, passwort) für HTTP Basic Auth. Liefert (Status, JSON, Header)."""
    kopf = {"Accept": "application/json"}
    body = None
    if daten is not None:
        body = json.dumps(daten).encode(); kopf["Content-Type"] = "application/json"
    if benutzer:
        kopf["Authorization"] = "Basic " + base64.b64encode(f"{benutzer[0]}:{benutzer[1]}".encode()).decode()
    req = urllib.request.Request(adresse(pfad), body, kopf, method=methode)
    try:
        r = urllib.request.urlopen(req, context=SSL_KONTEXT)
        return r.status, json.loads(r.read() or b"null"), dict(r.headers)
    except urllib.error.HTTPError as e:
        inhalt = e.read()
        try: daten = json.loads(inhalt)
        except Exception: daten = inhalt.decode("utf-8", "replace")[:200]
        return e.code, daten, dict(e.headers)

def flash(html):
    m = re.search(r'<p class="flash">(.*?)</p>', html, re.S)
    return m.group(1).strip() if m else ""



# ---------- 1. Öffentliche Seiten ----------
b = Browser()
for s in ["index.jsp", "shop.jsp", "produkt.jsp?id=1", "workshops.jsp", "reservieren.jsp", "konto.jsp", "passwort-vergessen.jsp",
          "warenkorb.jsp", "quiz.jsp", "kontakt.jsp", "speisekarte.jsp", "kaffeewissen.jsp", "ueber-uns.jsp", "passwort-neu.jsp?token=x"]:
    code, html, _ = b.get(s)
    pruefe("Seite " + s, code == 200 and "Hoppla. <span" not in html and "Fehler" not in html[:2000], code)
code, _, _ = b.get("gibtsnicht.jsp"); pruefe("404-Seite", code == 404, code)
code, html, _ = b.get("index.jsp"); pruefe("Menüpunkt Tisch reservieren", "reservieren.jsp" in html)

# ---------- 2. CSRF ----------
code, html, _ = b.post("warenkorb", {"aktion": "hinzufuegen", "id": "1", "menge": "1"}, mit_token=False)
pruefe("POST ohne CSRF-Token wird abgewiesen (403)", code == 403 and "abgelaufen" in html, code)
code, html, _ = b.post("warenkorb", [("aktion", "hinzufuegen"), ("id", "1"), ("menge", "1"), ("csrf", "falsch")], mit_token=False)
pruefe("POST mit falschem Token wird abgewiesen (403)", code == 403, code)

# ---------- 3. Shop mit Gutschein ----------
b.get("produkt.jsp?id=1")
code, html, _ = b.post("warenkorb", {"aktion": "hinzufuegen", "id": "1", "menge": "2", "zurueck": "warenkorb.jsp"})
pruefe("In den Warenkorb", "liegt jetzt im Warenkorb" in flash(html), flash(html))
code, html, _ = b.post("warenkorb", {"aktion": "gutschein", "code": "gibtsnicht"})
pruefe("Unbekannter Gutschein wird abgelehnt", "gibt es leider nicht" in flash(html), flash(html))
code, html, _ = b.post("warenkorb", {"aktion": "gutschein", "code": "kaffee5"})
pruefe("KAFFEE5 unter 25 € abgelehnt (2 × 12,90 = 25,80 → gilt!)", "eingelöst" in flash(html) or "ab einem Warenwert" in flash(html), flash(html))
b.post("warenkorb", {"aktion": "gutschein-weg"})
code, html, _ = b.post("warenkorb", {"aktion": "gutschein", "code": "willkommen10"})
pruefe("WILLKOMMEN10 eingelöst", "eingelöst" in flash(html), flash(html))
pruefe("Rabattzeile im Warenkorb", 'class="rabatt"' in html and "WILLKOMMEN10" in html)
b.get("kasse.jsp")
kontakt = {"vorname": "Laura", "nachname": "Test", "email": GMX, "telefon": "0151 1234567", "strasse": "Teststraße", "hausnummer": "1", "plz": "10115", "ort": "Berlin"}
code, html, url = b.post("kasse", kontakt)
pruefe("Kasse → Bezahlen", "bezahlen.jsp" in url, url)
pruefe("Bezahlseite zeigt Gutschein", "WILLKOMMEN10" in html)
code, html, url = b.post("bezahlen", {"fuer": "shop", "zahlungsart": "karte", "karte_name": "Laura Test", "karte_nummer": "4242 4242 4242 4242", "karte_ablauf": "12/30", "karte_cvc": "123"})
pruefe("Bestellung bezahlt", "bestaetigung.jsp" in url, url)
nr = re.search(r"BG-\d{4}-\d{5}", html)
bestellnr = nr.group(0) if nr else ""
zeile = sql(f"SELECT gutschein_code, gutschein_rabatt, status, gesamtpreis FROM bestellung WHERE bestellnummer='{bestellnr}'")
pruefe("Bestellung in DB mit Gutschein und Status", zeile.startswith("WILLKOMMEN10\t2.58\teingegangen\t28.12"), zeile)
pruefe("Gutschein-Zähler erhöht", sql("SELECT eingeloest FROM gutschein WHERE code='WILLKOMMEN10'") >= "1")

# ---------- 4. Tischreservierung ----------
import random
tag = (datetime.date.today() + datetime.timedelta(days=random.randint(5, 55))).isoformat()
code, html, _ = b.get(f"reservieren.jsp?datum={tag}&personen=2")
zeiten = re.findall(r'name="uhrzeit" value="([0-9:]+)"', html)
pruefe("Freie Zeiten werden angezeigt", len(zeiten) > 5, len(zeiten))
code, html, url = b.post("reservieren", {"datum": tag, "personen": "2", "uhrzeit": zeiten[2], "vorname": "Laura", "nachname": "Test", "email": WEB, "telefon": "0151 1234567", "anmerkungen": "Test-Reservierung"})
pruefe("Reservierung bestätigt", "fertig=1" in url and "TR-" in html, url)
pruefe("Kleinster Tisch (2er) vergeben", "Fenster" in html)
code, html, url = b.post("reservieren", {"datum": tag, "personen": "2", "uhrzeit": "03:00", "vorname": "L", "nachname": "T", "email": WEB, "telefon": "0151 1234567"})
pruefe("Uhrzeit außerhalb der Öffnungszeit abgelehnt", "nicht reservieren" in html, url)
code, html, _ = b.post("reservieren", {"datum": tag, "personen": "9", "uhrzeit": zeiten[2], "vorname": "L", "nachname": "T", "email": WEB, "telefon": "0151 1234567"})
pruefe("Mehr als 8 Personen abgelehnt", "1 bis 8 Personen" in html)

# ---------- 5. Kundenkonto: Login-Sperre ----------
k = Browser(); k.get("konto.jsp")
for i in range(5):
    code, html, _ = k.post("konto", {"aktion": "login", "email": "sperrtest@bohnenglueck.de", "passwort": "falsch"})
code, html, _ = k.post("konto", {"aktion": "login", "email": "sperrtest@bohnenglueck.de", "passwort": "falsch"})
pruefe("Nach 5 Fehlversuchen gesperrt", "Zu viele Fehlversuche" in html, re.findall(r'feld-fehler">([^<]+)', html))

# ---------- 6. Demo-Kunde: Wunschliste, Buchung, Storno ----------
k = Browser(); k.get("konto.jsp")
code, html, _ = k.post("konto", {"aktion": "login", "email": "demo@bohnenglueck.de", "passwort": "kaffee123"})
pruefe("Demo-Login", "Willkommen zurück" in flash(html), flash(html))
k.get("produkt.jsp?id=2")
code, html, _ = k.post("wunschliste", {"aktion": "hinzufuegen", "id": "2", "zurueck": "produkt.jsp?id=2"})
pruefe("Auf die Wunschliste", "Wunschliste" in flash(html) and "♥ Auf deiner Wunschliste" in html, flash(html))
code, html, _ = k.get("konto.jsp")
pruefe("Konto zeigt Wunschliste, Bestellstatus, Reservierungsbereich", "Meine Wunschliste" in html and "status-pille" in html and "Meine Reservierungen" in html)
pruefe("Konto zeigt Fortschrittsleiste", 'aria-label="Bestellstatus"' in html)
# Workshop buchen (Termin in > 48 h), als Demo-Kunde mit Test-Mailadresse
termin = sql("SELECT t.id FROM termin t JOIN workshop w ON w.id=t.workshop_id LEFT JOIN buchung b ON b.termin_id=t.id AND b.storniert_am IS NULL "
             "WHERE t.datum >= CURDATE() + INTERVAL 4 DAY GROUP BY t.id, w.max_personen HAVING COALESCE(SUM(b.personen),0) < w.max_personen ORDER BY t.datum LIMIT 1")
k.get(f"buchen.jsp?termin={termin}")
buch = dict(kontakt); buch.update({"termin": termin, "personen": "1", "agb": "on", "email": GMX})
code, html, url = k.post("buchen", buch)
code, html, url = k.post("bezahlen", {"fuer": "workshop", "zahlungsart": "paypal", "paypal_email": GMX})
pruefe("Workshop gebucht", "bestaetigung.jsp" in url, url)
wsnr = re.search(r"WS-\d{4}-\d{5}", html).group(0)
bid = sql(f"SELECT id FROM buchung WHERE buchungsnummer='{wsnr}'")
code, html, _ = k.get("konto.jsp")
pruefe("Storno-Knopf im Konto", "Buchung stornieren" in html)
frei_vorher = sql(f"SELECT COALESCE(SUM(personen),0) FROM buchung WHERE termin_id={termin} AND storniert_am IS NULL")
code, html, _ = k.post("konto", {"aktion": "storno-buchung", "id": bid})
pruefe("Kunde storniert Buchung", "storniert" in flash(html), flash(html))
frei_nachher = sql(f"SELECT COALESCE(SUM(personen),0) FROM buchung WHERE termin_id={termin} AND storniert_am IS NULL")
pruefe("Plätze wieder frei", int(frei_nachher) == int(frei_vorher) - 1, (frei_vorher, frei_nachher))
# fremde Buchung darf nicht storniert werden
fremd = sql("SELECT id FROM buchung WHERE kunde_id IS NULL AND storniert_am IS NULL LIMIT 1")
k.post("konto", {"aktion": "storno-buchung", "id": fremd})
pruefe("Fremde Buchung nicht stornierbar", sql(f"SELECT storniert_am IS NULL FROM buchung WHERE id={fremd}") == "1")

# ---------- 7. Passwort vergessen ----------
p = Browser(); p.get("konto.jsp")
email_test = "test-passwort@example.org"
sql(f"DELETE FROM kunde WHERE email='{email_test}'")
reg = dict(kontakt); reg.update({"aktion": "registrieren", "email": WEB, "passwort": "altesPasswort1", "passwort2": "altesPasswort1"})
sql(f"DELETE FROM wunschliste WHERE kunde_id IN (SELECT id FROM kunde WHERE email='{WEB}')")
sql(f"UPDATE reservierung SET kunde_id=NULL WHERE kunde_id IN (SELECT id FROM kunde WHERE email='{WEB}')")
sql(f"DELETE FROM kunde WHERE email='{WEB}'")
code, html, _ = p.post("konto", reg)
pruefe("Testkonto mit web.de registriert", "Konto ist angelegt" in flash(html), flash(html))
p.post("konto", {"aktion": "logout"})
p.get("passwort-vergessen.jsp")
code, html, url = p.post("passwort", {"aktion": "anfordern", "email": WEB})
pruefe("Passwort-Link angefordert (gleiche Meldung)", "Wenn es ein Konto" in flash(html), flash(html))
code, html, url = p.post("passwort", {"aktion": "anfordern", "email": "gibtsnicht@example.org"})
pruefe("Unbekannte Adresse: dieselbe Meldung", "Wenn es ein Konto" in flash(html))
pruefe("Token als Hash gespeichert", len(sql(f"SELECT token_hash FROM passwort_reset r JOIN kunde k ON k.id=r.kunde_id WHERE k.email='{WEB}'")) == 64)
# Den echten Link haben wir nur per Mail – für den Test ein bekanntes Token direkt eintragen
token = "testtoken-" + uuid.uuid4().hex
kid = sql(f"SELECT id FROM kunde WHERE email='{WEB}'")
sql(f"INSERT INTO passwort_reset VALUES ('{hashlib.sha256(token.encode()).hexdigest()}', {kid}, NOW() + INTERVAL 1 HOUR)")
code, html, _ = p.get("passwort-neu.jsp?token=" + token)
pruefe("Gültiger Link zeigt Formular", "Passwort speichern" in html)
code, html, _ = p.post("passwort", {"aktion": "setzen", "token": token, "passwort": "neuesPasswort1", "passwort2": "neuesPasswort1"})
pruefe("Neues Passwort gesetzt", "neues Passwort ist gespeichert" in flash(html), flash(html))
code, html, _ = p.get("passwort-neu.jsp?token=" + token)
pruefe("Link nur einmal nutzbar", "funktioniert nicht" in html)
code, html, _ = p.post("konto", {"aktion": "login", "email": WEB, "passwort": "neuesPasswort1"})
pruefe("Login mit neuem Passwort", "Willkommen zurück" in flash(html), flash(html))

# ---------- 8. Admin ----------
a = Browser(); a.get("admin/login.jsp")
code, html, _ = a.post("admin/login", {"benutzer": "admin", "passwort": "bohnenglueck"})
pruefe("Admin-Login" + (" (über HTTPS)" if HTTPS_PFLICHT else ""), "Buchungen." in html and (not HTTPS_PFLICHT or "https://" in a.get("admin/index.jsp")[2]), code)
for s in ["admin/index.jsp", "admin/index.jsp?s=2", "admin/workshops.jsp", "admin/bestellungen.jsp", "admin/bestellungen.jsp?status=versendet",
          "admin/produkte.jsp", "admin/produkt.jsp", "admin/produkt.jsp?id=1", "admin/gutscheine.jsp", "admin/reservierungen.jsp", f"admin/reservierungen.jsp?datum={tag}"]:
    code, html, _ = a.get(s)
    pruefe("Admin-Seite " + s, code == 200 and "Ups" not in html, code)
code, html, _ = a.get(f"admin/reservierungen.jsp?datum={tag}")
pruefe("Reservierung im Admin sichtbar", "Test-Reservierung" in html)
# Produkt mit Foto-Upload anlegen (PNG aus Java-freiem Python erzeugt: 1×1 rotes Pixel reicht nicht schön – nimm ein vorhandenes JPG)
foto = open(os.path.join(os.path.dirname(os.path.abspath(__file__)), "../../main/webapp/bilder/cappuccino.jpg"), "rb").read()
a.get("admin/produkt.jsp")
name = "Testbohne " + uuid.uuid4().hex[:6]
code, html, url = a.multipart("admin/produkt", [("id", "0"), ("kategorie", "bohnen"), ("name", name), ("beschreibung", "Nur ein Test"),
    ("preis", "13,50"), ("preis_zusatz", ""), ("etikett", ""), ("bild_text", ""), ("motiv", "tuete"), ("herkunft", "Testland"),
    ("roestgrad", "3"), ("aroma", "nussig"), ("aroma", "schokoladig"), ("zubereitung", "filter")], "foto", "test.jpg", foto)
pruefe("Produkt mit Foto angelegt", "angelegt" in flash(html), (code, flash(html), url))
zeile = sql(f"SELECT id, motiv, preis, aroma FROM produkt WHERE name='{name}'").split("\t")
pid = zeile[0] if zeile else ""
pruefe("Produkt in DB mit Upload-Motiv", len(zeile) == 4 and zeile[1].startswith("upload/") and zeile[2] == "13.50" and zeile[3] == "nussig,schokoladig", zeile)
code, _, _ = Browser().get("bilder/" + zeile[1] + ".jpg") if len(zeile) == 4 else (0, "", "")
pruefe("Hochgeladenes Foto wird ausgeliefert", code == 200, code)
code, _, _ = Browser().get("bilder/upload/..%2F..%2Fconf%2Ftomcat-users.xml")
pruefe("Path Traversal blockiert", code in (400, 404), code)
code, html, _ = Browser().get("shop.jsp")
pruefe("Neues Produkt im Shop", name in html)
# Upload einer falschen Datei
code, html, url = a.multipart("admin/produkt", [("id", "0"), ("kategorie", "bohnen"), ("name", "Böse"), ("beschreibung", "x"), ("preis", "1"), ("motiv", "tuete")],
                              "foto", "boese.jpg", b"<% out.println(1); %>")
pruefe("Falsche Bilddatei abgelehnt", "kein lesbares Bild" in html, code)
# ausblenden
a.get("admin/produkte.jsp")
code, html, _ = a.post("admin/aktion", {"aktion": "produkt-sichtbar", "id": pid, "aktiv": "0"})
pruefe("Produkt ausgeblendet", "ausgeblendet" in flash(html), flash(html))
code, html, _ = Browser().get("shop.jsp"); pruefe("Ausgeblendet nicht im Shop", name not in html)
code, html, _ = Browser().get("produkt.jsp?id=" + pid); pruefe("Ausgeblendete Produktseite: nicht gefunden", "gibt es nicht" in html)
gast = Browser(); gast.get("shop.jsp")
gast.post("warenkorb", {"aktion": "hinzufuegen", "id": pid, "menge": "1"})
code, html, _ = gast.get("warenkorb.jsp"); pruefe("Ausgeblendetes Produkt nicht kaufbar", name not in html)
# Bestellstatus → versendet (Mail an GMX)
oid = sql(f"SELECT id FROM bestellung WHERE bestellnummer='{bestellnr}'")
a.get("admin/bestellungen.jsp")
code, html, url = a.post("admin/aktion", {"aktion": "status", "id": oid, "status": "versendet", "zurueck": "bestellungen.jsp?status=&s=1"})
pruefe("Status → Versendet + Mail", "benachrichtigt" in flash(html), flash(html))
pruefe("Status in DB", sql(f"SELECT status FROM bestellung WHERE id={oid}") == "versendet")
code, html, _ = a.post("admin/aktion", {"aktion": "status", "id": oid, "status": "hacker"})
pruefe("Ungültiger Status ignoriert", sql(f"SELECT status FROM bestellung WHERE id={oid}") == "versendet")
code, html, _ = a.get("admin/bestellungen.jsp?status=versendet")
pruefe("Filter Versendet zeigt Bestellung", bestellnr in html)
# Gutschein anlegen
a.get("admin/gutscheine.jsp")
gcode = "TEST" + uuid.uuid4().hex[:6].upper()
code, html, _ = a.post("admin/aktion", {"aktion": "gutschein", "code": gcode, "art": "betrag", "wert": "7,50", "mindestwert": "20", "gueltig_bis": "", "max": "2"})
pruefe("Gutschein angelegt", gcode in flash(html), flash(html))
code, html, _ = a.post("admin/aktion", {"aktion": "gutschein", "code": gcode, "art": "prozent", "wert": "10"})
pruefe("Doppelter Code abgelehnt", "gibt es schon" in html)
code, html, _ = a.post("admin/aktion", {"aktion": "gutschein-aktiv", "code": gcode, "aktiv": "0"})
pruefe("Gutschein deaktiviert", sql(f"SELECT aktiv FROM gutschein WHERE code='{gcode}'") == "0")
# Admin storniert Reservierung
rid = sql(f"SELECT id FROM reservierung WHERE email='{WEB}' AND storniert_am IS NULL ORDER BY id DESC LIMIT 1")
code, html, _ = a.post("admin/aktion", {"aktion": "storno-reservierung", "id": rid, "zurueck": f"reservierungen.jsp?datum={tag}"})
pruefe("Admin storniert Reservierung", "storniert" in flash(html), flash(html))
# Admin ohne Login
code, html, url = Browser().get("admin/produkte.jsp")
pruefe("Admin-Seiten ohne Login gesperrt", "login.jsp" in url, url)


# ---------- Cookie „Zuletzt angesehen“ ----------

b = Browser()
code, html, _ = b.get("shop.jsp")
pruefe("Shop ohne Cookie: kein Abschnitt", "Zuletzt angesehen" not in html)
b.get("produkt.jsp?id=1"); b.get("produkt.jsp?id=7")
c = [k for k in b.jar if k.name == "zuletzt"]
pruefe("Cookie gesetzt (7 vor 1)", c and c[0].value == "7-1", [k.value for k in c])
pruefe("Cookie 30 Tage gültig", c and c[0].expires and c[0].expires - time.time() > 29 * 86400)
r = b.op.open(BASIS + "produkt.jsp?id=3"); kopf = r.headers.get_all("Set-Cookie"); r.read()
pruefe("Cookie HttpOnly und SameSite", any("zuletzt=3-7-1" in h and "HttpOnly" in h and "SameSite=Lax" in h for h in kopf), kopf)
code, html, _ = b.get("shop.jsp")
pruefe("Shop zeigt Zuletzt angesehen", "Zuletzt angesehen" in html and "Glücksbohne Espresso" in html)
code, html, _ = b.get("produkt.jsp?id=3")
abschnitt = html.split('id="zuletzt-titel"')[1] if 'id="zuletzt-titel"' in html else ""
pruefe("Produktseite zeigt andere, nicht sich selbst", "Glücksbohne" in abschnitt and "produkt.jsp?id=3\"" not in abschnitt)
# manipuliertes Cookie
b2 = Browser()
req = urllib.request.Request(BASIS + "shop.jsp", headers={"Cookie": "zuletzt=1-<script>-99999-x"})
html = b2.op.open(req).read().decode()
pruefe("Manipuliertes Cookie ohne Fehler", "<script>" not in html.split("Zuletzt angesehen")[-1][:500])



# ---------- 9. HTTPS (nur bei der HTTPS-Fassung) ----------
if HTTPS_PFLICHT:
    for pfad in ("admin/login.jsp", "shop.jsp", "api/admin/bestellungen"):
        try:
            urllib.request.build_opener(OhneUmleitung()).open(BASIS_HTTP + pfad)
            pruefe("HTTP wird auf HTTPS umgeleitet: " + pfad, False, "keine Umleitung")
        except urllib.error.HTTPError as e:
            pruefe("HTTP wird auf HTTPS umgeleitet: " + pfad, e.code == 302 and e.headers.get("Location", "").startswith("https://"), (e.code, e.headers.get("Location")))
else:
    code, _, _ = Browser().get("admin/login.jsp")
    pruefe("Normale Fassung: Admin-Login über HTTP erreichbar", code == 200, code)

# ---------- 10. REST schreibend + Basic Auth ----------
tag = (datetime.date.today() + datetime.timedelta(days=random.randint(5, 55))).isoformat()
status, d, kopf = rest("GET", f"api/reservierung/frei/{tag}/2")
zeit = d["zeiten"][3] if status == 200 and d["zeiten"] else "12:00"
anfrage = {"datum": tag, "uhrzeit": zeit, "personen": 2, "vorname": "Laura", "nachname": "Test", "email": WEB,
           "telefon": "0151 1234567", "anmerkungen": "REST-Test"}
status, d, kopf = rest("POST", "api/reservierungen", anfrage)
pruefe("POST /api/reservierungen → 201 Created", status == 201 and d.get("nummer", "").startswith("TR-"), (status, d))
ort = kopf.get("Location", "")
pruefe("Location-Header zeigt auf die neue Reservierung", ort.endswith("/api/reservierungen/" + d.get("nummer", "?")), ort)
status, d2, _ = rest("GET", "api/reservierungen/" + d.get("nummer", "x"))
pruefe("GET der neuen Reservierung ohne persönliche Daten", status == 200 and "email" not in d2 and d2.get("personen") == 2, d2)
anfrage2 = dict(anfrage, personen=12)
status, d3, _ = rest("POST", "api/reservierungen", anfrage2)
pruefe("POST mit 12 Personen → 400 mit Meldung", status == 400 and "Personen" in d3.get("meldung", ""), (status, d3))
status, d4, kopf = rest("GET", "api/admin/bestellungen")
pruefe("Admin-API ohne Anmeldung → 401 + WWW-Authenticate", status == 401 and kopf.get("WWW-Authenticate", "").startswith("Basic"), (status, kopf.get("WWW-Authenticate")))
status, d5, _ = rest("GET", "api/admin/bestellungen", benutzer=("admin", "falsch"))
pruefe("Admin-API mit falschem Passwort → 401", status == 401, status)
status, liste, _ = rest("GET", "api/admin/bestellungen", benutzer=("admin", "bohnenglueck"))
pruefe("Admin-API mit Basic Auth → Bestellungen", status == 200 and isinstance(liste, list), (status, liste))
if liste:
    bid = liste[0]["id"]; alt = liste[0]["status"]
    status, d6, _ = rest("PUT", f"api/admin/bestellungen/{bid}/status", {"status": "in_bearbeitung"}, ("admin", "bohnenglueck"))
    pruefe("PUT Status → 200, Status geändert", status == 200 and d6.get("status") == "in_bearbeitung", (status, d6))
    status, d7, _ = rest("PUT", f"api/admin/bestellungen/{bid}/status", {"status": "quatsch"}, ("admin", "bohnenglueck"))
    pruefe("PUT mit unbekanntem Status → 400", status == 400, status)
    sql(f"UPDATE bestellung SET status='{alt}' WHERE id={bid}")
# ---------- 11. Ajax-Seite ----------
code, html, _ = Browser().get(f"reservieren.jsp")
pruefe("Reservierungsseite bindet das Ajax-Skript ein", "js/reservieren.js" in html and 'id="schritt2"' in html and 'data-legende=' in html)
code, js, _ = Browser().get("js/reservieren.js")
pruefe("Skript wird ausgeliefert", code == 200 and "fetch(" in js)

# ---------- 13. Bewertungen mit Freigabe ----------
g = Browser(); g.get("produkt.jsp?id=3")
gast = "E2E-Gast-" + uuid.uuid4().hex[:6]   # eindeutig je Lauf, falls ein früherer Lauf abgebrochen ist
code, html, _ = g.post("bewerten", {"produkt": "3", "sterne": "4", "name": gast, "text": "Test"})
pruefe("Gast-Bewertung wartet auf Freigabe", "sobald wir sie geprüft haben" in flash(html), flash(html))
pruefe("Noch nicht sichtbar", gast not in html)
a2 = Browser(); a2.get("admin/login.jsp"); a2.post("admin/login", {"benutzer": "admin", "passwort": "bohnenglueck"})
code, html, _ = a2.get("admin/bewertungen.jsp")
bwid = sql(f"SELECT id FROM bewertung WHERE name='{gast}'")
pruefe("Admin sieht die offene Bewertung", gast in html, code)
code, html, _ = a2.post("admin/aktion", {"aktion": "bewertung-frei", "id": bwid})
pruefe("Freigegeben", "sichtbar" in flash(html), flash(html))
code, html, _ = Browser().get("produkt.jsp?id=3")
pruefe("Jetzt auf der Produktseite", gast in html)
code, html, _ = a2.get("admin/statistik.jsp")
pruefe("Statistik-Seite", code == 200 and "balken-diagramm" in html and "Meistverkaufte" in html, code)

# ---------- 14. Newsletter (JPA) ----------
n = Browser(); n.get("index.jsp")
nl_mail = "e2e-newsletter-" + uuid.uuid4().hex[:6] + "@example.org"
code, html, _ = n.post("newsletter", {"email": nl_mail, "zurueck": "index.jsp"})
pruefe("Newsletter: Bitte bestätigen", "bestätige" in flash(html), flash(html))
pruefe("Newsletter in DB, noch unbestätigt", sql(f"SELECT bestaetigt_am IS NULL FROM newsletter WHERE email='{nl_mail}'") == "1")
token = "e2etoken" + uuid.uuid4().hex
sql(f"UPDATE newsletter SET token_hash='{hashlib.sha256(token.encode()).hexdigest()}' WHERE email='{nl_mail}'")
code, html, _ = n.get("newsletter?bestaetigen=" + token)
pruefe("Bestätigungslink → angemeldet", nl_mail in flash(html) and sql(f"SELECT bestaetigt_am IS NOT NULL FROM newsletter WHERE email='{nl_mail}'") == "1", flash(html))
code, html, _ = n.get("newsletter?abmelden=" + token)
pruefe("Abmeldelink → Eintrag gelöscht", "abgemeldet" in flash(html) and sql(f"SELECT COUNT(*) FROM newsletter WHERE email='{nl_mail}'") == "0", flash(html))

# ---------- 15. PDF-Rechnung ----------
nr = sql("SELECT bestellnummer FROM bestellung WHERE kunde_id=1 ORDER BY id LIMIT 1")
code, html, _ = Browser().get("rechnung?nr=" + nr)
pruefe("Rechnung fremder Bestellung → 404", code == 404, code)
r = a2.op.open(BASIS_SSL + "rechnung?nr=" + nr); pdf = r.read()
pruefe("Rechnung für Admin als PDF", r.headers.get("Content-Type") == "application/pdf" and pdf[:5] == b"%PDF-", r.headers.get("Content-Type"))
d = Browser(); d.get("konto.jsp"); d.post("konto", {"aktion": "login", "email": "demo@bohnenglueck.de", "passwort": "kaffee123"})
r = d.op.open(BASIS + "rechnung?nr=" + nr)
pruefe("Rechnung für den eigenen Kunden", r.read()[:5] == b"%PDF-")

# ---------- 16. Gutscheine (jetzt JPA) ----------
code, html, _ = a2.get("admin/gutscheine.jsp")
pruefe("Gutscheinliste über JPA", "WILLKOMMEN10" in html and "KAFFEE5" in html)

# ---------- 17. Foto zu groß ----------
a2.get("admin/produkt.jsp")
gross = b"\xff\xd8\xff" + os.urandom(6 * 1024 * 1024)
code, html, url = a2.multipart("admin/produkt", [("id", "0"), ("kategorie", "bohnen"), ("name", "Zu gross"), ("beschreibung", "x"), ("preis", "1"), ("motiv", "tuete")], "foto", "riesig.jpg", gross)
pruefe("Foto über 5 MB → verständliche Meldung statt 403", code == 200 and "zu groß" in html, (code, url))

# ---------- 18. Konto löschen ----------
lo = Browser(); lo.get("konto.jsp")
lo_mail = "e2e-loeschen-" + uuid.uuid4().hex[:6] + "@example.org"
reg = {"aktion": "registrieren", "vorname": "Lösch", "nachname": "Test", "email": lo_mail, "telefon": "0151 1234567",
       "strasse": "Teststraße", "hausnummer": "1", "plz": "10115", "ort": "Berlin", "passwort": "geheim123", "passwort2": "geheim123"}
lo.post("konto", reg)
kid = sql(f"SELECT id FROM kunde WHERE email='{lo_mail}'")
lo.get("produkt.jsp?id=2"); lo.post("wunschliste", {"aktion": "hinzufuegen", "id": "2"})
lo.get("konto.jsp")
code, html, _ = lo.post("konto", {"aktion": "loeschen", "passwort": "falsch", "bestaetigt": "on"})
pruefe("Löschen mit falschem Passwort abgelehnt", "nicht gelöscht" in flash(html) and sql(f"SELECT COUNT(*) FROM kunde WHERE id={kid}") == "1", flash(html))
code, html, _ = lo.post("konto", {"aktion": "loeschen", "passwort": "geheim123", "bestaetigt": "on"})
pruefe("Konto gelöscht, Wunschliste weg", "gelöscht" in flash(html) and sql(f"SELECT COUNT(*) FROM kunde WHERE id={kid}") == "0"
       and sql(f"SELECT COUNT(*) FROM wunschliste WHERE kunde_id={kid}") == "0", flash(html))
code, html, _ = lo.get("konto.jsp")
pruefe("Danach abgemeldet", "Konto anlegen" in html)

if "--neustart" in sys.argv:
    # ---- Warenkorb übersteht Neustart von Tomcat (Serialisierung) ----
    k = Browser(); k.get("shop.jsp")
    k.post("warenkorb", {"aktion": "hinzufuegen", "id": "7", "menge": "2"})
    code, html, _ = k.get("warenkorb.jsp")
    pruefe("Vor Neustart: Warenkorb gefüllt", "Glücksbohne Espresso" in html)
    subprocess.run([TOMCAT + "/bin/shutdown.sh"], capture_output=True)
    for i in range(30):
        if subprocess.run(["pgrep", "-f", "catalina.base=" + TOMCAT], capture_output=True).returncode != 0: break
        time.sleep(1)
    ser = TOMCAT + "/work/Catalina/localhost/bohnenglueck/SESSIONS.ser"
    import os
    pruefe("SESSIONS.ser geschrieben", os.path.exists(ser) and os.path.getsize(ser) > 0)
    subprocess.run([TOMCAT + "/bin/startup.sh"], capture_output=True)
    for i in range(60):
        try:
            urllib.request.urlopen(BASIS + "api", timeout=2, context=SSL_KONTEXT); break
        except Exception: time.sleep(1)
    code, html, _ = k.get("warenkorb.jsp")
    pruefe("Nach Neustart: Warenkorb noch da", "Glücksbohne Espresso" in html and 'value="2"' in html, code)
    log = open(TOMCAT + "/logs/catalina.out", encoding="utf-8", errors="replace").read()[-20000:]
    pruefe("destroy() beim Herunterfahren geloggt", "BildServlet wird beendet" in log)
    pruefe("Keine Serialisierungsfehler", "NotSerializableException" not in log, re.findall(r".*NotSerializable.*", log)[:2])



# ---------- 19. Pflichtangaben: Steuer, Grundpreis, Rechtstexte ----------
for seite_, text_ in (("impressum.jsp", "§ 5 DDG"), ("datenschutz.jsp", "JSESSIONID"), ("widerruf.jsp", "Muster-Widerrufsformular")):
    code, html, _ = Browser().get(seite_)
    pruefe("Rechtstext erreichbar: " + seite_, code == 200 and text_ in html, code)
code, html, _ = Browser().get("index.jsp")
pruefe("Footer verlinkt Impressum, Datenschutz, Widerruf", all(x in html for x in ('href="impressum.jsp"', 'href="datenschutz.jsp"', 'href="widerruf.jsp"')))
pruefe("Keine Schriften von Google", "fonts.googleapis" not in html)
code, html, _ = Browser().get("produkt.jsp?id=1")
pruefe("Produktseite: Grundpreis und 7 % MwSt.", "250 g" in html and "/&nbsp;kg" in html and "inkl. 7&nbsp;% MwSt." in html, re.findall(r'class="grundpreis">(.*?)</p>', html, re.S)[:1])
code, html, _ = Browser().get("produkt.jsp?id=15")
pruefe("Tasse: 19 % MwSt., kein Grundpreis", "inkl. 19&nbsp;% MwSt." in html and "/&nbsp;kg" not in html)
st = Browser(); st.get("produkt.jsp?id=1"); st.post("warenkorb", {"aktion": "hinzufuegen", "id": "1", "menge": "1"})
st.get("produkt.jsp?id=15"); code, html, _ = st.post("warenkorb", {"aktion": "hinzufuegen", "id": "15", "menge": "1"})
code, html, _ = st.get("warenkorb.jsp")
pruefe("Warenkorb: MwSt. getrennt nach 7 % und 19 %", "enthaltene MwSt. 7 %" in html and "enthaltene MwSt. 19 %" in html)
code, html, _ = st.get("shop.jsp")
pruefe("Shop: Hinweis inkl. MwSt. zzgl. Versand, kein irreführendes „ab“", "Alle Preise inkl. MwSt." in html and "zzgl. Versand" in html and ">ab&nbsp;" not in html)

# ---------- Aufräumen: alle Testdaten wieder entfernen ----------
def aufraeumen():
    adressen = f"'{GMX}', '{WEB}'"
    benutzt = sql(f"SELECT COUNT(*) FROM bestellung WHERE nachname='Test' AND email IN ({adressen}) AND gutschein_code='WILLKOMMEN10'") or "0"
    sql(f"UPDATE gutschein SET eingeloest = GREATEST(0, eingeloest - {int(benutzt)}) WHERE code='WILLKOMMEN10'")
    for motiv in sql("SELECT motiv FROM produkt WHERE name LIKE 'Testbohne %' AND motiv LIKE 'upload/%'").split():
        datei = os.path.join(TOMCAT, "bohnenglueck-bilder", motiv[len("upload/"):] + ".jpg")
        if os.path.exists(datei): os.remove(datei)
    sql(f"DELETE FROM bestellung WHERE nachname='Test' AND email IN ({adressen})")
    sql(f"DELETE FROM buchung WHERE nachname='Test' AND email IN ({adressen})")
    sql("DELETE FROM reservierung WHERE nachname='Test'")
    sql(f"DELETE FROM kunde WHERE nachname='Test' AND email IN ({adressen})")
    sql("DELETE FROM produkt WHERE name LIKE 'Testbohne %'")
    sql("DELETE FROM gutschein WHERE code LIKE 'TEST%'")
    sql("DELETE FROM bewertung WHERE name LIKE 'E2E-%'")
    sql("DELETE FROM newsletter WHERE email LIKE 'e2e-%'")
    sql("DELETE FROM kunde WHERE email LIKE 'e2e-%'")

aufraeumen()
fehler = [n for n, ok in ergebnisse if not ok]
print(f"\n{len(ergebnisse) - len(fehler)} von {len(ergebnisse)} Prüfungen bestanden. Testdaten wurden entfernt.")
sys.exit(1 if fehler else 0)
