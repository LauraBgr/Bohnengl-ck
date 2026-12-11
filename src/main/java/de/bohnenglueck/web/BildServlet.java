package de.bohnenglueck.web;

import de.bohnenglueck.util.Bildbearbeitung;
import jakarta.servlet.ServletConfig;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.atomic.AtomicLong;
import java.util.logging.Logger;

/**
 * Liefert hochgeladene Produktfotos aus: /bohnenglueck/bilder/upload/<name>.jpg
 *
 * Dieses Servlet zeigt den LEBENSZYKLUS eines Servlets (Vorlesung Kap. 6, Folien 5 und 6):
 *   init()    – genau einmal, nachdem die Servlet-Engine das Servlet geladen hat. Hier: Einstellungen lesen,
 *               Upload-Ordner anlegen. Durch <load-on-startup> in der web.xml passiert das schon beim
 *               Start von Tomcat und nicht erst beim ersten Bild.
 *   service() – für jede Anfrage; HttpServlet ruft dann je nach HTTP-Methode doGet() auf.
 *               Es gibt nur EINE Instanz für alle Besucher – darum keine Daten einzelner Anfragen in Feldern speichern.
 *   destroy() – einmal beim Herunterfahren oder Neu-Deployen.
 *
 * Anders als die anderen Servlets ist es NICHT mit @WebServlet, sondern klassisch im Deployment-Deskriptor
 * eingetragen (WEB-INF/web.xml: <servlet> und <servlet-mapping>, Folie 10). Dort stehen auch die
 * Einstellungen als <init-param>, die man ändern kann, ohne Java neu zu kompilieren.
 *
 * Sicherheit: Der Name muss genau 32 Hex-Zeichen + ".jpg" sein. So kann niemand mit "../" aus dem
 * Ordner herausspringen und andere Dateien des Servers lesen („Path Traversal“).
 */
public class BildServlet extends HttpServlet {

    private static final Logger LOG = Logger.getLogger(BildServlet.class.getName());

    private Path ordner;           // wird in init() einmal festgelegt
    private int cacheSekunden;     // aus <init-param> in der web.xml
    // Zähler für alle Anfragen zusammen. AtomicLong, weil viele Anfragen gleichzeitig (in mehreren Threads) zählen.
    private final AtomicLong ausgeliefert = new AtomicLong();

    /** Lebenszyklus 1: einmal nach dem Laden. Liest die Einstellungen aus der web.xml. */
    @Override
    public void init(ServletConfig config) throws ServletException {
        super.init(config);   // wichtig: sonst funktionieren getServletConfig() und getServletContext() nicht
        try {
            ordner = Bildbearbeitung.ordner();
        } catch (IOException e) {
            throw new ServletException("Upload-Ordner kann nicht angelegt werden", e);
        }
        String wert = config.getInitParameter("cacheSekunden");
        cacheSekunden = wert == null ? 3600 : Integer.parseInt(wert);
        LOG.info("BildServlet initialisiert: Ordner " + ordner + ", Browser-Cache " + cacheSekunden + " s");
    }

    /** Lebenszyklus 2: für jede Anfrage nach einem Bild (über service() → doGet()). */
    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        String name = req.getPathInfo() == null ? "" : req.getPathInfo().substring(1);
        if (!name.matches("[0-9a-f]{32}\\.jpg")) {
            resp.sendError(HttpServletResponse.SC_NOT_FOUND);
            return;
        }
        Path datei = ordner.resolve(name);
        if (!Files.isRegularFile(datei)) {
            resp.sendError(HttpServletResponse.SC_NOT_FOUND);
            return;
        }
        resp.setContentType("image/jpeg");                         // MIME-Type im HTTP-Header
        resp.setContentLengthLong(Files.size(datei));
        resp.setHeader("Cache-Control", "public, max-age=" + cacheSekunden);
        Files.copy(datei, resp.getOutputStream());
        ausgeliefert.incrementAndGet();
    }

    /** Lebenszyklus 3: einmal vor dem Entfernen des Servlets. */
    @Override
    public void destroy() {
        LOG.info("BildServlet wird beendet. Seit dem Start ausgeliefert: " + ausgeliefert.get() + " Bilder");
    }
}
