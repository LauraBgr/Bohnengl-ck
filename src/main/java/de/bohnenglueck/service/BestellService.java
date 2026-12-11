package de.bohnenglueck.service;

import de.bohnenglueck.db.BestellungDao;
import de.bohnenglueck.db.GutscheinDao;
import de.bohnenglueck.db.ProduktDao;
import de.bohnenglueck.model.BestellStatus;
import de.bohnenglueck.model.Bestellung;
import de.bohnenglueck.model.Gutschein;
import de.bohnenglueck.model.Position;
import de.bohnenglueck.model.Produkt;
import de.bohnenglueck.model.Warenkorb;
import de.bohnenglueck.util.Mail;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Geschäftsregeln und Ablauf im Shop: Artikel in den Warenkorb, Gutschein einlösen,
 * Bestellung abschließen, Status ändern (mit Versandmail).
 */
public class BestellService {

    private final ProduktDao produkte;
    private final GutscheinDao gutscheine;
    private final BestellungDao bestellungen;

    /** Normaler Konstruktor für die Anwendung: arbeitet mit den echten DAOs. */
    public BestellService() {
        this(new ProduktDao(), new GutscheinDao(), new BestellungDao());
    }

    /** Konstruktor für Tests: Man kann „Attrappen“ statt der echten DAOs übergeben (siehe BestellServiceTest). */
    public BestellService(ProduktDao produkte, GutscheinDao gutscheine, BestellungDao bestellungen) {
        this.produkte = produkte;
        this.gutscheine = gutscheine;
        this.bestellungen = bestellungen;
    }

    /**
     * Legt ein Produkt in den Warenkorb. Preis und Name kommen IMMER aus der Datenbank,
     * nie aus dem Formular – sonst könnte jemand den Preis im HTML ändern.
     */
    public Produkt inDenWarenkorb(Warenkorb korb, int produktId, int menge) throws GeschaeftsFehler {
        Produkt p = produkte.finde(produktId);
        if (p == null || !p.isAktiv()) throw new GeschaeftsFehler("Dieses Produkt gibt es leider nicht mehr.");
        if (menge < 1) throw new GeschaeftsFehler("Bitte gib eine Menge ab 1 an.");
        korb.hinzufuegen(p, menge);
        return p;
    }

    /** Prüft einen Gutscheincode gegen den aktuellen Warenkorb und hinterlegt ihn. */
    public Gutschein gutscheinEinloesen(Warenkorb korb, String code) throws GeschaeftsFehler {
        Gutschein g = gutscheine.finde(code);
        if (g == null) throw new GeschaeftsFehler("Diesen Gutscheincode gibt es leider nicht.");
        String problem = g.pruefen(korb.getWarenwert(), LocalDate.now());
        if (problem != null) throw new GeschaeftsFehler(problem);
        korb.setGutschein(g);
        return g;
    }

    /**
     * Vor der Kasse: Artikel, die inzwischen im Admin-Bereich ausgeblendet wurden, fliegen raus.
     * @return die Namen der entfernten Artikel (leer, wenn alles noch da ist)
     */
    public List<String> warenkorbAktualisieren(Warenkorb korb) {
        List<String> entfernt = new ArrayList<>();
        for (Position pos : new ArrayList<>(korb.getPositionen())) {
            Produkt p = produkte.finde(pos.getProduktId());
            if (p == null || !p.isAktiv()) {
                korb.entfernen(pos.getProduktId());
                entfernt.add(pos.getName());
            }
        }
        return entfernt;
    }

    /** Speichert eine bezahlte Bestellung, löst den Gutschein ein, leert den Warenkorb, schickt die Bestätigung. */
    public void bestellen(Bestellung bestellung, Warenkorb korb) throws GeschaeftsFehler {
        try {
            bestellungen.speichern(bestellung);
        } catch (BestellungDao.GutscheinUngueltig e) {
            korb.setGutschein(null);
            throw new GeschaeftsFehler("Der Gutschein " + bestellung.getGutscheinCode()
                    + " ist leider nicht mehr gültig und wurde entfernt. Es wurde nichts berechnet.");
        }
        korb.leeren();
        Mail.bestellungBestaetigen(bestellung);
    }

    /**
     * Ändert den Status einer Bestellung. Bei „versendet“ bekommt der Kunde eine Mail.
     * @return Meldung für den Geschäftsführer, oder null wenn sich nichts geändert hat
     */
    public String statusAendern(int bestellungId, String statusSchluessel) throws GeschaeftsFehler {
        BestellStatus status = BestellStatus.aus(statusSchluessel);
        if (status == null) throw new GeschaeftsFehler("Unbekannter Status.");
        Bestellung b = bestellungen.finde(bestellungId);
        if (b == null) throw new GeschaeftsFehler("Diese Bestellung gibt es nicht.");
        if (!bestellungen.statusSetzen(bestellungId, status)) return null;
        String meldung = "Bestellung " + b.getBestellnummer() + ": " + status.getBezeichnung() + ".";
        if (status == BestellStatus.VERSENDET) {
            Mail.versandMelden(b);
            meldung += " Der Kunde wurde per E-Mail benachrichtigt.";
        }
        return meldung;
    }
}
