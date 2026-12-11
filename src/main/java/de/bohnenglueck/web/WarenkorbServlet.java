package de.bohnenglueck.web;

import de.bohnenglueck.model.Gutschein;
import de.bohnenglueck.model.Produkt;
import de.bohnenglueck.service.BestellService;
import de.bohnenglueck.service.GeschaeftsFehler;
import de.bohnenglueck.model.Warenkorb;
import de.bohnenglueck.util.Eingabe;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;

/**
 * Warenkorb ändern: hinzufügen, Menge ändern, entfernen, Gutschein einlösen oder entfernen.
 * Der Warenkorb selbst liegt in der Session (Klasse Warenkorb).
 */
@WebServlet("/warenkorb")
public class WarenkorbServlet extends HttpServlet {

    private final BestellService service = new BestellService();

    /** Alle Warenkorb-Formulare: hinzufügen, Menge ändern, entfernen, Gutschein einlösen/entfernen. */
    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        Warenkorb korb = holeWarenkorb(req.getSession());
        String aktion = Eingabe.text(req, "aktion", 20);
        int id = Eingabe.zahl(req, "id", 0);
        int menge = Eingabe.zahl(req, "menge", 1);

        try {
            switch (aktion) {
                case "hinzufuegen" -> {
                    Produkt p = service.inDenWarenkorb(korb, id, menge);
                    Weiterleitung.hinweis(req, "„" + p.getName() + "“ liegt jetzt im Warenkorb.");
                }
                case "aendern" -> korb.aendern(id, menge);
                case "entfernen" -> korb.entfernen(id);
                case "gutschein" -> {
                    Gutschein g = service.gutscheinEinloesen(korb, Eingabe.text(req, "code", 30));
                    Weiterleitung.hinweis(req, "Gutschein " + g.getCode() + " eingelöst: " + g.getWert() + " Rabatt.");
                }
                case "gutschein-weg" -> korb.setGutschein(null);
                default -> { }
            }
        } catch (GeschaeftsFehler e) {
            Weiterleitung.hinweis(req, e.getMessage());
        }
        Weiterleitung.zu(req, resp, Weiterleitung.zurueck(req, "warenkorb.jsp"));
    }

    /** Holt den Warenkorb aus der Session oder legt einen neuen an. */
    static Warenkorb holeWarenkorb(HttpSession session) {
        Warenkorb korb = (Warenkorb) session.getAttribute("warenkorb");
        if (korb == null) {
            korb = new Warenkorb();
            session.setAttribute("warenkorb", korb);
        }
        return korb;
    }
}
