package de.bohnenglueck.web;

import static org.junit.jupiter.api.Assertions.assertEquals;

import jakarta.servlet.http.Cookie;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Tests für das Cookie „Zuletzt angesehen“. */
class ZuletztAngesehenTest {

    @Test
    void ohneCookieLeer() {
        assertEquals(List.of(), ZuletztAngesehenFilter.lesen(null));
    }

    @Test
    void cookieWirdGelesenUndManipuliertesIgnoriert() {
        Cookie[] cookies = { new Cookie("JSESSIONID", "abc"), new Cookie("zuletzt", "7-3-x-<script>-3-12") };
        assertEquals(List.of(7, 3, 12), ZuletztAngesehenFilter.lesen(cookies));
    }

    @Test
    void neuesProduktKommtNachVorneUndListeWirdGekuerzt() {
        assertEquals(List.of(3, 7, 12), ZuletztAngesehenFilter.vorne(List.of(7, 3, 12), 3));
        assertEquals(List.of(9, 1, 2, 3, 4, 5), ZuletztAngesehenFilter.vorne(List.of(1, 2, 3, 4, 5, 6), 9));
    }
}
