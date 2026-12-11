package de.bohnenglueck.quiz;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.bohnenglueck.model.Produkt;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

/** Tests für die Auswertung des Kaffee-Quiz. */
class KaffeeQuizTest {

    private static Produkt bohne(int id, String name, int roestgrad, String aroma, String zubereitung, boolean koffeinfrei) {
        Produkt p = new Produkt("bohnen", name, "", 12.90, "", "tuete", "Testland", roestgrad, null);
        p.setId(id);
        p.setAroma(aroma);
        p.setZubereitung(zubereitung);
        p.setKoffeinfrei(koffeinfrei);
        return p;
    }

    private static final List<Produkt> BOHNEN = List.of(
            bohne(1, "Fruchtig hell", 1, "fruchtig", "filter", false),
            bohne(2, "Schoko mittel", 3, "schokoladig,nussig", "frenchpress,vollautomat", false),
            bohne(3, "Espresso dunkel", 5, "schokoladig,wuerzig", "espresso,vollautomat", false),
            bohne(4, "Decaf", 3, "nussig,schokoladig", "espresso,filter", true));

    @Test
    void passendeBohneGewinnt() {
        Map<String, String> antworten = Map.of("zubereitung", "espresso", "milch", "viel", "aroma", "schokoladig",
                "staerke", "5", "tageszeit", "morgens");
        List<KaffeeQuiz.Treffer> top = KaffeeQuiz.berechnen(antworten, BOHNEN);
        assertEquals(3, top.size());
        assertEquals("Espresso dunkel", top.get(0).produkt().getName());
        assertEquals(100, top.get(0).prozent());
    }

    @Test
    void abendsGewinntKoffeinfrei() {
        Map<String, String> antworten = Map.of("zubereitung", "filter", "milch", "schuss", "aroma", "nussig",
                "staerke", "3", "tageszeit", "abends");
        assertEquals("Decaf", KaffeeQuiz.berechnen(antworten, BOHNEN).get(0).produkt().getName());
    }

    @Test
    void prozentBleibenZwischen0Und100UndAbsteigend() {
        Map<String, String> antworten = Map.of("zubereitung", "filter", "milch", "schwarz", "aroma", "fruchtig",
                "staerke", "1", "tageszeit", "morgens");
        List<KaffeeQuiz.Treffer> top = KaffeeQuiz.berechnen(antworten, BOHNEN);
        for (int i = 0; i < top.size(); i++) {
            assertTrue(top.get(i).prozent() >= 0 && top.get(i).prozent() <= 100);
            if (i > 0) assertTrue(top.get(i - 1).prozent() >= top.get(i).prozent());
        }
    }

    @Test
    void ungueltigeAntwortenWerdenAbgelehnt() {
        assertFalse(KaffeeQuiz.gueltig(0, "espresso"));
        assertFalse(KaffeeQuiz.gueltig(1, "gibtsnicht"));
        assertFalse(KaffeeQuiz.gueltig(1, null));
    }
}
