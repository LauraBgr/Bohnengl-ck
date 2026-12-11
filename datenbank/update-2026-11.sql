-- =====================================================================
-- update-2026-11.sql – erweitert eine VORHANDENE Datenbank um die neuen Funktionen,
-- ohne die bisherigen Daten (Buchungen, Bestellungen, Konten) zu löschen.
--
-- Ausführen (als root, weil Tabellen geändert werden):
--   /usr/local/mysql/bin/mysql -u root -p < datenbank/update-2026-11.sql
--
-- Neue Datenbanken bekommen das alles schon über bohnenglueck.sql.
-- Das Skript darf nur EINMAL laufen (ein zweites Mal meldet MySQL "Duplicate column").
-- =====================================================================
SET NAMES utf8mb4;
USE bohnenglueck;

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
