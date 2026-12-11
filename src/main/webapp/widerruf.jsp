<%-- =====================================================================
     widerruf.jsp – Widerrufsbelehrung. Wer online an Verbraucher verkauft, muss über das 14-tägige
     Widerrufsrecht informieren (§ 312d BGB, Art. 246a EGBGB) und ein Muster-Widerrufsformular anbieten.
     Text angelehnt an die gesetzliche Muster-Widerrufsbelehrung (Anlage 1 zu Art. 246a EGBGB).
     Ausnahme Workshops: Freizeitveranstaltungen mit festem Termin haben kein Widerrufsrecht
     (§ 312g Abs. 2 Nr. 9 BGB) – deshalb gibt es dort stattdessen die Storno-Regel (bis 48 Stunden vorher).
     Bohnenglück ist fiktiv; die Seite ist ein Beispiel und keine Rechtsberatung.
     ===================================================================== --%>
<%@ page contentType="text/html; charset=UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<c:set var="titel" value="Widerrufsrecht" />
<c:set var="seite" value="widerruf" />
<%@ include file="/WEB-INF/jspf/kopf.jspf" %>
    <div class="container rechtstext">
      <section class="kopf">
        <h1>Widerrufsrecht. <span class="grau">Was gilt, wenn du es dir anders überlegst.</span></h1>
      </section>
      <p class="hinweis-box">Beispieltext für das fiktive Café Bohnenglück (Studienprojekt).</p>

      <h2>Widerrufsbelehrung für Bestellungen im Shop</h2>
      <p>Du hast das Recht, binnen vierzehn Tagen ohne Angabe von Gründen diesen Vertrag zu widerrufen.
        Die Widerrufsfrist beträgt vierzehn Tage ab dem Tag, an dem du oder ein von dir benannter Dritter,
        der nicht der Beförderer ist, die Waren in Besitz genommen hast bzw. hat.</p>
      <p>Um dein Widerrufsrecht auszuüben, musst du uns (Café Bohnenglück GmbH (fiktiv), Röstergasse 12, 10115 Berlin,
        hallo@bohnenglueck.example) mittels einer eindeutigen Erklärung (z. B. ein mit der Post versandter Brief oder
        eine E-Mail) über deinen Entschluss, diesen Vertrag zu widerrufen, informieren. Du kannst dafür das unten
        stehende Muster-Widerrufsformular verwenden, das jedoch nicht vorgeschrieben ist. Zur Wahrung der
        Widerrufsfrist reicht es aus, dass du die Mitteilung vor Ablauf der Frist absendest.</p>

      <h2>Folgen des Widerrufs</h2>
      <p>Wenn du diesen Vertrag widerrufst, haben wir dir alle Zahlungen, die wir von dir erhalten haben, einschließlich
        der Lieferkosten (mit Ausnahme der zusätzlichen Kosten, die sich daraus ergeben, dass du eine andere Art der
        Lieferung als die von uns angebotene günstigste Standardlieferung gewählt hast), unverzüglich und spätestens
        binnen vierzehn Tagen ab dem Tag zurückzuzahlen, an dem die Mitteilung über deinen Widerruf bei uns eingegangen ist.
        Für diese Rückzahlung verwenden wir dasselbe Zahlungsmittel, das du bei der ursprünglichen Transaktion eingesetzt hast.
        Wir können die Rückzahlung verweigern, bis wir die Waren wieder zurückerhalten haben oder bis du den Nachweis
        erbracht hast, dass du die Waren zurückgesandt hast. Du trägst die unmittelbaren Kosten der Rücksendung.
        Für einen etwaigen Wertverlust der Waren musst du nur aufkommen, wenn dieser auf einen zur Prüfung der
        Beschaffenheit, Eigenschaften und Funktionsweise der Waren nicht notwendigen Umgang zurückzuführen ist.</p>

      <h2>Ausnahmen</h2>
      <ul>
        <li><strong>Workshops:</strong> Für Freizeitveranstaltungen mit festem Termin besteht kein Widerrufsrecht
          (§ 312g Abs. 2 Nr. 9 BGB). Du kannst eine Buchung aber bis 48 Stunden vor Beginn kostenlos stornieren.</li>
        <li><strong>Geöffnete Kaffeepackungen:</strong> Versiegelte Waren, die aus Gründen des Gesundheitsschutzes
          oder der Hygiene nicht zur Rückgabe geeignet sind, können nach dem Öffnen nicht zurückgegeben werden
          (§ 312g Abs. 2 Nr. 3 BGB).</li>
      </ul>

      <h2>Muster-Widerrufsformular</h2>
      <p class="grau">Wenn du den Vertrag widerrufen willst, fülle bitte dieses Formular aus und sende es zurück.</p>
      <div class="karte info">
        <p>An Café Bohnenglück GmbH (fiktiv), Röstergasse 12, 10115 Berlin, hallo@bohnenglueck.example:</p>
        <p>Hiermit widerrufe(n) ich/wir (*) den von mir/uns (*) abgeschlossenen Vertrag über den Kauf der folgenden
          Waren (*)/die Erbringung der folgenden Dienstleistung (*)</p>
        <p>– Bestellt am (*)/erhalten am (*)<br>– Name des/der Verbraucher(s)<br>– Anschrift des/der Verbraucher(s)<br>
          – Unterschrift des/der Verbraucher(s) (nur bei Mitteilung auf Papier)<br>– Datum</p>
        <p class="grau klein">(*) Unzutreffendes streichen.</p>
      </div>
    </div>
    <div class="abschnitt"></div>
<%@ include file="/WEB-INF/jspf/fuss.jspf" %>
