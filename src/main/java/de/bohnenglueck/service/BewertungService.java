package de.bohnenglueck.service;

import de.bohnenglueck.db.BewertungDao;
import de.bohnenglueck.db.ProduktDao;
import de.bohnenglueck.model.Kunde;
import de.bohnenglueck.model.Produkt;

/**
 * Regel gegen Spam bei Bewertungen:
 * Wer angemeldet ist und das Produkt gekauft hat („verifizierter Kauf“), dessen Bewertung erscheint sofort.
 * Alle anderen Bewertungen warten auf die Freigabe durch den Geschäftsführer (admin/bewertungen.jsp).
 */
public class BewertungService {

    private final BewertungDao bewertungen;
    private final ProduktDao produkte;

    /** Normaler Konstruktor für die Anwendung: arbeitet mit den echten DAOs. */
    public BewertungService() {
        this(new BewertungDao(), new ProduktDao());
    }

    /** Konstruktor für Tests: Attrappen statt Datenbank. */
    public BewertungService(BewertungDao bewertungen, ProduktDao produkte) {
        this.bewertungen = bewertungen;
        this.produkte = produkte;
    }

    /**
     * Prüft und speichert eine Bewertung.
     * @param kunde angemeldeter Kunde oder null
     * @return true, wenn sie sofort sichtbar ist; false, wenn sie auf Freigabe wartet
     */
    public boolean bewerten(int produktId, Kunde kunde, String name, int sterne, String text) throws GeschaeftsFehler {
        Produkt p = produkte.finde(produktId);
        if (p == null || !p.isAktiv()) throw new GeschaeftsFehler("Dieses Produkt gibt es nicht.");
        if (sterne < 1 || sterne > 5 || name == null || name.isBlank()) {
            throw new GeschaeftsFehler("Bitte wähle 1 bis 5 Sterne und gib deinen Namen an.");
        }
        boolean sofort = kunde != null && bewertungen.hatGekauft(kunde.getId(), produktId);
        bewertungen.speichern(produktId, kunde == null ? null : kunde.getId(), name.trim(), sterne, text, sofort);
        return sofort;
    }
}
