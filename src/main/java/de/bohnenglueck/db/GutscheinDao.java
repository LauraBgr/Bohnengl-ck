package de.bohnenglueck.db;

import de.bohnenglueck.model.Gutschein;
import jakarta.persistence.PersistenceException;
import java.util.List;

/**
 * DAO für Gutscheine – mit JPA statt JDBC (Vorlesung Kap. 10).
 *
 * Zum Vergleich: Die JDBC-Fassung dieser Klasse hatte 88 Zeilen mit SQL-Befehlen, PreparedStatement,
 * setNull/getInt/wasNull und einer Methode, die jede ResultSet-Zeile von Hand in ein Objekt umbaut.
 * Mit JPA übernimmt Hibernate das Umwandeln (objekt-relationales Mapping, Folie 15); die Spalten
 * stehen als Annotationen in der Klasse Gutschein.
 *
 * Eingelöst (Zähler erhöhen) wird weiter mit JDBC in BestellungDao.speichern, weil das in derselben
 * Transaktion wie die Bestellung passieren muss.
 */
public class GutscheinDao {

    /** Sucht einen Code (Groß-/Kleinschreibung egal). em.find sucht über den Primärschlüssel. @return den Gutschein oder null */
    public Gutschein finde(String code) {
        if (code == null || code.isBlank()) return null;
        return Jpa.lesen(em -> em.find(Gutschein.class, code.trim().toUpperCase()));
    }

    /**
     * Alle Gutscheine für den Admin-Bereich, aktive zuerst.
     * JPQL (Java Persistence Query Language) sieht aus wie SQL, fragt aber nach Klassen und Feldern
     * (Gutschein g, g.aktiv) statt nach Tabellen und Spalten.
     */
    public List<Gutschein> getAlle() {
        return Jpa.lesen(em -> em.createQuery(
                "SELECT g FROM Gutschein g ORDER BY g.aktiv DESC, g.erstelltAm DESC", Gutschein.class).getResultList());
    }

    /** Legt einen neuen Gutschein an (em.persist = INSERT). @return false, wenn es den Code schon gibt */
    public boolean anlegen(Gutschein g) {
        g.setCode(g.getCode().toUpperCase());
        try {
            return Jpa.schreiben(em -> {
                if (em.find(Gutschein.class, g.getCode()) != null) return false;
                em.persist(g);
                return true;
            });
        } catch (PersistenceException e) {
            return false;   // gleichzeitig angelegt: Primärschlüssel schon vergeben
        }
    }

    /**
     * Gutschein aktivieren oder deaktivieren.
     * Hier steht kein UPDATE: Das Objekt aus em.find ist „managed“ (Entity Life Cycle, Folie 18).
     * Hibernate merkt sich die Änderung durch setAktiv und schreibt sie beim commit selbst.
     */
    public void setAktiv(String code, boolean aktiv) {
        Jpa.schreiben(em -> {
            Gutschein g = em.find(Gutschein.class, code);
            if (g != null) g.setAktiv(aktiv);
            return null;
        });
    }
}
