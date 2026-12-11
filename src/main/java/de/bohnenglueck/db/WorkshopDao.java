package de.bohnenglueck.db;

import de.bohnenglueck.model.Termin;
import de.bohnenglueck.model.Workshop;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * DAO für die Tabellen workshop und termin.
 * In der JSP: <jsp:useBean id="workshops" class="de.bohnenglueck.db.WorkshopDao" scope="application" />
 */
public class WorkshopDao {

    /**
     * Termine mit Workshop-Daten und Anzahl der gebuchten Personen.
     * JOIN holt den passenden Workshop, LEFT JOIN die Buchungen (auch wenn es noch keine gibt),
     * SUM addiert die Personen aller Buchungen eines Termins.
     */
    static final String TERMIN_SELECT =
        "SELECT t.id AS t_id, t.datum, t.uhrzeit, w.*, COALESCE(SUM(b.personen), 0) AS gebucht " +
        "FROM termin t JOIN workshop w ON w.id = t.workshop_id " +
        // Stornierte Buchungen belegen keine Plätze mehr
        "LEFT JOIN buchung b ON b.termin_id = t.id AND b.storniert_am IS NULL ";
    static final String TERMIN_GRUPPE = "GROUP BY t.id, w.id ";

    /** Alle Workshop-Angebote. */
    public List<Workshop> getWorkshops() {
        List<Workshop> liste = new ArrayList<>();
        try (Connection con = Datenbank.verbindung();
             PreparedStatement ps = con.prepareStatement("SELECT * FROM workshop ORDER BY id");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) liste.add(workshopAus(rs));
            return liste;
        } catch (SQLException e) {
            throw new DatenbankFehler("Workshops konnten nicht geladen werden", e);
        }
    }

    /** Kommende Termine (ab heute), nach Datum sortiert – für die öffentliche Seite. */
    public List<Termin> getTermine() {
        return termine(TERMIN_SELECT + "WHERE t.datum >= CURDATE() " + TERMIN_GRUPPE + "ORDER BY t.datum, t.uhrzeit");
    }

    /** Alle Termine inklusive vergangener (neueste zuerst) – für den Admin-Bereich. */
    public List<Termin> getAlleTermine() {
        return termine(TERMIN_SELECT + TERMIN_GRUPPE + "ORDER BY t.datum DESC, t.uhrzeit");
    }

    /** Ein Termin mit aktuellen freien Plätzen, oder null. */
    public Termin findeTermin(int id) {
        try (Connection con = Datenbank.verbindung();
             PreparedStatement ps = con.prepareStatement(TERMIN_SELECT + "WHERE t.id = ? " + TERMIN_GRUPPE)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? terminAus(rs) : null;
            }
        } catch (SQLException e) {
            throw new DatenbankFehler("Termin konnte nicht geladen werden", e);
        }
    }

    /** Legt einen neuen Workshop an (Admin-Bereich). */
    public void neuerWorkshop(String name, String beschreibung, String dauer, String level, double preis, int maxPersonen) {
        String sql = "INSERT INTO workshop (name, beschreibung, dauer, level, preis, max_personen) VALUES (?, ?, ?, ?, ?, ?)";
        try (Connection con = Datenbank.verbindung();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, name);
            ps.setString(2, beschreibung);
            ps.setString(3, dauer);
            ps.setString(4, level);
            ps.setDouble(5, preis);
            ps.setInt(6, maxPersonen);
            ps.executeUpdate();          // executeUpdate für INSERT, UPDATE und DELETE
        } catch (SQLException e) {
            throw new DatenbankFehler("Workshop konnte nicht gespeichert werden", e);
        }
    }

    /** Legt einen neuen Termin für einen vorhandenen Workshop an (Admin-Bereich). */
    public void neuerTermin(int workshopId, LocalDate datum, String uhrzeit) {
        try (Connection con = Datenbank.verbindung();
             PreparedStatement ps = con.prepareStatement("INSERT INTO termin (workshop_id, datum, uhrzeit) VALUES (?, ?, ?)")) {
            ps.setInt(1, workshopId);
            ps.setDate(2, Date.valueOf(datum));   // java.sql.Date ist der JDBC-Typ für SQL-DATE
            ps.setString(3, uhrzeit);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DatenbankFehler("Termin konnte nicht gespeichert werden", e);
        }
    }

    // ---------- Hilfsmethoden (auch von BuchungDao benutzt) ----------

    /** Führt eine Termin-Abfrage aus (TERMIN_SELECT + Bedingung) und liefert die Termine. */
    private List<Termin> termine(String sql) {
        List<Termin> liste = new ArrayList<>();
        try (Connection con = Datenbank.verbindung();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) liste.add(terminAus(rs));
            return liste;
        } catch (SQLException e) {
            throw new DatenbankFehler("Termine konnten nicht geladen werden", e);
        }
    }

    /** Macht aus einer Ergebniszeile ein Workshop-Objekt. */
    static Workshop workshopAus(ResultSet rs) throws SQLException {
        return new Workshop(rs.getInt("id"), rs.getString("name"), rs.getString("beschreibung"),
                rs.getString("dauer"), rs.getString("level"), rs.getInt("max_personen"), rs.getDouble("preis"));
    }

    /** Macht aus einer Ergebniszeile einen Termin; „gebucht“ ist die Summe der belegten Plätze aus dem JOIN. */
    static Termin terminAus(ResultSet rs) throws SQLException {
        return new Termin(rs.getInt("t_id"), rs.getDate("datum").toLocalDate(), workshopAus(rs),
                rs.getString("uhrzeit"), rs.getInt("gebucht"));
    }
}
