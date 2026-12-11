package de.bohnenglueck.service;

/**
 * Eine fachliche Regel wurde verletzt, z. B. „Termin ausgebucht“ oder „Stornofrist abgelaufen“.
 *
 * Die Meldung ist für Besucher formuliert und kann direkt angezeigt werden. Technische Fehler
 * (Datenbank nicht erreichbar) sind dagegen DatenbankFehler und führen zur Fehlerseite.
 *
 * Eine „checked“ Exception (extends Exception): Der Compiler zwingt jeden Aufrufer, sie zu behandeln –
 * so kann kein Servlet vergessen, dem Besucher eine Meldung zu zeigen.
 */
public class GeschaeftsFehler extends Exception {

    private static final long serialVersionUID = 1L;

    /** Zu welchem Formularfeld gehört der Fehler (z. B. "personen")? null = allgemeiner Hinweis. */
    private final String feld;

    /** Fehler ohne bestimmtes Formularfeld (wird oben auf der Seite angezeigt). */
    public GeschaeftsFehler(String meldung) {
        this(meldung, null);
    }

    /** Fehler, der neben einem bestimmten Formularfeld angezeigt werden soll. */
    public GeschaeftsFehler(String meldung, String feld) {
        super(meldung);
        this.feld = feld;
    }

    public String getFeld() { return feld; }
}
