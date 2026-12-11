package de.bohnenglueck.web;

import de.bohnenglueck.service.KatalogService;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebFilter;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpFilter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/**
 * „Zuletzt angesehen“ mit einem eigenen Cookie (Vorlesung Kap. 6, Folien 27 und 28).
 *
 * Anders als die Session (die nach 60 Minuten weg ist) bleibt ein Cookie mit setMaxAge im Browser
 * gespeichert – hier 30 Tage. Im Cookie stehen nur Produktnummern wie "7-3-12", keine persönlichen Daten.
 *
 * Der Filter läuft vor produkt.jsp und shop.jsp:
 *   1. getCookies() liest die bisherige Liste aus dem Request.
 *   2. Auf produkt.jsp?id=… kommt das Produkt nach vorn, und addCookie() schickt die neue Liste zurück.
 *      Das muss VOR der JSP passieren: Cookies stehen im HTTP-Header, und der ist weg, sobald HTML gesendet wird.
 *   3. Die Produkte dazu legt er als Request-Attribut "zuletztAngesehen" ab – die JSP zeigt sie nur noch an.
 */
@WebFilter({"/produkt.jsp", "/shop.jsp"})
public class ZuletztAngesehenFilter extends HttpFilter {

    static final String NAME = "zuletzt";
    static final int ANZAHL = 6;
    private static final int GUELTIG_SEKUNDEN = 30 * 24 * 60 * 60;   // 30 Tage

    private final KatalogService katalog = new KatalogService();

    @Override
    protected void doFilter(HttpServletRequest req, HttpServletResponse resp, FilterChain chain)
            throws IOException, ServletException {
        List<Integer> ids = lesen(req.getCookies());

        int aktuell = 0;
        if (req.getServletPath().equals("/produkt.jsp")) {
            aktuell = idAus(req.getParameter("id"));
            if (aktuell > 0) {
                ids = vorne(ids, aktuell);
                Cookie c = new Cookie(NAME, String.join("-", ids.stream().map(String::valueOf).toList()));
                c.setMaxAge(GUELTIG_SEKUNDEN);
                c.setPath(req.getContextPath().isEmpty() ? "/" : req.getContextPath());   // gilt für die ganze Anwendung
                c.setHttpOnly(true);                    // JavaScript kommt nicht heran
                c.setAttribute("SameSite", "Lax");      // wird bei Anfragen fremder Seiten nicht mitgeschickt
                resp.addCookie(c);
            }
        }

        // Für die Anzeige: ohne das gerade geöffnete Produkt, nur sichtbare Produkte
        final int ohne = aktuell;
        List<Integer> anzeigen = ids.stream().filter(id -> id != ohne).limit(4).toList();
        req.setAttribute("zuletztAngesehen", anzeigen.isEmpty() ? List.of() : katalog.produkte(anzeigen));
        chain.doFilter(req, resp);
    }

    /** Liest die Produktnummern aus dem Cookie. Alles, was keine Zahl ist, wird ignoriert (Cookies kann jeder ändern). */
    static List<Integer> lesen(Cookie[] cookies) {
        List<Integer> ids = new ArrayList<>();
        if (cookies == null) return ids;
        for (Cookie c : cookies) {
            if (!NAME.equals(c.getName())) continue;
            for (String teil : c.getValue().split("-")) {
                int id = idAus(teil);
                if (id > 0 && !ids.contains(id) && ids.size() < ANZAHL) ids.add(id);
            }
        }
        return ids;
    }

    /** Setzt die id an den Anfang und kürzt die Liste auf ANZAHL Einträge. */
    static List<Integer> vorne(List<Integer> ids, int id) {
        List<Integer> neu = new ArrayList<>();
        neu.add(id);
        for (int alt : ids) {
            if (alt != id && neu.size() < ANZAHL) neu.add(alt);
        }
        return neu;
    }

    /** Liest eine Produktnummer sicher: nur Ziffern, sonst 0. */
    private static int idAus(String text) {
        if (text == null || !text.matches("[0-9]{1,9}")) return 0;
        return Integer.parseInt(text);
    }
}
