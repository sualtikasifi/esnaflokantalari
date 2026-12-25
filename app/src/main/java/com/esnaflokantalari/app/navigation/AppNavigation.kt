package com.esnaflokantalari.app.navigation

import android.net.Uri
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.tappableElement
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.LocationCity
import androidx.compose.material.icons.outlined.NearMe
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.LocationCity
import androidx.compose.material.icons.rounded.NearMe
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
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
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.esnaflokantalari.app.data.equalsTr
import com.esnaflokantalari.app.model.FoodCategory
import com.esnaflokantalari.app.model.Restaurant
import com.esnaflokantalari.app.ui.AppViewModel
import com.esnaflokantalari.app.ui.PlaceState
import com.esnaflokantalari.app.ui.components.PlaceActions
import com.esnaflokantalari.app.ui.screens.AboutScreen
import com.esnaflokantalari.app.ui.screens.CategoryScreen
import com.esnaflokantalari.app.ui.screens.CitiesScreen
import com.esnaflokantalari.app.ui.screens.CityScreen
import com.esnaflokantalari.app.ui.screens.FavoritesScreen
import com.esnaflokantalari.app.ui.screens.HomeScreen
import com.esnaflokantalari.app.ui.screens.LicenseScreen
import com.esnaflokantalari.app.ui.screens.LocationPickerScreen
import com.esnaflokantalari.app.ui.screens.RestaurantDetailScreen
import com.esnaflokantalari.app.ui.screens.SearchScreen
import com.esnaflokantalari.app.ui.screens.SuggestScreen

private object Routes {
    const val HOME = "home"
    const val CITIES = "cities"
    const val FAVORITES = "favorites"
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

private class Tab(
    val route: String,
    val label: String,
    val icon: ImageVector,
    val selectedIcon: ImageVector,
)

private val tabs = listOf(
    Tab(Routes.HOME, "Yakınımda", Icons.Outlined.NearMe, Icons.Rounded.NearMe),
    Tab(Routes.CITIES, "Şehirler", Icons.Outlined.LocationCity, Icons.Rounded.LocationCity),
    Tab(Routes.FAVORITES, "Favoriler", Icons.Rounded.FavoriteBorder, Icons.Rounded.Favorite),
)

private val NavBackStackEntry.isTab: Boolean get() = tabs.any { it.route == destination.route }

@Composable
fun AppNavigation(
    viewModel: AppViewModel = viewModel(),
    requestedRestaurant: String? = null,
    onRequestHandled: () -> Unit = {},
) {
    val navController: NavHostController = rememberNavController()

    val dataset by viewModel.dataset.collectAsState()
    val placeState by viewModel.placeState.collectAsState()
    val favorites by viewModel.favorites.collectAsState()
    val favoriteIds by viewModel.favoriteIds.collectAsState()
    val suggestions by viewModel.suggestions.collectAsState()

    val backStackEntry by navController.currentBackStackEntryAsState()

    // Üst üste iki dokunuş aynı ekranı iki kez açmaz.
    fun open(route: String) = navController.navigate(route) { launchSingleTop = true }

    // Yalnızca hâlâ üstteyken: geri okuna iki kez basmak altındaki ekranı da kapatmaz.
    fun close(entry: NavBackStackEntry): () -> Unit =
        { if (navController.currentBackStackEntry?.id == entry.id) navController.popBackStack() }

    fun goToTab(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    val openRestaurant: (String) -> Unit = { open(Routes.restaurant(it)) }
    val openCity: (String, String?) -> Unit = { city, district -> open(Routes.city(city, district)) }
    val openCategory: (FoodCategory) -> Unit = { open(Routes.category(it)) }
    val placeActions = remember(navController) {
        PlaceActions(
            onUseLocation = viewModel::useDeviceLocation,
            onLocationDenied = viewModel::onLocationDenied,
            onPickPlace = { open(Routes.LOCATION_PICKER) },
        )
    }

    // Widget'tan bir lokantaya dokunulduysa sayfası açılır; veri yüklenmeden açılmaz.
    LaunchedEffect(requestedRestaurant, dataset != null, backStackEntry != null) {
        if (requestedRestaurant != null && dataset != null && backStackEntry != null) {
            if (requestedRestaurant.isNotEmpty()) navController.navigate(Routes.restaurant(requestedRestaurant))
            onRequestHandled()
        }
    }

    val showTabs = backStackEntry?.isTab == true
    // Yan çevrilmiş telefonda yükseklik, tablette ise elin altı kıymetli: sekmeler yana geçer.
    val useRail = LocalConfiguration.current.screenWidthDp >= 600
    val isSelected: (Tab) -> Boolean = { it.route == backStackEntry?.destination?.route }
    val onTabClick: (Tab) -> Unit = { goToTab(it.route) }

    Scaffold(
        // Yan çevrilmiş telefonda içerik kamera çentiğinin ve gezinme çubuğunun altında kalmasın.
        modifier = Modifier
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
            .then(if (showTabs && !useRail) Modifier else Modifier.veiledBehindSystemButtons()),
        // Durum çubuğu payını her ekran kendisi bırakıyor; burada da bırakılırsa üstte
        // çift boşluk oluşur. Alt gezinme çubuğu kendi payını korur.
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = { if (showTabs && !useRail) BottomTabs(isSelected, onTabClick) },
    ) { scaffoldPadding ->
        // Alt menünün kapladığı pay tüketildi olarak bildirilir; yoksa ekranlar onu bir daha ekler.
        // Klavye içeriği yukarı iter, alt menüyü itmez: menü klavyenin arkasında kalır.
        Row(modifier = Modifier.padding(scaffoldPadding).consumeWindowInsets(scaffoldPadding).imePadding()) {
            if (showTabs && useRail) SideTabs(isSelected, onTabClick)
            NavHost(
                navController = navController,
                startDestination = Routes.HOME,
                modifier = Modifier.weight(1f),
                // Sekmeler yerinde değişir, açılan sayfa sağdan hafifçe kayarak gelir.
                enterTransition = { if (targetState.isTab) fadeIn(tween(FADE_MS)) else pageIn() },
                exitTransition = { fadeOut(tween(FADE_MS)) },
                popEnterTransition = { fadeIn(tween(FADE_MS)) },
                popExitTransition = { if (initialState.isTab) fadeOut(tween(FADE_MS)) else pageOut() },
            ) {
                composable(Routes.HOME) {
                    LaunchedEffect(Unit) { viewModel.refreshPlaceIfStale() }
                    HomeScreen(
                        placeState = placeState,
                        placeActions = placeActions,
                        onSearchClick = { open(Routes.SEARCH) },
                        onCategoryClick = openCategory,
                        onRestaurantClick = openRestaurant,
                        onAboutClick = { open(Routes.ABOUT) },
                    )
                }

                composable(Routes.CITIES) {
                    CitiesScreen(cities = dataset?.cities.orEmpty(), onCityClick = openCity)
                }

                composable(Routes.FAVORITES) {
                    FavoritesScreen(
                        favorites = favorites,
                        onRestaurantClick = openRestaurant,
                        onExploreClick = { goToTab(Routes.HOME) },
                    )
                }

                composable(Routes.CATEGORY) { entry ->
                    val category = FoodCategory.fromKey(entry.argument("key")) ?: return@composable
                    LaunchedEffect(Unit) { viewModel.refreshPlaceIfStale() }
                    CategoryScreen(
                        category = category,
                        placeState = placeState,
                        placeActions = placeActions,
                        onRestaurantClick = openRestaurant,
                        onBack = close(entry),
                    )
                }

                composable(Routes.SEARCH) { entry ->
                    SearchScreen(
                        search = viewModel::search,
                        onBack = close(entry),
                        onCategoryClick = openCategory,
                        onCityClick = openCity,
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
                        suggestionCount = suggestions.count { it.city.equalsTr(city.name) },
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
                    val neighbors by produceState(emptyList<Restaurant>(), restaurant) {
                        value = restaurant?.let { viewModel.neighbors(it) }.orEmpty()
                    }
                    RestaurantDetailScreen(
                        restaurant = restaurant,
                        neighbors = neighbors,
                        isFavorite = id in favoriteIds,
                        onToggleFavorite = { restaurant?.let(viewModel::toggleFavorite) },
                        // Komşu lokanta bu sayfanın üstüne açılır; geri dönünce buraya gelinir.
                        onRestaurantClick = {
                            if (navController.currentBackStackEntry?.id == entry.id) navController.navigate(Routes.restaurant(it))
                        },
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

private const val FADE_MS = 150
private const val SLIDE_MS = 220

private fun AnimatedContentTransitionScope<NavBackStackEntry>.pageIn() =
    slideInHorizontally(tween(SLIDE_MS)) { it / 10 } + fadeIn(tween(SLIDE_MS))

private fun AnimatedContentTransitionScope<NavBackStackEntry>.pageOut() =
    slideOutHorizontally(tween(SLIDE_MS)) { it / 10 } + fadeOut(tween(FADE_MS))

/**
 * Listeler ekranın en altına kadar uzanır. Orada geri ve ana ekran düğmeleri varsa arkalarından geçen
 * yazılarla karışmasınlar diye sayfa renginde bir perde çekilir; parmakla kaydırarak gezinmede perde yoktur.
 */
@Composable
private fun Modifier.veiledBehindSystemButtons(): Modifier {
    val color = MaterialTheme.colorScheme.background.copy(alpha = 0.92f)
    val height = WindowInsets.tappableElement.getBottom(LocalDensity.current).toFloat()
    return drawWithContent {
        drawContent()
        drawRect(color, topLeft = Offset(0f, size.height - height), size = Size(size.width, height))
    }
}

@Composable
private fun BottomTabs(isSelected: (Tab) -> Boolean, onClick: (Tab) -> Unit) {
    val colors = MaterialTheme.colorScheme
    Column {
        HorizontalDivider(color = colors.outlineVariant)
        NavigationBar(containerColor = colors.surface, tonalElevation = 0.dp) {
            tabs.forEach { tab ->
                val selected = isSelected(tab)
                NavigationBarItem(
                    selected = selected,
                    onClick = { onClick(tab) },
                    icon = { Icon(if (selected) tab.selectedIcon else tab.icon, contentDescription = null) },
                    label = { TabLabel(tab.label) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = colors.tertiary,
                        selectedTextColor = colors.tertiary,
                        indicatorColor = colors.tertiary.copy(alpha = 0.12f),
                        unselectedIconColor = colors.onSurfaceVariant,
                        unselectedTextColor = colors.onSurfaceVariant,
                    ),
                )
            }
        }
    }
}

@Composable
private fun SideTabs(isSelected: (Tab) -> Boolean, onClick: (Tab) -> Unit) {
    val colors = MaterialTheme.colorScheme
    NavigationRail(containerColor = colors.background) {
        Spacer(Modifier.weight(1f))
        tabs.forEach { tab ->
            val selected = isSelected(tab)
            NavigationRailItem(
                selected = selected,
                onClick = { onClick(tab) },
                icon = { Icon(if (selected) tab.selectedIcon else tab.icon, contentDescription = null) },
                label = { TabLabel(tab.label) },
                colors = NavigationRailItemDefaults.colors(
                    selectedIconColor = colors.tertiary,
                    selectedTextColor = colors.tertiary,
                    indicatorColor = colors.tertiary.copy(alpha = 0.12f),
                    unselectedIconColor = colors.onSurfaceVariant,
                    unselectedTextColor = colors.onSurfaceVariant,
                ),
            )
        }
        Spacer(Modifier.weight(1f))
    }
}

/** Üç ad yan yana sığsın diye sekmelerdeki yazı en çok bir buçuk katına, dar ekranda daha azına büyür. */
@Composable
private fun TabLabel(text: String) {
    val density = LocalDensity.current
    val maxScale = (LocalConfiguration.current.screenWidthDp / 240f).coerceAtMost(1.5f)
    CompositionLocalProvider(
        LocalDensity provides Density(density.density, density.fontScale.coerceAtMost(maxScale)),
    ) {
        Text(text, style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

private fun NavBackStackEntry.argument(name: String): String =
    arguments?.getString(name).orEmpty()
