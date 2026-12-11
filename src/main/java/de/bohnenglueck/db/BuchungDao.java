package de.bohnenglueck.db;

import de.bohnenglueck.model.Buchung;
import de.bohnenglueck.model.Seite;
import de.bohnenglueck.model.Termin;
import de.bohnenglueck.model.Workshop;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.time.Year;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Logger;

/**
 * DAO für die Tabelle buchung (Workshop-Buchungen).
 * In der JSP: <jsp:useBean id="buchungen" class="de.bohnenglueck.db.BuchungDao" scope="application" />
 */
public class BuchungDao {

    private static final Logger LOG = Logger.getLogger(BuchungDao.class.getName());

    /** Wird geworfen, wenn zwischen Formular und Bezahlung jemand anderes die letzten Plätze gebucht hat. */
    public static class NichtGenugPlaetze extends Exception {
        private final int frei;
        /** @param frei so viele Plätze sind tatsächlich noch frei (für die Meldung „nur noch 2 Plätze“) */
        public NichtGenugPlaetze(int frei) {
            super("Nur noch " + frei + " Plätze frei");
            this.frei = frei;
        }
        public int getFrei() { return frei; }
    }

    /**
     * Speichert eine bezahlte Buchung und vergibt die Buchungsnummer.
     *
     * Wichtig: Zwei Leute könnten gleichzeitig die letzten Plätze buchen. Darum läuft alles in einer
     * TRANSAKTION: Entweder klappt alles, oder es wird gar nichts gespeichert.
     * "SELECT ... FOR UPDATE" sperrt den Termin, bis die Transaktion fertig ist. Eine zweite
     * Buchung für denselben Termin muss so lange warten und sieht danach die richtigen Restplätze.
     */
    public void speichern(Buchung b) throws NichtGenugPlaetze {
        try (Connection con = Datenbank.verbindung()) {
            con.setAutoCommit(false);    // Transaktion beginnen (ab jetzt erst bei commit() endgültig)
            try {
                // 1. Termin sperren und Plätze zählen
                int maxPersonen;
                try (PreparedStatement ps = con.prepareStatement(
                        "SELECT w.max_personen FROM termin t JOIN workshop w ON w.id = t.workshop_id WHERE t.id = ? FOR UPDATE")) {
                    ps.setInt(1, b.getTermin().getId());
                    try (ResultSet rs = ps.executeQuery()) {
                        if (!rs.next()) throw new SQLException("Termin nicht gefunden");
                        maxPersonen = rs.getInt(1);
                    }
                }
                int gebucht;
                try (PreparedStatement ps = con.prepareStatement(
                        "SELECT COALESCE(SUM(personen), 0) FROM buchung WHERE termin_id = ? AND storniert_am IS NULL")) {
                    ps.setInt(1, b.getTermin().getId());
                    try (ResultSet rs = ps.executeQuery()) {
                        rs.next();
                        gebucht = rs.getInt(1);
                    }
                }
                int frei = maxPersonen - gebucht;
                if (b.getPersonen() > frei) {
                    con.rollback();      // nichts speichern
                    throw new NichtGenugPlaetze(Math.max(0, frei));
                }

                // 2. Buchung eintragen. Die Nummer setzen wir erst danach, weil wir dafür die neue id brauchen.
                String sql = "INSERT INTO buchung (buchungsnummer, termin_id, kunde_id, vorname, nachname, email, telefon, " +
                        "strasse, hausnummer, plz, ort, anmerkungen, personen, einzelpreis, rabatt_prozent, gesamtpreis, " +
                        "zahlungsart, zahlungsinfo) VALUES (UUID(), ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
                // RETURN_GENERATED_KEYS: Wir möchten die von MySQL vergebene id zurückbekommen
                try (PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
                    ps.setInt(1, b.getTermin().getId());
                    if (b.getKundeId() == null) ps.setNull(2, Types.INTEGER); else ps.setInt(2, b.getKundeId());
                    ps.setString(3, b.getVorname());
                    ps.setString(4, b.getNachname());
                    ps.setString(5, b.getEmail());
                    ps.setString(6, b.getTelefon());
                    ps.setString(7, b.getStrasse());
                    ps.setString(8, b.getHausnummer());
                    ps.setString(9, b.getPlz());
                    ps.setString(10, b.getOrt());
                    ps.setString(11, b.getAnmerkungen());
                    ps.setInt(12, b.getPersonen());
                    ps.setDouble(13, b.getEinzelpreis());
                    ps.setInt(14, b.getRabattProzent());
                    ps.setDouble(15, b.getGesamtpreis());
                    ps.setString(16, b.getZahlungsart());
                    ps.setString(17, b.getZahlungsinfo());
                    ps.executeUpdate();
                    try (ResultSet keys = ps.getGeneratedKeys()) {
                        keys.next();
                        b.setId(keys.getInt(1));
                    }
                }

                // 3. Lesbare Buchungsnummer aus Jahr und id, z. B. WS-2026-00012
                b.setBuchungsnummer(String.format("WS-%d-%05d", Year.now().getValue(), b.getId()));
                try (PreparedStatement ps = con.prepareStatement("UPDATE buchung SET buchungsnummer = ? WHERE id = ?")) {
                    ps.setString(1, b.getBuchungsnummer());
                    ps.setInt(2, b.getId());
                    ps.executeUpdate();
                }

                con.commit();            // alles hat geklappt → endgültig speichern
                LOG.info("Buchung " + b.getBuchungsnummer() + " gespeichert (" + b.getPersonen() + " Pers., Termin " + b.getTermin().getId() + ")");
            } catch (SQLException e) {
                con.rollback();          // Fehler → alle Änderungen dieser Transaktion zurücknehmen
                throw e;
            }
        } catch (SQLException e) {
            throw new DatenbankFehler("Buchung konnte nicht gespeichert werden", e);
        }
    }

    public static final int PRO_SEITE = 20;

    /** Eine Seite der Buchungen für den Admin-Bereich. terminId = 0 heißt: alle Termine. */
    public Seite<Buchung> seite(int terminId, int nummer) {
        int gesamt;
        try (Connection con = Datenbank.verbindung();
             PreparedStatement ps = con.prepareStatement("SELECT COUNT(*) FROM buchung WHERE (? = 0 OR termin_id = ?)")) {
            ps.setInt(1, terminId);
            ps.setInt(2, terminId);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                gesamt = rs.getInt(1);
            }
        } catch (SQLException e) {
            throw new DatenbankFehler("Buchungen konnten nicht gezählt werden", e);
        }
        // LIMIT = höchstens so viele Zeilen, OFFSET = so viele vorher überspringen
        List<Buchung> eintraege = liste("WHERE (? = 0 OR b.termin_id = ?) ORDER BY t.datum DESC, b.gebucht_am DESC LIMIT ? OFFSET ?",
                terminId, terminId, PRO_SEITE, Seite.versatz(nummer, PRO_SEITE));
        return new Seite<>(eintraege, nummer, PRO_SEITE, gesamt);
    }

    /** Eine Buchung, oder null. */
    public Buchung finde(int id) {
        List<Buchung> treffer = liste("WHERE b.id = ?", id);
        return treffer.isEmpty() ? null : treffer.get(0);
    }

    /**
     * Storniert eine Buchung. Die Zeile bleibt erhalten (für die Buchhaltung), bekommt aber einen Zeitstempel
     * in storniert_am – damit zählen ihre Plätze nicht mehr (siehe WorkshopDao.TERMIN_SELECT).
     * @param kundeId nur Buchungen dieses Kunden (Kundenkonto), oder null (Admin darf alle)
     * @return true, wenn storniert wurde
     */
    public boolean stornieren(int id, Integer kundeId) {
        String sql = "UPDATE buchung SET storniert_am = NOW() WHERE id = ? AND storniert_am IS NULL" +
                     (kundeId == null ? "" : " AND kunde_id = ?");
        try (Connection con = Datenbank.verbindung();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, id);
            if (kundeId != null) ps.setInt(2, kundeId);
            boolean ok = ps.executeUpdate() > 0;
            if (ok) LOG.info("Buchung " + id + " storniert" + (kundeId == null ? " (Admin)" : " (Kunde " + kundeId + ")"));
            return ok;
        } catch (SQLException e) {
            throw new DatenbankFehler("Buchung konnte nicht storniert werden", e);
        }
    }

    /** Buchungen eines Kundenkontos – für „Mein Konto“. */
    public List<Buchung> fuerKunde(int kundeId) {
        return liste("WHERE b.kunde_id = ? ORDER BY b.gebucht_am DESC", kundeId);
    }

    /** Kennzahlen für den Admin-Bereich: [Anzahl Buchungen, Personen, Umsatz] (nur kommende Termine). */
    public double[] kennzahlen() {
        String sql = "SELECT COUNT(*), COALESCE(SUM(b.personen), 0), COALESCE(SUM(b.gesamtpreis), 0) " +
                     "FROM buchung b JOIN termin t ON t.id = b.termin_id WHERE t.datum >= CURDATE() AND b.storniert_am IS NULL";
        try (Connection con = Datenbank.verbindung();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            rs.next();
            return new double[] { rs.getInt(1), rs.getInt(2), rs.getDouble(3) };
        } catch (SQLException e) {
            throw new DatenbankFehler("Kennzahlen konnten nicht geladen werden", e);
        }
    }

    // ---------- Hilfsmethoden ----------

    /**
     * Gemeinsame Abfrage für alle Buchungslisten: Buchung + Termin + Workshop per JOIN.
     * @param bedingung WHERE/ORDER BY/LIMIT-Teil mit ?-Platzhaltern
     * @param werte die Werte für die Platzhalter, der Reihe nach
     */
    private List<Buchung> liste(String bedingung, int... werte) {
        // Spalten, die in mehreren Tabellen gleich heißen (id, name ...), bekommen mit AS einen eigenen Namen
        String sql = "SELECT b.*, t.id AS t_id, t.datum, t.uhrzeit, w.id AS w_id, w.name AS w_name, " +
                     "w.beschreibung AS w_beschreibung, w.dauer AS w_dauer, w.level AS w_level, w.max_personen AS w_max " +
                     "FROM buchung b " +
                     "JOIN termin t ON t.id = b.termin_id JOIN workshop w ON w.id = t.workshop_id " + bedingung;
        List<Buchung> liste = new ArrayList<>();
        try (Connection con = Datenbank.verbindung();
             PreparedStatement ps = con.prepareStatement(sql)) {
            for (int i = 0; i < werte.length; i++) ps.setInt(i + 1, werte[i]);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) liste.add(buchungAus(rs));
            }
            return liste;
        } catch (SQLException e) {
            throw new DatenbankFehler("Buchungen konnten nicht geladen werden", e);
        }
    }

    /** Macht aus der aktuellen Zeile des ResultSets ein Buchung-Objekt (inkl. Termin und Workshop). */
    private Buchung buchungAus(ResultSet rs) throws SQLException {
        Buchung b = new Buchung();
        b.setId(rs.getInt("id"));
        b.setBuchungsnummer(rs.getString("buchungsnummer"));
        int kundeId = rs.getInt("kunde_id");
        b.setKundeId(rs.wasNull() ? null : kundeId);   // wasNull(): war der letzte Wert NULL?
        b.setVorname(rs.getString("vorname"));
        b.setNachname(rs.getString("nachname"));
        b.setEmail(rs.getString("email"));
        b.setTelefon(rs.getString("telefon"));
        b.setStrasse(rs.getString("strasse"));
        b.setHausnummer(rs.getString("hausnummer"));
        b.setPlz(rs.getString("plz"));
        b.setOrt(rs.getString("ort"));
        b.setAnmerkungen(rs.getString("anmerkungen"));
        b.setPersonen(rs.getInt("personen"));
        b.setZahlungsart(rs.getString("zahlungsart"));
        b.setZahlungsinfo(rs.getString("zahlungsinfo"));
        b.setGebuchtAm(rs.getTimestamp("gebucht_am").toLocalDateTime());
        java.sql.Timestamp storno = rs.getTimestamp("storniert_am");
        b.setStorniertAm(storno == null ? null : storno.toLocalDateTime());
        // Als Preis nehmen wir den gespeicherten Einzelpreis zum Zeitpunkt der Buchung
        Workshop w = new Workshop(rs.getInt("w_id"), rs.getString("w_name"), rs.getString("w_beschreibung"),
                rs.getString("w_dauer"), rs.getString("w_level"), rs.getInt("w_max"), rs.getDouble("einzelpreis"));
        b.setTermin(new Termin(rs.getInt("t_id"), rs.getDate("datum").toLocalDate(), w, rs.getString("uhrzeit"), 0));
        return b;
    }
}
