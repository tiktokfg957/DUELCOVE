package com.duelcove.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Leaderboard
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.duelcove.app.ui.screens.AchievementsScreen
import com.duelcove.app.ui.screens.AdminScreen
import com.duelcove.app.ui.screens.ContentCreatorsScreen
import com.duelcove.app.ui.screens.AuthFlowScreen
import com.duelcove.app.ui.screens.FriendsScreen
import com.duelcove.app.ui.screens.HomeScreen
import com.duelcove.app.ui.screens.MatchRoomScreen
import com.duelcove.app.ui.screens.NotificationsScreen
import com.duelcove.app.ui.screens.OnboardingScreen
import com.duelcove.app.ui.screens.ProfileScreen
import com.duelcove.app.ui.screens.RatingScreen
import com.duelcove.app.ui.screens.StatsScreen
import com.duelcove.app.ui.screens.StoreScreen
import com.duelcove.app.ui.screens.SupportScreen
import com.duelcove.app.ui.screens.TeamDetailScreen
import com.duelcove.app.ui.screens.TeamsScreen
import com.duelcove.app.ui.screens.TournamentDetailScreen
import com.duelcove.app.ui.screens.TournamentsScreen
import com.duelcove.app.ui.theme.DcBg
import com.duelcove.app.ui.theme.DcRed
import com.duelcove.app.ui.theme.DcSurface
import com.duelcove.app.ui.theme.DcSurfaceHigh
import com.duelcove.app.ui.theme.DcText
import com.duelcove.app.ui.theme.DcTextMute

data class BottomTab(val route: String, val label: String, val icon: ImageVector)

val bottomTabs = listOf(
    BottomTab("home", "Главная", Icons.Rounded.Home),
    BottomTab("tournaments", "Турниры", Icons.Rounded.EmojiEvents),
    BottomTab("teams", "Команды", Icons.Rounded.Groups),
    BottomTab("rating", "Рейтинг", Icons.Rounded.Leaderboard),
    BottomTab("profile", "Профиль", Icons.Rounded.Person)
)

/** Переход на вкладку нижней панели. */
fun NavHostController.openTab(route: String) {
    navigate(route) {
        popUpTo(graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}

@Composable
fun DuelcoveRoot(viewModel: MainViewModel) {
    val state by viewModel.uiState.collectAsState()
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(DcBg)
    ) {
        when {
            state.loading -> SplashScreen()
            state.onlineConfigured && !state.authReady -> SplashScreen()
            state.onlineConfigured && state.adminSessionActive && state.isAdmin ->
                AdminHost(state = state, viewModel = viewModel)
            state.onlineConfigured && !state.loggedIn ->
                AuthFlowScreen(state = state, viewModel = viewModel)
            state.profile == null -> OnboardingScreen(
                onSubmit = { nickname, playerId, isAdmin -> viewModel.register(nickname, playerId, isAdmin) }
            )
            else -> MainScaffold(state = state, viewModel = viewModel)
        }
        val message = state.message
        if (message != null) {
            AlertDialog(
                onDismissRequest = { viewModel.clearMessage() },
                containerColor = DcSurface,
                title = { Text("DUELCOVE", style = MaterialTheme.typography.titleMedium, color = DcText) },
                text = { Text(message, style = MaterialTheme.typography.bodyMedium, color = DcText) },
                confirmButton = {
                    DcPrimaryButton(text = "Понятно", onClick = { viewModel.clearMessage() })
                }
            )
        }
    }
}

/** Отдельная оболочка панели владельца DUELCOVE: без нижних вкладок игрока. */
@Composable
private fun AdminHost(state: MainUiState, viewModel: MainViewModel) {
    val nav = rememberNavController()
    NavHost(navController = nav, startDestination = "admin") {
        composable("admin") { AdminScreen(state, viewModel, nav) }
        composable(
            route = "tournament/{id}",
            arguments = listOf(navArgument("id") { type = NavType.LongType })
        ) { entry ->
            val id = entry.arguments?.getLong("id") ?: -1L
            TournamentDetailScreen(id, state, viewModel, nav)
        }
        composable(
            route = "match/{tid}/{mid}",
            arguments = listOf(
                navArgument("tid") { type = NavType.LongType },
                navArgument("mid") { type = NavType.StringType }
            )
        ) { entry ->
            val tid = entry.arguments?.getLong("tid") ?: -1L
            val mid = android.net.Uri.decode(entry.arguments?.getString("mid") ?: "")
            MatchRoomScreen(tid, mid, state, viewModel, nav)
        }
        composable(
            route = "team/{id}",
            arguments = listOf(navArgument("id") { type = NavType.LongType })
        ) { entry ->
            val id = entry.arguments?.getLong("id") ?: -1L
            TeamDetailScreen(id, state, viewModel, nav)
        }
    }
}

@Composable
private fun SplashScreen() {
    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        DuelcoveLogo(logoSize = 96.dp)
        Spacer(Modifier.height(16.dp))
        Text(
            text = "DUELCOVE",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Black,
            letterSpacing = 4.sp,
            color = DcText
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = "ЗАГРУЗКА АРЕНЫ",
            style = MaterialTheme.typography.labelSmall,
            color = DcRed,
            letterSpacing = 2.sp,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(24.dp))
        CircularProgressIndicator(
            color = DcRed,
            trackColor = DcSurface,
            strokeWidth = 3.dp,
            modifier = Modifier.size(28.dp)
        )
    }
}

@Composable
private fun MainScaffold(state: MainUiState, viewModel: MainViewModel) {
    val nav = rememberNavController()
    val backStackEntry by nav.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val showBottomBar = bottomTabs.any { it.route == currentRoute }

    Scaffold(
        containerColor = DcBg,
        bottomBar = {
            if (showBottomBar) {
                NavigationBar(containerColor = DcSurface, tonalElevation = 0.dp) {
                    bottomTabs.forEach { tab ->
                        val selected = currentRoute == tab.route
                        NavigationBarItem(
                            selected = selected,
                            onClick = { nav.openTab(tab.route) },
                            icon = { Icon(tab.icon, contentDescription = tab.label) },
                            label = { Text(tab.label, fontSize = 11.sp, maxLines = 1) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = DcRed,
                                selectedTextColor = DcRed,
                                indicatorColor = Color(0x26FF3142),
                                unselectedIconColor = DcTextMute,
                                unselectedTextColor = DcTextMute
                            )
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = nav,
            startDestination = "home",
            modifier = Modifier.padding(innerPadding)
        ) {
            composable("home") { HomeScreen(state, viewModel, nav) }
            composable("tournaments") { TournamentsScreen(state, viewModel, nav) }
            composable("teams") { TeamsScreen(state, viewModel, nav) }
            composable("rating") { RatingScreen(state, nav) }
            composable("profile") { ProfileScreen(state, viewModel, nav) }
            composable(
                route = "tournament/{id}",
                arguments = listOf(navArgument("id") { type = NavType.LongType })
            ) { entry ->
                val id = entry.arguments?.getLong("id") ?: -1L
                TournamentDetailScreen(id, state, viewModel, nav)
            }
            composable(
                route = "team/{id}",
                arguments = listOf(navArgument("id") { type = NavType.LongType })
            ) { entry ->
                val id = entry.arguments?.getLong("id") ?: -1L
                TeamDetailScreen(id, state, viewModel, nav)
            }
            composable(
                route = "match/{tid}/{mid}",
                arguments = listOf(
                    navArgument("tid") { type = NavType.LongType },
                    navArgument("mid") { type = NavType.StringType }
                )
            ) { entry ->
                val tid = entry.arguments?.getLong("tid") ?: -1L
                val mid = android.net.Uri.decode(entry.arguments?.getString("mid") ?: "")
                MatchRoomScreen(tid, mid, state, viewModel, nav)
            }
            composable("admin") { AdminScreen(state, viewModel, nav) }
            composable("achievements") { AchievementsScreen(state, nav) }
            composable("notifications") { NotificationsScreen(state, viewModel, nav) }
            composable("friends") { FriendsScreen(state, viewModel, nav) }
            composable("support") { SupportScreen(state, viewModel, nav) }
            composable("stats") { StatsScreen(state, nav) }
            composable("store") { StoreScreen(state, viewModel, nav) }
            composable("contentcreators") { ContentCreatorsScreen(state, viewModel, nav) }
        }
    }
}
