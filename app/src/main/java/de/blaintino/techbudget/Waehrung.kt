package de.blaintino.techbudget

import kotlinx.serialization.Serializable
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.LocalDate

/**
 * EZB-Referenzkurse: [proEuro] = Einheiten der Fremdwährung für 1 €, als
 * Dezimaltext wie „1.0845“ (kein Double). [stand] ist das Datum der EZB-Kurse,
 * [geladenAm] der Tag, an dem die App sie geholt hat.
 */
@Serializable
data class Kurse(
    val stand: String,
    val geladenAm: String,
    val proEuro: Map<String, String>,
)

/** Ursprünglicher Betrag einer in Fremdwährung eingetragenen Ausgabe (nur zur Info). */
@Serializable
data class Fremdbetrag(
    val cent: Long,
    val waehrung: String,
    val kurs: String,
    val stand: String,
)

object Waehrung {
    const val EZB_URL = "https://www.ecb.europa.eu/stats/eurofxref/eurofxref-daily.xml"

    /** Diese stehen in der Auswahl oben, danach alle übrigen alphabetisch. */
    val BEVORZUGT = listOf("USD", "GBP", "CHF", "JPY")

    private val STAND = Regex("""time=['"](\d{4}-\d{2}-\d{2})['"]""")
    private val KURS = Regex("""currency=['"]([A-Z]{3})['"]\s+rate=['"]([0-9]+(?:\.[0-9]+)?)['"]""")

    /** Liest die EZB-Tagesdatei; null, wenn sie nicht wie erwartet aussieht. */
    fun ausEzbXml(xml: String, geladenAm: LocalDate): Kurse? {
        val stand = STAND.find(xml)?.groupValues?.get(1) ?: return null
        val kurse = KURS.findAll(xml).associate { it.groupValues[1] to it.groupValues[2] }
            .filterValues { BigDecimal(it).signum() > 0 }
        if (kurse.isEmpty()) return null
        return Kurse(stand, geladenAm.toString(), kurse)
    }

    /** Fremdbetrag (in Hundertsteln) in Euro-Cent, kaufmännisch gerundet. */
    fun inEuroCent(fremdCent: Long, kurs: String): Long =
        BigDecimal(fremdCent).divide(BigDecimal(kurs), 0, RoundingMode.HALF_UP).longValueExact()

    /** Kurse sind heute schon geholt worden – dann nicht erneut laden. */
    fun aktuell(kurse: Kurse?, heute: LocalDate): Boolean = kurse?.geladenAm == heute.toString()

    /** Auswahlliste: EUR, dann die bevorzugten, dann der Rest alphabetisch. */
    fun auswahl(kurse: Kurse?): List<String> {
        val vorhanden = kurse?.proEuro?.keys.orEmpty()
        val oben = if (kurse == null) BEVORZUGT else BEVORZUGT.filter { it in vorhanden }
        return listOf("EUR") + oben + (vorhanden - oben.toSet()).sorted()
    }

    /** „1.0845“ → „1,0845“ */
    fun kursText(kurs: String): String = kurs.replace('.', ',')

    /** „100,00 USD“ */
    fun format(f: Fremdbetrag): String = "${Betrag.format(f.cent, mitWaehrung = false)} ${f.waehrung}"
}
