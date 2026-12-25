package com.esnaflokantalari.app.data

import com.esnaflokantalari.app.model.FoodCategory
import com.esnaflokantalari.app.model.GeoPoint
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class RestaurantParserTest {

    private val file = """
        #gurme	1	2026-12-16.0	Overture,meta
        %41	Kocaeli	2130000	Pişmaniye ve kebap
        @Gebze	4079804	2943313
        a1	Köfteci Ali	kofte,corba	İstanbul Cd No:4	2621234567	4079900	2943400
        a2	Sofra Lokantası	lokanta			4080000	2943500
        @Kandıra	4107000	3015000
        %34	İstanbul	15700000
        @Fatih	4101000	2895000
        b1	Balıkçı Hasan	balik,yeni	Sahil	4441234	4101100	2895100
    """.trimIndent().replace("%34	İstanbul	15700000", "%34	İstanbul	15700000	")

    private val dataset = RestaurantParser.parse(file.lineSequence())

    @Test
    fun `il ilce ve lokanta satirlari birbirine baglanir`() {
        assertEquals("2026-12-16.0", dataset.release)
        assertEquals(listOf("Overture", "meta"), dataset.sources)
        assertEquals(listOf("Kocaeli", "İstanbul"), dataset.cities.map { it.name })
        assertEquals(listOf("Gebze", "Kandıra"), dataset.cities[0].districts.map { it.name })

        val ali = dataset.restaurant("a1")!!
        assertEquals("Kocaeli", ali.city)
        assertEquals("Gebze", ali.district)
        assertEquals(listOf(FoodCategory.Kofte, FoodCategory.Corba), ali.categories)
        assertEquals("2621234567", ali.phone)
        assertEquals(GeoPoint(40.799, 29.434), ali.location)
    }

    @Test
    fun `bos adres ve telefon bos kalir`() {
        val sofra = dataset.restaurant("a2")!!
        assertEquals("", sofra.address)
        assertEquals("", sofra.phone)
    }

    @Test
    fun `taninmayan yemek turu atlanir`() {
        assertEquals(listOf(FoodCategory.Balik), dataset.restaurant("b1")!!.categories)
    }

    @Test
    fun `taninmayan bicim sessizce okunmaz`() {
        assertThrows(IllegalArgumentException::class.java) {
            RestaurantParser.parse(sequenceOf("#gurme\t2\t2027-01-01.0\tmeta"))
        }
    }
}
