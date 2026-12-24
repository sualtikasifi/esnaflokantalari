package com.esnaflokantalari.app.ui

import com.esnaflokantalari.app.data.Surroundings
import com.esnaflokantalari.app.model.Place

/** "En yakın" listelerinin neye göre hazırlandığı. */
sealed interface PlaceState {
    /** İlk açılış: konum izni yok, elle de yer seçilmemiş. */
    data object Unknown : PlaceState

    data object Locating : PlaceState

    data class Known(
        val surroundings: Surroundings,
        /** Liste ekranda dururken konum yeniden okunuyor. */
        val refreshing: Boolean = false,
        /** Son yenileme başarısız olduysa nedeni; liste önceki yere göre kalır. */
        val problem: LocationProblem? = null,
    ) : PlaceState {
        val place: Place get() = surroundings.place
    }

    data class Failed(val problem: LocationProblem) : PlaceState
}

enum class LocationProblem(
    val message: String,
    /** Yalnızca telefonun ayarlarından çözülür. */
    val isFixedInSettings: Boolean = false,
) {
    PermissionDenied("Konum izni verilmedi. İl ve ilçeni seçerek de devam edebilirsin."),
    PermissionBlocked(
        "Konum izni kapalı. Uygulama ayarlarından açabilir ya da il ve ilçeni seçerek devam edebilirsin.",
        isFixedInSettings = true,
    ),
    ServiceDisabled(
        "Telefonunun konumu kapalı. Ayarlardan açabilir ya da il ve ilçeni seçerek devam edebilirsin.",
        isFixedInSettings = true,
    ),
    NotFound("Konumun bulunamadı. Biraz sonra tekrar deneyebilir ya da il ve ilçeni seçebilirsin."),
    NothingNearby("Bulunduğun yerin çevresinde kayıtlı lokanta yok. Görmek istediğin il ve ilçeyi seçebilirsin."),
}
