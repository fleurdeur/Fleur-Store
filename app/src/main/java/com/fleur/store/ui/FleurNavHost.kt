package com.fleur.store.ui

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.browser.customtabs.CustomTabsIntent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bookmarks
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.fleur.store.data.AppContainer
import com.fleur.store.data.AppSettings
import com.fleur.store.ui.components.LocalMotionEnabled
import com.fleur.store.ui.screens.AboutScreen
import com.fleur.store.ui.screens.AnnouncementsScreen
import com.fleur.store.ui.screens.DetailScreen
import com.fleur.store.ui.screens.DeveloperScreen
import com.fleur.store.ui.screens.HomeScreen
import com.fleur.store.ui.screens.LibraryScreen
import com.fleur.store.ui.screens.SearchScreen
import com.fleur.store.ui.screens.SettingsScreen
import com.fleur.store.ui.screens.UpdatesScreen
import com.fleur.store.work.UpdateWorker

data class DeepLink(
    val owner: String? = null,
    val repo: String? = null,
    val route: String? = null,
)

private data class TabSpec(val route: String, val label: String, val icon: ImageVector)

private val tabs = listOf(
    TabSpec("home", "Today", Icons.Rounded.Home),
    TabSpec("search", "Search", Icons.Rounded.Search),
    TabSpec("updates", "Updates", Icons.Rounded.SystemUpdate),
    TabSpec("library", "Library", Icons.Rounded.Bookmarks),
)

@Composable
fun FleurNavHost(
    container: AppContainer,
    settings: AppSettings,
    deepLink: DeepLink?,
    onDeepLinkConsumed: () -> Unit,
) {
    val context = LocalContext.current
    val navController = rememberNavController()
    val storeViewModel: StoreViewModel = viewModel(
        factory = viewModelFactory { initializer { StoreViewModel(container) } },
    )
    val state by storeViewModel.state.collectAsStateWithLifecycle()
    val library by storeViewModel.library.collectAsStateWithLifecycle()
    val pendingUpdates = remember(state.apps, library.installed, settings.showPrerelease, library.skippedVersions) {
        storeViewModel.updates(state.apps, library.installed, settings.showPrerelease, library.skippedVersions).size
    }
    val backStack by navController.currentBackStackEntryAsState()
    val route = backStack?.destination?.route
    val openUrl: (String) -> Unit = { url ->
        val uri = runCatching { Uri.parse(url) }.getOrNull()
        if (uri != null) {
            val opened = runCatching {
                CustomTabsIntent.Builder().setShowTitle(true).build().launchUrl(context, uri)
            }.isSuccess
            if (!opened) {
                runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, uri)) }
            }
        }
    }
    val openInstallSettings: () -> Unit = {
        runCatching {
            context.startActivity(
                Intent(
                    Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                    Uri.parse("package:${context.packageName}"),
                ),
            )
        }
    }

    LaunchedEffect(deepLink) {
        val link = deepLink ?: return@LaunchedEffect
        when {
            link.route != null -> navController.navigate(link.route) { launchSingleTop = true }
            link.owner != null && link.repo != null ->
                navController.navigate("app/${Uri.encode(link.owner)}/${Uri.encode(link.repo)}")
        }
        onDeepLinkConsumed()
    }

    CompositionLocalProvider(LocalMotionEnabled provides settings.animations) {
    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            if (route in tabs.map { it.route }) {
                NavigationBar {
                    tabs.forEach { tab ->
                        val selected = route == tab.route
                        NavigationBarItem(
                            selected = selected,
                            onClick = {
                                if (!selected) {
                                    navController.navigate(tab.route) {
                                        popUpTo("home") { saveState = true }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                }
                            },
                            icon = {
                                TabIcon(tab, selected, pendingUpdates)
                            },
                            label = { Text(tab.label, maxLines = 1) },
                        )
                    }
                }
            }
        },
    ) { padding ->
        val animate = settings.animations
        NavHost(
            navController = navController,
            startDestination = "home",
            modifier = Modifier.fillMaxSize().padding(padding),
            enterTransition = {
                if (!animate) EnterTransition.None else fadeIn(tween(220)) + slideInHorizontally(tween(260)) { it / 14 }
            },
            exitTransition = {
                if (!animate) ExitTransition.None else fadeOut(tween(150))
            },
            popEnterTransition = {
                if (!animate) EnterTransition.None else fadeIn(tween(220)) + slideInHorizontally(tween(260)) { -it / 14 }
            },
            popExitTransition = {
                if (!animate) ExitTransition.None else fadeOut(tween(170)) + slideOutHorizontally(tween(220)) { it / 14 }
            },
        ) {
            composable("home") {
                HomeScreen(
                    viewModel = storeViewModel,
                    settings = settings,
                    onOpenApp = { owner, repo -> navController.navigate("app/$owner/$repo") },
                    onSearch = { navController.navigate("search") },
                    onAnnouncements = { navController.navigate("announcements") },
                    onSettings = { navController.navigate("settings") },
                    onDeveloper = { navController.navigate("developer") },
                    onUpdates = { navController.navigate("updates") },
                )
            }
            composable("search") {
                SearchScreen(
                    viewModel = storeViewModel,
                    onOpenApp = { owner, repo -> navController.navigate("app/$owner/$repo") },
                    onBack = { navController.popBackStack() },
                )
            }
            composable("updates") {
                UpdatesScreen(
                    viewModel = storeViewModel,
                    settings = settings,
                    onOpenApp = { owner, repo -> navController.navigate("app/$owner/$repo") },
                    onOpenInstallSettings = openInstallSettings,
                    onOpenUrl = openUrl,
                )
            }
            composable("library") {
                LibraryScreen(
                    viewModel = storeViewModel,
                    settings = settings,
                    onOpenApp = { owner, repo -> navController.navigate("app/$owner/$repo") },
                    onSearch = { navController.navigate("search") },
                    onOpenUpdates = { navController.navigate("updates") },
                )
            }
            composable(
                route = "app/{owner}/{repo}",
                arguments = listOf(
                    navArgument("owner") { type = NavType.StringType },
                    navArgument("repo") { type = NavType.StringType },
                ),
            ) { entry ->
                val owner = entry.arguments?.getString("owner").orEmpty()
                val repo = entry.arguments?.getString("repo").orEmpty()
                val detailViewModel: DetailViewModel = viewModel(
                    key = "detail:$owner/$repo",
                    factory = viewModelFactory {
                        initializer { DetailViewModel(container, owner, repo) }
                    },
                )
                val related = remember(state.apps, repo) {
                    state.apps
                        .filter { it.repo.name != repo }
                        .sortedByDescending { it.repo.stars }
                        .take(6)
                }
                DetailScreen(
                    viewModel = detailViewModel,
                    related = related,
                    settings = settings,
                    onBack = { navController.popBackStack() },
                    onOpenApp = { nextOwner, nextRepo -> navController.navigate("app/$nextOwner/$nextRepo") },
                    onOpenSettings = { navController.navigate("settings") },
                    onOpenInstallSettings = openInstallSettings,
                    onOpenUrl = openUrl,
                )
            }
            composable("settings") {
                SettingsScreen(
                    container = container,
                    onBack = { navController.popBackStack() },
                    onOpenAbout = { navController.navigate("about") },
                    onOpenDeveloper = { navController.navigate("developer") },
                    onOpenAnnouncements = { navController.navigate("announcements") },
                    onOpenUrl = openUrl,
                    onRescheduleUpdates = {
                        val current = container.settings.settings.value
                        if (current.autoUpdate) {
                            UpdateWorker.schedule(context, current.updateHours)
                        } else {
                            UpdateWorker.cancel(context)
                        }
                    },
                )
            }
            composable("about") {
                AboutScreen(
                    onBack = { navController.popBackStack() },
                    onOpenUrl = openUrl,
                )
            }
            composable("developer") {
                DeveloperScreen(
                    container = container,
                    viewModel = storeViewModel,
                    onBack = { navController.popBackStack() },
                    onOpenApp = { owner, repo -> navController.navigate("app/$owner/$repo") },
                    onOpenUrl = openUrl,
                )
            }
            composable("announcements") {
                AnnouncementsScreen(
                    viewModel = storeViewModel,
                    onBack = { navController.popBackStack() },
                    onOpenApp = { owner, repo -> navController.navigate("app/$owner/$repo") },
                    onOpenUrl = openUrl,
                )
            }
        }
    }
    }
}

/**
 * The selected tab lifts and settles with a small spring, while the unselected
 * ones rest a touch smaller. The scale is read in the draw phase, so switching
 * tabs never rebuilds the navigation bar.
 */
@Composable
private fun TabIcon(tab: TabSpec, selected: Boolean, pendingUpdates: Int) {
    val motion = LocalMotionEnabled.current
    val scale by animateFloatAsState(
        targetValue = if (selected) 1.1f else 1f,
        animationSpec = if (motion) spring(dampingRatio = 0.42f, stiffness = 520f) else tween(0),
        label = "tabScale",
    )
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        if (tab.route == "updates" && pendingUpdates > 0) {
            BadgedBox(badge = { Badge { Text("$pendingUpdates") } }) {
                Icon(tab.icon, contentDescription = tab.label, modifier = Modifier.size(24.dp).graphicsLayer { scaleX = scale; scaleY = scale })
            }
        } else {
            Icon(tab.icon, contentDescription = tab.label, modifier = Modifier.size(24.dp).graphicsLayer { scaleX = scale; scaleY = scale })
        }
    }
}