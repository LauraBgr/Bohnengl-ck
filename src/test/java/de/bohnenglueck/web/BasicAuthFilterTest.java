package de.bohnenglueck.web;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import org.junit.jupiter.api.Test;

/** Tests für das Auslesen des Headers „Authorization: Basic …“ (Vorlesung Kap. 6, Folie 23). */
class BasicAuthFilterTest {

    private static String header(String klartext) {
        return "Basic " + Base64.getEncoder().encodeToString(klartext.getBytes(StandardCharsets.UTF_8));
    }

    @Test
    void benutzerUndPasswortWerdenGelesen() {
        assertArrayEquals(new String[] {"admin", "bohnenglueck"}, BasicAuthFilter.zugangsdaten(header("admin:bohnenglueck")));
    }

    @Test
    void passwortDarfDoppelpunktEnthalten() {
        assertArrayEquals(new String[] {"admin", "a:b:c"}, BasicAuthFilter.zugangsdaten(header("admin:a:b:c")));
    }

    @Test
    void kaputteHeaderWerdenAbgelehnt() {
        assertNull(BasicAuthFilter.zugangsdaten(null));
        assertNull(BasicAuthFilter.zugangsdaten("Bearer abc"));          // andere Anmeldeart
        assertNull(BasicAuthFilter.zugangsdaten("Basic !!!kein-base64")); // kein gültiges Base64
        assertNull(BasicAuthFilter.zugangsdaten(header("ohneDoppelpunkt")));
        assertNull(BasicAuthFilter.zugangsdaten(header(":nurPasswort")));
    }
}
