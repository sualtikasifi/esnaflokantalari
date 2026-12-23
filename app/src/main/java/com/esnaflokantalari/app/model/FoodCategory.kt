package com.esnaflokantalari.app.model

/**
 * Yemek türleri. [key] değerleri tools/build_dataset.py'deki CATEGORY_RULES ile
 * aynı olmalı. Ana sayfadaki seçenekler buradaki sırayla dizilir.
 *
 * [illustration], assets/illustrations altındaki çizimin adıdır.
 */
enum class FoodCategory(val key: String, val label: String, val illustration: String = key) {
    Kebap("kebap", "Kebap & Izgara"),
    Corba("corba", "Çorba"),
    Lokanta("lokanta", "Lokanta & Ev Yemeği"),
    Pide("pide", "Pide & Lahmacun"),
    Doner("doner", "Döner & Dürüm"),
    Kofte("kofte", "Köfte", illustration = "kebap"),
    Balik("balik", "Balık"),
    Kahvalti("kahvalti", "Kahvaltı"),
    Manti("manti", "Mantı"),
    ;

    companion object {
        fun fromKey(key: String): FoodCategory? = entries.firstOrNull { it.key == key }
    }
}
