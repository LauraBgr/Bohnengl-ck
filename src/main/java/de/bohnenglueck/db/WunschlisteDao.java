package de.bohnenglueck.db;

import de.bohnenglueck.model.Produkt;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;

/**
 * DAO für die Tabelle wunschliste (n:m zwischen kunde und produkt).
 * In der JSP: ${wunschliste.fuerKunde(sessionScope.kunde.id)}
 */
public class WunschlisteDao {

    private final ProduktDao produkte = new ProduktDao();

    /** Merkt ein Produkt vor. INSERT IGNORE: Ist es schon drauf, passiert einfach nichts. */
    public void hinzufuegen(int kundeId, int produktId) {
        aendern("INSERT IGNORE INTO wunschliste (kunde_id, produkt_id) VALUES (?, ?)", kundeId, produktId);
    }

    /** Nimmt ein Produkt von der Wunschliste. */
    public void entfernen(int kundeId, int produktId) {
        aendern("DELETE FROM wunschliste WHERE kunde_id = ? AND produkt_id = ?", kundeId, produktId);
    }

    /** Steht das Produkt auf der Wunschliste? Für das Herz auf der Produktseite. */
    public boolean enthaelt(int kundeId, int produktId) {
        try (Connection con = Datenbank.verbindung();
             PreparedStatement ps = con.prepareStatement("SELECT 1 FROM wunschliste WHERE kunde_id = ? AND produkt_id = ?")) {
            ps.setInt(1, kundeId);
            ps.setInt(2, produktId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        } catch (SQLException e) {
            throw new DatenbankFehler("Wunschliste konnte nicht geladen werden", e);
        }
    }

    /** Alle gemerkten Produkte eines Kunden, zuletzt gemerkte zuerst (eine Abfrage, siehe ProduktDao.wunschliste). */
    public List<Produkt> fuerKunde(int kundeId) {
        return produkte.wunschliste(kundeId);
    }

    /** Führt einen INSERT oder DELETE mit Kunde und Produkt als Parameter aus (gemeinsamer Code für hinzufügen/entfernen). */
    private void aendern(String sql, int kundeId, int produktId) {
        try (Connection con = Datenbank.verbindung();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, kundeId);
            ps.setInt(2, produktId);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DatenbankFehler("Wunschliste konnte nicht geändert werden", e);
        }
    }
}
