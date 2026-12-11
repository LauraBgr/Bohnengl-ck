package de.bohnenglueck.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.text.MessageFormat;
import java.util.Locale;
import java.util.Properties;
import org.junit.jupiter.api.Test;

/** Prüft die Textdatei texte.properties: Platzhalter müssen gültige MessageFormat-Muster sein. */
class TexteTest {

    private static Properties laden() throws Exception {
        Properties p = new Properties();
        try (InputStream in = TexteTest.class.getResourceAsStream("/texte.properties")) {
            p.load(new InputStreamReader(in, StandardCharsets.UTF_8));
        }
        return p;
    }

    @Test
    void platzhalterFunktionieren() throws Exception {
        Properties p = laden();
        assertEquals("2 Produkte", new MessageFormat(p.getProperty("shop.anzahl"), Locale.GERMANY).format(new Object[] {2}));
        assertEquals("1 Produkt", new MessageFormat(p.getProperty("shop.anzahl"), Locale.GERMANY).format(new Object[] {1}));
        // Jahreszahl ohne Tausenderpunkt („2026“, nicht „2.026“)
        assertFalse(new MessageFormat(p.getProperty("fuss.copyright"), Locale.GERMANY).format(new Object[] {2026}).contains("2.026"));
    }

    @Test
    void jederTextGueltig() throws Exception {
        Properties p = laden();
        for (String schluessel : p.stringPropertyNames()) {
            new MessageFormat(p.getProperty(schluessel), Locale.GERMANY);   // wirft bei kaputtem Muster
        }
    }
}
