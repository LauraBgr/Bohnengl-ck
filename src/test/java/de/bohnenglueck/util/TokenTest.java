package de.bohnenglueck.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** Tests für Zufalls-Tokens (CSRF, Passwort-Link) und SHA-256. */
class TokenTest {

    @Test
    void tokensSindLangUndEinmalig() {
        Set<String> gesehen = new HashSet<>();
        for (int i = 0; i < 1000; i++) {
            String t = Token.neu();
            assertEquals(43, t.length());
            assertTrue(t.matches("[A-Za-z0-9_-]+"));   // darf ohne Umwandlung in eine URL
            assertTrue(gesehen.add(t));                 // add() liefert false bei Doppelten
        }
    }

    @Test
    void sha256BekannterWert() {
        // Prüfwert aus der offiziellen Beschreibung von SHA-256 (FIPS 180-2) für "abc"
        assertEquals("ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad", Token.sha256("abc"));
    }

    @Test
    void vergleich() {
        assertTrue(Token.gleich("abc", "abc"));
        assertFalse(Token.gleich("abc", "abd"));
        assertFalse(Token.gleich("abc", null));
        assertFalse(Token.gleich(null, null));
    }
}
