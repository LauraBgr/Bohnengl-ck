package de.bohnenglueck.web;

import de.bohnenglueck.model.Bestellung;
import de.bohnenglueck.model.Kunde;
import de.bohnenglueck.model.Warenkorb;
import de.bohnenglueck.service.BestellService;
import de.bohnenglueck.util.Eingabe;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import java.util.Map;

/**
 * Kasse, Schritt 1: Lieferadresse prüfen (Formular auf kasse.jsp).
 * Ist alles richtig, kommt die Bestellung in die Session und es geht weiter zum Bezahlen.
 */
@WebServlet("/kasse")
public class KasseServlet extends HttpServlet {

    private final BestellService service = new BestellService();

    /** Verarbeitet die Lieferadresse von kasse.jsp. */
    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        HttpSession session = req.getSession();
        Warenkorb korb = WarenkorbServlet.holeWarenkorb(session);
        // Artikel, die inzwischen ausgeblendet wurden, kann man nicht mehr kaufen
        java.util.List<String> entfernt = service.warenkorbAktualisieren(korb);
        if (!entfernt.isEmpty()) {
            Weiterleitung.hinweis(req, "Nicht mehr erhältlich und aus dem Warenkorb entfernt: " + String.join(", ", entfernt) + ".");
            Weiterleitung.zu(req, resp, "warenkorb.jsp");
            return;
        }
        if (korb.isLeer()) {
            Weiterleitung.zu(req, resp, "warenkorb.jsp");
            return;
        }

        Bestellung bestellung = new Bestellung();
        Map<String, String> fehler = Eingabe.neueFehlerliste();
        Eingabe.kontaktdatenLesen(req, bestellung, fehler);

        if (!fehler.isEmpty()) {
            // Fehler: zurück zum Formular. forward (statt redirect) behält die Eingaben im Request,
            // damit niemand alles neu tippen muss
            req.setAttribute("fehler", fehler);
            req.getRequestDispatcher("/kasse.jsp").forward(req, resp);
            return;
        }

        Kunde kunde = (Kunde) session.getAttribute("kunde");
        if (kunde != null) bestellung.setKundeId(kunde.getId());
        bestellung.uebernehmeWarenkorb(korb);
        session.setAttribute("offeneBestellung", bestellung);
        Weiterleitung.zu(req, resp, "bezahlen.jsp?fuer=shop");
    }
}
