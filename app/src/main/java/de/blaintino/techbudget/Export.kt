package de.blaintino.techbudget

import java.time.LocalDate
import java.time.format.DateTimeFormatter

/**
 * Erzeugt einen Klartext-Export mit Tabellen in fester Spaltenbreite
 * (für Festbreitenschrift gedacht, z. B. Editor oder Obsidian-Codeblock).
 * Rein und ohne Android, damit JVM-testbar.
 */
object Export {
    private val DATUM: DateTimeFormatter = DateTimeFormatter.ofPattern("dd.MM.yyyy")

    fun dateiname(heute: LocalDate): String = "techbudget-$heute.txt"

    fun alsText(daten: Daten, heute: LocalDate): String {
        val aktuell = heute.year
        val sb = StringBuilder()
        sb.appendLine("Techbudget – Export vom ${heute.format(DATUM)}")

        for (jahr in daten.jahre(aktuell)) {
            sb.appendLine()
            sb.appendLine(ueberschrift("Ausgaben $jahr"))
            sb.appendLine()
            val liste = daten.ausgaben
                .filter { it.jahr == jahr }
                .sortedWith(compareBy<Ausgabe> { it.datum }.thenBy { it.id })
            if (liste.isEmpty()) {
                sb.appendLine("(keine Ausgaben)")
            } else {
                sb.append(
                    tabelle(
                        kopf = listOf("Datum", "Artikel", "Betrag"),
                        rechts = setOf(2),
                        zeilen = liste.map {
                            listOf(
                                LocalDate.parse(it.datum).format(DATUM),
                                it.titel + (it.fremd?.let { f -> " (${Waehrung.format(f)})" } ?: ""),
                                it.betragText(),
                            )
                        },
                        fuss = listOf(
                            "",
                            if (liste.any { it.einzahlung }) "Summe Ausgaben" else "Summe",
                            Betrag.format(daten.ausgegebenIn(jahr)),
                        ),
                    ),
                )
            }
            sb.appendLine()
            sb.append(
                kennzahlen(
                    listOfNotNull(
                        "Budget" to daten.budgetFuer(jahr),
                        daten.uebertragIn(jahr).takeIf { it != 0L }?.let { "Übertrag aus ${jahr - 1}" to it },
                        daten.eingezahltIn(jahr).takeIf { it != 0L }?.let { "Eingezahlt" to it },
                        "Ausgegeben" to daten.ausgegebenIn(jahr),
                        "Rest" to daten.restIn(jahr),
                    ),
                ),
            )
        }

        sb.appendLine()
        sb.appendLine(ueberschrift("Wunschliste"))
        sb.appendLine()
        if (daten.wuensche.isEmpty()) {
            sb.appendLine("(leer)")
        } else {
            val danach = daten.restNachWuenschen(aktuell)
            sb.append(
                tabelle(
                    kopf = listOf("Nr", "Artikel", "Kosten", "Rest danach", "Link"),
                    rechts = setOf(0, 2, 3),
                    zeilen = daten.wuensche.mapIndexed { i, w ->
                        listOf(
                            "${i + 1}",
                            w.titel,
                            Betrag.format(w.preisCent),
                            danach[i]?.let { Betrag.format(it) } ?: "nicht eingeplant",
                            w.link,
                        )
                    },
                    fuss = listOf("", "Summe eingeplant", Betrag.format(daten.summeWuensche()), "", ""),
                ),
            )
            sb.appendLine()
            sb.append(
                kennzahlen(
                    listOf(
                        "Verfügbar $aktuell" to daten.restIn(aktuell),
                        "Wünsche eingeplant" to daten.summeWuensche(),
                        "Geplanter Rest" to daten.geplanterRestIn(aktuell),
                    ),
                ),
            )
        }
        return sb.toString()
    }

    private fun ueberschrift(text: String) = "$text\n" + "=".repeat(text.length)

    /** Zweispaltige Kennzahlen, Beträge rechtsbündig untereinander. */
    private fun kennzahlen(paare: List<Pair<String, Long>>): String {
        val l = paare.maxOf { it.first.length }
        val betraege = paare.map { Betrag.format(it.second) }
        val r = betraege.maxOf { it.length }
        return paare.indices.joinToString("") { i ->
            "${paare[i].first.padEnd(l)}  ${betraege[i].padStart(r)}\n"
        }
    }

    /**
     * Tabelle mit Kopf, Trennlinien und optionaler Fußzeile. Spalten in
     * [rechts] werden rechtsbündig gesetzt; die letzte Spalte wird nicht
     * aufgefüllt, damit keine Leerzeichen am Zeilenende stehen.
     */
    fun tabelle(
        kopf: List<String>,
        rechts: Set<Int>,
        zeilen: List<List<String>>,
        fuss: List<String>? = null,
    ): String {
        val alle = listOf(kopf) + zeilen + listOfNotNull(fuss)
        val breiten = kopf.indices.map { s -> alle.maxOf { it[s].length } }
        val letzte = kopf.lastIndex

        fun zeile(werte: List<String>): String = werte.indices.joinToString("  ") { s ->
            val w = werte[s]
            when {
                s in rechts -> w.padStart(breiten[s])
                s == letzte -> w
                else -> w.padEnd(breiten[s])
            }
        }.trimEnd() + "\n"

        val linie = breiten.joinToString("  ") { "-".repeat(it) } + "\n"
        val sb = StringBuilder()
        sb.append(zeile(kopf)).append(linie)
        zeilen.forEach { sb.append(zeile(it)) }
        if (fuss != null) sb.append(linie).append(zeile(fuss))
        return sb.toString()
    }
}
