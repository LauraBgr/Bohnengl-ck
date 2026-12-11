package de.bohnenglueck.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.bohnenglueck.model.Bestellung;
import de.bohnenglueck.model.Position;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import org.junit.jupiter.api.Test;

/** Prüft, dass aus einer Bestellung eine gültige PDF-Datei entsteht. */
class RechnungTest {

    @Test
    void erzeugtEinPdf() throws Exception {
        Bestellung b = new Bestellung();
        b.setBestellnummer("BG-2026-00099");
        b.setVorname("Laura");
        b.setNachname("Test");
        b.setStrasse("Röstergasse");
        b.setHausnummer("12");
        b.setPlz("10115");
        b.setOrt("Berlin");
        b.setBestelltAm(LocalDateTime.of(2026, 11, 10, 12, 0));
        b.getPositionen().add(new Position(7, "Glücksbohne Espresso", "tuete", 18.90, 2, 7));
        b.setWarenwert(37.80);
        b.setGesamtpreis(37.80);
        b.setZahlungsart("Kreditkarte");
        b.setZahlungsinfo("Visa •••• 4242");

        ByteArrayOutputStream pdf = new ByteArrayOutputStream();
        Rechnung.schreiben(b, pdf);
        String anfang = new String(pdf.toByteArray(), 0, 5, StandardCharsets.ISO_8859_1);
        assertEquals("%PDF-", anfang);               // jede PDF-Datei beginnt so
        assertTrue(pdf.size() > 1000);
    }
}
