/* =====================================================================
   reservieren.js – freie Uhrzeiten per Ajax laden (Vorlesung Kap. 5, Folie 9:
   „Die Views aktualisieren … durch stehende technische Verbindungen zum Controller (Websockets, Ajax)“).

   Statt die ganze Seite neu zu laden, fragt der Browser nur die Daten beim eigenen REST-Service an:
     GET /bohnenglueck/api/reservierung/frei/2026-11-20/4   →   {"zeiten":["07:00","07:30",…]}
   und baut daraus die Zeit-Pillen im Formular neu auf.

   „Progressive Enhancement“: Die Seite funktioniert auch OHNE JavaScript (dann über den Knopf
   „Freie Zeiten anzeigen“). Dieses Skript macht sie nur bequemer.
   ===================================================================== */
(function () {
  'use strict';

  var schritt1 = document.getElementById('schritt1');
  var schritt2 = document.getElementById('schritt2');
  if (!schritt1 || !schritt2) return;   // z. B. auf der Bestätigungsseite

  var datum = document.getElementById('datum');
  var personen = document.getElementById('personen');
  var zeitWahl = document.getElementById('zeit-wahl');
  var legende = document.getElementById('zeiten-legende');
  var keineZeiten = document.getElementById('keine-zeiten');
  var status = document.getElementById('zeiten-status');
  // Anfang der Adresse, z. B. "/bohnenglueck" – aus der Adresse dieser Seite abgeleitet
  var basis = location.pathname.substring(0, location.pathname.lastIndexOf('/'));
  var laufendeAnfrage = 0;   // zählt mit, damit eine langsame alte Antwort keine neuere überschreibt
  // Texte: Die JSP schreibt sie aus texte.properties als data-Attribute ins Formular
  var text = schritt2.dataset;

  /** Füllt {0}, {1} … in einem Text aus der Sprachdatei. */
  function fuellen(muster) {
    var werte = Array.prototype.slice.call(arguments, 1);
    return muster.replace(/\{(\d)\}/g, function (_, i) { return werte[i]; });
  }

  /** „1 Person“ / „4 Personen“ aus dem choice-Muster der Sprachdatei: {0,choice,1#1 Person|1<{0} Personen} */
  function personenText(anzahl) {
    var teile = /1#([^|]*)\|1<([^}]*\{0\}[^}]*)\}/.exec(text.person);
    if (!teile) return anzahl;
    return anzahl === '1' ? teile[1] : teile[2].replace('{0}', anzahl);
  }

  // Der Knopf „Freie Zeiten anzeigen“ wird mit JavaScript nicht mehr gebraucht
  schritt1.querySelector('button[type=submit]').hidden = true;
  datum.addEventListener('change', laden);
  personen.addEventListener('change', laden);

  /** Fragt den REST-Service nach freien Zeiten und zeigt sie an. */
  function laden() {
    if (!datum.value) return;
    var nummer = ++laufendeAnfrage;
    status.textContent = text.laden;
    // fetch() schickt eine HTTP-GET-Anfrage, ohne die Seite zu verlassen
    fetch(basis + '/api/reservierung/frei/' + encodeURIComponent(datum.value) + '/' + encodeURIComponent(personen.value),
          { headers: { 'Accept': 'application/json' } })
      .then(function (antwort) {
        return antwort.json().then(function (daten) { return { ok: antwort.ok, daten: daten }; });
      })
      .then(function (ergebnis) {
        if (nummer !== laufendeAnfrage) return;          // inzwischen gibt es eine neuere Anfrage
        if (!ergebnis.ok) {                              // 400: z. B. Datum zu weit in der Zukunft
          zeigen([], ergebnis.daten.meldung);
          return;
        }
        zeigen(ergebnis.daten.zeiten, null);
        // Adresse anpassen (ohne neu zu laden), damit Neuladen und Lesezeichen denselben Stand zeigen
        history.replaceState(null, '', 'reservieren.jsp?datum=' + datum.value + '&personen=' + personen.value);
      })
      .catch(function () {                               // Netzwerkfehler: auf den normalen Weg zurückfallen
        schritt1.submit();
      });
  }

  /** Baut die Zeit-Pillen neu auf oder zeigt den Hinweis „nichts frei“. */
  function zeigen(zeiten, fehler) {
    zeitWahl.textContent = '';                           // alte Pillen entfernen
    zeiten.forEach(function (zeit) {
      var id = 'z' + zeit.replace(':', '');
      var radio = document.createElement('input');
      radio.type = 'radio'; radio.name = 'uhrzeit'; radio.value = zeit; radio.id = id; radio.required = true;
      var label = document.createElement('label');
      label.htmlFor = id;
      label.textContent = zeit;                          // textContent statt innerHTML: kein HTML einschleusbar
      zeitWahl.append(radio, label);
    });
    document.getElementById('feld-datum').value = datum.value;
    document.getElementById('feld-personen').value = personen.value;
    var tag = new Date(datum.value + 'T12:00:00').toLocaleDateString(text.sprache, { weekday: 'long', day: 'numeric', month: 'long' });
    legende.textContent = fuellen(text.legende, tag, personenText(personen.value));

    schritt2.hidden = zeiten.length === 0;
    keineZeiten.hidden = zeiten.length > 0;
    if (fehler) keineZeiten.textContent = fehler;
    else keineZeiten.textContent = fuellen(text.nichts, personenText(personen.value));
    status.textContent = zeiten.length ? zeiten.length + ' ' + text.gefunden : keineZeiten.textContent;
  }
})();
