package de.blaintino.techbudget

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class ExportTest {
    private val heute = LocalDate.of(2026, 12, 19)

    @Test fun dateiname() = assertEquals("techbudget-2026-12-19.txt", Export.dateiname(heute))

    @Test fun tabelleIstBuendig() {
        val t = Export.tabelle(
            kopf = listOf("Artikel", "Betrag"),
            rechts = setOf(1),
            zeilen = listOf(listOf("Maus", "9,99 €"), listOf("Monitor 4K", "1.899,00 €")),
            fuss = listOf("Summe", "1.908,99 €"),
        )
        val erwartet = """
            Artikel         Betrag
            ----------  ----------
            Maus            9,99 €
            Monitor 4K  1.899,00 €
            ----------  ----------
            Summe       1.908,99 €

        """.trimIndent()
        assertEquals(erwartet, t)
    }

    @Test fun keineLeerzeichenAmZeilenende() {
        val d = Daten().mitWunsch("Ohne Link", 100, "").mitAusgabe("A", 100, heute)
        Export.alsText(d, heute).lines().forEach { assertEquals(it.trimEnd(), it) }
    }

    @Test fun gesamtexport() {
        val d = Daten()
            .mitAusgabe("Steam Deck", 56_900, LocalDate.of(2026, 12, 1))
            .mitAusgabe("Maus", 4_999, LocalDate.of(2025, 3, 2))
            .mitWunsch("Monitor 4K", 189_900, "geizhals.de")
        val text = Export.alsText(d, heute)
        assertTrue(text.startsWith("Techbudget – Export vom 19.12.2026\n"))
        // Neuestes Jahr zuerst
        assertTrue(text.indexOf("Ausgaben 2026") < text.indexOf("Ausgaben 2025"))
        assertTrue(text.contains("01.12.2026  Steam Deck  569,00 €\n"))
        assertTrue(text.contains("Rest        1.431,00 €"))
        assertTrue(text.contains("Rest        1.950,01 €"))
        assertTrue(text.contains(" 1  Monitor 4K        1.899,00 €    −468,00 €  geizhals.de\n"))
        assertTrue(text.contains("Geplanter Rest       −468,00 €"))
    }

    @Test fun abgewaehlterWunsch() {
        val d = Daten().mitWunsch("Monitor", 30_000, "").mitWunsch("Maus", 5_000, "")
        val text = Export.alsText(d.mitEingeplant(d.wuensche[0].id, false), heute)
        assertTrue(text.contains(" 1  Monitor           300,00 €  nicht eingeplant\n"))
        assertTrue(text.contains(" 2  Maus               50,00 €        1.950,00 €\n"))
        assertTrue(text.contains("Geplanter Rest      1.950,00 €"))
    }

    @Test fun uebertragImExport() {
        val d = Daten().mitAusgabe("Laptop", 150_000, heute)
        val text = Export.alsText(d, LocalDate.of(2027, 1, 2))
        assertTrue(text.contains("Übertrag aus 2026    500,00 €\n"))
        assertTrue(text.contains("Rest               2.500,00 €\n"))
    }

    @Test fun einzahlungImExport() {
        val d = Daten().mitAusgabe("Maus", 5_000, heute).mitAusgabe("Geschenk", 10_000, heute, einzahlung = true)
        val text = Export.alsText(d, heute)
        assertTrue(text.contains("19.12.2026  Geschenk        +100,00 €\n"))
        assertTrue(text.contains("Summe Ausgaben    50,00 €\n"))
        assertTrue(text.contains("Eingezahlt    100,00 €\n"))
        assertTrue(text.contains("Rest        2.050,00 €\n"))
    }

    @Test fun leer() {
        val text = Export.alsText(Daten(), heute)
        assertTrue(text.contains("Ausgaben 2026\n=============\n\n(keine Ausgaben)"))
        assertTrue(text.contains("Wunschliste\n===========\n\n(leer)"))
    }
}
