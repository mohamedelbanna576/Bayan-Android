package com.bayan.app.ui.navigation

import android.net.Uri
import androidx.compose.animation.*
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.*
import androidx.navigation.navArgument
import com.bayan.app.ui.player.PersistentMiniPlayer
import com.bayan.app.ui.screens.adhkar.AdhkarScreen
import com.bayan.app.ui.screens.home.HomeScreen
import com.bayan.app.ui.screens.qibla.QiblaScreen
import com.bayan.app.ui.screens.quran.QuranListScreen
import com.bayan.app.ui.screens.quran.QuranReadingScreen
import com.bayan.app.ui.screens.radio.RadioScreen
import com.bayan.app.ui.screens.settings.SettingsScreen
import com.bayan.app.ui.screens.tafsir.TafsirListScreen
import com.bayan.app.ui.screens.tafsir.TafsirReadingScreen
import com.bayan.app.ui.screens.tasbeeh.TasbeehScreen
import com.bayan.app.ui.theme.*

sealed class Screen(val route: String, val label: String, val icon: ImageVector) {
    object Home    : Screen("home",    "الرئيسية", Icons.Default.Home)
    object Quran   : Screen("quran",   "القرآن",   Icons.AutoMirrored.Filled.MenuBook)
    object Tafsir  : Screen("tafsir",  "التفسير",  Icons.Default.Description)
    object Radio   : Screen("radio",   "الإذاعة",  Icons.Default.Radio)
    object Adhkar  : Screen("adhkar",  "الأذكار",  Icons.Default.Spa)
    object Tasbeeh : Screen("tasbeeh", "التسبيح",  Icons.Default.RadioButtonChecked)
    object Qibla   : Screen("qibla",   "القبلة",   Icons.Default.Explore)
}

private val tabs = listOf(
    Screen.Home,
    Screen.Quran,
    Screen.Tafsir,
    Screen.Radio,
    Screen.Adhkar,
    Screen.Tasbeeh,
)

@Composable
fun BayanNavHost() {
    val navController = rememberNavController()
    val navBackStack  by navController.currentBackStackEntryAsState()
    val currentRoute  = navBackStack?.destination?.route

    val topLevelRoutes = tabs.map { it.route }
    val showBottomBar  = topLevelRoutes.any { currentRoute == it }

    val showMiniPlayer = currentRoute != null

    Scaffold(
        containerColor = Background,
        bottomBar = {
            Column {
                if (showMiniPlayer) {
                    PersistentMiniPlayer()
                }
                if (showBottomBar) {
                    NavigationBar(
                        containerColor = Background,
                        tonalElevation = 0.dp,
                    ) {
                        tabs.forEach { screen ->
                            val selected = currentRoute == screen.route
                            NavigationBarItem(
                                selected = selected,
                                onClick  = {
                                    navController.navigate(screen.route) {
                                        popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                        launchSingleTop = true
                                        restoreState    = true
                                    }
                                },
                                icon = {
                                    Icon(
                                        screen.icon,
                                        contentDescription = screen.label,
                                        tint = if (selected) Accent else MutedFg,
                                        modifier = Modifier.size(20.dp),
                                    )
                                },
                                label = {
                                    Text(
                                        text       = screen.label,
                                        fontFamily = TajawalFamily,
                                        fontWeight = FontWeight.Normal,
                                        fontSize   = 10.sp,
                                        color      = if (selected) Accent else MutedFg,
                                    )
                                },
                                colors = NavigationBarItemDefaults.colors(indicatorColor = Secondary),
                            )
                        }
                    }
                }
            }
        }
    ) { padding ->
        NavHost(
            navController    = navController,
            startDestination = Screen.Home.route,
            modifier         = Modifier.padding(padding),
        ) {
            // ── Main tabs ─────────────────────────────────────────────────
            composable(Screen.Home.route)    { HomeScreen(onOpenSettings = { navController.navigate("settings") }) }
            composable(Screen.Quran.route)   { QuranListScreen(onSurahClick = { navController.navigate("quran_reading/$it") }) }
            composable(Screen.Tafsir.route)  { TafsirListScreen(onSurahClick = { id, edition -> navController.navigate("tafsir_reading/$id/${Uri.encode(edition)}") }) }
            composable(Screen.Radio.route)   { RadioScreen() }
            composable(Screen.Adhkar.route)  { AdhkarScreen() }
            composable(Screen.Tasbeeh.route) { TasbeehScreen() }
            composable(Screen.Qibla.route)   { QiblaScreen(onBack = { navController.popBackStack() }) }
            composable("settings") {
                SettingsScreen(
                    onBack      = { navController.popBackStack() },
                    onOpenQibla = { navController.navigate(Screen.Qibla.route) },
                )
            }

            // ── Detail screens ────────────────────────────────────────────
            composable(
                "quran_reading/{id}",
                arguments = listOf(navArgument("id") { type = NavType.IntType }),
            ) { back ->
                QuranReadingScreen(
                    surahId = back.arguments!!.getInt("id"),
                    onBack  = { navController.popBackStack() },
                )
            }
            composable(
                "tafsir_reading/{id}/{edition}",
                arguments = listOf(
                    navArgument("id") { type = NavType.IntType },
                    navArgument("edition") { type = NavType.StringType },
                ),
            ) { back ->
                TafsirReadingScreen(
                    surahId = back.arguments!!.getInt("id"),
                    edition = Uri.decode(back.arguments!!.getString("edition")!!),
                    onBack  = { navController.popBackStack() },
                )
            }
        }
    }
}
