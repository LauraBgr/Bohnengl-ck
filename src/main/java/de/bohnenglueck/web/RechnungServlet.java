package de.bohnenglueck.web;

import de.bohnenglueck.db.BestellungDao;
import de.bohnenglueck.model.Bestellung;
import de.bohnenglueck.model.Kunde;
import de.bohnenglueck.util.Rechnung;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;

/**
 * GET /rechnung?nr=BG-2026-00007 – liefert die Rechnung als PDF.
 *
 * Wer darf? Nur, wer die Bestellung ohnehin sehen darf:
 *   - der Geschäftsführer (eingeloggt im Admin-Bereich),
 *   - der Kunde, dessen Konto die Bestellung gehört,
 *   - ein Gast direkt nach dem Bezahlen (die Bestellung liegt noch als „bestaetigteBestellung“ in seiner Session).
 * Alle anderen bekommen 404 – auch wenn es die Nummer gibt (verrät nicht, welche Nummern existieren).
 */
@WebServlet("/rechnung")
public class RechnungServlet extends HttpServlet {

    private final BestellungDao bestellungen = new BestellungDao();

    /** Prüft die Berechtigung und schreibt das PDF direkt in die HTTP-Antwort. */
    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        String nr = req.getParameter("nr");
        Bestellung b = nr != null && nr.matches("BG-[A-Z0-9-]{3,30}") ? bestellungen.findeNummer(nr) : null;
        if (b == null || !darf(req.getSession(false), b)) {
            resp.sendError(HttpServletResponse.SC_NOT_FOUND);
            return;
        }
        resp.setContentType("application/pdf");   // MIME-Type: der Browser zeigt ein PDF an statt HTML
        // inline = im Browser anzeigen (attachment wäre: sofort herunterladen); filename = Vorschlag beim Speichern
        resp.setHeader("Content-Disposition", "inline; filename=\"Rechnung-" + b.getBestellnummer() + ".pdf\"");
        resp.setHeader("Cache-Control", "private, no-store");   // Rechnungen nicht in fremden Caches ablegen
        Rechnung.schreiben(b, resp.getOutputStream());
    }

    /** Darf die Person mit dieser Session die Rechnung sehen? */
    private static boolean darf(HttpSession session, Bestellung b) {
        if (session == null) return false;
        if (session.getAttribute("admin") != null) return true;
        Kunde k = (Kunde) session.getAttribute("kunde");
        if (k != null && b.getKundeId() != null && b.getKundeId() == k.getId()) return true;
        Bestellung gerade = (Bestellung) session.getAttribute("bestaetigteBestellung");
        return gerade != null && b.getBestellnummer().equals(gerade.getBestellnummer());
    }
}
