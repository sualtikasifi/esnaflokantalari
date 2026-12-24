package com.esnaflokantalari.app.model

data class Restaurant(
    val id: String,
    val name: String,
    val city: String,
    val district: String,
    val categories: List<FoodCategory>,
    val address: String,
    /** Yalnızca sabit hat, başında 0 olmadan ("2621234567" ya da "4441234"); bilinmiyorsa boş. */
    val phone: String,
    val location: GeoPoint,
    /** Kullanıcının bulunduğu ya da seçtiği yere uzaklık; yer bilinmiyorsa boş. */
    val distance: Distance? = null,
) {
    /** Tabelasının rengini ve çizimini veren tür. Eski sürümde kaydedilmiş bir favoride tür bulunmayabilir. */
    val mainCategory: FoodCategory get() = categories.firstOrNull() ?: FoodCategory.Lokanta
}

/**
 * Kuş uçuşu uzaklık. [fromDistrict] doluysa o ilçenin merkezinden ölçülmüştür;
 * boşsa cihazın konumundan. Cihaz yalnızca yaklaşık konum verdiği için ikincisi
 * ekranda da "yaklaşık" yazılır.
 */
data class Distance(val meters: Double, val fromDistrict: String? = null)
