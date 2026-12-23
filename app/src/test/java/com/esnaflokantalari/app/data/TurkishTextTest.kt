package com.esnaflokantalari.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TurkishTextTest {

    @Test
    fun `arama anahtari harf ve buyukluk farkini yok sayar`() {
        assertEquals("istanbul", "İSTANBUL".searchKey())
        assertEquals("igdir", "Iğdır".searchKey())
        assertEquals("sis kofteci hakkinin yeri", "ŞİŞ  Köfteci, Hakkı'nın Yeri!".searchKey())
        assertEquals("beyoglu 34", "  Beyoğlu-34 ".searchKey())
    }

    @Test
    fun `sehir adi buyuk kucuk harften bagimsiz esitlenir`() {
        assertTrue("İzmir".equalsTr("izmir"))
        assertTrue("Şanlıurfa".equalsTr("ŞANLIURFA"))
        assertFalse("İzmir".equalsTr("İzmit"))
    }

    @Test
    fun `siralama Turk alfabesine goredir`() {
        assertEquals(
            listOf("Adana", "Bursa", "Çankırı", "Denizli", "Iğdır", "İzmir", "Şırnak", "Zonguldak"),
            listOf("Zonguldak", "Şırnak", "İzmir", "Iğdır", "Denizli", "Çankırı", "Bursa", "Adana").sortedWith(TURKISH_ORDER),
        )
    }
}
