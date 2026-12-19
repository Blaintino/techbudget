package de.blaintino.techbudget

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class BetragTest {
    @Test fun ganzeZahl() = assertEquals(150_000L, Betrag.parse("1500"))
    @Test fun kommaDezimal() = assertEquals(1250L, Betrag.parse("12,50"))
    @Test fun eineNachkommastelle() = assertEquals(1250L, Betrag.parse("12,5"))
    @Test fun punktDezimal() = assertEquals(1250L, Betrag.parse("12.5"))
    @Test fun punktTausender() = assertEquals(150_000L, Betrag.parse("1.500"))
    @Test fun deutschVoll() = assertEquals(123_456L, Betrag.parse("1.234,56"))
    @Test fun mitEuroUndLeerzeichen() = assertEquals(999L, Betrag.parse(" 9,99 € "))
    @Test fun kommaOhneNachkomma() = assertEquals(1200L, Betrag.parse("12,"))
    @Test fun nurKomma() = assertEquals(50L, Betrag.parse(",50"))
    @Test fun negativ() = assertEquals(-500L, Betrag.parse("-5"))
    @Test fun leer() = assertNull(Betrag.parse(""))
    @Test fun buchstaben() = assertNull(Betrag.parse("abc"))
    @Test fun zuVieleNachkomma() = assertNull(Betrag.parse("1,234"))
    @Test fun falscheTausenderGruppe() = assertNull(Betrag.parse("1.856999"))
    @Test fun falscheTausenderMitKomma() = assertNull(Betrag.parse("12.34,50"))
    @Test fun mehrereTausender() = assertEquals(123_456_700L, Betrag.parse("1.234.567"))
    @Test fun zweiKommas() = assertNull(Betrag.parse("1,2,3"))

    @Test fun formatTausender() = assertEquals("1.234,56 €", Betrag.format(123_456))
    @Test fun formatKlein() = assertEquals("0,05 €", Betrag.format(5))
    @Test fun formatNegativ() = assertEquals("−12,00 €", Betrag.format(-1200))
    @Test fun formatMillion() = assertEquals("1.000.000,00 €", Betrag.format(100_000_000))
    @Test fun alsEingabe() = assertEquals("1234,50", Betrag.alsEingabe(123_450))
    @Test fun rundreise() = assertEquals(123_450L, Betrag.parse(Betrag.alsEingabe(123_450)))
}
