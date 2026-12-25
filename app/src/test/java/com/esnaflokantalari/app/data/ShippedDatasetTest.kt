package com.esnaflokantalari.app.data

import com.esnaflokantalari.app.model.FoodCategory
import com.esnaflokantalari.app.model.GeoPoint
import com.esnaflokantalari.app.model.Place
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.BeforeClass
import org.junit.Test
import java.io.File

/** Uygulamayla dağıtılan gerçek dosyayı denetler: yeni bir veri sürümünde de geçmeli. */
class ShippedDatasetTest {

    @Test
    fun `butun iller ve ilceler var`() {
        assertEquals(81, dataset.cities.size)
        assertEquals((1..81).toList(), dataset.cities.map { it.plate }.sorted())
        assertEquals(973, dataset.cities.sumOf { it.districts.size })
        assertTrue(dataset.cities.all { it.restaurants.isNotEmpty() })
    }

    @Test
    fun `her lokanta tam ve Turkiye icinde`() {
        assertTrue(dataset.restaurants.size > 30_000)
        assertEquals(dataset.restaurants.size, dataset.restaurants.map { it.id }.toSet().size)
        for (restaurant in dataset.restaurants) {
            assertTrue(restaurant.toString(), restaurant.name.isNotBlank() && restaurant.categories.isNotEmpty())
            assertTrue(
                restaurant.toString(),
                restaurant.location.latitude in 35.8..42.2 && restaurant.location.longitude in 25.6..44.9,
            )
        }
    }

    @Test
    fun `cep telefonu numarasi yok`() {
        // Sabit hat: alan kodu 2, 3, 4 ya da 850; veya 444'lü yedi hane. 5 ile başlayan cep numarasıdır.
        val landline = Regex("|[234]\\d{9}|850\\d{7}|444\\d{4}")
        val mobile = Regex("(?<!\\d)(?:\\+?90|0)?[\\s(]*5\\d{2}[\\s)./-]*\\d{3}[\\s./-]*\\d{2}[\\s./-]*\\d{2}(?!\\d)")
        for (restaurant in dataset.restaurants) {
            assertTrue(restaurant.toString(), restaurant.phone.matches(landline))
            assertNull(restaurant.toString(), mobile.find("${restaurant.name} ${restaurant.address}"))
        }
    }

    @Test
    fun `her veri kaynaginin lisansi biliniyor`() {
        assertTrue(dataset.sources.isNotEmpty())
        for (source in dataset.sources) {
            assertNotNull("$source için lisansına bakıp DataSource'a eklemelisin", DataSource.fromKey(source))
        }
        val font = "licenses/ofl-1.1-barlow.txt"
        val texts = License.entries.mapNotNull { it.asset } + DataSource.FOURSQUARE_NOTICE + font
        for (asset in texts) assertTrue(asset, File("src/main/assets/$asset").length() > 1_000)
    }

    @Test
    fun `her yemek turunden yeterince lokanta var`() {
        for (category in FoodCategory.entries) {
            assertTrue(category.name, dataset.restaurants.count { category in it.categories } > 100)
        }
    }

    @Test
    fun `en yakindakiler once gelir ve gercekten en yakindakilerdir`() {
        val gebze = dataset.placeAt("Kocaeli", "Gebze")!!
        val nearest = dataset.surroundings(gebze).nearest(limit = 50)
        val distances = nearest.map { it.distance!!.meters }
        assertEquals(50, nearest.size)
        assertEquals(distances.sorted(), distances)

        val ids = nearest.map { it.id }.toSet()
        val closestLeftOut = dataset.restaurants.filter { it.id !in ids }.minOf { gebze.point.distanceTo(it.location) }
        assertTrue(closestLeftOut >= distances.last())
        assertTrue("Gebze merkezinde 1 km içinde lokanta olmalı", distances.first() < 1_000)
    }

    @Test
    fun `yemek turu secilince yalnizca o tur gelir`() {
        val soups = dataset.surroundings(dataset.placeAt("Ankara", "Çankaya")!!).nearest(limit = 30, FoodCategory.Corba)
        assertEquals(30, soups.size)
        assertTrue(soups.all { FoodCategory.Corba in it.categories })
    }

    @Test
    fun `lokantanin cevresinde kendisi disindaki en yakinlar gosterilir`() {
        val gebze = dataset.placeAt("Kocaeli", "Gebze")!!
        val restaurant = dataset.surroundings(gebze).nearest(limit = 1).single()
        val neighbors = dataset.neighbors(restaurant, limit = 5, gebze)
        val fromRestaurant = neighbors.map { restaurant.location.distanceTo(it.location) }

        assertEquals(5, neighbors.size)
        assertTrue(neighbors.none { it.id == restaurant.id })
        assertEquals(fromRestaurant.sorted(), fromRestaurant)
        // Yazılan uzaklık öteki listelerdeki gibi kullanıcının yerinden ölçülür.
        assertEquals(gebze.point.distanceTo(neighbors[0].location), neighbors[0].distance!!.meters, 0.01)
        assertNull(dataset.neighbors(restaurant, limit = 5, place = null).first().distance)
    }

    @Test
    fun `bulunulan il ve ilce konumdan anlasilir`() {
        // Eski sürüm ili, lokantaların ortalama noktasına bakarak seçiyordu ve il sınırına yakın yerlerde yanılıyordu.
        fun areaAt(latitude: Double, longitude: Double) =
            dataset.placeNear(GeoPoint(latitude, longitude))?.let { "${it.district}/${it.city}" }

        assertEquals("Pendik/İstanbul", areaAt(40.8775, 29.2353))
        assertEquals("Gebze/Kocaeli", areaAt(40.8027, 29.4307))
        assertEquals("Selçuk/İzmir", areaAt(37.9508, 27.3700))
        assertEquals("Ceyhan/Adana", areaAt(37.0247, 35.8175))
    }

    @Test
    fun `yurt disindaki konum icin uzak lokantalar onerilmez`() {
        assertNull(dataset.placeNear(GeoPoint(52.52, 13.405))) // Berlin
    }

    @Test
    fun `lokantasi olmayan ilce de secilebilir`() {
        val empty = dataset.cities.flatMap { city -> city.districts.map { city to it } }.first { it.second.restaurants.isEmpty() }
        val place = dataset.placeAt(empty.first.name, empty.second.name)!!
        assertEquals(10, dataset.surroundings(place).nearest(limit = 10).size)
    }

    @Test
    fun `il sayfasi kullanici o ildeyse ona yakindan baslar`() {
        val istanbul = dataset.city("İstanbul")!!
        val kadikoy = Place(GeoPoint(40.9900, 29.0290), "İstanbul", "Kadıköy", isChosen = false)

        val near = istanbul.listing(district = null, category = null, place = kadikoy)
        assertEquals(istanbul.restaurants.size, near.size)
        assertEquals("Kadıköy", near.first().district)
        assertNotNull(near.first().distance)

        val visitor = istanbul.listing(istanbul.district("Beşiktaş"), FoodCategory.Balik, dataset.placeAt("Ankara", "Çankaya"))
        assertTrue(visitor.isNotEmpty() && visitor.all { it.district == "Beşiktaş" && FoodCategory.Balik in it.categories })
        assertNull("Başka ildeki kullanıcıya yüzlerce km'lik uzaklık yazılmaz", visitor.first().distance)
    }

    @Test
    fun `il sayfasi il merkezinden baslar`() {
        // Bu illerde en çok lokanta il merkezinde değil; Edremit, Bodrum ve Lüleburgaz'da.
        fun firstDistrict(city: String) =
            dataset.city(city)!!.listing(district = null, category = null, place = null).first().district

        assertEquals("Karesi", firstDistrict("Balıkesir"))
        assertEquals("Menteşe", firstDistrict("Muğla"))
        assertEquals("Merkez", firstDistrict("Kırklareli"))
    }

    @Test
    fun `arama ilceyi yemekle birlikte anlar`() {
        val results = dataset.search("gebze KEBAP", place = null).restaurants
        assertTrue(results.isNotEmpty())
        assertTrue(results.all { "gebze" in "${it.name} ${it.address} ${it.district}".searchKey() })

        assertEquals(listOf("Gebze"), dataset.search("gebze", null).districts.map { it.second.name })
        assertEquals("Şanlıurfa", dataset.search("sanli", null).cities.single().name)
        assertTrue(dataset.search("zzzxxyy", null).isEmpty)
        assertTrue(dataset.search("  ", null).isEmpty)
    }

    @Test
    fun `aramada esit uyanlardan yakin olan once gelir`() {
        val results = dataset.search("köfteci", dataset.placeAt("İzmir", "Konak")).restaurants
        assertTrue(results.first().distance!!.meters < 5_000)
    }

    companion object {
        private lateinit var dataset: Dataset

        @BeforeClass
        @JvmStatic
        fun load() {
            dataset = File("src/main/assets/${RestaurantRepository.FILE_NAME}")
                .bufferedReader().useLines(RestaurantParser::parse)
        }
    }
}
