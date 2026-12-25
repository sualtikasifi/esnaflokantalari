package com.esnaflokantalari.app.model

/**
 * Yemek türleri. [key] değerleri tools/build_dataset.py'deki CATEGORY_RULES ile
 * aynı olmalı. Ekrandaki tabelalar buradaki sırayla dizilir; sıra, aynı renkteki
 * türler yan yana ve üst üste gelmeyecek biçimde seçildi.
 *
 * [shortLabel] tabelaların ve düğmelerin üstünde yazar.
 */
enum class FoodCategory(val key: String, val label: String, val shortLabel: String = label) {
    Lokanta("lokanta", "Lokanta & Ev Yemeği", "Ev yemeği"),
    Kebap("kebap", "Kebap & Izgara", "Kebap"),
    Pide("pide", "Pide & Lahmacun", "Pide"),
    Doner("doner", "Döner & Dürüm", "Döner"),
    Corba("corba", "Çorba"),
    Balik("balik", "Balık"),
    Kahvalti("kahvalti", "Kahvaltı"),
    Kofte("kofte", "Köfte"),
    Manti("manti", "Mantı"),
    ;

    companion object {
        fun fromKey(key: String): FoodCategory? = entries.firstOrNull { it.key == key }
    }
}
