package de.bohnenglueck.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.bohnenglueck.db.BewertungDao;
import de.bohnenglueck.db.ProduktDao;
import de.bohnenglueck.model.Kunde;
import de.bohnenglueck.model.Produkt;
import org.junit.jupiter.api.Test;

/** Tests für die Spam-Regel: Nur verifizierte Käufer erscheinen sofort. */
class BewertungServiceTest {

    /** Attrappe: merkt sich, ob die letzte Bewertung freigegeben gespeichert wurde. Kunde 1 hat Produkt 7 gekauft. */
    static class FalscheBewertungen extends BewertungDao {
        Boolean zuletztFreigegeben;
        @Override public boolean hatGekauft(int kundeId, int produktId) { return kundeId == 1 && produktId == 7; }
        @Override public void speichern(int produktId, Integer kundeId, String name, int sterne, String text, boolean freigegeben) {
            zuletztFreigegeben = freigegeben;
        }
    }

    /** Attrappe: nur Produkt 7 gibt es. */
    static class FalscheProdukte extends ProduktDao {
        @Override public Produkt finde(int id) {
            if (id != 7) return null;
            Produkt p = new Produkt("bohnen", "Glücksbohne", "", 18.90, "tuete");
            p.setId(7);
            return p;
        }
    }

    private static Kunde kunde(int id) {
        Kunde k = new Kunde();
        k.setId(id);
        return k;
    }

    private final FalscheBewertungen dao = new FalscheBewertungen();
    private final BewertungService service = new BewertungService(dao, new FalscheProdukte());

    @Test
    void kaeuferErscheintSofort() throws GeschaeftsFehler {
        assertTrue(service.bewerten(7, kunde(1), "Laura", 5, "Super"));
        assertEquals(true, dao.zuletztFreigegeben);
    }

    @Test
    void gastUndNichtKaeuferWartenAufFreigabe() throws GeschaeftsFehler {
        assertFalse(service.bewerten(7, null, "Gast", 5, ""));
        assertEquals(false, dao.zuletztFreigegeben);
        assertFalse(service.bewerten(7, kunde(2), "Kundin", 4, ""));
    }

    @Test
    void ungueltigeEingaben() {
        assertThrows(GeschaeftsFehler.class, () -> service.bewerten(7, null, "Gast", 6, ""));
        assertThrows(GeschaeftsFehler.class, () -> service.bewerten(7, null, " ", 5, ""));
        assertThrows(GeschaeftsFehler.class, () -> service.bewerten(99, null, "Gast", 5, ""));
    }
}
