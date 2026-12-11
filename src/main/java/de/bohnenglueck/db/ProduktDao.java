package de.bohnenglueck.db;

import de.bohnenglueck.model.Produkt;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * DAO (Data Access Object) für die Tabelle produkt: Alle SQL-Befehle für Produkte stehen hier.
 *
 * Die JSP-Seiten holen sich ein Objekt dieser Klasse mit
 *   <jsp:useBean id="produkte" class="de.bohnenglueck.db.ProduktDao" scope="application" />
 * und rufen die Methoden direkt per EL auf. Seit EL 2.2 darf man dabei auch Parameter übergeben:
 *   ${produkte.neuheiten}                          → getNeuheiten()
 *   ${produkte.suche(param.q, param.kat, param.sort)} → suche(...)
 */
public class ProduktDao {

    /**
     * Grundabfrage: alle Spalten des Produkts plus Durchschnitt und Anzahl der Bewertungen.
     * LEFT JOIN = auch Produkte ohne Bewertung kommen mit (dann ist AVG null → COALESCE macht 0 daraus).
     * GROUP BY fasst alle Bewertungen eines Produkts zu einer Zeile zusammen.
     */
    private static final String SELECT =
        "SELECT p.*, COALESCE(AVG(b.sterne), 0) AS schnitt, COUNT(b.id) AS anzahl " +
        // Nur freigegebene Bewertungen zählen für den Durchschnitt (siehe BewertungService)
        "FROM produkt p LEFT JOIN bewertung b ON b.produkt_id = p.id AND b.freigegeben ";

    /**
     * Erlaubte Sortierungen. Spaltennamen kann man in SQL nicht als ?-Parameter einsetzen.
     * Darum nehmen wir NIE direkt den Text aus der URL, sondern nur Werte aus dieser festen Liste
     * (sonst wäre SQL-Injection möglich).
     */
    private static final Map<String, String> SORTIERUNGEN = Map.of(
        "preis-auf", "p.preis ASC",
        "preis-ab", "p.preis DESC",
        "roest-hell", "p.roestgrad = 0, p.roestgrad ASC",    // Produkte ohne Röstgrad ans Ende
        "roest-dunkel", "p.roestgrad DESC",
        "bewertung", "schnitt DESC, anzahl DESC",
        "name", "p.name ASC"
    );

    /** Nur Produkte mit Etikett (Neu, Bestseller …) – für „Die Neuheiten“ auf der Startseite. */
    public List<Produkt> getNeuheiten() {
        return liste(SELECT + "WHERE p.aktiv AND p.etikett IS NOT NULL GROUP BY p.id ORDER BY p.sortierung");
    }

    /** Alle Bohnensorten – für das Kaffee-Quiz. */
    public List<Produkt> getBohnen() {
        return liste(SELECT + "WHERE p.aktiv AND p.kategorie = 'bohnen' GROUP BY p.id ORDER BY p.sortierung");
    }

    /**
     * Suche, Filter und Sortierung für die Shop-Seite.
     * @param suchtext   Teil von Name, Beschreibung oder Herkunft (leer = alles)
     * @param kategorie  bohnen, abo, zubehoer, merch (leer = alle)
     * @param sortierung Schlüssel aus SORTIERUNGEN (leer oder unbekannt = Standard-Reihenfolge)
     */
    public List<Produkt> suche(String suchtext, String kategorie, String sortierung) {
        // PreparedStatement mit ? als Platzhalter: Die Werte werden sicher eingesetzt (Schutz vor SQL-Injection)
        String sql = SELECT +
            "WHERE p.aktiv AND (? = '' OR p.kategorie = ?) " +
            "AND (? = '' OR p.name LIKE ? OR p.beschreibung LIKE ? OR p.herkunft LIKE ?) " +
            "GROUP BY p.id ORDER BY " + SORTIERUNGEN.getOrDefault(sortierung, "p.sortierung") + ", p.sortierung";
        String kat = kategorie == null ? "" : kategorie.trim();
        String text = suchtext == null ? "" : suchtext.trim();
        String muster = "%" + text + "%";   // % = beliebige Zeichen davor und danach

        try (Connection con = Datenbank.verbindung();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, kat);
            ps.setString(2, kat);
            ps.setString(3, text);
            ps.setString(4, muster);
            ps.setString(5, muster);
            ps.setString(6, muster);
            return lesen(ps);
        } catch (SQLException e) {
            throw new DatenbankFehler("Produkte konnten nicht geladen werden", e);
        }
    }

    /** Alle Produkte für den Admin-Bereich, auch ausgeblendete (die stehen am Ende). */
    public List<Produkt> getAlleFuerAdmin() {
        return liste(SELECT + "GROUP BY p.id ORDER BY p.aktiv DESC, FIELD(p.kategorie, 'bohnen', 'abo', 'zubehoer', 'merch'), p.sortierung");
    }

    /**
     * Speichert ein Produkt aus dem Admin-Bereich: neu (id = 0) oder geändert (id > 0).
     * Neue Produkte kommen im Shop ans Ende (höchste Sortierung + 1).
     */
    public void speichern(Produkt p) {
        String spalten = "kategorie = ?, name = ?, beschreibung = ?, preis = ?, preis_zusatz = ?, motiv = ?, herkunft = ?, " +
                         "roestgrad = ?, etikett = ?, bild_text = ?, aroma = ?, zubereitung = ?, koffeinfrei = ?";
        String sql = p.getId() == 0
            // INSERT … SELECT: Werte plus die nächste freie Sortiernummer in einem Befehl
            ? "INSERT INTO produkt (kategorie, name, beschreibung, preis, preis_zusatz, motiv, herkunft, roestgrad, etikett, " +
              "bild_text, aroma, zubereitung, koffeinfrei, sortierung) " +
              "SELECT ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, COALESCE(MAX(sortierung), 0) + 1 FROM produkt"
            : "UPDATE produkt SET " + spalten + " WHERE id = ?";
        try (Connection con = Datenbank.verbindung();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, p.getKategorie());
            ps.setString(2, p.getName());
            ps.setString(3, p.getBeschreibung());
            ps.setDouble(4, p.getPreis());
            ps.setString(5, p.getPreisZusatz());
            ps.setString(6, p.getMotiv());
            ps.setString(7, leerAlsNull(p.getHerkunft()));
            ps.setInt(8, p.getRoestgrad());
            ps.setString(9, leerAlsNull(p.getEtikett()));
            ps.setString(10, p.getBildText());
            ps.setString(11, leerAlsNull(p.getAroma()));
            ps.setString(12, leerAlsNull(p.getZubereitung()));
            ps.setBoolean(13, p.isKoffeinfrei());
            if (p.getId() != 0) ps.setInt(14, p.getId());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DatenbankFehler("Produkt konnte nicht gespeichert werden", e);
        }
    }

    /** Blendet ein Produkt im Shop aus (false) oder wieder ein (true). Gelöscht wird nie: Alte Bestellungen verweisen darauf. */
    public void setAktiv(int id, boolean aktiv) {
        try (Connection con = Datenbank.verbindung();
             PreparedStatement ps = con.prepareStatement("UPDATE produkt SET aktiv = ? WHERE id = ?")) {
            ps.setBoolean(1, aktiv);
            ps.setInt(2, id);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DatenbankFehler("Produkt konnte nicht geändert werden", e);
        }
    }

    /** Leere Formularfelder als NULL speichern, damit Abfragen wie „etikett IS NOT NULL“ (Neuheiten) stimmen. */
    private static String leerAlsNull(String s) {
        return s == null || s.isBlank() ? null : s;
    }

    /**
     * Mehrere sichtbare Produkte mit EINER Abfrage (WHERE id IN (?, ?, …)), in der Reihenfolge der ids.
     * Für „Zuletzt angesehen“. Vorher wurde jedes Produkt einzeln geladen (bei 4 Produkten 4 Abfragen).
     */
    public List<Produkt> finde(List<Integer> ids) {
        if (ids.isEmpty()) return List.of();
        String platzhalter = String.join(", ", java.util.Collections.nCopies(ids.size(), "?"));   // "?, ?, ?"
        try (Connection con = Datenbank.verbindung();
             PreparedStatement ps = con.prepareStatement(SELECT + "WHERE p.aktiv AND p.id IN (" + platzhalter + ") GROUP BY p.id")) {
            for (int i = 0; i < ids.size(); i++) ps.setInt(i + 1, ids.get(i));
            List<Produkt> treffer = lesen(ps);
            // Die Datenbank liefert in beliebiger Reihenfolge – wieder nach der Liste ids sortieren
            treffer.sort(java.util.Comparator.comparingInt(p -> ids.indexOf(p.getId())));
            return treffer;
        } catch (SQLException e) {
            throw new DatenbankFehler("Produkte konnten nicht geladen werden", e);
        }
    }

    /**
     * Die Wunschliste eines Kunden mit EINER Abfrage: Produkte per JOIN mit der Tabelle wunschliste,
     * zuletzt gemerkte zuerst. Vorher: erst die ids holen, dann jedes Produkt einzeln (N+1 Abfragen).
     */
    public List<Produkt> wunschliste(int kundeId) {
        String sql = SELECT + "JOIN wunschliste w ON w.produkt_id = p.id " +
                     "WHERE w.kunde_id = ? AND p.aktiv GROUP BY p.id ORDER BY MAX(w.gemerkt_am) DESC";
        try (Connection con = Datenbank.verbindung();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, kundeId);
            return lesen(ps);
        } catch (SQLException e) {
            throw new DatenbankFehler("Wunschliste konnte nicht geladen werden", e);
        }
    }

    /** Ein einzelnes Produkt, oder null, wenn es die Nummer nicht gibt. */
    public Produkt finde(int id) {
        try (Connection con = Datenbank.verbindung();
             PreparedStatement ps = con.prepareStatement(SELECT + "WHERE p.id = ? GROUP BY p.id")) {
            ps.setInt(1, id);
            List<Produkt> treffer = lesen(ps);
            return treffer.isEmpty() ? null : treffer.get(0);
        } catch (SQLException e) {
            throw new DatenbankFehler("Produkt konnte nicht geladen werden", e);
        }
    }

    // ---------- Hilfsmethoden ----------

    /** Führt eine Abfrage ohne Parameter aus und liefert die Produkte. */
    private List<Produkt> liste(String sql) {
        try (Connection con = Datenbank.verbindung();
             PreparedStatement ps = con.prepareStatement(sql)) {
            return lesen(ps);
        } catch (SQLException e) {
            throw new DatenbankFehler("Produkte konnten nicht geladen werden", e);
        }
    }

    /** Führt die Abfrage aus und macht aus jeder Ergebniszeile ein Produkt-Objekt. */
    private List<Produkt> lesen(PreparedStatement ps) throws SQLException {
        List<Produkt> liste = new ArrayList<>();
        try (ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {           // next() springt zur nächsten Zeile, false = keine mehr
                Produkt p = new Produkt(
                    rs.getString("kategorie"), rs.getString("name"), rs.getString("beschreibung"),
                    rs.getDouble("preis"), rs.getString("preis_zusatz"), rs.getString("motiv"),
                    rs.getString("herkunft"), rs.getInt("roestgrad"), rs.getString("etikett"));
                p.mitBildText(rs.getString("bild_text"));
                p.setId(rs.getInt("id"));
                p.setAroma(rs.getString("aroma"));
                p.setZubereitung(rs.getString("zubereitung"));
                p.setKoffeinfrei(rs.getBoolean("koffeinfrei"));
                p.setSterne(rs.getDouble("schnitt"));
                p.setAnzahlBewertungen(rs.getInt("anzahl"));
                p.setAktiv(rs.getBoolean("aktiv"));
                p.setFuellmengeGramm(rs.getInt("fuellmenge_g"));   // NULL in der Datenbank → 0
                liste.add(p);
            }
        }
        return liste;
    }
}
