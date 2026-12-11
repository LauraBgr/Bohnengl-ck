package de.bohnenglueck.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import de.bohnenglueck.db.BestellungDao;
import de.bohnenglueck.db.GutscheinDao;
import de.bohnenglueck.db.ProduktDao;
import de.bohnenglueck.model.Gutschein;
import de.bohnenglueck.model.Produkt;
import de.bohnenglueck.model.Warenkorb;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

/** Tests für den BestellService mit Attrappen statt Datenbank. */
class BestellServiceTest {

    private static Produkt produkt(int id, double preis, boolean aktiv) {
        Produkt p = new Produkt("bohnen", "Bohne " + id, "", preis, "tuete");
        p.setId(id);
        p.setAktiv(aktiv);
        return p;
    }

    /** Attrappe: Produkte aus einer festen Liste. */
    static class FalscheProdukte extends ProduktDao {
        final Map<Integer, Produkt> alle = Map.of(1, produkt(1, 12.90, true), 2, produkt(2, 9.90, false));
        @Override public Produkt finde(int id) { return alle.get(id); }
    }

    /** Attrappe: genau ein Gutschein „KAFFEE5“ (5 € ab 25 €). */
    static class FalscheGutscheine extends GutscheinDao {
        @Override public Gutschein finde(String code) {
            if (!"KAFFEE5".equalsIgnoreCase(code)) return null;
            Gutschein g = new Gutschein();
            g.setCode("KAFFEE5");
            g.setBetrag(5.0);
            g.setMindestwert(25);
            return g;
        }
    }

    private final BestellService service = new BestellService(new FalscheProdukte(), new FalscheGutscheine(), new BestellungDao());

    @Test
    void preisKommtAusDerDatenbankNichtAusDemFormular() throws GeschaeftsFehler {
        Warenkorb korb = new Warenkorb();
        service.inDenWarenkorb(korb, 1, 2);
        assertEquals(25.80, korb.getWarenwert());
    }

    @Test
    void ausgeblendetesProduktKannNichtGekauftWerden() {
        assertThrows(GeschaeftsFehler.class, () -> service.inDenWarenkorb(new Warenkorb(), 2, 1));
        assertThrows(GeschaeftsFehler.class, () -> service.inDenWarenkorb(new Warenkorb(), 99, 1));
    }

    @Test
    void gutscheinMitMindestwert() throws GeschaeftsFehler {
        Warenkorb korb = new Warenkorb();
        service.inDenWarenkorb(korb, 1, 1);                                        // 12,90 €
        assertThrows(GeschaeftsFehler.class, () -> service.gutscheinEinloesen(korb, "KAFFEE5"));
        assertNull(korb.getGutschein());
        service.inDenWarenkorb(korb, 1, 1);                                        // 25,80 €
        service.gutscheinEinloesen(korb, "kaffee5");                               // Groß/klein egal
        assertEquals(5.0, korb.getRabatt());
        assertThrows(GeschaeftsFehler.class, () -> service.gutscheinEinloesen(korb, "GIBTSNICHT"));
    }

    @Test
    void inzwischenAusgeblendeteArtikelFliegenVorDerKasseRaus() {
        Warenkorb korb = new Warenkorb();
        korb.hinzufuegen(produkt(1, 12.90, true), 1);
        korb.hinzufuegen(produkt(2, 9.90, true), 1);    // war beim Hinzufügen noch sichtbar
        assertEquals(List.of("Bohne 2"), service.warenkorbAktualisieren(korb));
        assertEquals(1, korb.getPositionen().size());
    }

    @Test
    void unbekannterStatusWirdAbgelehnt() {
        assertThrows(GeschaeftsFehler.class, () -> service.statusAendern(1, "hacker"));
    }
}
