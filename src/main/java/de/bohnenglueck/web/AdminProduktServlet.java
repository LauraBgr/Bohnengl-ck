package de.bohnenglueck.web;

import de.bohnenglueck.db.ProduktDao;
import de.bohnenglueck.model.Produkt;
import de.bohnenglueck.util.Bildbearbeitung;
import de.bohnenglueck.util.Eingabe;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.MultipartConfig;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.Part;
import java.io.IOException;
import java.io.InputStream;
import java.util.Map;
import java.util.Set;
import java.util.logging.Logger;

/**
 * Produkt anlegen oder bearbeiten (Formular admin/produkt.jsp), optional mit Foto-Upload.
 *
 * @MultipartConfig erlaubt Formulare mit enctype="multipart/form-data" – nur so kann ein Browser Dateien schicken.
 * maxFileSize begrenzt die Größe; ist die Datei größer, wirft Tomcat eine Exception, die wir abfangen.
 * Geschützt durch den AdminFilter (Adresse beginnt mit /admin/).
 */
@WebServlet("/admin/produkt")
@MultipartConfig(maxFileSize = Bildbearbeitung.ANNAHME_BYTES, maxRequestSize = Bildbearbeitung.ANNAHME_BYTES + 1024 * 1024)
public class AdminProduktServlet extends HttpServlet {

    private static final Logger LOG = Logger.getLogger(AdminProduktServlet.class.getName());
    static final Set<String> KATEGORIEN = Set.of("bohnen", "abo", "zubehoer", "merch");
    private static final Set<String> AROMEN = Set.of("fruchtig", "schokoladig", "nussig", "wuerzig");
    private static final Set<String> ZUBEREITUNGEN = Set.of("espresso", "vollautomat", "filter", "frenchpress");

    private final ProduktDao produkte = new ProduktDao();

    /** Verarbeitet das Produktformular (neu oder ändern): Felder prüfen, Foto speichern, Produkt speichern. */
    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        Map<String, String> fehler = Eingabe.neueFehlerliste();
        // id = 0 → neues Produkt; sonst ändern (dann muss es das Produkt auch geben)
        int id = Eingabe.zahl(req, "id", 0);
        Produkt alt = id == 0 ? null : produkte.finde(id);   // bisheriger Stand (für das alte Foto)
        if (id != 0 && alt == null) {
            Weiterleitung.zu(req, resp, "admin/produkte.jsp");
            return;
        }

        // 1. Alle Felder lesen. Eingabe.text kürzt zu lange Werte auf die Spaltenlänge der Datenbank.
        String kategorie = Eingabe.text(req, "kategorie", 20);
        String name = Eingabe.text(req, "name", 100);
        String beschreibung = Eingabe.text(req, "beschreibung", 255);
        double preis = Eingabe.betrag(req, "preis", -1);
        String preisZusatz = Eingabe.text(req, "preis_zusatz", 20);
        String herkunft = Eingabe.text(req, "herkunft", 60);
        int roestgrad = Eingabe.zahl(req, "roestgrad", 0);
        String etikett = Eingabe.text(req, "etikett", 30);
        String bildText = Eingabe.text(req, "bild_text", 60);
        String motiv = Eingabe.text(req, "motiv", 40);
        // Mehrfachauswahl (Checkboxen): getParameterValues liefert alle angehakten Werte
        String aroma = auswahl(req.getParameterValues("aroma"), AROMEN);
        String zubereitung = auswahl(req.getParameterValues("zubereitung"), ZUBEREITUNGEN);
        boolean koffeinfrei = req.getParameter("koffeinfrei") != null;

        // 2. Prüfen (auf dem Server – die Prüfung im Browser lässt sich umgehen)
        if (!KATEGORIEN.contains(kategorie)) fehler.put("kategorie", "Bitte eine Kategorie wählen.");
        if (name.isEmpty()) fehler.put("name", "Name fehlt.");
        if (beschreibung.isEmpty()) fehler.put("beschreibung", "Beschreibung fehlt.");
        if (preis <= 0 || preis > 9999) fehler.put("preis", "Preis zwischen 0,01 und 9999 €, z. B. 12,90.");
        if (roestgrad < 0 || roestgrad > 5) fehler.put("roestgrad", "Röstgrad 0 bis 5.");

        // 3. Foto: Wurde eine Datei hochgeladen, hat sie Vorrang vor der Auswahl in der Liste
        try {
            Part datei = req.getPart("foto");
            if (datei != null && datei.getSize() > Bildbearbeitung.MAX_BYTES) {
                fehler.put("foto", "Das Bild ist zu groß (höchstens 5 MB). Bitte verkleinere es vorher.");
            } else if (datei != null && datei.getSize() > 0) {
                try (InputStream in = datei.getInputStream()) {
                    String neu = Bildbearbeitung.speichern(in);
                    if (neu == null) {
                        fehler.put("foto", "Die Datei ist kein lesbares Bild (erlaubt: JPG, PNG, GIF).");
                    } else {
                        motiv = "upload/" + neu;   // wird unter bilder/upload/<name>.jpg ausgeliefert (BildServlet)
                        LOG.info("Produktfoto hochgeladen: " + motiv);
                    }
                }
            }
        } catch (IllegalStateException e) {
            // Tomcat wirft das erst ab ANNAHME_BYTES (25 MB) – auch dann eine verständliche Meldung
            fehler.put("foto", "Das Bild ist viel zu groß (höchstens 5 MB).");
        }
        if (!motiv.matches("(upload/)?[a-z0-9-]{1,32}")) fehler.put("foto", "Bitte ein Foto auswählen oder hochladen.");

        // 4. Produkt-Objekt bauen – auch bei Fehlern, damit das Formular die Eingaben wieder anzeigen kann
        Produkt p = new Produkt(kategorie, name, beschreibung, preis, preisZusatz, motiv,
                herkunft, roestgrad, etikett).mitBildText(bildText);
        p.setId(id);
        p.setAroma(aroma);
        p.setZubereitung(zubereitung);
        p.setKoffeinfrei(koffeinfrei);

        if (!fehler.isEmpty()) {
            req.setAttribute("fehler", fehler);
            req.setAttribute("eingabe", p);   // damit das Formular die Eingaben wieder anzeigt
            req.getRequestDispatcher("/admin/produkt.jsp").forward(req, resp);
            return;
        }
        // 5. Speichern (INSERT bei id 0, sonst UPDATE) und zurück zur Produktliste
        produkte.speichern(p);
        // Neues Foto hochgeladen? Dann das alte hochgeladene Foto löschen, sonst bleibt es ungenutzt liegen
        if (alt != null && !alt.getMotiv().equals(motiv)) Bildbearbeitung.loeschen(alt.getMotiv());
        LOG.info("Produkt " + (id == 0 ? "angelegt" : "geändert") + ": " + name);
        Weiterleitung.hinweis(req, "„" + name + "“ wurde " + (id == 0 ? "angelegt und ist jetzt im Shop." : "gespeichert."));
        Weiterleitung.zu(req, resp, "admin/produkte.jsp");
    }

    /** Nur erlaubte Werte übernehmen und mit Komma verbinden, z. B. "nussig,schokoladig". */
    private static String auswahl(String[] werte, Set<String> erlaubt) {
        if (werte == null) return "";
        StringBuilder sb = new StringBuilder();
        for (String w : werte) {
            if (erlaubt.contains(w) && sb.indexOf(w) < 0) {
                if (sb.length() > 0) sb.append(',');
                sb.append(w);
            }
        }
        return sb.toString();
    }
}
