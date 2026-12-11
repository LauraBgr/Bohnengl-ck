package de.bohnenglueck.web;

import de.bohnenglueck.model.Buchung;
import de.bohnenglueck.model.Kunde;
import de.bohnenglueck.model.Termin;
import de.bohnenglueck.service.BuchungService;
import de.bohnenglueck.service.GeschaeftsFehler;
import de.bohnenglueck.util.Eingabe;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Map;

/**
 * Workshop-Buchung, Schritt 1: Formular auf buchen.jsp prüfen.
 * Danach liegt die Buchung in der Session und es geht weiter zum Bezahlen (bezahlen.jsp).
 * Gespeichert wird sie erst NACH der Zahlung (BezahlenServlet).
 *
 * Protokoll-Adapter: Dieses Servlet liest nur die Formularfelder und entscheidet über die nächste Seite.
 * Ob der Termin buchbar ist und die Plätze reichen, entscheidet der BuchungService.
 */
@WebServlet("/buchen")
public class BuchenServlet extends HttpServlet {

    private final BuchungService service = new BuchungService();

    /** Verarbeitet das Buchungsformular von buchen.jsp. */
    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        // Diese Prüfung muss auf dem Server stehen, weil man das Formular auch ohne die Seite direkt per POST abschicken kann
        Termin termin;
        try {
            termin = service.buchbarerTermin(Eingabe.zahl(req, "termin", 0));
        } catch (GeschaeftsFehler e) {
            Weiterleitung.hinweis(req, e.getMessage());
            Weiterleitung.zu(req, resp, "workshops.jsp#termine");
            return;
        }

        Buchung b = new Buchung();
        b.setTermin(termin);
        Map<String, String> fehler = Eingabe.neueFehlerliste();
        Eingabe.kontaktdatenLesen(req, b, fehler);
        b.setAnmerkungen(Eingabe.text(req, "anmerkungen", 500));
        b.setPersonen(Eingabe.zahl(req, "personen", 0));

        String problem = service.personenProblem(termin, b.getPersonen());
        if (problem != null) fehler.put("personen", problem);
        if (req.getParameter("agb") == null) fehler.put("agb", "Bitte akzeptiere die Teilnahmebedingungen.");

        if (!fehler.isEmpty()) {
            req.setAttribute("fehler", fehler);
            req.getRequestDispatcher("/buchen.jsp?termin=" + termin.getId()).forward(req, resp);
            return;
        }

        Kunde kunde = (Kunde) req.getSession().getAttribute("kunde");
        if (kunde != null) b.setKundeId(kunde.getId());
        req.getSession().setAttribute("offeneBuchung", b);
        Weiterleitung.zu(req, resp, "bezahlen.jsp?fuer=workshop");
    }
}
