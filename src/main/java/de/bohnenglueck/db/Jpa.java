package de.bohnenglueck.db;

import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import jakarta.persistence.EntityTransaction;
import jakarta.persistence.Persistence;
import java.util.function.Function;

/**
 * Zugang zu JPA (Vorlesung Kap. 10, Folien 17 und 23).
 *
 * Die EntityManagerFactory ist teuer (liest persistence.xml, prüft alle Entities) und wird deshalb
 * nur EINMAL angelegt. Ein EntityManager ist dagegen billig: pro Vorgang ein neuer, danach schließen.
 * Auf einem vollständigen Jakarta-EE-Server ginge das per Dependency Injection (@PersistenceContext);
 * Tomcat kann das nicht, darum diese kleine Hilfsklasse.
 */
public final class Jpa {

    private static volatile EntityManagerFactory fabrik;

    /** Privater Konstruktor: Diese Klasse hat nur statische Methoden, Objekte davon braucht man nicht. */
    private Jpa() { }

    /** Die Factory für die Persistence Unit „bohnenglueck“; beim ersten Aufruf angelegt. */
    private static EntityManagerFactory fabrik() {
        EntityManagerFactory f = fabrik;
        if (f == null) {
            // Nur beim ersten Mal: synchronized verhindert zwei Factories bei gleichzeitigen Anfragen
            synchronized (Jpa.class) {
                if (fabrik == null) fabrik = Persistence.createEntityManagerFactory("bohnenglueck");
                f = fabrik;
            }
        }
        return f;
    }

    /**
     * Führt einen lesenden Vorgang mit einem eigenen EntityManager aus.
     * Beispiel: Jpa.lesen(em -> em.find(Gutschein.class, "KAFFEE5"))
     */
    public static <T> T lesen(Function<EntityManager, T> vorgang) {
        try (EntityManager em = fabrik().createEntityManager()) {
            return vorgang.apply(em);
        } catch (RuntimeException e) {
            throw new DatenbankFehler("JPA-Abfrage fehlgeschlagen", e);
        }
    }

    /**
     * Führt einen ändernden Vorgang in EINER Transaktion aus: begin → Vorgang → commit.
     * Bei einem Fehler rollback, damit nichts halb gespeichert wird (ACID, Kap. 1).
     */
    public static <T> T schreiben(Function<EntityManager, T> vorgang) {
        try (EntityManager em = fabrik().createEntityManager()) {
            EntityTransaction tx = em.getTransaction();
            tx.begin();
            try {
                T ergebnis = vorgang.apply(em);
                tx.commit();
                return ergebnis;
            } catch (RuntimeException e) {
                if (tx.isActive()) tx.rollback();
                throw e;
            }
        }
    }

    /** Beim Beenden der Anwendung (AppListener): Factory schließen, Hibernate gibt alles frei. */
    public static synchronized void beenden() {
        if (fabrik != null) {
            fabrik.close();
            fabrik = null;
        }
    }
}
