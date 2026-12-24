package com.esnaflokantalari.app.model

// Binlerce lokanta taşıdıkları için bilerek `data class` değiller: içerik
// karşılaştırması ekranı yavaşlatırdı, aynı nesne olup olmadığına bakmak yeterli.

class District(
    val name: String,
    val center: GeoPoint,
    val restaurants: List<Restaurant>,
)

class City(
    val name: String,
    val plate: Int,
    val population: Int,
    val tagline: String,
    val districts: List<District>,
) {
    val restaurants: List<Restaurant> = districts.flatMap { it.restaurants }

    /** İl merkezinin çarşısı. Veri dosyasında her ilin ilk ilçesi, il merkezinin bulunduğu ilçedir. */
    val center: GeoPoint = districts.first().center

    fun district(name: String): District? = districts.firstOrNull { it.name == name }
}
