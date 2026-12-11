package de.bohnenglueck.db;

import de.bohnenglueck.model.Kunde;
import de.bohnenglueck.util.Passwort;
import de.bohnenglueck.util.Token;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.SQLIntegrityConstraintViolationException;
import java.sql.Statement;
import java.util.logging.Logger;

/** DAO für die Tabellen kunde und admin: Registrieren, Einloggen, Daten ändern. */
public class KundeDao {

    private static final Logger LOG = Logger.getLogger(KundeDao.class.getName());

    /** So lange ist ein Link aus der „Passwort vergessen“-Mail gültig. */
    public static final int RESET_GUELTIG_MINUTEN = 60;

    /** Ergebnis einer Passwort-Anfrage: das Token (kommt in den Link der Mail) und der Kunde. */
    public record ResetAnfrage(String token, Kunde kunde) { }

    /**
     * Legt ein neues Kundenkonto an. Das Passwort wird vorher gehasht.
     * @return false, wenn es die E-Mail-Adresse schon gibt
     */
    public boolean registrieren(Kunde k, String passwort) {
        String sql = "INSERT INTO kunde (vorname, nachname, email, passwort_hash, telefon, strasse, hausnummer, plz, ort) " +
                     "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)";
        try (Connection con = Datenbank.verbindung();
             PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, k.getVorname());
            ps.setString(2, k.getNachname());
            ps.setString(3, k.getEmail().toLowerCase());
            ps.setString(4, Passwort.hashen(passwort));
            ps.setString(5, k.getTelefon());
            ps.setString(6, k.getStrasse());
            ps.setString(7, k.getHausnummer());
            ps.setString(8, k.getPlz());
            ps.setString(9, k.getOrt());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                keys.next();
                k.setId(keys.getInt(1));
            }
            return true;
        } catch (SQLIntegrityConstraintViolationException e) {
            return false;   // UNIQUE-Regel der Spalte email verletzt → Adresse schon registriert
        } catch (SQLException e) {
            throw new DatenbankFehler("Konto konnte nicht angelegt werden", e);
        }
    }

    /** Prüft E-Mail und Passwort. @return den Kunden, oder null, wenn etwas nicht stimmt */
    public Kunde login(String email, String passwort) {
        try (Connection con = Datenbank.verbindung();
             PreparedStatement ps = con.prepareStatement("SELECT * FROM kunde WHERE email = ?")) {
            ps.setString(1, email.toLowerCase());
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next() || !Passwort.pruefen(passwort, rs.getString("passwort_hash"))) {
                    return null;    // E-Mail unbekannt ODER Passwort falsch – wir verraten nicht, was davon
                }
                Kunde k = new Kunde();
                k.setId(rs.getInt("id"));
                k.setVorname(rs.getString("vorname"));
                k.setNachname(rs.getString("nachname"));
                k.setEmail(rs.getString("email"));
                k.setTelefon(rs.getString("telefon"));
                k.setStrasse(rs.getString("strasse"));
                k.setHausnummer(rs.getString("hausnummer"));
                k.setPlz(rs.getString("plz"));
                k.setOrt(rs.getString("ort"));
                return k;
            }
        } catch (SQLException e) {
            throw new DatenbankFehler("Login fehlgeschlagen", e);
        }
    }

    /** Speichert geänderte Kontaktdaten (die E-Mail bleibt gleich). */
    public void aktualisieren(Kunde k) {
        String sql = "UPDATE kunde SET vorname = ?, nachname = ?, telefon = ?, strasse = ?, hausnummer = ?, plz = ?, ort = ? WHERE id = ?";
        try (Connection con = Datenbank.verbindung();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, k.getVorname());
            ps.setString(2, k.getNachname());
            ps.setString(3, k.getTelefon());
            ps.setString(4, k.getStrasse());
            ps.setString(5, k.getHausnummer());
            ps.setString(6, k.getPlz());
            ps.setString(7, k.getOrt());
            ps.setInt(8, k.getId());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DatenbankFehler("Daten konnten nicht gespeichert werden", e);
        }
    }

    /** Login für den Geschäftsführer-Bereich. */
    public boolean adminLogin(String benutzername, String passwort) {
        try (Connection con = Datenbank.verbindung();
             PreparedStatement ps = con.prepareStatement("SELECT passwort_hash FROM admin WHERE benutzername = ?")) {
            ps.setString(1, benutzername);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() && Passwort.pruefen(passwort, rs.getString(1));
            }
        } catch (SQLException e) {
            throw new DatenbankFehler("Admin-Login fehlgeschlagen", e);
        }
    }
    /**
     * Löscht ein Kundenkonto (DSGVO Art. 17, „Recht auf Löschung“) in EINER Transaktion.
     *
     * Bestellungen und Buchungen werden NICHT gelöscht: Rechnungsdaten muss ein Händler aufbewahren
     * (§ 147 AO, bis zu 10 Jahre). Sie verlieren nur die Verbindung zum Konto (kunde_id = NULL).
     * Wunschliste und Passwort-Links verschwinden automatisch (ON DELETE CASCADE in der Datenbank).
     */
    public void loeschen(int kundeId) {
        try (Connection con = Datenbank.verbindung()) {
            con.setAutoCommit(false);
            try {
                for (String tabelle : new String[] { "bestellung", "buchung", "reservierung", "bewertung" }) {
                    // Tabellenname fest im Code (nie aus einer Eingabe) – deshalb ist das Zusammensetzen hier sicher
                    try (PreparedStatement ps = con.prepareStatement("UPDATE " + tabelle + " SET kunde_id = NULL WHERE kunde_id = ?")) {
                        ps.setInt(1, kundeId);
                        ps.executeUpdate();
                    }
                }
                try (PreparedStatement ps = con.prepareStatement("DELETE FROM kunde WHERE id = ?")) {
                    ps.setInt(1, kundeId);
                    ps.executeUpdate();
                }
                con.commit();
                LOG.info("Kundenkonto " + kundeId + " gelöscht");
            } catch (SQLException e) {
                con.rollback();
                throw e;
            }
        } catch (SQLException e) {
            throw new DatenbankFehler("Konto konnte nicht gelöscht werden", e);
        }
    }

    // ---------------------------------------------------------------------------------------
    // Passwort vergessen
    //
    // Ablauf: Zufalls-Token erzeugen → nur dessen SHA-256-Hash speichern → Token per Mail als Link
    // verschicken → beim Klick Hash vergleichen. Wer die Datenbank liest, kann mit den Hashes nichts anfangen.
    // ---------------------------------------------------------------------------------------

    /**
     * Legt ein neues Token an, falls es ein Konto mit dieser E-Mail gibt.
     * @return die Anfrage, oder null, wenn die Adresse unbekannt ist
     */
    public ResetAnfrage resetAnfordern(String email) {
        try (Connection con = Datenbank.verbindung()) {
            Kunde k;
            try (PreparedStatement ps = con.prepareStatement("SELECT id, vorname, email FROM kunde WHERE email = ?")) {
                ps.setString(1, email.toLowerCase());
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) return null;
                    k = new Kunde();
                    k.setId(rs.getInt("id"));
                    k.setVorname(rs.getString("vorname"));
                    k.setEmail(rs.getString("email"));
                }
            }
            // Alte Tokens dieses Kunden löschen: Es gilt immer nur der neueste Link
            try (PreparedStatement ps = con.prepareStatement("DELETE FROM passwort_reset WHERE kunde_id = ? OR gueltig_bis < NOW()")) {
                ps.setInt(1, k.getId());
                ps.executeUpdate();
            }
            String token = Token.neu();
            try (PreparedStatement ps = con.prepareStatement(
                    "INSERT INTO passwort_reset (token_hash, kunde_id, gueltig_bis) VALUES (?, ?, NOW() + INTERVAL ? MINUTE)")) {
                ps.setString(1, Token.sha256(token));
                ps.setInt(2, k.getId());
                ps.setInt(3, RESET_GUELTIG_MINUTEN);
                ps.executeUpdate();
            }
            LOG.info("Passwort-Link angefordert für Kunde " + k.getId());
            return new ResetAnfrage(token, k);
        } catch (SQLException e) {
            throw new DatenbankFehler("Passwort-Anfrage fehlgeschlagen", e);
        }
    }

    /** Ist das Token aus dem Link (noch) gültig? */
    public boolean resetGueltig(String token) {
        if (token == null || token.isBlank()) return false;
        try (Connection con = Datenbank.verbindung();
             PreparedStatement ps = con.prepareStatement("SELECT 1 FROM passwort_reset WHERE token_hash = ? AND gueltig_bis > NOW()")) {
            ps.setString(1, Token.sha256(token));
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        } catch (SQLException e) {
            throw new DatenbankFehler("Passwort-Link konnte nicht geprüft werden", e);
        }
    }

    /**
     * Setzt ein neues Passwort, wenn das Token gültig ist, und löscht das Token danach
     * (ein Link funktioniert nur einmal).
     * @return true, wenn es geklappt hat
     */
    public boolean passwortZuruecksetzen(String token, String neuesPasswort) {
        try (Connection con = Datenbank.verbindung()) {
            con.setAutoCommit(false);
            try {
                int kundeId;
                try (PreparedStatement ps = con.prepareStatement(
                        "SELECT kunde_id FROM passwort_reset WHERE token_hash = ? AND gueltig_bis > NOW() FOR UPDATE")) {
                    ps.setString(1, Token.sha256(token));
                    try (ResultSet rs = ps.executeQuery()) {
                        if (!rs.next()) {
                            con.rollback();
                            return false;
                        }
                        kundeId = rs.getInt(1);
                    }
                }
                try (PreparedStatement ps = con.prepareStatement("UPDATE kunde SET passwort_hash = ? WHERE id = ?")) {
                    ps.setString(1, Passwort.hashen(neuesPasswort));
                    ps.setInt(2, kundeId);
                    ps.executeUpdate();
                }
                try (PreparedStatement ps = con.prepareStatement("DELETE FROM passwort_reset WHERE kunde_id = ?")) {
                    ps.setInt(1, kundeId);
                    ps.executeUpdate();
                }
                con.commit();
                LOG.info("Passwort zurückgesetzt für Kunde " + kundeId);
                return true;
            } catch (SQLException e) {
                con.rollback();
                throw e;
            }
        } catch (SQLException e) {
            throw new DatenbankFehler("Passwort konnte nicht geändert werden", e);
        }
    }
}
