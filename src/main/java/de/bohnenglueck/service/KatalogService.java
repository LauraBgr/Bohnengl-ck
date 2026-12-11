package de.bohnenglueck.service;

import de.bohnenglueck.db.ProduktDao;
import de.bohnenglueck.db.WorkshopDao;
import de.bohnenglueck.model.Produkt;
import de.bohnenglueck.model.Termin;
import java.util.List;

/**
 * Lesender Zugriff auf das Angebot: Produkte und Workshop-Termine.
 * Benutzt vom REST-Service (ProduktResource, TerminResource) und von „Zuletzt angesehen“.
 * Regel an EINER Stelle: Ausgeblendete Produkte und vergangene Termine gibt es nach außen nicht.
 */
public class KatalogService {

    private final ProduktDao produkte;
    private final WorkshopDao workshops;

    /** Normaler Konstruktor für die Anwendung: arbeitet mit den echten DAOs. */
    public KatalogService() {
        this(new ProduktDao(), new WorkshopDao());
    }

    /** Konstruktor für Tests: Hier kann man eigene (falsche) DAOs übergeben. */
    public KatalogService(ProduktDao produkte, WorkshopDao workshops) {
        this.produkte = produkte;
        this.workshops = workshops;
    }

    /** Produkte im Shop, optional gefiltert (leer = alle). */
    public List<Produkt> produkte(String suchtext, String kategorie) {
        return produkte.suche(suchtext, kategorie, "");
    }

    /** Ein sichtbares Produkt, oder null (gibt es nicht oder ausgeblendet). */
    public Produkt produkt(int id) {
        Produkt p = produkte.finde(id);
        return p != null && p.isAktiv() ? p : null;
    }

    /** Mehrere Produkte in der angegebenen Reihenfolge; fehlende oder ausgeblendete fallen weg. */
    public List<Produkt> produkte(List<Integer> ids) {
        return produkte.finde(ids);
    }

    /** Alle Termine, die noch nicht begonnen haben. */
    public List<Termin> buchbareTermine() {
        return workshops.getTermine().stream().filter(t -> !t.isVorbei()).toList();
    }
}
