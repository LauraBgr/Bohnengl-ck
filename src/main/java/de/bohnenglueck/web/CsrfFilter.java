package de.bohnenglueck.web;

import de.bohnenglueck.util.Token;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebFilter;
import jakarta.servlet.http.HttpFilter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import java.util.logging.Logger;

/**
 * Schutz vor CSRF („Cross-Site Request Forgery“).
 *
 * Das Problem: Ist der Geschäftsführer eingeloggt und besucht nebenbei eine fremde Website, könnte diese
 * unbemerkt ein Formular an /bohnenglueck/admin/aktion schicken – der Browser hängt das Session-Cookie
 * automatisch an, und es sähe aus, als hätte der Admin selbst geklickt.
 *
 * Die Lösung: Jede Session bekommt ein geheimes Zufalls-Token. Jedes Formular der Website schickt es
 * als verstecktes Feld mit (<input type="hidden" name="csrf" value="${sessionScope.csrf}">).
 * Eine fremde Seite kennt das Token nicht – ihr POST wird hier abgewiesen.
 *
 * Der Filter läuft vor JEDER Anfrage ("/*"), also für Servlets und JSP-Seiten gleichermaßen.
 */
@WebFilter("/*")
public class CsrfFilter extends HttpFilter {

    private static final Logger LOG = Logger.getLogger(CsrfFilter.class.getName());
    public static final String NAME = "csrf";

    @Override
    protected void doFilter(HttpServletRequest req, HttpServletResponse resp, FilterChain chain)
            throws IOException, ServletException {
        // Kein Token nötig: der REST-Service (/api/… hat eigene Regeln, siehe BasicAuthFilter) und statische
        // Dateien (CSS, Bilder, JavaScript). Sonst würde schon jedes Bild eine Session anlegen.
        String pfad = req.getServletPath();
        if (pfad.startsWith("/api") || pfad.startsWith("/css/") || pfad.startsWith("/bilder/") || pfad.startsWith("/js/") || pfad.startsWith("/fonts/")) {
            chain.doFilter(req, resp);
            return;
        }
        HttpSession session = req.getSession();
        String erwartet = (String) session.getAttribute(NAME);
        if (erwartet == null) {
            erwartet = Token.neu();
            session.setAttribute(NAME, erwartet);
        }

        if ("POST".equals(req.getMethod()) && !Token.gleich(erwartet, req.getParameter(NAME))) {
            LOG.warning("CSRF-Token fehlt oder falsch: " + req.getRequestURI());
            // 403 = Forbidden. web.xml zeigt dafür eine eigene Seite (403.jsp) mit Erklärung.
            resp.sendError(HttpServletResponse.SC_FORBIDDEN);
            return;
        }
        chain.doFilter(req, resp);
    }
}
