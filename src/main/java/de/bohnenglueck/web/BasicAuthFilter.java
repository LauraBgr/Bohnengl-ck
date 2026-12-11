package de.bohnenglueck.web;

import de.bohnenglueck.db.KundeDao;
import de.bohnenglueck.util.LoginSchutz;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebFilter;
import jakarta.servlet.http.HttpFilter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletRequestWrapper;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.Principal;
import java.util.Base64;
import java.util.logging.Logger;

/**
 * HTTP Basic Authentication für die Admin-Schnittstelle /api/admin/… (Vorlesung Kap. 6, Folien 22 und 23).
 *
 * Ablauf wie auf der Folie:
 *   1. Der Client ruft eine geschützte URL auf – ohne Anmeldung.
 *   2. Der Server antwortet 401 Unauthorized mit dem Header  WWW-Authenticate: Basic realm="…".
 *      (Ein Browser zeigt daraufhin ein Anmeldefenster.)
 *   3. Der Client schickt dieselbe Anfrage noch einmal, jetzt mit dem Header
 *      Authorization: Basic <Base64 von "benutzer:passwort">  – und zwar bei JEDER Anfrage.
 *   4. Stimmen die Angaben, geht die Anfrage weiter; getRemoteUser() und getAuthType() liefern
 *      dann den Benutzernamen und "BASIC".
 *
 * Wichtig: Base64 ist KEINE Verschlüsselung, nur eine Umschreibung. Darum erzwingt die web.xml für
 * /api/admin/* HTTPS (security-constraint CONFIDENTIAL) – sonst ginge das Passwort lesbar über das Netz.
 */
@WebFilter("/api/admin/*")
public class BasicAuthFilter extends HttpFilter {

    private static final Logger LOG = Logger.getLogger(BasicAuthFilter.class.getName());
    static final String REALM = "Bohnenglück intern";

    private final KundeDao kunden = new KundeDao();

    @Override
    protected void doFilter(HttpServletRequest req, HttpServletResponse resp, FilterChain chain)
            throws IOException, ServletException {
        String[] daten = zugangsdaten(req.getHeader("Authorization"));
        if (daten == null) {
            verweigern(resp, "Anmeldung erforderlich.");
            return;
        }
        String benutzer = daten[0];
        String schluessel = "admin:" + benutzer;
        // Derselbe Schutz vor Durchprobieren wie beim Login-Formular (5 Fehlversuche → 15 Minuten gesperrt)
        if (LoginSchutz.STANDARD.gesperrtMinuten(schluessel) > 0) {
            resp.setStatus(429);   // 429 Too Many Requests
            resp.setContentType("application/json; charset=UTF-8");
            resp.getWriter().write("{\"status\":429,\"meldung\":\"Zu viele Fehlversuche. Bitte später noch einmal.\"}");
            return;
        }
        if (!kunden.adminLogin(benutzer, daten[1])) {
            LoginSchutz.STANDARD.fehlversuch(schluessel);
            LOG.warning("REST: Basic-Auth fehlgeschlagen für " + benutzer + " von " + req.getRemoteAddr());
            verweigern(resp, "Benutzername oder Passwort stimmt nicht.");
            return;
        }
        LoginSchutz.STANDARD.erfolg(schluessel);
        // Den Request „einpacken“, damit getRemoteUser() & Co. den angemeldeten Benutzer liefern –
        // so, als hätte Tomcat selbst die Anmeldung geprüft.
        chain.doFilter(new AngemeldeterRequest(req, benutzer), resp);
    }

    /**
     * Liest Benutzer und Passwort aus dem Header "Authorization: Basic dXNlcjpwYXNz".
     * @return {benutzer, passwort} oder null, wenn der Header fehlt oder kaputt ist
     */
    static String[] zugangsdaten(String header) {
        if (header == null || !header.regionMatches(true, 0, "Basic ", 0, 6)) return null;
        try {
            String klartext = new String(Base64.getDecoder().decode(header.substring(6).trim()), StandardCharsets.UTF_8);
            int doppelpunkt = klartext.indexOf(':');   // das Passwort darf selbst ":" enthalten, der Name nicht
            if (doppelpunkt < 1) return null;
            return new String[] { klartext.substring(0, doppelpunkt), klartext.substring(doppelpunkt + 1) };
        } catch (IllegalArgumentException e) {
            return null;   // kein gültiges Base64
        }
    }

    /** Antwort 401 mit WWW-Authenticate-Header (Schritt 2 oben) und einer JSON-Meldung. */
    private static void verweigern(HttpServletResponse resp, String meldung) throws IOException {
        resp.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        resp.setHeader("WWW-Authenticate", "Basic realm=\"" + REALM + "\", charset=\"UTF-8\"");
        resp.setContentType("application/json; charset=UTF-8");
        resp.getWriter().write("{\"status\":401,\"meldung\":\"" + meldung + "\"}");
    }

    /** Ein Request, der den angemeldeten Benutzer kennt (Wrapper-Muster: alles andere reicht er unverändert durch). */
    private static final class AngemeldeterRequest extends HttpServletRequestWrapper {
        private final String benutzer;

        /** Packt den ursprünglichen Request ein und merkt sich den geprüften Benutzernamen. */
        AngemeldeterRequest(HttpServletRequest original, String benutzer) {
            super(original);
            this.benutzer = benutzer;
        }

        /** HttpServletRequest#getRemoteUser() – wie auf Folie 22. */
        @Override public String getRemoteUser() { return benutzer; }
        /** HttpServletRequest#getAuthType() liefert die Art der Anmeldung. */
        @Override public String getAuthType() { return HttpServletRequest.BASIC_AUTH; }
        /** Für JAX-RS: SecurityContext.getUserPrincipal() greift hierauf zurück. */
        @Override public Principal getUserPrincipal() { return () -> benutzer; }
        /** Es gibt nur eine Rolle: Geschäftsführer. */
        @Override public boolean isUserInRole(String rolle) { return "admin".equals(rolle); }
    }
}
