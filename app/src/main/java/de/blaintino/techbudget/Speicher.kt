package de.blaintino.techbudget

import android.content.Context
import android.util.Log
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import java.io.File

/**
 * Hält den Zustand für die Oberfläche und schreibt jede Änderung sofort als
 * JSON-Datei in den App-Speicher. Die Datei ist klein; synchrones Schreiben
 * ist unkritisch. Geschrieben wird erst in eine Temp-Datei, dann umbenannt,
 * damit ein Absturz mitten im Schreiben die Daten nicht zerstört.
 */
class Speicher(context: Context) {
    private val datei = File(context.filesDir, "techbudget.json")

    var daten: Daten by mutableStateOf(laden())
        private set

    fun aendern(aenderung: (Daten) -> Daten) {
        daten = aenderung(daten)
        speichern()
    }

    private fun laden(): Daten = try {
        if (datei.exists()) Daten.ausJson(datei.readText()) else Daten()
    } catch (e: Exception) {
        // Beschädigte Datei nicht überschreiben, sondern beiseitelegen.
        Log.e("Techbudget", "Daten konnten nicht gelesen werden", e)
        datei.renameTo(File(datei.parentFile, "techbudget-defekt-${System.currentTimeMillis()}.json"))
        Daten()
    }

    private fun speichern() {
        val tmp = File(datei.parentFile, "techbudget.json.tmp")
        tmp.writeText(daten.alsJson())
        if (!tmp.renameTo(datei)) {
            datei.writeText(daten.alsJson())
            tmp.delete()
        }
    }
}
