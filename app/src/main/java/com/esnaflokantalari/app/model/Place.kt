package com.esnaflokantalari.app.model

/**
 * "Bana en yakın" derken başlanan nokta: ya cihazın konumu ya da kullanıcının
 * elle seçtiği ilçenin merkezi.
 */
data class Place(
    val point: GeoPoint,
    val city: String,
    val district: String,
    /** Kullanıcı elle mi seçti? Değilse cihazın konumundan geldi. */
    val isChosen: Boolean,
) {
    fun measure(restaurant: Restaurant): Restaurant = restaurant.copy(
        distance = Distance(
            meters = point.distanceTo(restaurant.location),
            fromDistrict = if (isChosen) district else null,
        ),
    )
}
