package de.bohnenglueck.db;

import de.bohnenglueck.model.Bewertung;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;

/**
 * DAO für die Tabelle bewertung.
 * In der JSP: ${bewertungen.fuerProdukt(produkt.id)}
 */
public class BewertungDao {

    /** Alle FREIGEGEBENEN Bewertungen eines Produkts, neueste zuerst (für die Produktseite). */
    public List<Bewertung> fuerProdukt(int produktId) {
        List<Bewertung> liste = new ArrayList<>();
        try (Connection con = Datenbank.verbindung();
             PreparedStatement ps = con.prepareStatement(
                 "SELECT name, sterne, text, erstellt_am FROM bewertung WHERE produkt_id = ? AND freigegeben " +
                 "ORDER BY erstellt_am DESC, id DESC")) {
            ps.setInt(1, produktId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    liste.add(new Bewertung(rs.getString("name"), rs.getInt("sterne"), rs.getString("text"),
                            rs.getTimestamp("erstellt_am").toLocalDateTime()));
                }
            }
            return liste;
        } catch (SQLException e) {
            throw new DatenbankFehler("Bewertungen konnten nicht geladen werden", e);
        }
    }

    /** Bewertungen, die auf Freigabe warten – für den Admin-Bereich, älteste zuerst. */
    public List<Bewertung> getOffene() {
        List<Bewertung> liste = new ArrayList<>();
        try (Connection con = Datenbank.verbindung();
             PreparedStatement ps = con.prepareStatement(
                 "SELECT b.*, p.name AS produkt_name FROM bewertung b JOIN produkt p ON p.id = b.produkt_id " +
                 "WHERE NOT b.freigegeben ORDER BY b.erstellt_am, b.id");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                Bewertung bw = new Bewertung(rs.getString("name"), rs.getInt("sterne"), rs.getString("text"),
                        rs.getTimestamp("erstellt_am").toLocalDateTime());
                bw.setId(rs.getInt("id"));
                bw.setProduktId(rs.getInt("produkt_id"));
                bw.setProduktName(rs.getString("produkt_name"));
                liste.add(bw);
            }
            return liste;
        } catch (SQLException e) {
            throw new DatenbankFehler("Bewertungen konnten nicht geladen werden", e);
        }
    }

    /**
     * Hat dieser Kunde das Produkt schon einmal bestellt (und nicht storniert)?
     * Dann ist die Bewertung ein „verifizierter Kauf“ und wird sofort freigegeben.
     */
    public boolean hatGekauft(int kundeId, int produktId) {
        try (Connection con = Datenbank.verbindung();
             PreparedStatement ps = con.prepareStatement(
                 "SELECT 1 FROM bestellung b JOIN bestellposition p ON p.bestellung_id = b.id " +
                 "WHERE b.kunde_id = ? AND p.produkt_id = ? AND b.status <> 'storniert' LIMIT 1")) {
            ps.setInt(1, kundeId);
            ps.setInt(2, produktId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        } catch (SQLException e) {
            throw new DatenbankFehler("Bestellungen konnten nicht geprüft werden", e);
        }
    }

    /** Speichert eine neue Bewertung. kundeId darf null sein (Bewertung ohne Konto). */
    public void speichern(int produktId, Integer kundeId, String name, int sterne, String text, boolean freigegeben) {
        try (Connection con = Datenbank.verbindung();
             PreparedStatement ps = con.prepareStatement(
                 "INSERT INTO bewertung (produkt_id, kunde_id, name, sterne, text, freigegeben) VALUES (?, ?, ?, ?, ?, ?)")) {
            ps.setInt(1, produktId);
            if (kundeId == null) ps.setNull(2, Types.INTEGER); else ps.setInt(2, kundeId);
            ps.setString(3, name);
            ps.setInt(4, sterne);
            ps.setString(5, text);
            ps.setBoolean(6, freigegeben);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DatenbankFehler("Bewertung konnte nicht gespeichert werden", e);
        }
    }

    /** Bewertung freigeben (im Admin-Bereich). @return true, wenn es sie gab */
    public boolean freigeben(int id) {
        return aendern("UPDATE bewertung SET freigegeben = TRUE WHERE id = ?", id);
    }

    /** Bewertung löschen, z. B. Spam (im Admin-Bereich). @return true, wenn es sie gab */
    public boolean loeschen(int id) {
        return aendern("DELETE FROM bewertung WHERE id = ?", id);
    }

    /** Führt einen UPDATE oder DELETE mit der id als einzigem Parameter aus. */
    private boolean aendern(String sql, int id) {
        try (Connection con = Datenbank.verbindung();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, id);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new DatenbankFehler("Bewertung konnte nicht geändert werden", e);
        }
    }
}
