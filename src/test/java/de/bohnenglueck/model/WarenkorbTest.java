package de.bohnenglueck.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Tests für den Warenkorb: Mengen, Versandkosten und Gutscheine.
 * JUnit ruft jede Methode mit @Test auf. assertEquals(erwartet, tatsächlich) schlägt fehl, wenn die Werte
 * nicht gleich sind – dann bricht "mvn package" ab und es entsteht keine WAR-Datei.
 */
class WarenkorbTest {

    private static Produkt produkt(int id, double preis) {
        Produkt p = new Produkt("bohnen", "Testbohne " + id, "lecker", preis, "tuete");
        p.setId(id);
        return p;
    }

    @Test
    @DisplayName("Gleiches Produkt zweimal: Menge wird addiert, keine zweite Zeile")
    void mengeWirdAddiert() {
        Warenkorb korb = new Warenkorb();
        korb.hinzufuegen(produkt(1, 10.0), 1);
        korb.hinzufuegen(produkt(1, 10.0), 2);
        assertEquals(1, korb.getPositionen().size());
        assertEquals(3, korb.getAnzahl());
    }

    @Test
    @DisplayName("Höchstens 20 Stück pro Artikel")
    void hoechstmenge() {
        Warenkorb korb = new Warenkorb();
        korb.hinzufuegen(produkt(1, 1.0), 50);
        assertEquals(Warenkorb.MAX_MENGE, korb.getAnzahl());
    }

    @Test
    @DisplayName("Menge 0 entfernt den Artikel")
    void mengeNullEntfernt() {
        Warenkorb korb = new Warenkorb();
        korb.hinzufuegen(produkt(1, 5.0), 2);
        korb.aendern(1, 0);
        assertTrue(korb.isLeer());
    }

    @Test
    @DisplayName("Unter 30 € kostet der Versand 4,90 €")
    void versandUnter30() {
        Warenkorb korb = new Warenkorb();
        korb.hinzufuegen(produkt(1, 12.90), 2);   // 25,80 €
        assertEquals(4.90, korb.getVersand());
        assertEquals(30.70, korb.getGesamtpreis());
        assertEquals(4.20, korb.getFehltBisVersandfrei());
    }

    @Test
    @DisplayName("Ab genau 30 € ist der Versand kostenlos")
    void versandfreiAb30() {
        Warenkorb korb = new Warenkorb();
        korb.hinzufuegen(produkt(1, 15.00), 2);   // 30,00 €
        assertEquals(0.0, korb.getVersand());
        assertEquals(30.00, korb.getGesamtpreis());
    }

    @Test
    @DisplayName("Leerer Warenkorb: keine Versandkosten")
    void leerOhneVersand() {
        assertEquals(0.0, new Warenkorb().getVersand());
    }

    @Test
    @DisplayName("Prozent-Gutschein wird vom Warenwert abgezogen, Versand richtet sich nach dem Wert vorher")
    void prozentGutschein() {
        Warenkorb korb = new Warenkorb();
        korb.hinzufuegen(produkt(1, 20.00), 2);   // 40 €
        Gutschein g = new Gutschein();
        g.setCode("WILLKOMMEN10");
        g.setProzent(10);
        korb.setGutschein(g);
        assertEquals(4.00, korb.getRabatt());
        assertEquals(0.0, korb.getVersand());     // 40 € ≥ 30 € → versandfrei, obwohl nach Rabatt nur 36 €
        assertEquals(36.00, korb.getGesamtpreis());
    }

    @Test
    @DisplayName("Mindestwert unterschritten: Gutschein bleibt drin, gibt aber keinen Rabatt")
    void mindestwertUnterschritten() {
        Warenkorb korb = new Warenkorb();
        korb.hinzufuegen(produkt(1, 10.00), 1);
        Gutschein g = new Gutschein();
        g.setCode("KAFFEE5");
        g.setBetrag(5.0);
        g.setMindestwert(25);
        korb.setGutschein(g);
        assertNotNull(korb.getGutscheinProblem());
        assertEquals(0.0, korb.getRabatt());
        assertEquals(14.90, korb.getGesamtpreis());

        korb.aendern(1, 3);                       // jetzt 30 € → Gutschein gilt
        assertNull(korb.getGutscheinProblem());
        assertEquals(5.0, korb.getRabatt());
        assertEquals(25.00, korb.getGesamtpreis());
    }

    @Test
    @DisplayName("Leeren entfernt auch den Gutschein")
    void leerenEntferntGutschein() {
        Warenkorb korb = new Warenkorb();
        korb.hinzufuegen(produkt(1, 10.00), 1);
        Gutschein g = new Gutschein();
        g.setProzent(10);
        korb.setGutschein(g);
        korb.leeren();
        assertNull(korb.getGutschein());
    }
}
