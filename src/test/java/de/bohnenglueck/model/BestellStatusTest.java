package de.bohnenglueck.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.junit.jupiter.api.Test;

/** Tests für das enum BestellStatus: Umwandlung aus dem Datenbank-Text und Fortschrittsanzeige. */
class BestellStatusTest {

    @Test
    void schluesselAusDerDatenbankWirdErkannt() {
        assertEquals(BestellStatus.IN_BEARBEITUNG, BestellStatus.aus("in_bearbeitung"));
        assertNull(BestellStatus.aus("unbekannt"));
        assertNull(BestellStatus.aus(null));
    }

    @Test
    void fortschrittFuerDieAnzeige() {
        assertEquals(1, BestellStatus.EINGEGANGEN.getSchritt());
        assertEquals(4, BestellStatus.ZUGESTELLT.getSchritt());
        assertEquals(0, BestellStatus.STORNIERT.getSchritt());
    }
}
