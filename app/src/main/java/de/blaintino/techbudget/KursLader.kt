package de.blaintino.techbudget

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URI
import java.time.LocalDate

/** Holt die EZB-Tageskurse. Wirft bei Netz- oder Formatfehlern. */
object KursLader {
    suspend fun laden(heute: LocalDate): Kurse = withContext(Dispatchers.IO) {
        val verbindung = URI(Waehrung.EZB_URL).toURL().openConnection() as HttpURLConnection
        try {
            verbindung.connectTimeout = 10_000
            verbindung.readTimeout = 10_000
            if (verbindung.responseCode != HttpURLConnection.HTTP_OK) error("HTTP ${verbindung.responseCode}")
            val xml = verbindung.inputStream.bufferedReader().use { it.readText() }
            Waehrung.ausEzbXml(xml, heute) ?: error("Unerwartetes Format")
        } finally {
            verbindung.disconnect()
        }
    }
}
