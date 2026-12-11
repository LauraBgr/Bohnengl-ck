package de.bohnenglueck.util;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** Tests für das Passwort-Hashing (PBKDF2 mit Salt). */
class PasswortTest {

    @Test
    void richtigesPasswortPasst() {
        String hash = Passwort.hashen("kaffee123");
        assertTrue(Passwort.pruefen("kaffee123", hash));
        assertFalse(Passwort.pruefen("kaffee124", hash));
    }

    @Test
    void gleichesPasswortErgibtWegenSaltVerschiedeneHashes() {
        assertNotEquals(Passwort.hashen("kaffee123"), Passwort.hashen("kaffee123"));
    }

    @Test
    void klartextStehtNichtImHash() {
        assertFalse(Passwort.hashen("geheimesPasswort").contains("geheimesPasswort"));
    }
}
