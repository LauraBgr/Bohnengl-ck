-- =====================================================================
-- update-2026-11c.sql – Füllmenge für den Grundpreis (nach update-2026-11b.sql), Daten bleiben erhalten.
--
-- Ausführen (als root, weil eine Spalte dazukommt):
--   /usr/local/mysql/bin/mysql -u root -p < datenbank/update-2026-11c.sql
-- Nur EINMAL ausführen.
-- =====================================================================
SET NAMES utf8mb4;
USE bohnenglueck;

-- Füllmenge in Gramm. Ware, die nach Gewicht verkauft wird, braucht neben dem Endpreis einen
-- Grundpreis pro Kilogramm (Preisangabenverordnung § 4), z. B. „250 g (51,60 € / kg)“.
-- NULL = kein Grundpreis nötig (Tasse, Hoodie, Gutschein …).
ALTER TABLE produkt ADD COLUMN fuellmenge_g INT NULL;

UPDATE produkt SET fuellmenge_g = 250 WHERE kategorie = 'bohnen';
UPDATE produkt SET fuellmenge_g = 250 WHERE name = 'Kaffee-Abo Solo';
UPDATE produkt SET fuellmenge_g = 500 WHERE name = 'Kaffee-Abo Duo';
UPDATE produkt SET fuellmenge_g = 300 WHERE name LIKE 'Geschenkbox%';

-- „ab 12,90 €“ war irreführend: Es gibt keine Packungsgrößen zur Auswahl, jede Packung kostet genau diesen Preis.
UPDATE produkt SET preis_zusatz = '' WHERE preis_zusatz = 'ab';
