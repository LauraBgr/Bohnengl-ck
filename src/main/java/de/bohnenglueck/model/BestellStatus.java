package de.bohnenglueck.model;

/**
 * Status einer Shop-Bestellung. Ein enum ist eine feste Liste erlaubter Werte –
 * so kann im Code kein Tippfehler wie "versandt" entstehen.
 *
 * In der Datenbank steht der Schlüssel (z. B. "in_bearbeitung"), auf der Website die Bezeichnung.
 * In der JSP: ${bestellung.status.bezeichnung}
 */
public enum BestellStatus {

    EINGEGANGEN("eingegangen", "Eingegangen"),
    IN_BEARBEITUNG("in_bearbeitung", "In Bearbeitung"),
    VERSENDET("versendet", "Versendet"),
    ZUGESTELLT("zugestellt", "Zugestellt"),
    STORNIERT("storniert", "Storniert");

    private final String schluessel;
    private final String bezeichnung;

    /** Jeder enum-Wert bekommt seinen Datenbank-Schlüssel und seinen Anzeigetext mit. */
    BestellStatus(String schluessel, String bezeichnung) {
        this.schluessel = schluessel;
        this.bezeichnung = bezeichnung;
    }

    public String getSchluessel() { return schluessel; }
    public String getBezeichnung() { return bezeichnung; }

    /** Für die JSP, weil EL nicht direkt name() aufrufen kann. */
    public String getName() { return name(); }

    /** Fortschritt für die Anzeige im Kundenkonto: 1 bis 4 (storniert = 0). */
    public int getSchritt() {
        return this == STORNIERT ? 0 : ordinal() + 1;
    }

    /** Wandelt den Text aus der Datenbank bzw. dem Formular um, oder null, wenn er unbekannt ist. */
    public static BestellStatus aus(String schluessel) {
        for (BestellStatus s : values()) {
            if (s.schluessel.equals(schluessel)) return s;
        }
        return null;
    }
}
