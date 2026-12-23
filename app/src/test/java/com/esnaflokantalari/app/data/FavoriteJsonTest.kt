package com.esnaflokantalari.app.data

import com.esnaflokantalari.app.model.FoodCategory
import com.esnaflokantalari.app.model.GeoPoint
import com.esnaflokantalari.app.model.Restaurant
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class FavoriteJsonTest {

    @Test
    fun `favori yazildigi gibi okunur`() {
        val restaurant = Restaurant(
            id = "09fcc9a4d24a",
            name = "Cumali Kebap",
            city = "Adana",
            district = "Aladağ",
            categories = listOf(FoodCategory.Kebap),
            address = "Sinan \"Paşa\" Mah",
            phone = "3225912173",
            location = GeoPoint(37.54706, 35.39502),
        )
        assertEquals(restaurant, favoriteFromJson(restaurant.toFavoriteJson()))
    }

    @Test
    fun `2 surumunun favorisi kaybolmaz ama puani ve telefonu alinmaz`() {
        val old = """{"id":"adana-kaya-kebap","name":"Kaya Kebap","city":"Adana","category":"Kebap Restoranı",
            "tags":["Kebap","Çorba"],"rating":4.8,"reviewCount":1200,"address":"Ulus Cd, Seyhan/Adana",
            "phone":"0532 000 00 00","priceLevel":2,"latitude":37.0,"longitude":35.32,"mapsUrl":"https://maps"}"""

        assertEquals(
            Restaurant(
                id = "adana-kaya-kebap",
                name = "Kaya Kebap",
                city = "Adana",
                district = "",
                categories = listOf(FoodCategory.Kebap, FoodCategory.Corba),
                address = "Ulus Cd, Seyhan/Adana",
                phone = "",
                location = GeoPoint(37.0, 35.32),
            ),
            favoriteFromJson(old),
        )
    }

    @Test
    fun `bozuk kayit uygulamayi cokertmez`() {
        assertNull(favoriteFromJson("{bozuk"))
        assertNull(favoriteFromJson("""{"id":"x"}"""))
    }
}
