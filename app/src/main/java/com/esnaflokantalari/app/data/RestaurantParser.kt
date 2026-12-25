package com.esnaflokantalari.app.data

import com.esnaflokantalari.app.model.City
import com.esnaflokantalari.app.model.District
import com.esnaflokantalari.app.model.FoodCategory
import com.esnaflokantalari.app.model.GeoPoint
import com.esnaflokantalari.app.model.Restaurant

/**
 * tools/build_dataset.py'nin yazdığı `lokantalar.tsv` dosyasını okur.
 * Alanlar sekmeyle ayrılır, satırın türünü ilk karakter söyler:
 *
 *     #gurme  biçim  sürüm  kaynaklar
 *     %plaka  il  nüfus  tanıtım
 *     @ilçe   enlem  boylam                 (merkezi; üstündeki ile ait)
 *     kimlik  ad  türler  adres  telefon  enlem  boylam      (üstündeki ilçeye ait)
 *
 * Koordinatlar 100.000 ile çarpılmış tam sayıdır.
 */
object RestaurantParser {

    /** build_dataset.py'deki FORMAT_VERSION ile aynı olmalı. */
    const val FORMAT_VERSION = 1

    fun parse(lines: Sequence<String>): Dataset {
        val iterator = lines.iterator()
        val header = iterator.next().split('\t')
        require(header[0] == "#gurme" && header[1].toInt() == FORMAT_VERSION) {
            "Bilinmeyen lokanta dosyası biçimi: $header"
        }

        val cities = mutableListOf<CityLines>()
        // Aynı tür bileşimi binlerce kez geçiyor; hepsi aynı listeyi paylaşır.
        val categoryLists = HashMap<String, List<FoodCategory>>()

        for (line in iterator) {
            if (line.isEmpty()) continue
            val fields = line.split('\t')
            when (line[0]) {
                '%' -> cities += CityLines(fields)
                '@' -> cities.last().districts += DistrictLines(fields)
                else -> {
                    val city = cities.last()
                    val district = city.districts.last()
                    district.restaurants += Restaurant(
                        id = fields[0],
                        name = fields[1],
                        city = city.name,
                        district = district.name,
                        categories = categoryLists.getOrPut(fields[2]) {
                            fields[2].split(',').mapNotNull(FoodCategory::fromKey)
                        },
                        address = fields[3],
                        phone = fields[4],
                        location = point(fields[5], fields[6]),
                    )
                }
            }
        }

        return Dataset(
            release = header[2],
            sources = header[3].split(','),
            cities = cities.map { it.toCity() },
        )
    }

    private class CityLines(fields: List<String>) {
        val plate = fields[0].drop(1).toInt()
        val name = fields[1]
        val population = fields[2].toInt()
        val tagline = fields[3]
        val districts = mutableListOf<DistrictLines>()

        fun toCity() = City(name, plate, population, tagline, districts.map { it.toDistrict() })
    }

    private class DistrictLines(fields: List<String>) {
        val name = fields[0].drop(1)
        val center = point(fields[1], fields[2])
        val restaurants = ArrayList<Restaurant>()

        fun toDistrict() = District(name, center, restaurants)
    }

    private fun point(latitude: String, longitude: String) =
        GeoPoint(latitude.toInt() / 100_000.0, longitude.toInt() / 100_000.0)
}
