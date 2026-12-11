-- =====================================================================
-- bohnenglueck.sql – richtet die MySQL-Datenbank für die Website ein.
--
-- Ausführen im Terminal (Mac, MySQL per Homebrew):
--   mysql -u root < bohnenglueck.sql
--
-- Das Skript legt an:
--   1. die Datenbank "bohnenglueck" (Zeichensatz utf8mb4, damit Umlaute und Emojis gehen)
--   2. einen eigenen Datenbank-Benutzer für die Website (bohnenglueck / bohnenglueck)
--   3. alle Tabellen
--   4. Beispieldaten: Produkte, Workshops, Termine, Buchungen, Bewertungen, Admin und Demo-Kunde
--
-- ACHTUNG: Das Skript löscht eine vorhandene Datenbank "bohnenglueck" und baut sie neu auf.
-- Man kann es also jederzeit erneut ausführen, um alles auf den Anfangszustand zurückzusetzen.
-- =====================================================================

-- Das Skript selbst ist in UTF-8 gespeichert. SET NAMES sagt dem MySQL-Programm das,
-- sonst kommen Umlaute wie „Ä“ als „Ã„“ in der Datenbank an.
SET NAMES utf8mb4;

DROP DATABASE IF EXISTS bohnenglueck;
CREATE DATABASE bohnenglueck CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;

-- Eigener Benutzer für die Website: Sie soll NICHT als root arbeiten, sondern nur
-- die Rechte haben, die sie braucht (Daten lesen und schreiben, nur in dieser Datenbank).
-- Die Zugangsdaten stehen auch in src/main/resources/datenbank.properties.
CREATE USER IF NOT EXISTS 'bohnenglueck'@'localhost' IDENTIFIED BY 'bohnenglueck';
GRANT SELECT, INSERT, UPDATE, DELETE ON bohnenglueck.* TO 'bohnenglueck'@'localhost';
FLUSH PRIVILEGES;

USE bohnenglueck;


-- ---------------------------------------------------------------------
-- Produkte im Shop
-- ---------------------------------------------------------------------
CREATE TABLE produkt (
  id           INT AUTO_INCREMENT PRIMARY KEY,   -- fortlaufende Nummer, vergibt MySQL selbst
  kategorie    VARCHAR(20)  NOT NULL,            -- bohnen, abo, zubehoer, merch (für den Filter)
  name         VARCHAR(100) NOT NULL,
  beschreibung VARCHAR(255) NOT NULL,
  preis        DECIMAL(7,2) NOT NULL,            -- DECIMAL statt DOUBLE: Geldbeträge ohne Rundungsfehler
  preis_zusatz VARCHAR(20)  NOT NULL DEFAULT '', -- z. B. "ab" oder "/ Monat"
  motiv        VARCHAR(40)  NOT NULL,            -- Dateiname des Fotos in bilder/ (ohne .jpg)
  herkunft     VARCHAR(60)  NULL,                -- nur bei Bohnen
  roestgrad    TINYINT      NOT NULL DEFAULT 0,  -- 1 (hell) bis 5 (dunkel), 0 = keine Angabe
  etikett      VARCHAR(30)  NULL,                -- z. B. "Bestseller"
  bild_text    VARCHAR(60)  NOT NULL DEFAULT '', -- Beschriftung auf dem Foto (Abo, Gutschein)
  -- Angaben für das Kaffee-Quiz (nur bei Bohnen). Mehrere Werte durch Komma getrennt,
  -- beim Aroma steht das wichtigste zuerst.
  aroma        VARCHAR(60)  NULL,                -- fruchtig, schokoladig, nussig, wuerzig
  zubereitung  VARCHAR(60)  NULL,                -- espresso, vollautomat, filter, frenchpress
  koffeinfrei  BOOLEAN      NOT NULL DEFAULT FALSE,
  sortierung   INT          NOT NULL DEFAULT 0   -- Reihenfolge im Shop
);

-- ---------------------------------------------------------------------
-- Workshops und ihre Termine
-- ---------------------------------------------------------------------
CREATE TABLE workshop (
  id           INT AUTO_INCREMENT PRIMARY KEY,
  name         VARCHAR(100) NOT NULL,
  beschreibung VARCHAR(255) NOT NULL,
  dauer        VARCHAR(30)  NOT NULL,
  level        VARCHAR(30)  NOT NULL,
  preis        DECIMAL(7,2) NOT NULL,            -- Preis pro Person
  -- Höchstens 10 Personen pro Termin. CHECK lässt MySQL (ab 8.0.16) keine größeren Werte speichern.
  max_personen TINYINT      NOT NULL DEFAULT 10 CHECK (max_personen BETWEEN 1 AND 10)
);

CREATE TABLE termin (
  id          INT AUTO_INCREMENT PRIMARY KEY,
  workshop_id INT         NOT NULL,
  datum       DATE        NOT NULL,
  uhrzeit     VARCHAR(20) NOT NULL,              -- z. B. "10:00 – 13:00"
  -- Fremdschlüssel: Jeder Termin gehört zu einem vorhandenen Workshop
  FOREIGN KEY (workshop_id) REFERENCES workshop(id)
);

-- ---------------------------------------------------------------------
-- Kundenkonten
-- ---------------------------------------------------------------------
CREATE TABLE kunde (
  id            INT AUTO_INCREMENT PRIMARY KEY,
  vorname       VARCHAR(60)  NOT NULL,
  nachname      VARCHAR(60)  NOT NULL,
  email         VARCHAR(120) NOT NULL UNIQUE,    -- UNIQUE: jede E-Mail nur einmal
  -- Das Passwort wird NIE im Klartext gespeichert, sondern als Hash (PBKDF2 mit Salt),
  -- siehe Java-Klasse de.bohnenglueck.util.Passwort
  passwort_hash VARCHAR(200) NOT NULL,
  telefon       VARCHAR(40)  NOT NULL DEFAULT '',
  strasse       VARCHAR(100) NOT NULL DEFAULT '',
  hausnummer    VARCHAR(10)  NOT NULL DEFAULT '',
  plz           VARCHAR(10)  NOT NULL DEFAULT '',
  ort           VARCHAR(60)  NOT NULL DEFAULT '',
  erstellt_am   TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- Zugang für den Geschäftsführer-Bereich (admin/)
CREATE TABLE admin (
  benutzername  VARCHAR(40)  PRIMARY KEY,
  passwort_hash VARCHAR(200) NOT NULL
);

-- ---------------------------------------------------------------------
-- Workshop-Buchungen
-- Die Kundendaten werden bei jeder Buchung mitgespeichert (auch ohne Kundenkonto möglich).
-- ---------------------------------------------------------------------
CREATE TABLE buchung (
  id             INT AUTO_INCREMENT PRIMARY KEY,
  buchungsnummer VARCHAR(40)  NOT NULL UNIQUE,   -- z. B. "WS-2026-00012" (kurz vorher eine UUID als Platzhalter)
  termin_id      INT          NOT NULL,
  kunde_id       INT          NULL,              -- nur gesetzt, wenn die Person eingeloggt war
  vorname        VARCHAR(60)  NOT NULL,
  nachname       VARCHAR(60)  NOT NULL,
  email          VARCHAR(120) NOT NULL,
  telefon        VARCHAR(40)  NOT NULL,
  strasse        VARCHAR(100) NOT NULL,
  hausnummer     VARCHAR(10)  NOT NULL,
  plz            VARCHAR(10)  NOT NULL,
  ort            VARCHAR(60)  NOT NULL,
  anmerkungen    VARCHAR(500) NOT NULL DEFAULT '',
  personen       TINYINT      NOT NULL CHECK (personen BETWEEN 1 AND 10),
  einzelpreis    DECIMAL(7,2) NOT NULL,
  rabatt_prozent TINYINT      NOT NULL DEFAULT 0, -- 10 ab 4 Personen
  gesamtpreis    DECIMAL(8,2) NOT NULL,
  zahlungsart    VARCHAR(20)  NOT NULL,          -- "Kreditkarte" oder "PayPal" (simuliert)
  zahlungsinfo   VARCHAR(60)  NOT NULL DEFAULT '', -- z. B. "Karte •••• 4242" – nie die ganze Kartennummer!
  gebucht_am     TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
  FOREIGN KEY (termin_id) REFERENCES termin(id),
  FOREIGN KEY (kunde_id)  REFERENCES kunde(id)
);

-- ---------------------------------------------------------------------
-- Shop-Bestellungen: Kopfdaten in "bestellung", die einzelnen Artikel in "bestellposition"
-- (1:n-Beziehung – eine Bestellung hat mehrere Positionen)
-- ---------------------------------------------------------------------
CREATE TABLE bestellung (
  id            INT AUTO_INCREMENT PRIMARY KEY,
  bestellnummer VARCHAR(40)  NOT NULL UNIQUE,    -- z. B. "BG-2026-00007" (kurz vorher eine UUID als Platzhalter)
  kunde_id      INT          NULL,
  vorname       VARCHAR(60)  NOT NULL,
  nachname      VARCHAR(60)  NOT NULL,
  email         VARCHAR(120) NOT NULL,
  telefon       VARCHAR(40)  NOT NULL DEFAULT '',
  strasse       VARCHAR(100) NOT NULL,
  hausnummer    VARCHAR(10)  NOT NULL,
  plz           VARCHAR(10)  NOT NULL,
  ort           VARCHAR(60)  NOT NULL,
  warenwert     DECIMAL(8,2) NOT NULL,
  versand       DECIMAL(6,2) NOT NULL,
  gesamtpreis   DECIMAL(8,2) NOT NULL,
  zahlungsart   VARCHAR(20)  NOT NULL,
  zahlungsinfo  VARCHAR(60)  NOT NULL DEFAULT '',
  bestellt_am   TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
  FOREIGN KEY (kunde_id) REFERENCES kunde(id)
);

CREATE TABLE bestellposition (
  id            INT AUTO_INCREMENT PRIMARY KEY,
  bestellung_id INT          NOT NULL,
  produkt_id    INT          NOT NULL,
  name          VARCHAR(100) NOT NULL,           -- Name und Preis zum Zeitpunkt der Bestellung merken
  einzelpreis   DECIMAL(7,2) NOT NULL,
  menge         INT          NOT NULL CHECK (menge > 0),
  FOREIGN KEY (bestellung_id) REFERENCES bestellung(id) ON DELETE CASCADE,
  FOREIGN KEY (produkt_id)    REFERENCES produkt(id)
);

-- ---------------------------------------------------------------------
-- Sternebewertungen für Produkte
-- ---------------------------------------------------------------------
CREATE TABLE bewertung (
  id          INT AUTO_INCREMENT PRIMARY KEY,
  produkt_id  INT          NOT NULL,
  kunde_id    INT          NULL,
  name        VARCHAR(60)  NOT NULL,
  sterne      TINYINT      NOT NULL CHECK (sterne BETWEEN 1 AND 5),
  text        VARCHAR(500) NOT NULL DEFAULT '',
  erstellt_am TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
  FOREIGN KEY (produkt_id) REFERENCES produkt(id) ON DELETE CASCADE,
  FOREIGN KEY (kunde_id)   REFERENCES kunde(id)
);


-- =====================================================================
-- BEISPIELDATEN
-- =====================================================================

-- Shop-Produkte (dieselben wie bisher in Sortiment.java, jetzt mit Quiz-Angaben bei den Bohnen)
INSERT INTO produkt (kategorie, name, beschreibung, preis, preis_zusatz, motiv, herkunft, roestgrad, etikett, bild_text, aroma, zubereitung, koffeinfrei, sortierung) VALUES
('bohnen', 'Äthiopien Yirgacheffe', 'Jasmin, Bergamotte und Beeren. Ideal als Filterkaffee.', 12.90, 'ab', 'tuete', 'Äthiopien · Washed', 2, 'Bestseller', '', 'fruchtig', 'filter', FALSE, 1),
('bohnen', 'Kolumbien Huila', 'Schokolade, Karamell und rote Äpfel. Unser Allrounder.', 11.90, 'ab', 'tuete', 'Kolumbien · Washed', 3, NULL, '', 'schokoladig,fruchtig', 'filter,espresso,vollautomat,frenchpress', FALSE, 2),
('bohnen', 'Brasilien Cerrado', 'Nussig, Milchschokolade, wenig Säure. Perfekt mit Milch.', 10.90, 'ab', 'tuete', 'Brasilien · Natural', 4, NULL, '', 'nussig,schokoladig', 'espresso,vollautomat,frenchpress', FALSE, 3),
('bohnen', 'Guatemala Antigua', 'Kakao, Orange und ein Hauch Gewürz.', 12.50, 'ab', 'tuete', 'Guatemala · Washed', 3, NULL, '', 'schokoladig,wuerzig', 'filter,frenchpress,espresso', FALSE, 4),
('bohnen', 'Kenia AA Nyeri', 'Schwarze Johannisbeere und Grapefruit. Sehr lebendig.', 14.90, 'ab', 'tuete', 'Kenia · Washed', 2, 'Neu', '', 'fruchtig', 'filter,frenchpress', FALSE, 5),
('bohnen', 'Sumatra Mandheling', 'Erdig, würzig, schwerer Körper. Für Kräftig-Trinker.', 12.90, 'ab', 'tuete', 'Indonesien · Wet Hulled', 5, NULL, '', 'wuerzig,schokoladig', 'espresso,vollautomat,frenchpress', FALSE, 6),
('bohnen', 'Glücksbohne Espresso', 'Unsere Hausmischung: Haselnuss, Kakao, feine Crema.', 18.90, 'ab', 'tuete', 'Brasilien + Indien · Blend', 4, 'Hausmischung', '', 'nussig,schokoladig', 'espresso,vollautomat', FALSE, 7),
('bohnen', 'Mexiko Decaf', 'Schonend entkoffeiniert, mit Noten von Karamell.', 12.90, 'ab', 'tuete', 'Mexiko · Mountain Water', 3, NULL, '', 'schokoladig,nussig', 'filter,espresso,vollautomat,frenchpress', TRUE, 8),
('abo', 'Kaffee-Abo Solo', 'Jeden Monat 250 g frisch geröstete Bohnen. Jederzeit kündbar.', 11.90, '/ Monat', 'abo', NULL, 0, 'Beliebt', '250 g jeden Monat', NULL, NULL, FALSE, 9),
('abo', 'Kaffee-Abo Duo', '2 × 250 g im Monat: eine Filter- und eine Espresso-Röstung.', 21.90, '/ Monat', 'abo', NULL, 0, NULL, '2 × 250 g jeden Monat', NULL, NULL, FALSE, 10),
('abo', 'Geschenkbox „Entdecker“', 'Drei Sorten à 100 g mit Verkostungskarte. Hübsch verpackt.', 24.90, '', 'geschenkbox', NULL, 0, NULL, '', NULL, NULL, FALSE, 11),
('abo', 'Gutschein', 'Für Bohnen, Workshops oder einen Café-Besuch.', 15.00, 'ab', 'gutschein', NULL, 0, NULL, 'ab 15 €', NULL, NULL, FALSE, 12),
('zubehoer', 'Handfilter-Set', 'Handfilter mit Glaskanne. Für klaren, aromatischen Filterkaffee.', 24.90, '', 'handfilter', NULL, 0, NULL, '', NULL, NULL, FALSE, 13),
('zubehoer', 'Kaffeemühle', 'Elektrisch, mit Kegelmahlwerk und 31 Mahlstufen.', 149.00, '', 'muehle', NULL, 0, NULL, '', NULL, NULL, FALSE, 14),
('zubehoer', 'Bohnenglück-Tasse', 'Handgemachte Keramiktasse, 300 ml, mit goldenem Logo.', 14.90, '', 'tasse', NULL, 0, NULL, '', NULL, NULL, FALSE, 15),
('zubehoer', 'French Press', '0,8 Liter, Glas und Edelstahl. Für vollmundigen Kaffee.', 34.90, '', 'frenchpress', NULL, 0, NULL, '', NULL, NULL, FALSE, 16),
('merch', 'Jutebeutel', 'Robuster Naturbeutel mit Bohnenglück-Druck.', 9.90, '', 'jutebeutel', NULL, 0, NULL, '', NULL, NULL, FALSE, 17),
('merch', 'Thermoflasche', 'Edelstahl, 500 ml, hält 12 Stunden warm. 20 Cent Rabatt pro Füllung im Café.', 22.90, '', 'thermobecher', NULL, 0, 'Nachhaltig', '', NULL, NULL, FALSE, 18),
('merch', 'Hoodie „Bohnenglück“', 'Schwarz mit goldener Bohnenglück-Stickerei. Unisex.', 49.90, '', 'hoodie', NULL, 0, NULL, '', NULL, NULL, FALSE, 19);

-- Workshops (jeweils höchstens 10 Personen pro Termin)
INSERT INTO workshop (name, beschreibung, dauer, level, preis, max_personen) VALUES
('Barista Basics', 'Espresso ziehen, Milch schäumen, Maschine verstehen. Der perfekte Einstieg.', '3 Stunden', 'Anfänger', 59, 10),
('Latte Art', 'Herz, Tulpe, Rosetta: Wir zeigen dir, wie die Muster in die Tasse kommen.', '2 Stunden', 'Mit Vorkenntnissen', 49, 10),
('Filterkaffee & Brühmethoden', 'Handfilter, French Press, AeroPress und Chemex im direkten Vergleich.', '2 Stunden', 'Alle Level', 39, 10),
('Röstkurs', 'Ein Tag mit Röstmeisterin Lena: Röstprofile, Verkostung und deine eigene Röstung zum Mitnehmen.', '5 Stunden', 'Fortgeschritten', 89, 10);

-- Termine an den nächsten acht Samstagen, ausgerechnet ab dem Tag, an dem das Skript läuft.
-- WEEKDAY() liefert 0 = Montag … 5 = Samstag, 6 = Sonntag.
-- 7 - MOD(WEEKDAY(heute) + 2, 7) = Anzahl Tage bis zum nächsten Samstag (1 bis 7).
SET @samstag = DATE_ADD(CURDATE(), INTERVAL 7 - MOD(WEEKDAY(CURDATE()) + 2, 7) DAY);
INSERT INTO termin (workshop_id, datum, uhrzeit) VALUES
(1, @samstag,                                  '10:00 – 13:00'),
(2, @samstag,                                  '14:00 – 16:00'),
(3, DATE_ADD(@samstag, INTERVAL 1 WEEK),       '11:00 – 13:00'),
(4, DATE_ADD(@samstag, INTERVAL 2 WEEK),       '09:00 – 14:00'),
(1, DATE_ADD(@samstag, INTERVAL 3 WEEK),       '10:00 – 13:00'),
(2, DATE_ADD(@samstag, INTERVAL 4 WEEK),       '14:00 – 16:00'),
(3, DATE_ADD(@samstag, INTERVAL 5 WEEK),       '11:00 – 13:00'),
(4, DATE_ADD(@samstag, INTERVAL 6 WEEK),       '09:00 – 14:00');

-- Zugänge. Die Hashes wurden mit der Java-Klasse Passwort erzeugt:
--   Admin:      admin / bohnenglueck
--   Demo-Kunde: demo@bohnenglueck.de / kaffee123
INSERT INTO admin (benutzername, passwort_hash) VALUES
('admin', '210000:EadF/AdBQ4UOlJ4mDijUBQ==:Waukjpy4DJifhcQV5DC49woRoIdxprcInBx05TIZFsc=');

INSERT INTO kunde (vorname, nachname, email, passwort_hash, telefon, strasse, hausnummer, plz, ort) VALUES
('Demo', 'Kundin', 'demo@bohnenglueck.de', '210000:1qqYsBN/2lPGtZCgiw35lA==:BF3BV2FdS49jSQhpSe8Yf4hgp3zTlY9twzj6kpVv60E=', '030 1234567', 'Kastanienallee', '7', '10435', 'Berlin');

-- Beispiel-Buchungen (ausgedachte Personen), damit die Restplätze und der Admin-Bereich etwas zeigen.
-- Latte Art am ersten Samstag ist damit ausgebucht (10 von 10 Plätzen).
INSERT INTO buchung (buchungsnummer, termin_id, kunde_id, vorname, nachname, email, telefon, strasse, hausnummer, plz, ort, anmerkungen, personen, einzelpreis, rabatt_prozent, gesamtpreis, zahlungsart, zahlungsinfo) VALUES
('WS-DEMO-001', 1, NULL, 'Tom',    'Becker',  'tom.becker@example.com',  '0151 2345678', 'Oderberger Straße', '21',  '10435', 'Berlin', '',                          4, 59, 10, 212.40, 'PayPal',      'tom.becker@example.com'),
('WS-DEMO-002', 1, 1,    'Demo',   'Kundin',  'demo@bohnenglueck.de',    '030 1234567',  'Kastanienallee',    '7',   '10435', 'Berlin', 'Wir sind zu dritt.',        3, 59,  0, 177.00, 'Kreditkarte', 'Visa •••• 4242'),
('WS-DEMO-003', 2, NULL, 'Sara',   'Yilmaz',  'sara.yilmaz@example.com', '0176 5550123', 'Weserstraße',       '88',  '12045', 'Berlin', 'Firmenevent, bitte Rechnung.', 6, 49, 10, 264.60, 'Kreditkarte', 'Mastercard •••• 5100'),
('WS-DEMO-004', 2, NULL, 'Paul',   'Neumann', 'paul.n@example.com',      '0160 9876543', 'Bergmannstraße',    '5',   '10961', 'Berlin', '',                          4, 49, 10, 176.40, 'PayPal',      'paul.n@example.com'),
('WS-DEMO-005', 3, NULL, 'Lea',    'Hoffmann','lea.hoffmann@example.com','0157 1112223', 'Simon-Dach-Straße', '14',  '10245', 'Berlin', 'Vegetarische Snacks bitte.',2, 39,  0,  78.00, 'Kreditkarte', 'Visa •••• 1881'),
('WS-DEMO-006', 3, NULL, 'Murat',  'Kaya',    'murat.kaya@example.com',  '0172 3334445', 'Sonnenallee',       '120', '12045', 'Berlin', '',                          3, 39,  0, 117.00, 'PayPal',      'murat.kaya@example.com'),
('WS-DEMO-007', 4, NULL, 'Anna',   'Schulz',  'anna.schulz@example.com', '0152 7778889', 'Schönhauser Allee', '60',  '10437', 'Berlin', 'Geburtstagsgeschenk.',      9, 89, 10, 720.90, 'Kreditkarte', 'Visa •••• 0005'),
('WS-DEMO-008', 5, NULL, 'Jan',    'Fischer', 'jan.fischer@example.com', '0175 4443332', 'Karl-Marx-Allee',   '33',  '10178', 'Berlin', '',                          4, 59, 10, 212.40, 'PayPal',      'jan.fischer@example.com'),
('WS-DEMO-009', 6, NULL, 'Mia',    'Wagner',  'mia.wagner@example.com',  '0159 2223334', 'Torstraße',         '101', '10119', 'Berlin', '',                          6, 49, 10, 264.60, 'Kreditkarte', 'Mastercard •••• 4444');

-- Beispiel-Bewertungen
INSERT INTO bewertung (produkt_id, kunde_id, name, sterne, text) VALUES
(1, NULL, 'Clara', 5, 'Unglaublich blumig, mein Lieblingskaffee für den Handfilter.'),
(1, NULL, 'Ben',   5, 'Schmeckt wirklich nach Beeren. Frisch geröstet angekommen.'),
(1, NULL, 'Ali',   4, 'Toll, für mich als Espresso aber etwas zu hell.'),
(2, NULL, 'Nina',  4, 'Solider Alltagskaffee, passt zu allem.'),
(2, 1,    'Demo',  5, 'Schokoladig und rund, perfekt für die French Press.'),
(3, NULL, 'Felix', 5, 'Im Cappuccino ein Traum.'),
(3, NULL, 'Ida',   4, 'Mild und nussig, kaum Säure.'),
(5, NULL, 'Luca',  5, 'So fruchtig, fast wie Saft. Neue Liebe!'),
(6, NULL, 'Ole',   4, 'Kräftig und würzig, genau mein Ding.'),
(7, NULL, 'Marie', 5, 'Beste Crema, die ich zu Hause je hatte.'),
(7, NULL, 'Kemal', 5, 'Unsere Hausmischung im Büro, alle lieben sie.'),
(7, NULL, 'Sophie',4, 'Sehr lecker, etwas teurer, aber es lohnt sich.'),
(8, NULL, 'Greta', 4, 'Endlich ein Decaf, der nach Kaffee schmeckt.'),
(14, NULL,'Tim',   5, 'Mahlt gleichmäßig und leise. Klare Empfehlung.'),
(15, NULL,'Lara',  5, 'Wunderschöne Tasse, liegt gut in der Hand.'),
(19, NULL,'Max',   4, 'Super bequem, Stickerei sieht edel aus.');

-- Eine Beispiel-Bestellung des Demo-Kunden (für die Bestellhistorie im Kundenkonto)
INSERT INTO bestellung (bestellnummer, kunde_id, vorname, nachname, email, telefon, strasse, hausnummer, plz, ort, warenwert, versand, gesamtpreis, zahlungsart, zahlungsinfo) VALUES
('BG-DEMO-001', 1, 'Demo', 'Kundin', 'demo@bohnenglueck.de', '030 1234567', 'Kastanienallee', '7', '10435', 'Berlin', 41.70, 0.00, 41.70, 'PayPal', 'demo@bohnenglueck.de');
INSERT INTO bestellposition (bestellung_id, produkt_id, name, einzelpreis, menge) VALUES
(1, 7,  'Glücksbohne Espresso', 18.90, 1),
(1, 1,  'Äthiopien Yirgacheffe', 12.90, 1),
(1, 17, 'Jutebeutel', 9.90, 1);


-- =====================================================================
-- ERWEITERUNGEN NOVEMBER 2026 (identisch mit update-2026-11.sql):
-- Produkt ausblenden, Bestellstatus, Gutscheine, Storno, Wunschliste,
-- Passwort vergessen, Tischreservierung
-- =====================================================================
-- Produkte können im Admin-Bereich ausgeblendet werden, statt sie zu löschen
-- (alte Bestellungen verweisen weiter auf sie).
ALTER TABLE produkt ADD COLUMN aktiv BOOLEAN NOT NULL DEFAULT TRUE;

-- Bestellstatus und eingelöster Gutschein
ALTER TABLE bestellung
  ADD COLUMN status           VARCHAR(20)  NOT NULL DEFAULT 'eingegangen',
  ADD COLUMN gutschein_code   VARCHAR(30)  NULL,
  ADD COLUMN gutschein_rabatt DECIMAL(7,2) NOT NULL DEFAULT 0,
  ADD CONSTRAINT chk_bestellung_status
      CHECK (status IN ('eingegangen', 'in_bearbeitung', 'versendet', 'zugestellt', 'storniert'));

-- Stornierte Workshop-Buchungen bleiben gespeichert, zählen aber nicht mehr als belegte Plätze
ALTER TABLE buchung ADD COLUMN storniert_am TIMESTAMP NULL;

-- Gutscheincodes
CREATE TABLE gutschein (
  code             VARCHAR(30)  PRIMARY KEY,               -- immer in Großbuchstaben gespeichert
  prozent          TINYINT      NULL CHECK (prozent BETWEEN 1 AND 100),
  betrag           DECIMAL(7,2) NULL CHECK (betrag > 0),
  mindestwert      DECIMAL(7,2) NOT NULL DEFAULT 0,         -- Mindest-Warenwert
  gueltig_bis      DATE         NULL,                       -- NULL = unbegrenzt
  max_einloesungen INT          NULL,                       -- NULL = beliebig oft
  eingeloest       INT          NOT NULL DEFAULT 0,
  aktiv            BOOLEAN      NOT NULL DEFAULT TRUE,
  erstellt_am      TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
  -- genau eins von beiden: Prozent ODER fester Betrag
  CHECK ((prozent IS NULL) <> (betrag IS NULL))
);

-- Wunschliste: welcher Kunde merkt sich welches Produkt (n:m-Beziehung)
CREATE TABLE wunschliste (
  kunde_id    INT       NOT NULL,
  produkt_id  INT       NOT NULL,
  gemerkt_am  TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (kunde_id, produkt_id),                       -- jedes Produkt nur einmal pro Kunde
  FOREIGN KEY (kunde_id)   REFERENCES kunde(id)   ON DELETE CASCADE,
  FOREIGN KEY (produkt_id) REFERENCES produkt(id) ON DELETE CASCADE
);

-- „Passwort vergessen“: Es wird nur der SHA-256-Hash des Tokens gespeichert, nie das Token selbst
CREATE TABLE passwort_reset (
  token_hash  CHAR(64)  PRIMARY KEY,
  kunde_id    INT       NOT NULL,
  gueltig_bis DATETIME  NOT NULL,
  FOREIGN KEY (kunde_id) REFERENCES kunde(id) ON DELETE CASCADE
);

-- Tische im Café und Tischreservierungen
CREATE TABLE tisch (
  id      INT AUTO_INCREMENT PRIMARY KEY,
  name    VARCHAR(30) NOT NULL,
  plaetze TINYINT     NOT NULL CHECK (plaetze BETWEEN 1 AND 12),
  bereich VARCHAR(30) NOT NULL
);

CREATE TABLE reservierung (
  id           INT AUTO_INCREMENT PRIMARY KEY,
  nummer       VARCHAR(40)  NOT NULL UNIQUE,                -- z. B. "TR-2026-00003"
  tisch_id     INT          NOT NULL,
  kunde_id     INT          NULL,
  datum        DATE         NOT NULL,
  uhrzeit      TIME         NOT NULL,                       -- Beginn; ein Tisch ist 2 Stunden belegt
  personen     TINYINT      NOT NULL CHECK (personen BETWEEN 1 AND 8),
  vorname      VARCHAR(60)  NOT NULL,
  nachname     VARCHAR(60)  NOT NULL,
  email        VARCHAR(120) NOT NULL,
  telefon      VARCHAR(40)  NOT NULL,
  anmerkungen  VARCHAR(300) NOT NULL DEFAULT '',
  erstellt_am  TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
  storniert_am TIMESTAMP    NULL,
  FOREIGN KEY (tisch_id) REFERENCES tisch(id),
  FOREIGN KEY (kunde_id) REFERENCES kunde(id),
  INDEX (datum)
);

-- Beispieldaten
INSERT INTO gutschein (code, prozent, betrag, mindestwert, gueltig_bis, max_einloesungen) VALUES
('WILLKOMMEN10', 10,   NULL,  0,     NULL, NULL),   -- 10 % auf alles
('KAFFEE5',      NULL, 5.00,  25.00, NULL, NULL),   -- 5 € ab 25 € Warenwert
('ERSTERFROST',  15,   NULL,  0,     '2026-12-31', 50);

INSERT INTO tisch (name, plaetze, bereich) VALUES
('Fenster 1', 2, 'Fenster'),
('Fenster 2', 2, 'Fenster'),
('Tisch 3',   4, 'Mitte'),
('Tisch 4',   4, 'Mitte'),
('Tisch 5',   4, 'Mitte'),
('Lounge',    6, 'Lounge'),
('Tafel',     8, 'Hinten');


-- =====================================================================
-- ZWEITE ERWEITERUNG (identisch mit update-2026-11b.sql)
-- =====================================================================
-- Bewertungen erst nach Freigabe anzeigen (außer bei Käufern, siehe BewertungService).
-- Vorhandene Bewertungen gelten als freigegeben (DEFAULT TRUE).
ALTER TABLE bewertung ADD COLUMN freigegeben BOOLEAN NOT NULL DEFAULT TRUE;

-- Newsletter mit Double-Opt-in: Erst wer den Link in der Mail anklickt, ist angemeldet.
-- Gespeichert wird nur der SHA-256-Hash des Tokens (wie bei „Passwort vergessen“).
-- Diese Tabelle wird über JPA angesprochen (jpa/Newsletter.java).
CREATE TABLE newsletter (
  id            INT AUTO_INCREMENT PRIMARY KEY,
  email         VARCHAR(120) NOT NULL UNIQUE,
  token_hash    CHAR(64)     NOT NULL UNIQUE,
  angemeldet_am TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
  bestaetigt_am TIMESTAMP    NULL                -- NULL = noch nicht bestätigt
);


-- =====================================================================
-- DRITTE ERWEITERUNG (identisch mit update-2026-11c.sql): Füllmenge für den Grundpreis
-- =====================================================================
ALTER TABLE produkt ADD COLUMN fuellmenge_g INT NULL;
UPDATE produkt SET fuellmenge_g = 250 WHERE kategorie = 'bohnen';
UPDATE produkt SET fuellmenge_g = 250 WHERE name = 'Kaffee-Abo Solo';
UPDATE produkt SET fuellmenge_g = 500 WHERE name = 'Kaffee-Abo Duo';
UPDATE produkt SET fuellmenge_g = 300 WHERE name LIKE 'Geschenkbox%';
UPDATE produkt SET preis_zusatz = '' WHERE preis_zusatz = 'ab';
