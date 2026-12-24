package de.blaintino.techbudget

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class WaehrungTest {
    private val heute = LocalDate.of(2026, 12, 24)

    // Gekürzter Aufbau der echten EZB-Datei
    private val xml = """
        <?xml version="1.0" encoding="UTF-8"?>
        <gesmes:Envelope xmlns:gesmes="http://www.gesmes.org/xml/2002-08-01" xmlns="http://www.ecb.int/vocabulary/2002-08-01/eurofxref">
            <gesmes:subject>Reference rates</gesmes:subject>
            <Cube>
                <Cube time='2026-12-23'>
                    <Cube currency='USD' rate='1.0845'/>
                    <Cube currency='JPY' rate='162.50'/>
                    <Cube currency='GBP' rate='0.8312'/>
                    <Cube currency='SEK' rate='11.2'/>
                </Cube>
            </Cube>
        </gesmes:Envelope>
    """.trimIndent()

    @Test fun ezbXmlLesen() {
        val k = Waehrung.ausEzbXml(xml, heute)!!
        assertEquals("2026-12-23", k.stand)
        assertEquals("2026-12-24", k.geladenAm)
        assertEquals(mapOf("USD" to "1.0845", "JPY" to "162.50", "GBP" to "0.8312", "SEK" to "11.2"), k.proEuro)
    }

    @Test fun kaputteDateiGibtNull() {
        assertNull(Waehrung.ausEzbXml("<html>Fehler</html>", heute))
        assertNull(Waehrung.ausEzbXml("<Cube time='2026-12-23'></Cube>", heute))
    }

    @Test fun umrechnen() {
        // 100,00 USD / 1,0845 = 92,208… €
        assertEquals(9_221L, Waehrung.inEuroCent(10_000, "1.0845"))
        // 1.500 JPY / 162,50 = 9,2307… €
        assertEquals(923L, Waehrung.inEuroCent(150_000, "162.50"))
        // Rundung: 1,00 GBP / 0,8 = 1,25 € genau
        assertEquals(125L, Waehrung.inEuroCent(100, "0.8"))
    }

    @Test fun auswahlReihenfolge() {
        val k = Waehrung.ausEzbXml(xml, heute)
        assertEquals(listOf("EUR", "USD", "GBP", "JPY", "SEK"), Waehrung.auswahl(k))
        assertEquals(listOf("EUR") + Waehrung.BEVORZUGT, Waehrung.auswahl(null))
    }

    @Test fun aktuell() {
        val k = Waehrung.ausEzbXml(xml, heute)
        assertTrue(Waehrung.aktuell(k, heute))
        assertEquals(false, Waehrung.aktuell(k, heute.plusDays(1)))
        assertEquals(false, Waehrung.aktuell(null, heute))
    }

    @Test fun formatieren() {
        assertEquals("1,0845", Waehrung.kursText("1.0845"))
        assertEquals("1.234,50 USD", Waehrung.format(Fremdbetrag(123_450, "USD", "1.0845", "2026-12-23")))
    }

    @Test fun ausgabeMitFremdbetragUndJson() {
        val f = Fremdbetrag(10_000, "USD", "1.0845", "2026-12-23")
        val d = Daten().mitAusgabe("Kabel", 9_221, heute, f).mitKursen(Waehrung.ausEzbXml(xml, heute)!!)
        assertEquals(f, d.ausgaben.single().fremd)
        assertEquals(d, Daten.ausJson(d.alsJson()))
        assertEquals(190_779L, d.restIn(2026))
    }

    @Test fun betragGeaendertLoeschtFremdbetrag() {
        val f = Fremdbetrag(10_000, "USD", "1.0845", "2026-12-23")
        val d = Daten().mitAusgabe("Kabel", 9_221, heute, f)
        val a = d.ausgaben.single()
        assertEquals(f, d.mitGeaenderterAusgabe(a.copy(titel = "USB-Kabel")).ausgaben.single().fremd)
        assertNull(d.mitGeaenderterAusgabe(a.copy(betragCent = 9_000)).ausgaben.single().fremd)
    }

    @Test fun exportZeigtFremdbetrag() {
        val d = Daten().mitAusgabe("Kabel", 9_221, heute, Fremdbetrag(10_000, "USD", "1.0845", "2026-12-23"))
        assertTrue(Export.alsText(d, heute).contains("24.12.2026  Kabel (100,00 USD)  92,21 €\n"))
    }

    @Test fun alteAusgabeOhneFremdFeld() {
        val d = Daten.ausJson("""{"ausgaben": [{"id": 1, "titel": "A", "betragCent": 100, "datum": "2026-12-01"}]}""")
        assertNull(d.ausgaben.single().fremd)
        assertNull(d.kurse)
    }
}
