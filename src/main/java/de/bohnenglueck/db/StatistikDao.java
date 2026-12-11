package de.bohnenglueck.db;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Auswertungen für die Statistik im Admin-Bereich (admin/statistik.jsp).
 * Nur lesende SQL-Abfragen mit GROUP BY, SUM und COUNT – stornierte Bestellungen und Buchungen zählen nicht.
 */
public class StatistikDao {

    /** Ein Balken: Beschriftung, Wert und Länge im Verhältnis zum größten Wert (0–100 %). */
    public static class Balken {
        private final String text;
        private final double wert;
        private final String zusatz;
        private int anteil;

        /** @param zusatz kleiner Text unter der Beschriftung, z. B. „12 Stück“ */
        public Balken(String text, double wert, String zusatz) {
            this.text = text;
            this.wert = wert;
            this.zusatz = zusatz;
        }

        public String getText() { return text; }
        public double getWert() { return wert; }
        public String getZusatz() { return zusatz; }
        /** Länge des Balkens in Prozent – der größte Balken ist 100 %. */
        public int getAnteil() { return anteil; }
    }

    /** Setzt bei allen Balken den Anteil relativ zum größten Wert. */
    private static List<Balken> skalieren(List<Balken> liste) {
        double max = liste.stream().mapToDouble(Balken::getWert).max().orElse(0);
        for (Balken b : liste) b.anteil = max <= 0 ? 0 : (int) Math.round(b.wert * 100 / max);
        return liste;
    }

    /**
     * Umsatz der letzten 6 Monate (Shop + Workshops zusammen), ältester Monat zuerst.
     * Monate ohne Umsatz erscheinen mit 0, damit keine Lücke in der Zeitachse entsteht.
     */
    public List<Balken> getUmsatzProMonat() {
        YearMonth jetzt = YearMonth.now();
        Map<YearMonth, double[]> monate = new LinkedHashMap<>();   // Monat → {Shop, Workshops}
        for (int i = 5; i >= 0; i--) monate.put(jetzt.minusMonths(i), new double[2]);
        String ab = jetzt.minusMonths(5).atDay(1).toString();
        summen("SELECT DATE_FORMAT(bestellt_am, '%Y-%m'), SUM(gesamtpreis) FROM bestellung "
                + "WHERE status <> 'storniert' AND bestellt_am >= ? GROUP BY 1", ab, monate, 0);
        summen("SELECT DATE_FORMAT(gebucht_am, '%Y-%m'), SUM(gesamtpreis) FROM buchung "
                + "WHERE storniert_am IS NULL AND gebucht_am >= ? GROUP BY 1", ab, monate, 1);
        DateTimeFormatter f = DateTimeFormatter.ofPattern("MMMM yyyy", Locale.GERMANY);
        List<Balken> liste = new ArrayList<>();
        monate.forEach((m, w) -> liste.add(new Balken(m.format(f), Math.round((w[0] + w[1]) * 100) / 100.0,
                String.format(Locale.GERMANY, "Shop %.2f € · Workshops %.2f €", w[0], w[1]))));
        return skalieren(liste);
    }

    /** Die 5 meistverkauften Produkte (nach Stückzahl). */
    public List<Balken> getTopProdukte() {
        List<Balken> liste = new ArrayList<>();
        String sql = "SELECT p.name, SUM(p.menge) AS stueck, SUM(p.menge * p.einzelpreis) AS umsatz "
                + "FROM bestellposition p JOIN bestellung b ON b.id = p.bestellung_id "
                + "WHERE b.status <> 'storniert' GROUP BY p.produkt_id, p.name ORDER BY stueck DESC, umsatz DESC LIMIT 5";
        try (Connection con = Datenbank.verbindung();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                liste.add(new Balken(rs.getString("name"), rs.getInt("stueck"),
                        String.format(Locale.GERMANY, "%.2f € Umsatz", rs.getDouble("umsatz"))));
            }
            return skalieren(liste);
        } catch (SQLException e) {
            throw new DatenbankFehler("Statistik konnte nicht geladen werden", e);
        }
    }

    /** Einzelne Kennzahlen: Kunden, Bestellungen, aktive Buchungen, kommende Reservierungen, offene Bewertungen. */
    public Map<String, Long> getZahlen() {
        Map<String, Long> zahlen = new LinkedHashMap<>();
        String[][] abfragen = {
            {"kunden", "SELECT COUNT(*) FROM kunde"},
            {"bestellungen", "SELECT COUNT(*) FROM bestellung WHERE status <> 'storniert'"},
            {"buchungen", "SELECT COUNT(*) FROM buchung WHERE storniert_am IS NULL"},
            {"reservierungen", "SELECT COUNT(*) FROM reservierung WHERE storniert_am IS NULL AND datum >= CURDATE()"},
            {"offeneBewertungen", "SELECT COUNT(*) FROM bewertung WHERE NOT freigegeben"},
        };
        try (Connection con = Datenbank.verbindung()) {
            for (String[] a : abfragen) {
                try (PreparedStatement ps = con.prepareStatement(a[1]); ResultSet rs = ps.executeQuery()) {
                    rs.next();
                    zahlen.put(a[0], rs.getLong(1));
                }
            }
            return zahlen;
        } catch (SQLException e) {
            throw new DatenbankFehler("Statistik konnte nicht geladen werden", e);
        }
    }

    /** Führt eine Monats-Summen-Abfrage aus und trägt die Werte in Spalte spalte der Map ein. */
    private static void summen(String sql, String ab, Map<YearMonth, double[]> monate, int spalte) {
        try (Connection con = Datenbank.verbindung();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, ab);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    double[] werte = monate.get(YearMonth.parse(rs.getString(1)));
                    if (werte != null) werte[spalte] = rs.getDouble(2);
                }
            }
        } catch (SQLException e) {
            throw new DatenbankFehler("Statistik konnte nicht geladen werden", e);
        }
    }
}
