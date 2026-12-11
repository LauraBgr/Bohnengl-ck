package de.bohnenglueck.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.YearMonth;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * Tests für die simulierte Kartenzahlung. Der Test liegt im selben Paket wie Zahlung,
 * darum darf er die package-private Methoden (ohne "public") aufrufen.
 */
class ZahlungTest {

    /** @ParameterizedTest: derselbe Test läuft einmal pro Wert aus @ValueSource. */
    @ParameterizedTest
    @ValueSource(strings = {"4242424242424242", "5555555555554444", "378282246310005", "4000056655665556"})
    void bekannteTestkartenSindGueltig(String nummer) {
        assertTrue(Zahlung.luhnGueltig(nummer));
    }

    @ParameterizedTest
    @ValueSource(strings = {"4242424242424241", "1234567812345678", "4242424242424224"})
    void tippfehlerWerdenErkannt(String nummer) {
        assertFalse(Zahlung.luhnGueltig(nummer));
    }

    @Test
    void ablaufdatum() {
        YearMonth naechstes = YearMonth.now().plusYears(1);
        String zukunft = String.format("%02d/%02d", naechstes.getMonthValue(), naechstes.getYear() % 100);
        assertTrue(Zahlung.ablaufGueltig(zukunft));
        assertFalse(Zahlung.ablaufGueltig("01/20"));     // Vergangenheit
        assertFalse(Zahlung.ablaufGueltig("13/30"));     // Monat 13 gibt es nicht
        assertFalse(Zahlung.ablaufGueltig("1230"));      // falsches Format
    }

    @Test
    void kartenmarke() {
        assertEquals("Visa", Zahlung.kartenmarke("4242424242424242"));
        assertEquals("Mastercard", Zahlung.kartenmarke("5555555555554444"));
        assertEquals("American Express", Zahlung.kartenmarke("378282246310005"));
    }
}
