package de.bohnenglueck.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.time.LocalDate;
import org.junit.jupiter.api.Test;

/** Tests für die Regeln eines Gutscheins. */
class GutscheinTest {

    private static final LocalDate HEUTE = LocalDate.of(2026, 11, 6);

    private static Gutschein prozent(int p) {
        Gutschein g = new Gutschein();
        g.setCode("TEST");
        g.setProzent(p);
        return g;
    }

    @Test
    void gueltigerGutscheinHatKeinProblem() {
        assertNull(prozent(10).pruefen(50, HEUTE));
    }

    @Test
    void deaktiviert() {
        Gutschein g = prozent(10);
        g.setAktiv(false);
        assertNotNull(g.pruefen(50, HEUTE));
    }

    @Test
    void amLetztenTagNochGueltigDanachNicht() {
        Gutschein g = prozent(10);
        g.setGueltigBis(HEUTE);
        assertNull(g.pruefen(50, HEUTE));
        assertNotNull(g.pruefen(50, HEUTE.plusDays(1)));
    }

    @Test
    void hoechstzahlErreicht() {
        Gutschein g = prozent(10);
        g.setMaxEinloesungen(3);
        g.setEingeloest(3);
        assertNotNull(g.pruefen(50, HEUTE));
    }

    @Test
    void prozentWirdAufCentGerundet() {
        assertEquals(1.29, prozent(10).rabattFuer(12.90));
        assertEquals(2.07, prozent(15).rabattFuer(13.80));
    }

    @Test
    void festerBetragNieHoeherAlsWarenwert() {
        Gutschein g = new Gutschein();
        g.setBetrag(20.0);
        assertEquals(9.90, g.rabattFuer(9.90));   // sonst würde die Bestellung negativ
    }

    @Test
    void wertText() {
        assertEquals("10 %", prozent(10).getWert());
        Gutschein g = new Gutschein();
        g.setBetrag(5.0);
        assertEquals("5,00 €", g.getWert());
    }
}
