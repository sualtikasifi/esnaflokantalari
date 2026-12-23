package com.esnaflokantalari.app.ui

import android.app.Application
import android.os.SystemClock
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.esnaflokantalari.app.data.ChosenPlaceStore
import com.esnaflokantalari.app.data.Dataset
import com.esnaflokantalari.app.data.FavoritesStore
import com.esnaflokantalari.app.data.RestaurantRepository
import com.esnaflokantalari.app.data.SearchResults
import com.esnaflokantalari.app.data.Suggestion
import com.esnaflokantalari.app.data.SuggestionsStore
import com.esnaflokantalari.app.data.TURKISH_ORDER
import com.esnaflokantalari.app.location.LocationHelper
import com.esnaflokantalari.app.location.LocationResult
import com.esnaflokantalari.app.model.FoodCategory
import com.esnaflokantalari.app.model.Place
import com.esnaflokantalari.app.model.Restaurant
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID

class AppViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = RestaurantRepository { application.assets.open(RestaurantRepository.FILE_NAME) }
    private val favoritesStore = FavoritesStore(application)
    private val suggestionsStore = SuggestionsStore(application)
    private val placeStore = ChosenPlaceStore(application)

    private val _dataset = MutableStateFlow<Dataset?>(null)
    val dataset: StateFlow<Dataset?> = _dataset.asStateFlow()

    private val _placeState = MutableStateFlow<PlaceState>(PlaceState.Unknown)
    val placeState: StateFlow<PlaceState> = _placeState.asStateFlow()

    /** Uzaklıkların ölçüldüğü yer; henüz bilinmiyorsa null. */
    private val place: Flow<Place?> = _placeState.map { (it as? PlaceState.Known)?.place }.distinctUntilChanged()

    val suggestions: StateFlow<List<Suggestion>> = suggestionsStore.suggestions
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    /** Yakından uzağa; yer bilinmiyorsa ada göre. Listede hâlâ varsa güncel bilgisiyle gösterilir. */
    val favorites: StateFlow<List<Restaurant>> =
        combine(favoritesStore.favorites, _dataset, place) { favorites, dataset, place ->
            favorites
                .map { dataset?.restaurant(it.id) ?: it }
                .map { place?.measure(it) ?: it }
                .sortedWith(compareBy<Restaurant> { it.distance?.meters ?: 0.0 }.thenBy(TURKISH_ORDER) { it.name })
        }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val favoriteIds: StateFlow<Set<String>> = favorites
        .map { list -> list.mapTo(HashSet()) { it.id } }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptySet())

    private var locateJob: Job? = null
    private var locatedAt = 0L

    init {
        viewModelScope.launch {
            val dataset = repository.dataset()
            val chosen = placeStore.get()?.let { (city, district) -> dataset.placeAt(city, district) }
            if (chosen != null) _placeState.value = PlaceState.Known(chosen)
            _dataset.value = dataset
            refreshPlaceIfStale()
        }
    }

    // --- Yer ---

    /**
     * Uygulama öne gelince ve "Yakınımda" açılınca çağrılır; izin varsa konumu
     * yeniden okur. Elle yer seçildiyse ya da konum az önce okunduysa liste yerinden
     * oynamaz. Kullanıcı konumu ayarlardan açıp döndüyse kaldığı yerden devam eder.
     */
    fun refreshPlaceIfStale() {
        val current = _placeState.value
        val isFresh = current is PlaceState.Known && current.problem?.isFixedInSettings != true &&
            (current.place.isChosen || SystemClock.elapsedRealtime() - locatedAt < FRESH_FOR_MS)
        if (isFresh || locateJob?.isActive == true || !LocationHelper.hasPermission(getApplication())) return
        useDeviceLocation()
    }

    /** "Konumumu kullan" ve "Yenile". Elle seçilen yer, konum bulunana kadar ekranda kalır. */
    fun useDeviceLocation() {
        val dataset = _dataset.value ?: return
        locateJob?.cancel()
        locateJob = viewModelScope.launch {
            val previous = _placeState.value as? PlaceState.Known
            _placeState.value = previous?.copy(refreshing = true, problem = null) ?: PlaceState.Locating

            val problem = when (val result = LocationHelper.currentLocation(getApplication())) {
                is LocationResult.Success -> {
                    val place = withContext(Dispatchers.Default) { dataset.placeNear(result.point) }
                    if (place != null) {
                        placeStore.clear()
                        locatedAt = SystemClock.elapsedRealtime()
                        _placeState.value = PlaceState.Known(place)
                        return@launch
                    }
                    LocationProblem.NothingNearby
                }
                LocationResult.PermissionMissing -> LocationProblem.PermissionDenied
                LocationResult.ServiceDisabled -> LocationProblem.ServiceDisabled
                LocationResult.Unavailable -> LocationProblem.NotFound
            }
            showProblem(problem)
        }
    }

    fun onLocationDenied(canAskAgain: Boolean) {
        showProblem(if (canAskAgain) LocationProblem.PermissionDenied else LocationProblem.PermissionBlocked)
    }

    private fun showProblem(problem: LocationProblem) {
        val current = _placeState.value as? PlaceState.Known
        _placeState.value = current?.copy(refreshing = false, problem = problem) ?: PlaceState.Failed(problem)
    }

    /** Elle seçilen ilçe; "Konumumu kullan" denene kadar geçerli kalır. */
    fun choosePlace(city: String, district: String) {
        val place = _dataset.value?.placeAt(city, district) ?: return
        locateJob?.cancel()
        _placeState.value = PlaceState.Known(place)
        viewModelScope.launch { placeStore.save(city, district) }
    }

    // --- Lokantalar ---

    /** Seçili yere en yakın lokantalar; yer değişince yenilenir. Yer henüz bilinmiyorsa null. */
    @OptIn(ExperimentalCoroutinesApi::class)
    fun nearest(category: FoodCategory? = null): Flow<List<Restaurant>?> =
        combine(_dataset, place) { dataset, place -> dataset to place }
            .mapLatest { (dataset, place) ->
                if (dataset == null || place == null) null else dataset.nearest(place, NEAREST_LIMIT, category)
            }
            .flowOn(Dispatchers.Default)

    fun findRestaurant(id: String): Restaurant? {
        val restaurant = _dataset.value?.restaurant(id) ?: favorites.value.firstOrNull { it.id == id }
        val place = (_placeState.value as? PlaceState.Known)?.place
        return restaurant?.let { place?.measure(it) ?: it }
    }

    suspend fun search(query: String): SearchResults = withContext(Dispatchers.Default) {
        val place = (_placeState.value as? PlaceState.Known)?.place
        _dataset.value?.search(query, place) ?: SearchResults()
    }

    fun toggleFavorite(restaurant: Restaurant) {
        viewModelScope.launch { favoritesStore.toggle(restaurant) }
    }

    // --- Öneriler ---

    fun addSuggestion(city: String, name: String, category: String, address: String, note: String) {
        viewModelScope.launch {
            suggestionsStore.add(
                Suggestion(
                    id = UUID.randomUUID().toString(),
                    city = city,
                    name = name.trim(),
                    category = category.trim().ifBlank { "Lokanta" },
                    address = address.trim(),
                    note = note.trim(),
                    createdAt = System.currentTimeMillis(),
                ),
            )
        }
    }

    fun removeSuggestion(id: String) {
        viewModelScope.launch { suggestionsStore.remove(id) }
    }

    fun markSuggestionSent(id: String) {
        viewModelScope.launch { suggestionsStore.markSent(id) }
    }

    private companion object {
        /** Bu süre içinde ekranlar arasında gezinmek yeni konum araması başlatmaz. */
        const val FRESH_FOR_MS = 2 * 60_000L

        const val NEAREST_LIMIT = 100
    }
}
