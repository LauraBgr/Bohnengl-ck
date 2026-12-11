package de.bohnenglueck.db;

import de.bohnenglueck.model.Reservierung;
import de.bohnenglueck.model.Tisch;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Time;
import java.sql.Timestamp;
import java.sql.Types;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.Year;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Logger;

/**
 * DAO für die Tabellen tisch und reservierung.
 * Welcher Tisch frei ist, entscheidet Tisch.freierTisch (Model) – hier stehen nur die SQL-Befehle.
 */
public class ReservierungDao {

    private static final Logger LOG = Logger.getLogger(ReservierungDao.class.getName());

    /** Zu dieser Zeit ist für die Personenzahl kein Tisch mehr frei. */
    public static class KeinTischFrei extends Exception {
        /** Erzeugt die Exception; der ReservierungService macht daraus eine Meldung für den Gast. */
        public KeinTischFrei() { super("Kein Tisch frei"); }
    }

    /** Alle Tische, kleinste zuerst. */
    public List<Tisch> getTische() {
        try (Connection con = Datenbank.verbindung()) {
            return tische(con, false);
        } catch (SQLException e) {
            throw new DatenbankFehler("Tische konnten nicht geladen werden", e);
        }
    }

    /** Uhrzeiten, zu denen für so viele Personen noch ein Tisch frei ist. */
    public List<LocalTime> freieZeiten(LocalDate datum, int personen) {
        List<LocalTime> frei = new ArrayList<>();
        try (Connection con = Datenbank.verbindung()) {
            List<Tisch> tische = tische(con, false);
            List<Reservierung> belegt = amTag(con, datum);
            for (LocalTime zeit : Reservierung.zeitfenster(datum, LocalDateTime.now())) {
                if (Tisch.freierTisch(tische, belegt, zeit, personen) != null) frei.add(zeit);
            }
            return frei;
        } catch (SQLException e) {
            throw new DatenbankFehler("Freie Zeiten konnten nicht geladen werden", e);
        }
    }

    /**
     * Reserviert einen Tisch. Transaktion: Die Tische werden mit FOR UPDATE gesperrt, damit zwei Gäste,
     * die gleichzeitig reservieren, nicht denselben Tisch bekommen (wie bei den Workshop-Plätzen).
     */
    public void reservieren(Reservierung r) throws KeinTischFrei {
        try (Connection con = Datenbank.verbindung()) {
            con.setAutoCommit(false);
            try {
                List<Tisch> tische = tische(con, true);
                Tisch tisch = Tisch.freierTisch(tische, amTag(con, r.getDatum()), r.getUhrzeit(), r.getPersonen());
                if (tisch == null) {
                    con.rollback();
                    throw new KeinTischFrei();
                }
                r.setTischId(tisch.getId());
                r.setTischName(tisch.getName());

                String sql = "INSERT INTO reservierung (nummer, tisch_id, kunde_id, datum, uhrzeit, personen, vorname, nachname, " +
                             "email, telefon, anmerkungen) VALUES (UUID(), ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
                try (PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
                    ps.setInt(1, tisch.getId());
                    if (r.getKundeId() == null) ps.setNull(2, Types.INTEGER); else ps.setInt(2, r.getKundeId());
                    ps.setDate(3, Date.valueOf(r.getDatum()));
                    ps.setTime(4, Time.valueOf(r.getUhrzeit()));
                    ps.setInt(5, r.getPersonen());
                    ps.setString(6, r.getVorname());
                    ps.setString(7, r.getNachname());
                    ps.setString(8, r.getEmail());
                    ps.setString(9, r.getTelefon());
                    ps.setString(10, r.getAnmerkungen());
                    ps.executeUpdate();
                    try (ResultSet keys = ps.getGeneratedKeys()) {
                        keys.next();
                        r.setId(keys.getInt(1));
                    }
                }
                r.setNummer(String.format("TR-%d-%05d", Year.now().getValue(), r.getId()));
                try (PreparedStatement ps = con.prepareStatement("UPDATE reservierung SET nummer = ? WHERE id = ?")) {
                    ps.setString(1, r.getNummer());
                    ps.setInt(2, r.getId());
                    ps.executeUpdate();
                }
                con.commit();
                LOG.info("Reservierung " + r.getNummer() + ": " + r.getPersonen() + " Pers. am " + r.getDatum() + " " + r.getUhrzeit() + ", " + tisch.getName());
            } catch (SQLException e) {
                con.rollback();
                throw e;
            }
        } catch (SQLException e) {
            throw new DatenbankFehler("Reservierung konnte nicht gespeichert werden", e);
        }
    }

    /** Reservierungen eines Tages für den Admin-Bereich (inkl. stornierter). */
    public List<Reservierung> fuerTag(LocalDate datum) {
        return liste("WHERE r.datum = ? ORDER BY r.uhrzeit, t.name", Date.valueOf(datum));
    }

    /** Reservierungen eines Kundenkontos, kommende zuerst. */
    public List<Reservierung> fuerKunde(int kundeId) {
        return liste("WHERE r.kunde_id = ? ORDER BY r.datum DESC, r.uhrzeit DESC", kundeId);
    }

    /** Eine Reservierung, oder null, wenn es die Nummer nicht gibt. */
    public Reservierung finde(int id) {
        List<Reservierung> treffer = liste("WHERE r.id = ?", id);
        return treffer.isEmpty() ? null : treffer.get(0);
    }

    /** Eine Reservierung über ihre Nummer (für den REST-Service), oder null. */
    public Reservierung findeNummer(String nummer) {
        List<Reservierung> treffer = liste("WHERE r.nummer = ?", nummer);
        return treffer.isEmpty() ? null : treffer.get(0);
    }

    /** Storniert eine Reservierung. kundeId = null: Admin darf jede stornieren. */
    public boolean stornieren(int id, Integer kundeId) {
        String sql = "UPDATE reservierung SET storniert_am = NOW() WHERE id = ? AND storniert_am IS NULL" +
                     (kundeId == null ? "" : " AND kunde_id = ?");
        try (Connection con = Datenbank.verbindung();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, id);
            if (kundeId != null) ps.setInt(2, kundeId);
            boolean ok = ps.executeUpdate() > 0;
            if (ok) LOG.info("Reservierung " + id + " storniert");
            return ok;
        } catch (SQLException e) {
            throw new DatenbankFehler("Reservierung konnte nicht storniert werden", e);
        }
    }

    // ---------- Hilfsmethoden ----------

    /**
     * Alle Tische, kleinste zuerst.
     * @param sperren true = mit FOR UPDATE sperren (nur innerhalb der Reservierungs-Transaktion)
     */
    private List<Tisch> tische(Connection con, boolean sperren) throws SQLException {
        List<Tisch> liste = new ArrayList<>();
        try (PreparedStatement ps = con.prepareStatement("SELECT * FROM tisch ORDER BY plaetze, id" + (sperren ? " FOR UPDATE" : ""));
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                liste.add(new Tisch(rs.getInt("id"), rs.getString("name"), rs.getInt("plaetze"), rs.getString("bereich")));
            }
        }
        return liste;
    }

    /** Nicht stornierte Reservierungen eines Tages (für die Belegung). */
    private List<Reservierung> amTag(Connection con, LocalDate datum) throws SQLException {
        List<Reservierung> liste = new ArrayList<>();
        try (PreparedStatement ps = con.prepareStatement(
                "SELECT r.*, t.name AS tisch_name FROM reservierung r JOIN tisch t ON t.id = r.tisch_id " +
                "WHERE r.datum = ? AND r.storniert_am IS NULL")) {
            ps.setDate(1, Date.valueOf(datum));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) liste.add(aus(rs));
            }
        }
        return liste;
    }

    /** Gemeinsame Abfrage für Reservierungslisten (mit Tischnamen per JOIN). */
    private List<Reservierung> liste(String bedingung, Object wert) {
        String sql = "SELECT r.*, t.name AS tisch_name FROM reservierung r JOIN tisch t ON t.id = r.tisch_id " + bedingung;
        List<Reservierung> liste = new ArrayList<>();
        try (Connection con = Datenbank.verbindung();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setObject(1, wert);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) liste.add(aus(rs));
            }
            return liste;
        } catch (SQLException e) {
            throw new DatenbankFehler("Reservierungen konnten nicht geladen werden", e);
        }
    }

    /** Macht aus einer Ergebniszeile ein Reservierung-Objekt. */
    private static Reservierung aus(ResultSet rs) throws SQLException {
        Reservierung r = new Reservierung();
        r.setId(rs.getInt("id"));
        r.setNummer(rs.getString("nummer"));
        r.setTischId(rs.getInt("tisch_id"));
        r.setTischName(rs.getString("tisch_name"));
        int kundeId = rs.getInt("kunde_id");
        r.setKundeId(rs.wasNull() ? null : kundeId);
        r.setDatum(rs.getDate("datum").toLocalDate());
        r.setUhrzeit(rs.getTime("uhrzeit").toLocalTime());
        r.setPersonen(rs.getInt("personen"));
        r.setVorname(rs.getString("vorname"));
        r.setNachname(rs.getString("nachname"));
        r.setEmail(rs.getString("email"));
        r.setTelefon(rs.getString("telefon"));
        r.setAnmerkungen(rs.getString("anmerkungen"));
        Timestamp storno = rs.getTimestamp("storniert_am");
        r.setStorniertAm(storno == null ? null : storno.toLocalDateTime());
        return r;
    }
}
