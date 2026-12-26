package de.blaintino.techbudget

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class DatenTest {
    private val d2026 = LocalDate.of(2026, 12, 1)
    private val d2025 = LocalDate.of(2025, 6, 1)

    @Test fun standardBudget() = assertEquals(200_000L, Daten().budgetFuer(2026))

    @Test fun restZiehtNurAusgabenDesJahresAb() {
        val d = Daten().mitAusgabe("Maus", 5_000, d2026).mitAusgabe("Alt", 9_999, d2025)
        assertEquals(195_000L, d.restIn(2026))
        assertEquals(190_001L, d.restIn(2025))
    }

    @Test fun projektion() {
        val d = Daten().mitAusgabe("Maus", 5_000, d2026)
            .mitWunsch("Monitor", 30_000, "")
            .mitWunsch("Tastatur", 10_000, "x.de")
        assertEquals(155_000L, d.geplanterRestIn(2026))
        assertEquals(listOf(165_000L, 155_000L), d.restNachWuenschen(2026))
    }

    @Test fun abgewaehlteWuenscheZaehlenNicht() {
        val d = Daten().mitWunsch("Monitor", 30_000, "").mitWunsch("Tastatur", 10_000, "").mitWunsch("Maus", 5_000, "")
        val ohne = d.mitEingeplant(d.wuensche[1].id, false)
        assertEquals(165_000L, ohne.geplanterRestIn(2026))
        assertEquals(listOf(170_000L, null, 165_000L), ohne.restNachWuenschen(2026))
        assertEquals(d, ohne.mitEingeplant(d.wuensche[1].id, true))
    }

    @Test fun alterWunschOhneFeldIstEingeplant() {
        val d = Daten.ausJson("""{"wuensche": [{"id": 1, "titel": "A", "preisCent": 100}]}""")
        assertEquals(true, d.wuensche.single().eingeplant)
    }

    @Test fun restWirdInsNaechsteJahrUebertragen() {
        val d = Daten().mitAusgabe("Maus", 50_000, d2026)
        assertEquals(0L, d.uebertragIn(2026))
        assertEquals(150_000L, d.uebertragIn(2027))
        assertEquals(350_000L, d.restIn(2027))
        // Kette über mehrere Jahre, auch ohne Ausgaben dazwischen
        assertEquals(550_000L, d.restIn(2028))
    }

    @Test fun ueberzogenesJahrKuerztDasNaechste() {
        val d = Daten().mitAusgabe("Laptop", 250_000, d2026).mitAusgabe("Kabel", 1_000, LocalDate.of(2027, 1, 5))
        assertEquals(-50_000L, d.uebertragIn(2027))
        assertEquals(149_000L, d.restIn(2027))
    }

    @Test fun keinUebertragVor2027() {
        val d = Daten().mitAusgabe("Alt", 1_000, d2025)
        assertEquals(0L, d.uebertragIn(2026))
        assertEquals(200_000L, d.restIn(2026))
    }

    @Test fun einzahlungErhoehtDasBudget() {
        val d = Daten().mitAusgabe("Maus", 5_000, d2026)
            .mitAusgabe("Geldgeschenk Oma", 10_000, d2026, einzahlung = true)
        assertEquals(5_000L, d.ausgegebenIn(2026))
        assertEquals(10_000L, d.eingezahltIn(2026))
        assertEquals(210_000L, d.verfuegbarIn(2026))
        assertEquals(205_000L, d.restIn(2026))
        // geht mit in den Übertrag
        assertEquals(205_000L, d.uebertragIn(2027))
    }

    @Test fun alteAusgabeIstKeineEinzahlung() {
        val d = Daten.ausJson("""{"ausgaben": [{"id": 1, "titel": "A", "betragCent": 100, "datum": "2026-12-01"}]}""")
        assertEquals(false, d.ausgaben.single().einzahlung)
        assertEquals(100L, d.ausgegebenIn(2026))
    }

    @Test fun neuesStandardBudgetFriertVergangeneJahreEin() {
        val d = Daten().mitAusgabe("Alt", 1_000, d2025)
        val neu = d.mitBudget(2026, 250_000, alsStandard = true, vorhandeneJahre = d.jahre(2026))
        assertEquals(250_000L, neu.budgetFuer(2026))
        assertEquals(250_000L, neu.budgetFuer(2027))
        assertEquals(200_000L, neu.budgetFuer(2025))
    }

    @Test fun budgetNurFuerDiesesJahr() {
        val neu = Daten().mitBudget(2026, 100_000, alsStandard = false, vorhandeneJahre = listOf(2026))
        assertEquals(100_000L, neu.budgetFuer(2026))
        assertEquals(200_000L, neu.budgetFuer(2027))
    }

    @Test fun wunschGekauftWirdAusgabe() {
        val d = Daten().mitWunsch("Monitor", 30_000, "").let { it.wunschGekauft(it.wuensche[0].id, d2026) }
        assertEquals(0, d.wuensche.size)
        assertEquals("Monitor", d.ausgaben.single().titel)
        assertEquals(170_000L, d.restIn(2026))
    }

    @Test fun loeschenUndWiederherstellen() {
        val d = Daten().mitWunsch("A", 1, "").mitWunsch("B", 2, "").mitWunsch("C", 3, "")
        val b = d.wuensche[1]
        val zurueck = d.ohneWunsch(b.id).mitWiederhergestelltemWunsch(b, 1)
        assertEquals(listOf("A", "B", "C"), zurueck.wuensche.map { it.titel })
    }

    @Test fun verschieben() {
        val d = Daten().mitWunsch("A", 1, "").mitWunsch("B", 2, "")
        assertEquals(listOf("B", "A"), d.verschiebeWunsch(d.wuensche[1].id, -1).wuensche.map { it.titel })
    }

    @Test fun idsSindEindeutig() {
        val d = Daten().mitAusgabe("A", 1, d2026).mitWunsch("B", 2, "").mitAusgabe("C", 3, d2026)
        val ids = d.ausgaben.map { it.id } + d.wuensche.map { it.id }
        assertEquals(ids.size, ids.distinct().size)
    }

    @Test fun jsonRundreise() {
        val d = Daten().mitAusgabe("Maus", 5_000, d2026).mitWunsch("Monitor", 30_000, "https://x.de")
            .mitBudget(2026, 300_000, alsStandard = false, vorhandeneJahre = listOf(2026))
        assertEquals(d, Daten.ausJson(d.alsJson()))
    }

    @Test fun jsonUnbekannteFelderIgnorieren() {
        assertEquals(200_000L, Daten.ausJson("""{"neuesFeld": 1}""").standardBudgetCent)
    }
}
