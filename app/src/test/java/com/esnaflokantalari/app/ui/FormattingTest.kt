package com.esnaflokantalari.app.ui

import com.esnaflokantalari.app.model.Distance
import com.esnaflokantalari.app.model.FoodCategory
import com.esnaflokantalari.app.model.GeoPoint
import com.esnaflokantalari.app.model.Restaurant
import org.junit.Assert.assertEquals
import org.junit.Test

class FormattingTest {

    private val restaurant = Restaurant(
        id = "1",
        name = "Köfteci Ali & Oğulları",
        city = "Kocaeli",
        district = "Gebze",
        categories = listOf(FoodCategory.Kofte, FoodCategory.Corba),
        address = "İstanbul Cd No:4",
        phone = "2621234567",
        location = GeoPoint(40.79804, 29.43313),
    )

    @Test
    fun `sayi binlik ayracla gosterilir`() {
        assertEquals("36.149", 36149.formatCount())
        assertEquals("120", 120.formatCount())
    }

    @Test
    fun `mesafe bir kilometrenin altinda metre olarak gosterilir`() {
        assertEquals("10 m", 3.0.formatDistance())
        assertEquals("640 m", 640.0.formatDistance())
        assertEquals("640 m", 643.0.formatDistance())
        assertEquals("1,0 km", 998.0.formatDistance())
        assertEquals("2,4 km", 2350.0.formatDistance())
        assertEquals("12 km", 12300.0.formatDistance())
    }

    @Test
    fun `cihazin yaklasik konumundan olculen uzaklik kesinmis gibi yazilmaz`() {
        assertEquals("yaklaşık 1 km", Distance(120.0).format())
        assertEquals("yaklaşık 2 km", Distance(2350.0).format())
        assertEquals("120 m", Distance(120.0, fromDistrict = "Gebze").format())
        assertEquals("~2 km", Distance(2350.0).formatShort())
        assertEquals("2,4 km", Distance(2350.0, fromDistrict = "Gebze").formatShort())
    }

    @Test
    fun `sabit hat okunur yazilir ve basina sifir konarak aranir`() {
        assertEquals("0262 123 45 67", formatPhone("2621234567"))
        assertEquals("tel:02621234567", phoneUri("2621234567"))
    }

    @Test
    fun `444'lu numara sifirsiz aranir`() {
        assertEquals("444 1 234", formatPhone("4441234"))
        assertEquals("tel:4441234", phoneUri("4441234"))
    }

    @Test
    fun `yol tarifi lokantanin koordinatina gider`() {
        assertEquals(
            "https://www.google.com/maps/dir/?api=1&destination=40.79804%2C29.43313",
            directionsUrl(restaurant.location),
        )
    }

    @Test
    fun `haritada arama ozel karakterleri bozmaz`() {
        assertEquals(
            "https://www.google.com/maps/search/?api=1" +
                "&query=K%C3%B6fteci+Ali+%26+O%C4%9Fullar%C4%B1+Gebze+Kocaeli",
            reviewsUrl(restaurant),
        )
    }

    @Test
    fun `adres yoksa ilce ve il yazilir`() {
        assertEquals("İstanbul Cd No:4, Gebze", restaurant.addressLabel())
        assertEquals("Gebze/Kocaeli", restaurant.copy(address = "").addressLabel())
        assertEquals("Köfte, Çorba", restaurant.categoryLabel())
    }

    @Test
    fun `veri surumu tarih olarak yazilir`() {
        assertEquals("16 Aralık 2026", formatRelease("2026-12-16.0"))
    }
}
