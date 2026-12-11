package de.bohnenglueck.web;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebFilter;
import jakarta.servlet.http.HttpFilter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;

/**
 * Schützt den Geschäftsführer-Bereich.
 *
 * Ein Filter läuft VOR jeder Seite, deren Adresse zum Muster passt – hier alles unter /admin/.
 * Ist niemand als Admin eingeloggt, wird auf die Login-Seite umgeleitet.
 * So muss man den Schutz nicht in jede einzelne Admin-Seite schreiben.
 */
@WebFilter("/admin/*")
public class AdminFilter extends HttpFilter {

    @Override
    protected void doFilter(HttpServletRequest req, HttpServletResponse resp, FilterChain chain)
            throws IOException, ServletException {
        String pfad = req.getRequestURI().substring(req.getContextPath().length());
        HttpSession session = req.getSession(false);   // false = keine neue Session anlegen
        boolean eingeloggt = session != null && session.getAttribute("admin") != null;
        boolean loginSeite = pfad.equals("/admin/login.jsp") || pfad.equals("/admin/login");

        if (eingeloggt || loginSeite) {
            // Admin-Seiten sollen nicht im Browser-Cache landen (sonst sieht man sie nach dem Logout per "Zurück")
            resp.setHeader("Cache-Control", "no-store");
            chain.doFilter(req, resp);    // weiter zur eigentlichen Seite
        } else {
            resp.sendRedirect(req.getContextPath() + "/admin/login.jsp");
        }
    }
}
