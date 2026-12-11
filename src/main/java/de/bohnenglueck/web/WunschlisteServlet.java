package de.bohnenglueck.web;

import de.bohnenglueck.db.ProduktDao;
import de.bohnenglueck.db.WunschlisteDao;
import de.bohnenglueck.model.Kunde;
import de.bohnenglueck.model.Produkt;
import de.bohnenglueck.util.Eingabe;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;

/**
 * Wunschliste: Produkt merken oder wieder entfernen. Nur mit Kundenkonto –
 * ohne Login geht es zur Anmeldung und danach zurück zum Produkt.
 */
@WebServlet("/wunschliste")
public class WunschlisteServlet extends HttpServlet {

    private final WunschlisteDao wunschliste = new WunschlisteDao();
    private final ProduktDao produkte = new ProduktDao();

    /** Produkt merken oder von der Wunschliste nehmen. */
    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        int produktId = Eingabe.zahl(req, "id", 0);
        Kunde k = (Kunde) req.getSession().getAttribute("kunde");
        if (k == null) {
            Weiterleitung.hinweis(req, "Melde dich an, um Produkte auf deine Wunschliste zu setzen.");
            Weiterleitung.zu(req, resp, "konto.jsp?weiter=produkt.jsp?id=" + produktId);
            return;
        }
        Produkt p = produkte.finde(produktId);
        if (p != null) {
            if ("entfernen".equals(req.getParameter("aktion"))) {
                wunschliste.entfernen(k.getId(), produktId);
                Weiterleitung.hinweis(req, "„" + p.getName() + "“ ist nicht mehr auf deiner Wunschliste.");
            } else if (p.isAktiv()) {
                wunschliste.hinzufuegen(k.getId(), produktId);
                Weiterleitung.hinweis(req, "„" + p.getName() + "“ steht jetzt auf deiner Wunschliste.");
            }
        }
        Weiterleitung.zu(req, resp, Weiterleitung.zurueck(req, "produkt.jsp?id=" + produktId));
    }
}
