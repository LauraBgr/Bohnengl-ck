package de.bohnenglueck.model;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;
import java.util.TreeMap;

/**
 * Mehrwertsteuer (Umsatzsteuer) für den Shop.
 *
 * Rechtlicher Hintergrund (Deutschland, Verkauf an Privatkunden):
 *  - Preise im Shop sind Endpreise INKLUSIVE Mehrwertsteuer (Preisangabenverordnung) – „inkl. MwSt.“.
 *  - Auf der Rechnung müssen Nettobetrag, Steuersatz und Steuerbetrag getrennt nach Steuersätzen stehen (§ 14 UStG).
 *
 * Bohnenglück hat drei Fälle:
 *  -  7 % (ermäßigt): Kaffeebohnen, Kaffee-Abo und Geschenkbox – Lebensmittel (Anlage 2 zum UStG)
 *  - 19 % (Regelsatz): Zubehör und Merch (Tassen, Mühle, Hoodie …) sowie Workshops (Dienstleistung)
 *  -  0 %: Wertgutschein. Er ist ein „Mehrzweckgutschein“ (§ 3 Abs. 15 UStG): Beim Verkauf steht noch nicht fest,
 *          wofür er eingelöst wird. Steuer fällt erst beim Einlösen an, der Verkauf selbst ist nicht steuerbar.
 *
 * Vereinfachung: Der Satz wird aus der Kategorie abgeleitet (statt pro Produkt in der Datenbank gespeichert).
 */
public final class Steuer {

    public static final double ERMAESSIGT = 7.0;
    public static final double REGELSATZ = 19.0;
    public static final double KEINE = 0.0;

    private Steuer() { }   // nur statische Methoden, keine Objekte

    /** Steuersatz eines Produkts aus Kategorie und Motiv (Motiv „gutschein“ = Wertgutschein). */
    public static double satz(String kategorie, String motiv) {
        if ("gutschein".equals(motiv)) return KEINE;
        if ("bohnen".equals(kategorie) || "abo".equals(kategorie)) return ERMAESSIGT;
        return REGELSATZ;
    }

    /** Enthaltene Steuer in einem Bruttobetrag: brutto × satz / (100 + satz), z. B. 10,70 € bei 7 % → 0,70 €. */
    public static double enthalten(double brutto, double satz) {
        return runden(brutto * satz / (100 + satz));
    }

    /**
     * Teilt den Endbetrag einer Bestellung nach Steuersätzen auf.
     *
     * Rabatt (Gutschein-Code) und Versand gehören zu den Waren und werden deshalb anteilig auf die Steuersätze
     * verteilt – im Verhältnis der Warenwerte. Beispiel: 60 % der Waren zu 7 %, 40 % zu 19 % → vom Versand
     * gelten 60 % als 7-%-Umsatz und 40 % als 19-%-Umsatz.
     *
     * @return eine Zeile pro Steuersatz (aufsteigend); die Bruttobeträge ergeben zusammen den Endbetrag
     */
    public static List<Zeile> aufteilen(List<Position> positionen, double rabatt, double versand) {
        // 1. Warenwert pro Steuersatz sammeln (TreeMap: sortiert nach Satz)
        TreeMap<Double, Double> waren = new TreeMap<>();
        double gesamt = 0;
        for (Position p : positionen) {
            waren.merge(p.getMwstSatz(), p.getSumme(), Double::sum);
            gesamt += p.getSumme();
        }
        List<Zeile> zeilen = new ArrayList<>();
        if (gesamt <= 0) return zeilen;

        // 2. Rabatt und Versand anteilig verteilen. Der letzte Satz bekommt den Rest,
        //    damit sich Rundungscents nicht addieren und die Summe exakt stimmt.
        double endbetrag = runden(gesamt - rabatt + versand);
        double verteilt = 0;
        int i = 0;
        for (var e : waren.entrySet()) {
            boolean letzter = ++i == waren.size();
            double anteil = e.getValue() / gesamt;
            double brutto = letzter ? runden(endbetrag - verteilt)
                                    : runden(e.getValue() - rabatt * anteil + versand * anteil);
            verteilt += brutto;
            // 3. Steuer aus dem Bruttobetrag herausrechnen
            double steuer = enthalten(brutto, e.getKey());
            zeilen.add(new Zeile(e.getKey(), brutto, steuer));
        }
        return zeilen;
    }

    /** Auf Cent runden. */
    static double runden(double betrag) { return Math.round(betrag * 100) / 100.0; }

    /** Eine Zeile der Steueraufstellung, z. B. „7 %: brutto 32,10 €, netto 30,00 €, Steuer 2,10 €“. */
    public static class Zeile implements Serializable {
        private static final long serialVersionUID = 1L;
        private final double satz, brutto, steuer;

        public Zeile(double satz, double brutto, double steuer) {
            this.satz = satz;
            this.brutto = brutto;
            this.steuer = steuer;
        }

        public double getSatz() { return satz; }
        /** Satz als ganze Zahl für die Anzeige („7“ statt „7.0“). */
        public int getSatzText() { return (int) satz; }
        public double getBrutto() { return brutto; }
        public double getSteuer() { return steuer; }
        public double getNetto() { return runden(brutto - steuer); }
    }
}
