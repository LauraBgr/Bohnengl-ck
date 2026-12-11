package de.bohnenglueck.db;

/**
 * Wird geworfen, wenn bei der Datenbank etwas schiefgeht (z. B. MySQL läuft nicht).
 *
 * Es ist eine RuntimeException ("unchecked"): Sie muss nicht überall mit throws angegeben werden.
 * Das ist praktisch, weil die JSP-Seiten die DAO-Methoden direkt per EL aufrufen.
 * Tomcat zeigt dann die Fehlerseite fehler.jsp an (eingestellt in web.xml).
 */
public class DatenbankFehler extends RuntimeException {
    /**
     * @param meldung was schiefging (für das Log)
     * @param ursache die ursprüngliche SQLException, damit im Log die genaue Ursache steht
     */
    public DatenbankFehler(String meldung, Throwable ursache) {
        super(meldung, ursache);
    }
}
