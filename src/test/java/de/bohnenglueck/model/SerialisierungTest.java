package de.bohnenglueck.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import org.junit.jupiter.api.Test;

/**
 * Prüft, dass alles, was in der Session liegt, serialisierbar ist (Vorlesung Kap. 2, Folien 13–19).
 *
 * Warum? Tomcat speichert beim Herunterfahren alle Sessions in die Datei SESSIONS.ser
 * (conf/context.xml: &lt;Manager pathname="SESSIONS.ser"/&gt;) und liest sie beim Start wieder ein.
 * Nicht serialisierbare Objekte gehen dabei verloren – ohne diesen Test wäre z. B. der Warenkorb
 * nach jedem Neustart leer.
 */
class SerialisierungTest {

    /** Schreibt ein Objekt mit ObjectOutputStream in Bytes und liest es mit ObjectInputStream zurück. */
    @SuppressWarnings("unchecked")
    private static <T> T hinUndZurueck(T objekt) throws Exception {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (ObjectOutputStream out = new ObjectOutputStream(bytes)) {
            out.writeObject(objekt);
        }
        try (ObjectInputStream in = new ObjectInputStream(new ByteArrayInputStream(bytes.toByteArray()))) {
            return (T) in.readObject();
        }
    }

    @Test
    void warenkorbMitGutscheinUeberlebtSerialisierung() throws Exception {
        Produkt p = new Produkt("bohnen", "Glücksbohne", "kräftig", 18.90, "tuete");
        p.setId(7);
        Warenkorb korb = new Warenkorb();
        korb.hinzufuegen(p, 2);
        Gutschein g = new Gutschein();
        g.setCode("WILLKOMMEN10");
        g.setProzent(10);
        korb.setGutschein(g);

        Warenkorb kopie = hinUndZurueck(korb);
        assertNotSame(korb, kopie);
        assertEquals(2, kopie.getAnzahl());
        assertEquals(korb.getGesamtpreis(), kopie.getGesamtpreis());
        assertEquals("WILLKOMMEN10", kopie.getGutschein().getCode());
    }

    @Test
    void kundeUndOffeneBuchungUeberlebenSerialisierung() throws Exception {
        Kunde k = new Kunde();
        k.setId(1);
        k.setVorname("Demo");
        assertEquals("Demo", hinUndZurueck(k).getVorname());

        Workshop w = new Workshop(1, "Latte Art", "Muster", "2 Stunden", "Alle", 10, 45.0);
        Buchung b = new Buchung();
        b.setTermin(new Termin(3, java.time.LocalDate.of(2026, 12, 5), w, "14:00 – 16:00", 4));
        b.setPersonen(4);
        Buchung kopie = hinUndZurueck(b);
        assertEquals(162.0, kopie.getGesamtpreis());
        assertEquals("Latte Art", kopie.getTermin().getWorkshop().getName());
    }

    @Test
    void reservierungUndBestellungUeberlebenSerialisierung() throws Exception {
        Reservierung r = new Reservierung();
        r.setNummer("TR-2026-00001");
        r.setDatum(java.time.LocalDate.of(2026, 11, 20));
        r.setUhrzeit(java.time.LocalTime.of(12, 30));
        assertEquals("12:30", hinUndZurueck(r).getUhrzeitText());

        Bestellung be = new Bestellung();
        be.setStatus(BestellStatus.VERSENDET);
        assertEquals(BestellStatus.VERSENDET, hinUndZurueck(be).getStatus());
    }
}
