package de.bohnenglueck.db;

import de.bohnenglueck.model.BestellStatus;
import de.bohnenglueck.model.Bestellung;
import de.bohnenglueck.model.Position;
import de.bohnenglueck.model.Seite;
import de.bohnenglueck.model.Steuer;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.time.Year;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.logging.Logger;

/**
 * DAO für die Tabellen bestellung und bestellposition (Shop-Bestellungen).
 * In der JSP: ${bestellungen.fuerKunde(sessionScope.kunde.id)}
 */
public class BestellungDao {

    private static final Logger LOG = Logger.getLogger(BestellungDao.class.getName());
    public static final int PRO_SEITE = 20;

    /** Der Gutschein war beim Bezahlen nicht mehr gültig (z. B. gerade das letzte Mal eingelöst). */
    public static class GutscheinUngueltig extends Exception {
        /** Erzeugt die Exception mit einer festen Meldung (wird im BestellService in einen Text für Besucher übersetzt). */
        public GutscheinUngueltig() { super("Gutschein nicht mehr gültig"); }
    }

    /**
     * Speichert eine bezahlte Bestellung mit allen Positionen.
     * Kopf und Positionen gehören zusammen → eine Transaktion (alles oder nichts).
     */
    public void speichern(Bestellung b) throws GutscheinUngueltig {
        try (Connection con = Datenbank.verbindung()) {
            con.setAutoCommit(false);
            try {
                // 0. Gutschein einlösen – in DERSELBEN Transaktion. Die Bedingung im UPDATE sorgt dafür,
                //    dass ein Gutschein mit Höchstzahl nicht öfter eingelöst wird, auch wenn zwei gleichzeitig bezahlen.
                if (b.getGutscheinCode() != null) {
                    try (PreparedStatement ps = con.prepareStatement(
                            "UPDATE gutschein SET eingeloest = eingeloest + 1 WHERE code = ? AND aktiv " +
                            "AND (gueltig_bis IS NULL OR gueltig_bis >= CURDATE()) " +
                            "AND (max_einloesungen IS NULL OR eingeloest < max_einloesungen)")) {
                        ps.setString(1, b.getGutscheinCode());
                        if (ps.executeUpdate() == 0) {
                            con.rollback();
                            throw new GutscheinUngueltig();
                        }
                    }
                }
                String sql = "INSERT INTO bestellung (bestellnummer, kunde_id, vorname, nachname, email, telefon, strasse, " +
                        "hausnummer, plz, ort, warenwert, versand, gesamtpreis, zahlungsart, zahlungsinfo, gutschein_code, gutschein_rabatt) " +
                        "VALUES (UUID(), ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
                try (PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
                    if (b.getKundeId() == null) ps.setNull(1, Types.INTEGER); else ps.setInt(1, b.getKundeId());
                    ps.setString(2, b.getVorname());
                    ps.setString(3, b.getNachname());
                    ps.setString(4, b.getEmail());
                    ps.setString(5, b.getTelefon());
                    ps.setString(6, b.getStrasse());
                    ps.setString(7, b.getHausnummer());
                    ps.setString(8, b.getPlz());
                    ps.setString(9, b.getOrt());
                    ps.setDouble(10, b.getWarenwert());
                    ps.setDouble(11, b.getVersand());
                    ps.setDouble(12, b.getGesamtpreis());
                    ps.setString(13, b.getZahlungsart());
                    ps.setString(14, b.getZahlungsinfo());
                    ps.setString(15, b.getGutscheinCode());
                    ps.setDouble(16, b.getGutscheinRabatt());
                    ps.executeUpdate();
                    try (ResultSet keys = ps.getGeneratedKeys()) {
                        keys.next();
                        b.setId(keys.getInt(1));
                    }
                }
                b.setBestellnummer(String.format("BG-%d-%05d", Year.now().getValue(), b.getId()));
                try (PreparedStatement ps = con.prepareStatement("UPDATE bestellung SET bestellnummer = ? WHERE id = ?")) {
                    ps.setString(1, b.getBestellnummer());
                    ps.setInt(2, b.getId());
                    ps.executeUpdate();
                }
                // Alle Positionen auf einmal schicken: addBatch() sammelt, executeBatch() führt aus
                try (PreparedStatement ps = con.prepareStatement(
                        "INSERT INTO bestellposition (bestellung_id, produkt_id, name, einzelpreis, menge) VALUES (?, ?, ?, ?, ?)")) {
                    for (Position pos : b.getPositionen()) {
                        ps.setInt(1, b.getId());
                        ps.setInt(2, pos.getProduktId());
                        ps.setString(3, pos.getName());
                        ps.setDouble(4, pos.getEinzelpreis());
                        ps.setInt(5, pos.getMenge());
                        ps.addBatch();
                    }
                    ps.executeBatch();
                }
                con.commit();
                LOG.info("Bestellung " + b.getBestellnummer() + " gespeichert (" + b.getGesamtpreis() + " EUR)");
            } catch (SQLException e) {
                con.rollback();
                throw e;
            }
        } catch (SQLException e) {
            throw new DatenbankFehler("Bestellung konnte nicht gespeichert werden", e);
        }
    }

    /** Bestellhistorie eines Kunden, neueste zuerst. */
    public List<Bestellung> fuerKunde(int kundeId) {
        return liste("WHERE b.kunde_id = ? ORDER BY b.bestellt_am DESC, b.id DESC", kundeId);
    }

    /** Eine Bestellung über ihre Nummer (z. B. "BG-2026-00007"), oder null – für die PDF-Rechnung. */
    public Bestellung findeNummer(String bestellnummer) {
        List<Bestellung> treffer = liste("WHERE b.bestellnummer = ? ORDER BY b.id", bestellnummer);
        return treffer.isEmpty() ? null : treffer.get(0);
    }

    /** Eine Bestellung, oder null. */
    public Bestellung finde(int id) {
        List<Bestellung> treffer = liste("WHERE b.id = ? ORDER BY b.id", id);
        return treffer.isEmpty() ? null : treffer.get(0);
    }

    /**
     * Eine Seite der Bestellungen für den Admin-Bereich, neueste zuerst.
     * @param status Schlüssel wie "versendet", oder leer = alle
     *
     * Weil jede Bestellung mehrere Zeilen (Positionen) hat, darf LIMIT nicht auf den JOIN wirken.
     * Darum werden erst die ids der Seite bestimmt (innere Abfrage) und dann nur diese geladen.
     * Die zusätzliche Klammer "SELECT id FROM (…) AS seite" braucht MySQL, weil es LIMIT
     * direkt in einer IN-Unterabfrage nicht erlaubt.
     */
    public Seite<Bestellung> seite(String status, int nummer) {
        String filter = "(? = '' OR status = ?)";
        String st = status == null ? "" : status;
        int gesamt;
        try (Connection con = Datenbank.verbindung();
             PreparedStatement ps = con.prepareStatement("SELECT COUNT(*) FROM bestellung WHERE " + filter)) {
            ps.setString(1, st);
            ps.setString(2, st);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                gesamt = rs.getInt(1);
            }
        } catch (SQLException e) {
            throw new DatenbankFehler("Bestellungen konnten nicht gezählt werden", e);
        }
        List<Bestellung> eintraege = liste(
            "WHERE b.id IN (SELECT id FROM (SELECT id FROM bestellung WHERE " + filter +
            " ORDER BY bestellt_am DESC, id DESC LIMIT ? OFFSET ?) AS seite) ORDER BY b.bestellt_am DESC, b.id DESC",
            st, st, PRO_SEITE, Seite.versatz(nummer, PRO_SEITE));
        return new Seite<>(eintraege, nummer, PRO_SEITE, gesamt);
    }

    /** Wie viele Bestellungen gibt es je Status? Für die Filter-Leiste im Admin-Bereich. */
    public Map<String, Integer> getAnzahlNachStatus() {
        Map<String, Integer> anzahl = new LinkedHashMap<>();
        for (BestellStatus st : BestellStatus.values()) anzahl.put(st.getSchluessel(), 0);
        try (Connection con = Datenbank.verbindung();
             PreparedStatement ps = con.prepareStatement("SELECT status, COUNT(*) FROM bestellung GROUP BY status");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) anzahl.put(rs.getString(1), rs.getInt(2));
            return anzahl;
        } catch (SQLException e) {
            throw new DatenbankFehler("Bestellungen konnten nicht gezählt werden", e);
        }
    }

    /** Setzt den Status einer Bestellung. @return true, wenn sich etwas geändert hat */
    public boolean statusSetzen(int id, BestellStatus status) {
        try (Connection con = Datenbank.verbindung();
             PreparedStatement ps = con.prepareStatement("UPDATE bestellung SET status = ? WHERE id = ? AND status <> ?")) {
            ps.setString(1, status.getSchluessel());
            ps.setInt(2, id);
            ps.setString(3, status.getSchluessel());
            boolean geaendert = ps.executeUpdate() > 0;
            if (geaendert) LOG.info("Bestellung " + id + ": Status → " + status.getSchluessel());
            return geaendert;
        } catch (SQLException e) {
            throw new DatenbankFehler("Status konnte nicht gespeichert werden", e);
        }
    }

    /**
     * Liest Bestellungen samt Positionen mit EINER Abfrage (JOIN).
     * Jede Ergebniszeile ist eine Position; gehören mehrere Zeilen zur selben Bestellung,
     * hängen wir sie an dasselbe Bestellung-Objekt (gemerkt in einer Map: id → Bestellung).
     */
    private List<Bestellung> liste(String bedingung, Object... werte) {
        String sql = "SELECT b.*, p.produkt_id, p.name AS p_name, p.einzelpreis, p.menge, pr.motiv, pr.kategorie " +
                     "FROM bestellung b JOIN bestellposition p ON p.bestellung_id = b.id " +
                     "JOIN produkt pr ON pr.id = p.produkt_id " + bedingung + ", p.id";
        Map<Integer, Bestellung> nachId = new LinkedHashMap<>();   // LinkedHashMap behält die Reihenfolge
        try (Connection con = Datenbank.verbindung();
             PreparedStatement ps = con.prepareStatement(sql)) {
            for (int i = 0; i < werte.length; i++) ps.setObject(i + 1, werte[i]);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    int id = rs.getInt("id");
                    Bestellung b = nachId.get(id);
                    if (b == null) {               // erste Zeile dieser Bestellung → Kopfdaten lesen
                        b = new Bestellung();
                        b.setId(id);
                        b.setBestellnummer(rs.getString("bestellnummer"));
                        int kundeId = rs.getInt("kunde_id");
                        b.setKundeId(rs.wasNull() ? null : kundeId);   // wasNull(): war die Spalte NULL (Gast)?
                        b.setVorname(rs.getString("vorname"));
                        b.setNachname(rs.getString("nachname"));
                        b.setEmail(rs.getString("email"));
                        b.setTelefon(rs.getString("telefon"));
                        b.setStrasse(rs.getString("strasse"));
                        b.setHausnummer(rs.getString("hausnummer"));
                        b.setPlz(rs.getString("plz"));
                        b.setOrt(rs.getString("ort"));
                        b.setWarenwert(rs.getDouble("warenwert"));
                        b.setVersand(rs.getDouble("versand"));
                        b.setGesamtpreis(rs.getDouble("gesamtpreis"));
                        b.setZahlungsart(rs.getString("zahlungsart"));
                        b.setZahlungsinfo(rs.getString("zahlungsinfo"));
                        b.setBestelltAm(rs.getTimestamp("bestellt_am").toLocalDateTime());
                        BestellStatus st = BestellStatus.aus(rs.getString("status"));
                        b.setStatus(st == null ? BestellStatus.EINGEGANGEN : st);
                        b.setGutscheinCode(rs.getString("gutschein_code"));
                        b.setGutscheinRabatt(rs.getDouble("gutschein_rabatt"));
                        nachId.put(id, b);
                    }
                    b.getPositionen().add(new Position(rs.getInt("produkt_id"), rs.getString("p_name"),
                            rs.getString("motiv"), rs.getDouble("einzelpreis"), rs.getInt("menge"),
                            Steuer.satz(rs.getString("kategorie"), rs.getString("motiv"))));
                }
            }
            return new ArrayList<>(nachId.values());
        } catch (SQLException e) {
            throw new DatenbankFehler("Bestellungen konnten nicht geladen werden", e);
        }
    }
}
