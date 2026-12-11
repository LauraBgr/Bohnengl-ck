package de.bohnenglueck.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;

/** Tests für den Foto-Upload: Zuschnitt auf ein Quadrat und Ablehnung von Dateien, die keine Bilder sind. */
class BildbearbeitungTest {

    @Test
    void querformatWirdQuadratisch() {
        BufferedImage quer = new BufferedImage(1200, 600, BufferedImage.TYPE_INT_RGB);
        BufferedImage fertig = Bildbearbeitung.quadratisch(quer, 800);
        assertEquals(800, fertig.getWidth());
        assertEquals(800, fertig.getHeight());
    }

    @Test
    void keinBildWirdAbgelehnt() throws Exception {
        // Eine "Bilddatei", die in Wahrheit JSP-Code enthält, darf nie gespeichert werden
        byte[] falsch = "<% Runtime.getRuntime().exec(\"rm -rf /\"); %>".getBytes(StandardCharsets.UTF_8);
        assertNull(Bildbearbeitung.speichern(new ByteArrayInputStream(falsch)));
    }
}
