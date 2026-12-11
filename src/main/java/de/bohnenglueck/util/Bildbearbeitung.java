package de.bohnenglueck.util;

import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;
import javax.imageio.ImageIO;

/**
 * Hochgeladene Produktfotos verarbeiten.
 *
 * Jedes Bild wird mit ImageIO NEU als JPEG geschrieben, quadratisch zugeschnitten und auf 800 × 800 px
 * verkleinert – genau wie die vorhandenen Fotos. Das hat auch einen Sicherheitsgrund: Was keine echte
 * Bilddatei ist (z. B. eine umbenannte .jsp), kann ImageIO nicht lesen und wird abgelehnt. Und weil wir
 * den Dateinamen selbst vergeben (UUID), kann niemand fremde Dateien überschreiben.
 *
 * Gespeichert wird AUSSERHALB der WAR-Datei (Ordner bohnenglueck-bilder im Tomcat-Verzeichnis),
 * sonst wären die Bilder beim nächsten Deployen weg. Ausgeliefert werden sie vom BildServlet.
 */
public final class Bildbearbeitung {

    public static final int GROESSE = 800;
    public static final long MAX_BYTES = 5L * 1024 * 1024;   // 5 MB – größere Fotos lehnt der AdminProduktServlet mit Meldung ab
    /** Bis zu dieser Größe nimmt Tomcat die Anfrage überhaupt an (@MultipartConfig). Liegt bewusst über MAX_BYTES,
     *  damit wir zu große Fotos selbst mit einer verständlichen Meldung ablehnen können. */
    public static final long ANNAHME_BYTES = 25L * 1024 * 1024;

    /** Privater Konstruktor: Diese Klasse hat nur statische Methoden, Objekte davon braucht man nicht. */
    private Bildbearbeitung() { }

    /** Ordner für hochgeladene Bilder: <Tomcat>/bohnenglueck-bilder */
    public static Path ordner() throws IOException {
        String basis = System.getProperty("catalina.base", System.getProperty("java.io.tmpdir"));
        Path ordner = Path.of(basis, "bohnenglueck-bilder");
        Files.createDirectories(ordner);
        return ordner;
    }

    /**
     * Liest ein Bild, schneidet es quadratisch zu und speichert es als JPEG.
     * @return der neue Dateiname ohne Endung (z. B. "3f2a…"), oder null, wenn es kein lesbares Bild ist
     */
    public static String speichern(InputStream eingabe) throws IOException {
        BufferedImage original = ImageIO.read(eingabe);   // null, wenn es kein JPEG/PNG/GIF/BMP ist
        if (original == null) return null;
        BufferedImage fertig = quadratisch(original, GROESSE);
        String name = UUID.randomUUID().toString().replace("-", "");   // 32 Zeichen, passt mit "upload/" in die Spalte motiv
        ImageIO.write(fertig, "jpg", ordner().resolve(name + ".jpg").toFile());
        return name;
    }

    /**
     * Löscht ein hochgeladenes Foto, z. B. wenn ein Produkt ein neues bekommen hat.
     * Fotos aus webapp/bilder/ (Motiv ohne "upload/") werden nie gelöscht.
     */
    public static void loeschen(String motiv) {
        if (motiv == null || !motiv.matches("upload/[0-9a-f]{32}")) return;
        try {
            Files.deleteIfExists(ordner().resolve(motiv.substring("upload/".length()) + ".jpg"));
        } catch (IOException e) {
            java.util.logging.Logger.getLogger(Bildbearbeitung.class.getName()).warning("Altes Foto nicht gelöscht: " + motiv);
        }
    }

    /** Mittiges Quadrat ausschneiden und auf groesse × groesse skalieren. */
    static BufferedImage quadratisch(BufferedImage bild, int groesse) {
        int seite = Math.min(bild.getWidth(), bild.getHeight());
        int x = (bild.getWidth() - seite) / 2;
        int y = (bild.getHeight() - seite) / 2;
        // TYPE_INT_RGB: JPEG kann keine Transparenz – transparente PNG-Flächen werden weiß
        BufferedImage ziel = new BufferedImage(groesse, groesse, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = ziel.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        g.setColor(java.awt.Color.WHITE);
        g.fillRect(0, 0, groesse, groesse);
        g.drawImage(bild, 0, 0, groesse, groesse, x, y, x + seite, y + seite, null);
        g.dispose();
        return ziel;
    }
}
