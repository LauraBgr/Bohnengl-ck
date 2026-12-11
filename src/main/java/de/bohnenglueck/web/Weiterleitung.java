package de.bohnenglueck.web;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import de.bohnenglueck.util.Mail;
import java.io.IOException;
import java.util.regex.Pattern;

/**
 * Hilfsmethoden für Weiterleitungen nach einem Formular.
 *
 * Muster "Post/Redirect/Get": Nach einem POST leitet das Servlet den Browser mit einem Redirect
 * auf eine normale Seite (GET) weiter. Lädt man diese Seite neu, wird das Formular NICHT
 * noch einmal abgeschickt (sonst gäbe es z. B. doppelte Bestellungen).
 */
final class Weiterleitung {

    // Erlaubte Rücksprung-Ziele: nur eigene Seiten wie "shop.jsp?kat=bohnen".
    // So kann niemand einen Link bauen, der nach dem Login auf eine fremde Website umleitet.
    private static final Pattern EIGENE_SEITE = Pattern.compile("^[a-z0-9-]+\\.jsp([?#][^\\s:]*)?$");

    /** Privater Konstruktor: Diese Klasse hat nur statische Methoden, Objekte davon braucht man nicht. */
    private Weiterleitung() { }

    /** Leitet auf eine Seite dieser Webanwendung weiter, z. B. zu("warenkorb.jsp"). */
    static void zu(HttpServletRequest req, HttpServletResponse resp, String seite) throws IOException {
        // getContextPath() = "/bohnenglueck" → ergibt "/bohnenglueck/warenkorb.jsp"
        resp.sendRedirect(req.getContextPath() + "/" + seite);
    }

    /** Liefert das Ziel aus dem Formularfeld "zurueck", wenn es eine eigene Seite ist, sonst den Ersatz. */
    static String zurueck(HttpServletRequest req, String ersatz) {
        String ziel = req.getParameter("zurueck");
        return ziel != null && EIGENE_SEITE.matcher(ziel).matches() ? ziel : ersatz;
    }

    /**
     * Wie zurueck(), aber für Seiten im Ordner admin/: So landet der Geschäftsführer nach einer Aktion
     * wieder auf derselben gefilterten Liste, z. B. "bestellungen.jsp?status=eingegangen&s=2".
     */
    static String zurueckAdmin(HttpServletRequest req, String ersatz) {
        return "admin/" + zurueck(req, ersatz);
    }

    /** Merkt sich eine kurze Meldung, die auf der nächsten Seite einmal oben angezeigt wird (siehe kopf.jspf). */
    static void hinweis(HttpServletRequest req, String text) {
        req.getSession().setAttribute("hinweis", text);
    }

    /**
     * Anfang des Links in der Mail. Steht in der Mail-Konfiguration eine feste Adresse (seite=…), nehmen wir die.
     * Sonst bauen wir sie aus der Anfrage (für den lokalen Betrieb). Eine feste Adresse ist sicherer, weil der
     * Host-Header einer Anfrage gefälscht sein kann.
     */
    static String basisAdresse(HttpServletRequest req) {
        String fest = Mail.seitenAdresse();
        if (fest != null) return fest;
        int port = req.getServerPort();
        boolean standardPort = ("http".equals(req.getScheme()) && port == 80) || ("https".equals(req.getScheme()) && port == 443);
        return req.getScheme() + "://" + req.getServerName() + (standardPort ? "" : ":" + port) + req.getContextPath() + "/";
    }
}
