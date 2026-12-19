package de.blaintino.techbudget

import kotlin.math.abs

/**
 * Beträge werden intern immer in Cent (Long) geführt, damit keine
 * Rundungsfehler durch Gleitkommazahlen entstehen.
 */
object Betrag {

    /**
     * Liest eine Eingabe wie „12,50“, „1.234,56“, „12.5“, „1500“ oder „12 €“.
     * Gibt `null` zurück, wenn die Eingabe kein gültiger Betrag ist.
     *
     * Regeln: Mit Komma ist das Komma der Dezimaltrenner und Punkte sind
     * Tausendertrenner. Ohne Komma gilt ein Punkt mit genau 1–2 Ziffern
     * dahinter als Dezimaltrenner („12.5“), sonst als Tausendertrenner („1.500“).
     */
    fun parse(eingabe: String): Long? {
        var s = eingabe.replace("€", "").replace(" ", "").replace("\u00A0", "").trim()
        if (s.isEmpty()) return null
        val negativ = s.startsWith("-")
        if (negativ) s = s.substring(1)
        if (s.isEmpty()) return null

        val (ganz, nachkomma) = when {
            s.contains(',') -> {
                if (s.count { it == ',' } > 1) return null
                val teile = s.split(',')
                teile[0].replace(".", "") to teile[1]
            }
            s.contains('.') -> {
                val letzter = s.lastIndexOf('.')
                val danach = s.substring(letzter + 1)
                if (danach.length in 1..2 && s.count { it == '.' } == 1) {
                    s.substring(0, letzter) to danach
                } else {
                    s.replace(".", "") to ""
                }
            }
            else -> s to ""
        }
        if (nachkomma.length > 2) return null
        if (!tausenderOk(ganzRoh(s))) return null
        val ganzTeil = ganz.ifEmpty { "0" }
        if (!ganzTeil.all { it.isDigit() } || !nachkomma.all { it.isDigit() }) return null
        if (ganzTeil.length > 12) return null
        val cent = ganzTeil.toLong() * 100 + nachkomma.padEnd(2, '0').ifEmpty { "00" }.toLong()
        return if (negativ) -cent else cent
    }

    /** Der Teil vor dem Dezimaltrenner, noch mit Tausenderpunkten. */
    private fun ganzRoh(s: String): String = when {
        s.contains(',') -> s.substringBefore(',')
        s.count { it == '.' } == 1 && s.substringAfter('.').length in 1..2 -> s.substringBefore('.')
        else -> s
    }

    /** Tausenderpunkte nur an richtigen Stellen: „1.500“ ja, „1.5000“ oder „1.856999“ nein. */
    private fun tausenderOk(ganz: String): Boolean {
        if (!ganz.contains('.')) return true
        val gruppen = ganz.split('.')
        return gruppen.first().length in 1..3 && gruppen.drop(1).all { it.length == 3 }
    }

    /** Formatiert z. B. 123456 als „1.234,56 €“. */
    fun format(cent: Long, mitWaehrung: Boolean = true): String {
        val vorzeichen = if (cent < 0) "−" else ""
        val a = abs(cent)
        val euro = (a / 100).toString().reversed().chunked(3).joinToString(".").reversed()
        val rest = (a % 100).toString().padStart(2, '0')
        return "$vorzeichen$euro,$rest" + if (mitWaehrung) " €" else ""
    }

    /** Für Bearbeiten-Felder: „1234,5“-artig ohne Tausenderpunkte, z. B. „1234,50“. */
    fun alsEingabe(cent: Long): String {
        val vorzeichen = if (cent < 0) "-" else ""
        val a = abs(cent)
        return "$vorzeichen${a / 100},${(a % 100).toString().padStart(2, '0')}"
    }
}
