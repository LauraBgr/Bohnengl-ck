package de.bohnenglueck.web;

import de.bohnenglueck.model.Kunde;
import de.bohnenglueck.service.BewertungService;
import de.bohnenglueck.service.GeschaeftsFehler;
import de.bohnenglueck.util.Eingabe;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;

/**
 * Bewertungsformular auf produkt.jsp. Ob die Bewertung sofort erscheint oder erst nach Freigabe,
 * entscheidet der BewertungService (verifizierter Kauf).
 */
@WebServlet("/bewerten")
public class BewertenServlet extends HttpServlet {

    private final BewertungService service = new BewertungService();

    /** Speichert eine Sternebewertung (1–5) und führt zurück zur Produktseite. */
    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        int produktId = Eingabe.zahl(req, "produkt", 0);
        Kunde kunde = (Kunde) req.getSession().getAttribute("kunde");
        try {
            boolean sofort = service.bewerten(produktId, kunde, Eingabe.text(req, "name", 60),
                    Eingabe.zahl(req, "sterne", 0), Eingabe.text(req, "text", 500));
            Weiterleitung.hinweis(req, sofort ? "Danke für deine Bewertung! Sie ist als „verifizierter Kauf“ sofort sichtbar."
                    : "Danke für deine Bewertung! Sie erscheint, sobald wir sie geprüft haben.");
        } catch (GeschaeftsFehler e) {
            Weiterleitung.hinweis(req, e.getMessage());
        }
        Weiterleitung.zu(req, resp, "produkt.jsp?id=" + produktId + "#bewertungen");
    }
}
