package de.bohnenglueck.model;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import org.junit.jupiter.api.Test;

/** Tests für die Mehrwertsteuer: Steuersätze, Herausrechnen aus dem Bruttopreis, Aufteilung bei gemischtem Warenkorb. */
class SteuerTest {

    private static Position pos(double preis, int menge, double satz) {
        return new Position(1, "Test", "tuete", preis, menge, satz);
    }

    private static double summeBrutto(List<Steuer.Zeile> zeilen) {
        return Math.round(zeilen.stream().mapToDouble(Steuer.Zeile::getBrutto).sum() * 100) / 100.0;
    }

    @Test
    void steuersatzNachKategorie() {
        assertEquals(7, Steuer.satz("bohnen", "tuete"));
        assertEquals(7, Steuer.satz("abo", "abo"));                 // Kaffee-Abo, Geschenkbox: Lebensmittel
        assertEquals(19, Steuer.satz("zubehoer", "tasse"));
        assertEquals(19, Steuer.satz("merch", "hoodie"));
        assertEquals(0, Steuer.satz("abo", "gutschein"));           // Wertgutschein: nicht steuerbar
    }

    @Test
    void steuerAusBruttoHerausrechnen() {
        assertEquals(0.70, Steuer.enthalten(10.70, 7));             // 10,70 = 10,00 netto + 0,70 Steuer
        assertEquals(1.90, Steuer.enthalten(11.90, 19));
        assertEquals(1.64, Steuer.enthalten(25.00, 7));             // 1,6355 … → gerundet 1,64
    }

    @Test
    void gemischterWarenkorbGetrenntNachSaetzen() {
        // 2 × Bohnen à 12,90 (7 %) und eine Tasse 14,90 (19 %), ohne Versand und Rabatt
        List<Steuer.Zeile> z = Steuer.aufteilen(List.of(pos(12.90, 2, 7), pos(14.90, 1, 19)), 0, 0);
        assertEquals(2, z.size());
        assertEquals(7, z.get(0).getSatz());                        // aufsteigend sortiert
        assertEquals(25.80, z.get(0).getBrutto());
        assertEquals(1.69, z.get(0).getSteuer());
        assertEquals(24.11, z.get(0).getNetto());
        assertEquals(2.38, z.get(1).getSteuer());
    }

    @Test
    void versandUndRabattAnteiligSummeStimmtAufDenCent() {
        // 10,00 € (7 %) + 15,00 € (19 %), 2,50 € Rabatt, 4,90 € Versand → Endbetrag 27,40 €
        List<Steuer.Zeile> z = Steuer.aufteilen(List.of(pos(10.00, 1, 7), pos(15.00, 1, 19)), 2.50, 4.90);
        assertEquals(27.40, summeBrutto(z));
        assertEquals(10.96, z.get(0).getBrutto());                  // 40 % von (−2,50 + 4,90) dazu: 10 + 0,96
        assertEquals(16.44, z.get(1).getBrutto());                  // Rest
    }

    @Test
    void gutscheinOhneSteuer() {
        List<Steuer.Zeile> z = Steuer.aufteilen(List.of(pos(15.00, 1, 0)), 0, 4.90);
        assertEquals(0, z.get(0).getSteuer());
        assertEquals(19.90, z.get(0).getBrutto());
    }

    @Test
    void leererWarenkorbOhneZeilen() {
        assertEquals(0, Steuer.aufteilen(List.of(), 0, 0).size());
    }

    @Test
    void grundpreisProKilo() {
        Produkt p = new Produkt("bohnen", "Kenia", "", 12.90, "tuete");
        p.setFuellmengeGramm(250);
        assertEquals(51.60, p.getGrundpreis());
        p.setFuellmengeGramm(0);
        assertEquals(0, p.getGrundpreis());                          // z. B. Tasse: kein Grundpreis
    }
}
