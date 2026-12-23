package com.esnaflokantalari.app.navigation

import android.net.Uri
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.NearMe
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.esnaflokantalari.app.data.equalsTr
import com.esnaflokantalari.app.model.FoodCategory
import com.esnaflokantalari.app.ui.AppViewModel
import com.esnaflokantalari.app.ui.PlaceState
import com.esnaflokantalari.app.ui.components.PlaceActions
import com.esnaflokantalari.app.ui.screens.AboutScreen
import com.esnaflokantalari.app.ui.screens.CityScreen
import com.esnaflokantalari.app.ui.screens.FavoritesScreen
import com.esnaflokantalari.app.ui.screens.HomeScreen
import com.esnaflokantalari.app.ui.screens.LicenseScreen
import com.esnaflokantalari.app.ui.screens.LocationPickerScreen
import com.esnaflokantalari.app.ui.screens.NearbyScreen
import com.esnaflokantalari.app.ui.screens.RestaurantDetailScreen
import com.esnaflokantalari.app.ui.screens.SearchScreen
import com.esnaflokantalari.app.ui.screens.SuggestScreen

private object Routes {
    const val HOME = "home"
    const val FAVORITES = "favorites"
    const val NEARBY = "nearby"
    const val SEARCH = "search"
    const val LOCATION_PICKER = "location_picker"
    const val ABOUT = "about"
    const val CITY = "city/{city}?district={district}"
    const val SUGGEST = "suggest/{city}"
    const val RESTAURANT = "restaurant/{id}"
    const val CATEGORY = "category/{key}"
    const val LICENSE = "license/{asset}"

    fun city(city: String, district: String? = null) =
        "city/${Uri.encode(city)}" + district?.let { "?district=${Uri.encode(it)}" }.orEmpty()
    fun suggest(city: String) = "suggest/${Uri.encode(city)}"
    fun restaurant(id: String) = "restaurant/${Uri.encode(id)}"
    fun category(category: FoodCategory) = "category/${category.key}"
    fun license(asset: String) = "license/${Uri.encode(asset)}"
}

private data class BottomTab(val route: String, val label: String, val icon: ImageVector)

private val bottomTabs = listOf(
    BottomTab(Routes.HOME, "Ana Sayfa", Icons.Filled.Home),
    BottomTab(Routes.NEARBY, "Yakınımda", Icons.Filled.NearMe),
    BottomTab(Routes.FAVORITES, "Favoriler", Icons.Filled.Favorite),
)

@Composable
fun AppNavigation(viewModel: AppViewModel = viewModel()) {
    val navController: NavHostController = rememberNavController()

    val dataset by viewModel.dataset.collectAsState()
    val placeState by viewModel.placeState.collectAsState()
    val favorites by viewModel.favorites.collectAsState()
    val favoriteIds by viewModel.favoriteIds.collectAsState()
    val suggestions by viewModel.suggestions.collectAsState()

    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination

    // Üst üste iki dokunuş aynı ekranı iki kez açmaz.
    fun open(route: String) = navController.navigate(route) { launchSingleTop = true }

    // Ekran kendi adıyla kapatılır: geri okuna iki kez basmak altındaki ekranı da kapatmaz.
    fun close(entry: NavBackStackEntry): () -> Unit =
        { navController.popBackStack(entry.destination.id, inclusive = true) }

    fun goToTab(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    val openRestaurant: (String) -> Unit = { open(Routes.restaurant(it)) }
    val placeActions = remember(navController) {
        PlaceActions(
            onUseLocation = viewModel::useDeviceLocation,
            onLocationDenied = viewModel::onLocationDenied,
            onPickPlace = { open(Routes.LOCATION_PICKER) },
        )
    }

    Scaffold(
        modifier = Modifier
            // Yan çevrilmiş telefonda içerik kamera çentiğinin altında kalmasın.
            .windowInsetsPadding(WindowInsets.displayCutout.only(WindowInsetsSides.Horizontal))
            // Klavye açılınca yazılan alan üstünde kalsın.
            .imePadding(),
        // Her ekranın kendi üst app bar'ı zaten durum çubuğu payını (status bar
        // inset) uyguluyor. Bu dış Scaffold da aynı payı uygularsa üstte
        // çift boşluk oluşuyordu — bu yüzden üst/yan insets'i burada sıfırlıyoruz,
        // sadece alt gezinme çubuğu kendi payını korusun.
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            val onTab = bottomTabs.any { tab ->
                currentDestination?.hierarchy?.any { it.route == tab.route } == true
            }
            if (onTab) {
                NavigationBar {
                    bottomTabs.forEach { tab ->
                        val selected = currentDestination?.hierarchy?.any { it.route == tab.route } == true
                        NavigationBarItem(
                            selected = selected,
                            onClick = { goToTab(tab.route) },
                            icon = { Icon(tab.icon, contentDescription = null) },
                            label = { TabLabel(tab.label) },
                        )
                    }
                }
            }
        },
    ) { scaffoldPadding ->
        // Alt menünün kapladığı pay tüketildi olarak bildirilir; yoksa ekranlar onu bir daha ekler.
        Box(modifier = Modifier.padding(scaffoldPadding).consumeWindowInsets(scaffoldPadding)) {
            NavHost(
                navController = navController,
                startDestination = Routes.HOME,
            ) {
                composable(Routes.HOME) {
                    val nearest by remember { viewModel.nearest() }.collectAsState(initial = null)
                    HomeScreen(
                        dataset = dataset,
                        placeState = placeState,
                        nearest = nearest,
                        placeActions = placeActions,
                        onCityClick = { open(Routes.city(it)) },
                        onSearchClick = { open(Routes.SEARCH) },
                        onRestaurantClick = openRestaurant,
                        onCategoryClick = { open(Routes.category(it)) },
                        onNearbyClick = { goToTab(Routes.NEARBY) },
                        onAboutClick = { open(Routes.ABOUT) },
                    )
                }

                composable(Routes.NEARBY) {
                    LaunchedEffect(Unit) { viewModel.refreshPlaceIfStale() }
                    val nearest by remember { viewModel.nearest() }.collectAsState(initial = null)
                    NearbyScreen(
                        title = "Yakınımda",
                        placeState = placeState,
                        restaurants = nearest,
                        favoriteIds = favoriteIds,
                        placeActions = placeActions,
                        onToggleFavorite = viewModel::toggleFavorite,
                        onRestaurantClick = openRestaurant,
                    )
                }

                composable(Routes.CATEGORY) { entry ->
                    val category = FoodCategory.fromKey(entry.argument("key")) ?: return@composable
                    LaunchedEffect(Unit) { viewModel.refreshPlaceIfStale() }
                    val nearest by remember(category) { viewModel.nearest(category) }.collectAsState(initial = null)
                    NearbyScreen(
                        title = category.label,
                        placeState = placeState,
                        restaurants = nearest,
                        favoriteIds = favoriteIds,
                        placeActions = placeActions,
                        onToggleFavorite = viewModel::toggleFavorite,
                        onRestaurantClick = openRestaurant,
                        onBack = close(entry),
                    )
                }

                composable(Routes.FAVORITES) {
                    FavoritesScreen(
                        favorites = favorites,
                        onRestaurantClick = openRestaurant,
                        onToggleFavorite = viewModel::toggleFavorite,
                        onExploreClick = { goToTab(Routes.HOME) },
                    )
                }

                composable(Routes.SEARCH) { entry ->
                    SearchScreen(
                        cities = dataset?.cities.orEmpty(),
                        search = viewModel::search,
                        onBack = close(entry),
                        onCityClick = { city, district -> open(Routes.city(city, district)) },
                        onRestaurantClick = openRestaurant,
                    )
                }

                composable(Routes.LOCATION_PICKER) { entry ->
                    val back = close(entry)
                    LocationPickerScreen(
                        cities = dataset?.cities.orEmpty(),
                        onUseLocation = {
                            viewModel.useDeviceLocation()
                            back()
                        },
                        onLocationDenied = {
                            viewModel.onLocationDenied(it)
                            back()
                        },
                        onSelect = { city, district ->
                            viewModel.choosePlace(city, district)
                            back()
                        },
                        onBack = back,
                    )
                }

                composable(Routes.CITY) { entry ->
                    val city = dataset?.city(entry.argument("city")) ?: return@composable
                    CityScreen(
                        city = city,
                        initialDistrict = entry.argument("district").ifEmpty { null },
                        place = (placeState as? PlaceState.Known)?.place,
                        favoriteIds = favoriteIds,
                        suggestionCount = suggestions.count { it.city.equalsTr(city.name) },
                        onToggleFavorite = viewModel::toggleFavorite,
                        onBack = close(entry),
                        onRestaurantClick = openRestaurant,
                        onSuggestClick = { open(Routes.suggest(city.name)) },
                    )
                }

                composable(Routes.SUGGEST) { entry ->
                    val cityName = entry.argument("city")
                    SuggestScreen(
                        cityName = cityName,
                        suggestions = suggestions.filter { it.city.equalsTr(cityName) },
                        onBack = close(entry),
                        onSubmit = { name, category, address, note ->
                            viewModel.addSuggestion(cityName, name, category, address, note)
                        },
                        onDelete = viewModel::removeSuggestion,
                        onMarkSent = viewModel::markSuggestionSent,
                    )
                }

                composable(Routes.RESTAURANT) { entry ->
                    val id = entry.argument("id")
                    // Yer değişince uzaklık da yenilenir. Yeni veride artık olmayan bir mekan
                    // favoriden çıkarılınca bulunamaz; ekran o an boşalmasın diye eldeki kalır.
                    val restaurant by produceState(viewModel.findRestaurant(id), dataset, placeState, favorites) {
                        value = viewModel.findRestaurant(id) ?: value
                    }
                    RestaurantDetailScreen(
                        restaurant = restaurant,
                        isFavorite = id in favoriteIds,
                        onToggleFavorite = { restaurant?.let(viewModel::toggleFavorite) },
                        onBack = close(entry),
                    )
                }

                composable(Routes.ABOUT) { entry ->
                    AboutScreen(
                        dataset = dataset,
                        onBack = close(entry),
                        onLicenseClick = { open(Routes.license(it)) },
                    )
                }

                composable(Routes.LICENSE) { entry -> LicenseScreen(entry.argument("asset"), onBack = close(entry)) }
            }
        }
    }
}

/** Üç ad yan yana sığsın diye alt menüdeki yazı en çok bir buçuk katına büyür. */
@Composable
private fun TabLabel(text: String) {
    val density = LocalDensity.current
    CompositionLocalProvider(
        LocalDensity provides Density(density.density, density.fontScale.coerceAtMost(1.5f)),
    ) {
        Text(text, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

private fun NavBackStackEntry.argument(name: String): String =
    arguments?.getString(name).orEmpty()
