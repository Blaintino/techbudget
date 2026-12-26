package de.blaintino.techbudget

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.time.LocalDate

/**
 * Eine getätigte Ausgabe. [datum] als ISO-Datum „2026-12-19“. [betragCent] ist
 * immer in Euro (positiv); war der Kauf in Fremdwährung, steht der Originalbetrag
 * in [fremd]. Mit [einzahlung] ist es Geld, das ins Budget kommt (z. B. ein
 * Geldgeschenk) – es erhöht das Verfügbare des Jahres statt es zu verringern.
 */
@Serializable
data class Ausgabe(
    val id: Long,
    val titel: String,
    val betragCent: Long,
    val datum: String,
    val fremd: Fremdbetrag? = null,
    val einzahlung: Boolean = false,
) {
    val jahr: Int get() = LocalDate.parse(datum).year

    /** „50,00 €“ bzw. „+100,00 €“ für Einzahlungen. */
    fun betragText(): String = (if (einzahlung) "+" else "") + Betrag.format(betragCent)
}

/**
 * Ein Eintrag der Wunschliste. [link] darf leer sein. Nur [eingeplant]e
 * Wünsche zählen in den geplanten Rest; abgewählte bleiben auf der Liste.
 */
@Serializable
data class Wunsch(
    val id: Long,
    val titel: String,
    val preisCent: Long,
    val link: String = "",
    val eingeplant: Boolean = true,
)

/**
 * Gesamter Zustand der App. Das Budget gilt pro Kalenderjahr: [budgets]
 * hält abweichend festgelegte Jahre, alle anderen nutzen [standardBudgetCent].
 * So ändert eine Budgetänderung nie rückwirkend vergangene Jahre, außer man
 * legt das ausdrücklich für das Jahr fest.
 */
@Serializable
data class Daten(
    val standardBudgetCent: Long = 200_000,
    val budgets: Map<Int, Long> = emptyMap(),
    val ausgaben: List<Ausgabe> = emptyList(),
    val wuensche: List<Wunsch> = emptyList(),
    val naechsteId: Long = 1,
    /** Erstes Jahr, das den Rest des Vorjahres übernimmt (2026 war das Startjahr). */
    val uebertragAb: Int = 2027,
    /** Zuletzt geladene EZB-Kurse (Zwischenspeicher für offline). */
    val kurse: Kurse? = null,
) {
    fun budgetFuer(jahr: Int): Long = budgets[jahr] ?: standardBudgetCent

    fun ausgegebenIn(jahr: Int): Long =
        ausgaben.filter { it.jahr == jahr && !it.einzahlung }.sumOf { it.betragCent }

    fun eingezahltIn(jahr: Int): Long =
        ausgaben.filter { it.jahr == jahr && it.einzahlung }.sumOf { it.betragCent }

    /**
     * Rest des Vorjahres, der in [jahr] mitgenommen wird – auch negativ, ein
     * überzogenes Jahr kürzt also das nächste. Erst ab [uebertragAb] (vorher 0).
     */
    fun uebertragIn(jahr: Int): Long = if (jahr >= uebertragAb) restIn(jahr - 1) else 0

    /** Budget des Jahres plus Übertrag aus dem Vorjahr plus Einzahlungen. */
    fun verfuegbarIn(jahr: Int): Long = budgetFuer(jahr) + uebertragIn(jahr) + eingezahltIn(jahr)

    fun restIn(jahr: Int): Long = verfuegbarIn(jahr) - ausgegebenIn(jahr)

    /** Summe der eingeplanten Wünsche. */
    fun summeWuensche(): Long = wuensche.filter { it.eingeplant }.sumOf { it.preisCent }

    /** Geplanter Rest: Rest des Jahres, wenn alle eingeplanten Wünsche gekauft würden. */
    fun geplanterRestIn(jahr: Int): Long = restIn(jahr) - summeWuensche()

    /**
     * Rest nach jedem Wunsch, wenn die eingeplanten Wünsche von oben nach
     * unten gekauft werden; `null` für nicht eingeplante.
     */
    fun restNachWuenschen(jahr: Int): List<Long?> {
        var rest = restIn(jahr)
        return wuensche.map { if (it.eingeplant) { rest -= it.preisCent; rest } else null }
    }

    /** Alle Jahre mit Ausgaben plus das aktuelle, neueste zuerst. */
    fun jahre(aktuell: Int): List<Int> = (ausgaben.map { it.jahr } + aktuell).distinct().sortedDescending()

    // --- Änderungen (geben immer einen neuen Zustand zurück) ---

    fun mitAusgabe(
        titel: String,
        betragCent: Long,
        datum: LocalDate,
        fremd: Fremdbetrag? = null,
        einzahlung: Boolean = false,
    ): Daten = copy(
        ausgaben = ausgaben + Ausgabe(naechsteId, titel.trim(), betragCent, datum.toString(), fremd, einzahlung),
        naechsteId = naechsteId + 1,
    )

    /** Wird der Euro-Betrag von Hand geändert, passt der Fremdbetrag nicht mehr und entfällt. */
    fun mitGeaenderterAusgabe(a: Ausgabe): Daten = copy(
        ausgaben = ausgaben.map {
            if (it.id != a.id) it
            else a.copy(titel = a.titel.trim(), fremd = if (a.betragCent == it.betragCent) a.fremd else null)
        },
    )

    fun mitKursen(k: Kurse): Daten = copy(kurse = k)

    fun ohneAusgabe(id: Long): Daten = copy(ausgaben = ausgaben.filterNot { it.id == id })

    /** Für „Rückgängig“: stellt einen gelöschten Eintrag mit derselben ID wieder her. */
    fun mitWiederhergestellterAusgabe(a: Ausgabe): Daten =
        if (ausgaben.any { it.id == a.id }) this else copy(ausgaben = ausgaben + a)

    fun mitWunsch(titel: String, preisCent: Long, link: String): Daten = copy(
        wuensche = wuensche + Wunsch(naechsteId, titel.trim(), preisCent, link.trim()),
        naechsteId = naechsteId + 1,
    )

    fun mitGeaendertemWunsch(w: Wunsch): Daten =
        copy(wuensche = wuensche.map { if (it.id == w.id) w.copy(titel = w.titel.trim(), link = w.link.trim()) else it })

    fun mitEingeplant(id: Long, eingeplant: Boolean): Daten =
        copy(wuensche = wuensche.map { if (it.id == id) it.copy(eingeplant = eingeplant) else it })

    fun ohneWunsch(id: Long): Daten = copy(wuensche = wuensche.filterNot { it.id == id })

    /** Stellt einen gelöschten Wunsch an seiner alten Position wieder her. */
    fun mitWiederhergestelltemWunsch(w: Wunsch, position: Int): Daten =
        if (wuensche.any { it.id == w.id }) this
        else copy(wuensche = wuensche.toMutableList().apply { add(position.coerceIn(0, size), w) })

    /** Wunsch als gekauft verbuchen: wird zur Ausgabe am [datum] und verlässt die Liste. */
    fun wunschGekauft(id: Long, datum: LocalDate): Daten {
        val w = wuensche.firstOrNull { it.id == id } ?: return this
        return ohneWunsch(id).mitAusgabe(w.titel, w.preisCent, datum)
    }

    fun verschiebeWunsch(id: Long, richtung: Int): Daten {
        val i = wuensche.indexOfFirst { it.id == id }
        val j = i + richtung
        if (i < 0 || j !in wuensche.indices) return this
        return copy(wuensche = wuensche.toMutableList().apply { add(j, removeAt(i)) })
    }

    /**
     * Neues Budget für [jahr]. Mit [alsStandard] gilt es auch für alle Jahre
     * ohne eigenes Budget; vergangene Jahre behalten dann ihr bisheriges
     * Budget, damit sich deren Rest nicht nachträglich ändert.
     */
    fun mitBudget(jahr: Int, cent: Long, alsStandard: Boolean, vorhandeneJahre: List<Int>): Daten {
        if (!alsStandard) return copy(budgets = budgets + (jahr to cent))
        val eingefroren = vorhandeneJahre.filter { it < jahr && it !in budgets }.associateWith { budgetFuer(it) }
        return copy(
            standardBudgetCent = cent,
            budgets = budgets + eingefroren - jahr,
        )
    }

    companion object {
        val json = Json { ignoreUnknownKeys = true; encodeDefaults = true; prettyPrint = true }

        fun ausJson(text: String): Daten = json.decodeFromString(serializer(), text)
    }

    fun alsJson(): String = json.encodeToString(serializer(), this)
}
