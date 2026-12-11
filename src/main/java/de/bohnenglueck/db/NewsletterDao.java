package de.bohnenglueck.db;

import de.bohnenglueck.model.NewsletterAbo;
import de.bohnenglueck.util.Token;
import java.time.LocalDateTime;
import java.util.List;

/** DAO für den Newsletter – mit JPA (Entity NewsletterAbo). */
public class NewsletterDao {

    /**
     * Meldet eine Adresse an (noch unbestätigt) und erzeugt ein neues Token für den Link in der Mail.
     * Ist die Adresse schon angemeldet, bekommt sie ein neues Token (z. B. wenn die erste Mail verloren ging).
     * @return das Token für den Link, oder null, wenn die Adresse schon bestätigt ist
     */
    public String anmelden(String email) {
        String token = Token.neu();
        String adresse = email.trim().toLowerCase();
        return Jpa.schreiben(em -> {
            List<NewsletterAbo> treffer = em.createQuery("SELECT n FROM NewsletterAbo n WHERE n.email = :email", NewsletterAbo.class)
                    .setParameter("email", adresse)   // :email ist ein benannter Parameter (wie ? bei JDBC – sicher gegen SQL-Injection)
                    .getResultList();
            if (treffer.isEmpty()) {
                em.persist(new NewsletterAbo(adresse, Token.sha256(token)));
            } else if (treffer.get(0).isBestaetigt()) {
                return null;
            } else {
                treffer.get(0).setTokenHash(Token.sha256(token));   // managed → UPDATE beim commit
            }
            return token;
        });
    }

    /** Link aus der Mail angeklickt: Anmeldung bestätigen. @return die Adresse, oder null bei unbekanntem Token */
    public String bestaetigen(String token) {
        return Jpa.schreiben(em -> {
            NewsletterAbo n = mitToken(em, token);
            if (n == null) return null;
            if (!n.isBestaetigt()) n.setBestaetigtAm(LocalDateTime.now());
            return n.getEmail();
        });
    }

    /** Abmelden über den Link in der Mail: Eintrag löschen (em.remove = DELETE). @return true, wenn es ihn gab */
    public boolean abmelden(String token) {
        return Jpa.schreiben(em -> {
            NewsletterAbo n = mitToken(em, token);
            if (n == null) return false;
            em.remove(n);
            return true;
        });
    }

    /** Anzahl bestätigter Anmeldungen (für die Statistik im Admin-Bereich). */
    public long anzahlBestaetigt() {
        return Jpa.lesen(em -> em.createQuery("SELECT COUNT(n) FROM NewsletterAbo n WHERE n.bestaetigtAm IS NOT NULL", Long.class)
                .getSingleResult());
    }

    /** Sucht den Eintrag zu einem Token über den gespeicherten Hash. */
    private static NewsletterAbo mitToken(jakarta.persistence.EntityManager em, String token) {
        if (token == null || token.isBlank()) return null;
        List<NewsletterAbo> treffer = em.createQuery("SELECT n FROM NewsletterAbo n WHERE n.tokenHash = :hash", NewsletterAbo.class)
                .setParameter("hash", Token.sha256(token)).getResultList();
        return treffer.isEmpty() ? null : treffer.get(0);
    }
}
