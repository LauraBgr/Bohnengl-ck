package de.bohnenglueck.web;

import de.bohnenglueck.model.Bestellung;
import de.bohnenglueck.model.Buchung;
import de.bohnenglueck.service.BestellService;
import de.bohnenglueck.service.BuchungService;
import de.bohnenglueck.service.GeschaeftsFehler;
import de.bohnenglueck.util.Eingabe;
import de.bohnenglueck.util.Zahlung;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import java.util.Map;

/**
 * Letzter Schritt für Workshop-Buchung UND Shop-Bestellung: (simulierte) Zahlung prüfen,
 * dann über den passenden Service speichern und zur Bestätigung weiterleiten.
 * Das Formularfeld "fuer" sagt, worum es geht: "workshop" oder "shop".
 */
@WebServlet("/bezahlen")
public class BezahlenServlet extends HttpServlet {

    private final BuchungService buchungService = new BuchungService();
    private final BestellService bestellService = new BestellService();

    /** Verarbeitet das Bezahlformular für Buchung oder Bestellung. */
    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        HttpSession session = req.getSession();
        boolean workshop = "workshop".equals(req.getParameter("fuer"));
        Buchung buchung = (Buchung) session.getAttribute("offeneBuchung");
        Bestellung bestellung = (Bestellung) session.getAttribute("offeneBestellung");

        // Nichts zu bezahlen (z. B. Seite neu geladen nach dem Bezahlen) → zurück
        if (workshop ? buchung == null : bestellung == null) {
            Weiterleitung.zu(req, resp, workshop ? "workshops.jsp" : "warenkorb.jsp");
            return;
        }

        Map<String, String> fehler = Eingabe.neueFehlerliste();
        Zahlung.Ergebnis zahlung = Zahlung.pruefen(req, fehler);
        if (zahlung == null) {
            req.setAttribute("fehler", fehler);
            req.getRequestDispatcher("/bezahlen.jsp?fuer=" + (workshop ? "workshop" : "shop")).forward(req, resp);
            return;
        }

        try {
            if (workshop) {
                buchung.setZahlungsart(zahlung.zahlungsart());
                buchung.setZahlungsinfo(zahlung.zahlungsinfo());
                session.removeAttribute("offeneBuchung");
                buchungService.buchen(buchung);
                session.setAttribute("bestaetigteBuchung", buchung);
            } else {
                bestellung.setZahlungsart(zahlung.zahlungsart());
                bestellung.setZahlungsinfo(zahlung.zahlungsinfo());
                session.removeAttribute("offeneBestellung");
                bestellService.bestellen(bestellung, WarenkorbServlet.holeWarenkorb(session));
                session.setAttribute("bestaetigteBestellung", bestellung);
            }
        } catch (GeschaeftsFehler e) {
            // Plätze weg, Termin begonnen oder Gutschein ungültig: nichts gespeichert, nichts berechnet
            Weiterleitung.hinweis(req, e.getMessage());
            // (Ob der Termin inzwischen begonnen hat, prüft BuchungService.buchen – hier nicht noch einmal.)
            Weiterleitung.zu(req, resp, workshop ? "buchen.jsp?termin=" + buchung.getTermin().getId() : "warenkorb.jsp");
            return;
        }
        Weiterleitung.zu(req, resp, "bestaetigung.jsp?fuer=" + (workshop ? "workshop" : "shop"));
    }
}
