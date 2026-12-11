package de.bohnenglueck.web;

import de.bohnenglueck.db.BewertungDao;
import de.bohnenglueck.db.GutscheinDao;
import de.bohnenglueck.db.KundeDao;
import de.bohnenglueck.db.ProduktDao;
import de.bohnenglueck.db.WorkshopDao;
import de.bohnenglueck.model.Buchung;
import de.bohnenglueck.model.Gutschein;
import de.bohnenglueck.util.Eingabe;
import de.bohnenglueck.util.LoginSchutz;
import de.bohnenglueck.service.BestellService;
import de.bohnenglueck.service.BuchungService;
import de.bohnenglueck.service.GeschaeftsFehler;
import de.bohnenglueck.service.ReservierungService;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.Map;
import java.util.logging.Logger;

/**
 * Aktionen im Geschäftsführer-Bereich: Login, Logout, Workshops und Termine anlegen,
 * Produkte ein- und ausblenden, Bestellstatus ändern, Buchungen und Reservierungen stornieren, Gutscheine.
 * Ein Servlet kann mehrere Adressen haben – hier /admin/login und /admin/aktion.
 * Alles außer dem Login ist durch den AdminFilter geschützt.
 * Produkte anlegen und bearbeiten (mit Bild-Upload) macht der AdminProduktServlet.
 */
@WebServlet({"/admin/login", "/admin/aktion"})
public class AdminServlet extends HttpServlet {

    private static final Logger LOG = Logger.getLogger(AdminServlet.class.getName());

    private final KundeDao kunden = new KundeDao();
    private final WorkshopDao workshops = new WorkshopDao();
    private final ProduktDao produkte = new ProduktDao();
    private final GutscheinDao gutscheine = new GutscheinDao();
    private final BewertungDao bewertungen = new BewertungDao();
    private final BestellService bestellService = new BestellService();
    private final BuchungService buchungService = new BuchungService();
    private final ReservierungService reservierungService = new ReservierungService();

    /** Verteilt nach dem versteckten Formularfeld „aktion“ auf die passende Methode (ein Servlet für alle Admin-Formulare). */
    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        if (req.getServletPath().equals("/admin/login")) {
            login(req, resp);
            return;
        }
        switch (Eingabe.text(req, "aktion", 20)) {
            case "logout" -> {
                req.getSession().invalidate();   // ganze Session löschen
                resp.sendRedirect(req.getContextPath() + "/admin/login.jsp");
            }
            case "workshop" -> neuerWorkshop(req, resp);
            case "termin" -> neuerTermin(req, resp);
            case "produkt-sichtbar" -> produktSichtbar(req, resp);
            case "status" -> statusAendern(req, resp);
            case "storno-buchung" -> buchungStornieren(req, resp);
            case "storno-reservierung" -> reservierungStornieren(req, resp);
            case "gutschein" -> neuerGutschein(req, resp);
            case "gutschein-aktiv" -> gutscheinAktiv(req, resp);
            case "bewertung-frei" -> bewertungPruefen(req, resp, true);
            case "bewertung-weg" -> bewertungPruefen(req, resp, false);
            default -> Weiterleitung.zu(req, resp, "admin/index.jsp");
        }
    }

    /** Admin-Login mit Sperre nach 5 Fehlversuchen. Nach Erfolg neue Session-ID (Schutz vor Session Fixation). */
    private void login(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        String benutzer = Eingabe.text(req, "benutzer", 40);
        String schluessel = "admin:" + benutzer;
        long gesperrt = LoginSchutz.STANDARD.gesperrtMinuten(schluessel);
        if (gesperrt > 0) {
            req.setAttribute("loginFehler", "Zu viele Fehlversuche. Bitte versuche es in " + gesperrt + " Minuten noch einmal.");
            req.getRequestDispatcher("/admin/login.jsp").forward(req, resp);
            return;
        }
        if (kunden.adminLogin(benutzer, req.getParameter("passwort"))) {
            LoginSchutz.STANDARD.erfolg(schluessel);
            req.changeSessionId();
            req.getSession().setAttribute("admin", benutzer);
            LOG.info("Admin-Login: " + benutzer);
            Weiterleitung.zu(req, resp, "admin/index.jsp");
        } else {
            LoginSchutz.STANDARD.fehlversuch(schluessel);
            LOG.warning("Admin-Login fehlgeschlagen: " + benutzer + " von " + req.getRemoteAddr());
            req.setAttribute("loginFehler", "Benutzername oder Passwort stimmt nicht.");
            req.getRequestDispatcher("/admin/login.jsp").forward(req, resp);
        }
    }

    // ---------- Produkte ----------

    /** Produkt im Shop aus- oder einblenden. */
    private void produktSichtbar(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        int id = Eingabe.zahl(req, "id", 0);
        boolean aktiv = "1".equals(req.getParameter("aktiv"));
        if (produkte.finde(id) != null) {
            produkte.setAktiv(id, aktiv);
            Weiterleitung.hinweis(req, aktiv ? "Das Produkt ist wieder im Shop sichtbar." : "Das Produkt ist jetzt im Shop ausgeblendet.");
        }
        Weiterleitung.zu(req, resp, "admin/produkte.jsp");
    }

    // ---------- Bestellungen ----------

    /** Bestellstatus ändern; Regeln und Versandmail im BestellService. */
    private void statusAendern(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        try {
            String meldung = bestellService.statusAendern(Eingabe.zahl(req, "id", 0), Eingabe.text(req, "status", 20));
            if (meldung != null) Weiterleitung.hinweis(req, meldung);
        } catch (GeschaeftsFehler e) {
            Weiterleitung.hinweis(req, e.getMessage());
        }
        Weiterleitung.zu(req, resp, Weiterleitung.zurueckAdmin(req, "bestellungen.jsp"));
    }

    // ---------- Stornos ----------

    /** Workshop-Buchung durch den Geschäftsführer stornieren. */
    private void buchungStornieren(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        try {
            Buchung b = buchungService.stornierenDurchAdmin(Eingabe.zahl(req, "id", 0));
            Weiterleitung.hinweis(req, "Buchung " + b.getBuchungsnummer() + " wurde storniert, die Plätze sind wieder frei.");
        } catch (GeschaeftsFehler e) {
            Weiterleitung.hinweis(req, e.getMessage());
        }
        Weiterleitung.zu(req, resp, Weiterleitung.zurueckAdmin(req, "index.jsp"));
    }

    /** Tischreservierung durch den Geschäftsführer stornieren. */
    private void reservierungStornieren(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        try {
            reservierungService.stornierenDurchAdmin(Eingabe.zahl(req, "id", 0));
            Weiterleitung.hinweis(req, "Die Reservierung wurde storniert.");
        } catch (GeschaeftsFehler e) {
            Weiterleitung.hinweis(req, e.getMessage());
        }
        Weiterleitung.zu(req, resp, Weiterleitung.zurueckAdmin(req, "reservierungen.jsp"));
    }

    // ---------- Gutscheine ----------

    /** Neuen Gutschein aus dem Formular anlegen (Code, Prozent oder Betrag, optionale Grenzen). */
    private void neuerGutschein(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        // 1. Felder lesen und prüfen. Fehler sammeln wir in einer Map (Feldname → Meldung).
        Map<String, String> fehler = Eingabe.neueFehlerliste();
        Gutschein g = new Gutschein();
        g.setCode(Eingabe.text(req, "code", 30).toUpperCase());   // Codes immer in Großbuchstaben
        String art = Eingabe.text(req, "art", 10);
        if (!g.getCode().matches("[A-Z0-9]{4,30}")) fehler.put("code", "4–30 Zeichen, nur Buchstaben A–Z und Ziffern.");
        // Entweder Prozent ODER fester Betrag – je nach gewähltem Radio-Button
        if (art.equals("prozent")) {
            int prozent = Eingabe.zahl(req, "wert", 0);
            if (prozent < 1 || prozent > 100) fehler.put("wert", "Prozent zwischen 1 und 100.");
            g.setProzent(prozent);
        } else {
            double betrag = Eingabe.betrag(req, "wert", -1);
            if (betrag <= 0 || betrag > 500) fehler.put("wert", "Betrag zwischen 0,01 und 500 €.");
            g.setBetrag(betrag);
        }
        // Optionale Grenzen: Mindestwert, Ablaufdatum, Höchstzahl (leer = keine Grenze)
        double mindestwert = Eingabe.betrag(req, "mindestwert", 0);
        g.setMindestwert(Math.max(0, mindestwert));
        String bis = Eingabe.text(req, "gueltig_bis", 10);
        if (!bis.isEmpty()) {
            try {
                g.setGueltigBis(LocalDate.parse(bis));
                if (g.getGueltigBis().isBefore(LocalDate.now())) fehler.put("gueltig_bis", "Das Datum liegt in der Vergangenheit.");
            } catch (DateTimeParseException e) {
                fehler.put("gueltig_bis", "Bitte ein gültiges Datum wählen.");
            }
        }
        int max = Eingabe.zahl(req, "max", 0);
        g.setMaxEinloesungen(max > 0 ? max : null);

        // 2. Speichern. anlegen() liefert false, wenn der Code schon existiert (Primärschlüssel).
        if (fehler.isEmpty() && !gutscheine.anlegen(g)) fehler.put("code", "Diesen Code gibt es schon.");
        // 3a. Fehler: forward zurück zum Formular – die Eingaben (param.…) bleiben so erhalten
        if (!fehler.isEmpty()) {
            req.setAttribute("fehler", fehler);
            req.getRequestDispatcher("/admin/gutscheine.jsp").forward(req, resp);
            return;
        }
        // 3b. Erfolg: Redirect (Post/Redirect/Get), damit Neuladen den Gutschein nicht doppelt anlegt
        Weiterleitung.hinweis(req, "Gutschein " + g.getCode() + " (" + g.getWert() + ") wurde angelegt.");
        Weiterleitung.zu(req, resp, "admin/gutscheine.jsp");
    }

    /** Gutschein aktivieren oder deaktivieren. */
    private void gutscheinAktiv(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        gutscheine.setAktiv(Eingabe.text(req, "code", 30), "1".equals(req.getParameter("aktiv")));
        Weiterleitung.zu(req, resp, "admin/gutscheine.jsp");
    }

    // ---------- Bewertungen ----------

    /** Bewertung freigeben (frei = true) oder löschen (frei = false). */
    private void bewertungPruefen(HttpServletRequest req, HttpServletResponse resp, boolean frei) throws IOException {
        int id = Eingabe.zahl(req, "id", 0);
        boolean ok = frei ? bewertungen.freigeben(id) : bewertungen.loeschen(id);
        if (ok) Weiterleitung.hinweis(req, frei ? "Die Bewertung ist jetzt sichtbar." : "Die Bewertung wurde gelöscht.");
        Weiterleitung.zu(req, resp, "admin/bewertungen.jsp");
    }

    // ---------- Workshops ----------

    /** Neuen Workshop anlegen (höchstens 10 Plätze). */
    private void neuerWorkshop(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        Map<String, String> fehler = Eingabe.neueFehlerliste();
        String name = Eingabe.text(req, "name", 100);
        String beschreibung = Eingabe.text(req, "beschreibung", 255);
        String dauer = Eingabe.text(req, "dauer", 30);
        String level = Eingabe.text(req, "level", 30);
        int preis = Eingabe.zahl(req, "preis", -1);
        int plaetze = Eingabe.zahl(req, "plaetze", 0);

        if (name.isEmpty()) fehler.put("name", "Name fehlt.");
        if (beschreibung.isEmpty()) fehler.put("beschreibung", "Beschreibung fehlt.");
        if (dauer.isEmpty()) fehler.put("dauer", "Dauer fehlt.");
        if (level.isEmpty()) fehler.put("level", "Level fehlt.");
        if (preis < 0 || preis > 999) fehler.put("preis", "Preis zwischen 0 und 999 €.");
        if (plaetze < 1 || plaetze > 10) fehler.put("plaetze", "Höchstens 10 Plätze pro Termin.");

        if (!fehler.isEmpty()) {
            req.setAttribute("fehler", fehler);
            req.getRequestDispatcher("/admin/workshops.jsp").forward(req, resp);
            return;
        }
        workshops.neuerWorkshop(name, beschreibung, dauer, level, preis, plaetze);
        Weiterleitung.hinweis(req, "Workshop „" + name + "“ wurde angelegt. Jetzt kannst du Termine dafür eintragen.");
        Weiterleitung.zu(req, resp, "admin/workshops.jsp");
    }

    /** Neuen Termin für einen Workshop anlegen (nicht in der Vergangenheit, Ende nach Beginn). */
    private void neuerTermin(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        Map<String, String> fehler = Eingabe.neueFehlerliste();
        int workshopId = Eingabe.zahl(req, "workshop", 0);
        String von = Eingabe.text(req, "von", 5);
        String bis = Eingabe.text(req, "bis", 5);
        LocalDate datum = null;
        try {
            datum = LocalDate.parse(Eingabe.text(req, "datum", 10));   // <input type="date"> liefert 2026-11-07
            if (datum.isBefore(LocalDate.now())) fehler.put("datum", "Das Datum liegt in der Vergangenheit.");
        } catch (DateTimeParseException e) {
            fehler.put("datum", "Bitte ein Datum wählen.");
        }
        if (workshops.getWorkshops().stream().noneMatch(w -> w.getId() == workshopId)) fehler.put("workshop", "Bitte einen Workshop wählen.");
        if (!von.matches("\\d{2}:\\d{2}") || !bis.matches("\\d{2}:\\d{2}") || von.compareTo(bis) >= 0) {
            fehler.put("uhrzeit", "Bitte Beginn und Ende angeben (Ende nach Beginn).");
        }

        if (!fehler.isEmpty()) {
            req.setAttribute("fehler", fehler);
            req.getRequestDispatcher("/admin/workshops.jsp").forward(req, resp);
            return;
        }
        workshops.neuerTermin(workshopId, datum, von + " – " + bis);
        Weiterleitung.hinweis(req, "Der Termin wurde eingetragen und ist ab sofort buchbar.");
        Weiterleitung.zu(req, resp, "admin/workshops.jsp");
    }
}
