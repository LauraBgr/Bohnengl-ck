-- =====================================================================
-- update-2026-11b.sql – zweite Erweiterung (nach update-2026-11.sql), Daten bleiben erhalten.
--
-- Ausführen (als root, weil Tabellen geändert werden):
--   /usr/local/mysql/bin/mysql -u root -p < datenbank/update-2026-11b.sql
-- Nur EINMAL ausführen.
-- =====================================================================
SET NAMES utf8mb4;
USE bohnenglueck;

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
