package de.bohnenglueck.web;

import de.bohnenglueck.db.ProduktDao;
import de.bohnenglueck.quiz.KaffeeQuiz;
import de.bohnenglueck.util.Eingabe;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

/**
 * Nimmt die Antworten des Kaffee-Quiz entgegen (Formular auf quiz.jsp).
 *
 * @WebServlet("/quiz") verbindet dieses Servlet mit der Adresse /bohnenglueck/quiz –
 * dafür braucht man keinen Eintrag in web.xml.
 */
@WebServlet("/quiz")
public class QuizServlet extends HttpServlet {

    /** Verarbeitet eine Antwort des Quiz (eine Frage pro Seite) bzw. „neu starten“. */
    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        HttpSession session = req.getSession();

        // "Quiz neu starten": alte Antworten und Ergebnis löschen
        if (req.getParameter("neu") != null) {
            session.removeAttribute("quizAntworten");
            session.removeAttribute("quizErgebnis");
            Weiterleitung.zu(req, resp, "quiz.jsp");
            return;
        }

        // Die Antworten liegen in einer Map in der Session (Frage-Schlüssel → Antwort)
        @SuppressWarnings("unchecked")
        Map<String, String> antworten = (Map<String, String>) session.getAttribute("quizAntworten");
        if (antworten == null) {
            antworten = new HashMap<>();
            session.setAttribute("quizAntworten", antworten);
        }

        int nr = Eingabe.zahl(req, "frage", 1);
        String antwort = req.getParameter("antwort");
        if (!KaffeeQuiz.gueltig(nr, antwort)) {
            // Nichts ausgewählt → dieselbe Frage noch einmal mit Hinweis
            Weiterleitung.zu(req, resp, "quiz.jsp?frage=" + Math.max(1, Math.min(nr, KaffeeQuiz.FRAGEN.size())) + "&fehlt=1");
            return;
        }
        antworten.put(KaffeeQuiz.FRAGEN.get(nr - 1).schluessel(), antwort);

        if (nr < KaffeeQuiz.FRAGEN.size()) {
            Weiterleitung.zu(req, resp, "quiz.jsp?frage=" + (nr + 1));
        } else if (antworten.size() == KaffeeQuiz.FRAGEN.size()) {
            // Letzte Frage beantwortet → Ergebnis mit den Bohnen aus der Datenbank berechnen
            session.setAttribute("quizErgebnis", KaffeeQuiz.berechnen(antworten, new ProduktDao().getBohnen()));
            Weiterleitung.zu(req, resp, "quiz.jsp?ergebnis=1");
        } else {
            Weiterleitung.zu(req, resp, "quiz.jsp");   // es fehlt noch eine frühere Antwort
        }
    }
}
