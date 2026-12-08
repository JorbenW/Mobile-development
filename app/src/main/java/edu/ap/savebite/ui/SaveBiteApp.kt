package edu.ap.savebite.ui

import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.OutlinedIconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import edu.ap.savebite.R
import edu.ap.savebite.data.Role
import androidx.navigation.NavType
import androidx.navigation.navArgument
import android.net.Uri
import edu.ap.savebite.ui.bag.BagFormScreen
import edu.ap.savebite.ui.bag.BagFormViewModel
import edu.ap.savebite.ui.bags.MyBagsScreen
import edu.ap.savebite.ui.codecheck.CodeCheckScreen
import edu.ap.savebite.ui.login.LoginScreen
import edu.ap.savebite.ui.detail.BagDetailScreen
import edu.ap.savebite.ui.detail.BagDetailViewModel
import edu.ap.savebite.ui.discover.DiscoverScreen
import edu.ap.savebite.ui.map.MapScreen
import edu.ap.savebite.ui.orders.OrdersScreen
import edu.ap.savebite.ui.register.RegisterScreen
import edu.ap.savebite.ui.start.StartScreen
import edu.ap.savebite.ui.store.MyStoreScreen
import edu.ap.savebite.ui.theme.Cream
import edu.ap.savebite.ui.theme.Ink
import edu.ap.savebite.ui.theme.Mustard

enum class SaveBiteScreen(@StringRes val title: Int, val icon: ImageVector? = null) {
    Start(R.string.app_name),
    Login(R.string.screen_login),
    Register(R.string.screen_register),
    Discover(R.string.screen_discover, Icons.Filled.Search),
    Map(R.string.screen_map, Icons.Filled.Place),
    Orders(R.string.screen_orders, Icons.Filled.ShoppingCart),
    Favorites(R.string.screen_favorites, Icons.Filled.Favorite),
    MyBags(R.string.screen_my_bags, Icons.AutoMirrored.Filled.List),
    MyStore(R.string.screen_my_store, Icons.Filled.Home),
    BagForm(R.string.screen_new_bag),
    BagDetail(R.string.screen_bag_detail),
    CodeCheck(R.string.screen_code_check)
}

/** Route of the bag form, with the bag to edit as optional argument (H7). */
private const val BAG_ID = BagFormViewModel.BAG_ID
private val bagFormRoute = "${SaveBiteScreen.BagForm.name}?$BAG_ID={$BAG_ID}"

/** Route of the bag detail (K7), with the bag to show as argument. */
private const val DETAIL_BAG_ID = BagDetailViewModel.BAG_ID
private val bagDetailRoute = "${SaveBiteScreen.BagDetail.name}?$DETAIL_BAG_ID={$DETAIL_BAG_ID}"

private val customerTabs = listOf(
    SaveBiteScreen.Discover, SaveBiteScreen.Map, SaveBiteScreen.Orders, SaveBiteScreen.Favorites
)
private val merchantTabs = listOf(SaveBiteScreen.MyBags, SaveBiteScreen.MyStore)

@Composable
fun SaveBiteApp(
    navController: NavHostController = rememberNavController(),
    appViewModel: AppViewModel = viewModel(factory = AppViewModel.Factory)
) {
    val backStackEntry by navController.currentBackStackEntryAsState()
    // A route can carry arguments after "?", e.g. "BagForm?bagId={bagId}"
    val current = SaveBiteScreen.valueOf(
        backStackEntry?.destination?.route?.substringBefore('?') ?: SaveBiteScreen.Start.name
    )
    val tabs = when (current) {
        in customerTabs -> customerTabs
        in merchantTabs -> merchantTabs
        else -> emptyList()
    }

    Scaffold(
        topBar = {
            if (tabs.isNotEmpty()) {
                SaveBiteTopBar(
                    title = stringResource(current.title),
                    onLogout = {
                        appViewModel.logout()
                        navController.navigateAndClear(SaveBiteScreen.Login)
                    }
                )
            }
        },
        bottomBar = {
            if (tabs.isNotEmpty()) {
                SaveBiteBottomBar(
                    tabs = tabs,
                    current = current,
                    onTabClick = { tab ->
                        navController.navigate(tab.name) {
                            popUpTo(tabs.first().name)
                            launchSingleTop = true
                        }
                    }
                )
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = SaveBiteScreen.Start.name,
            modifier = Modifier.padding(innerPadding)
        ) {
            composable(SaveBiteScreen.Start.name) {
                StartScreen(onDestination = { navController.navigateAndClear(it) })
            }
            composable(SaveBiteScreen.Login.name) {
                LoginScreen(
                    // Start decides the home screen of the role
                    onLoggedIn = { navController.navigateAndClear(SaveBiteScreen.Start) },
                    onRegisterClick = { navController.navigate(SaveBiteScreen.Register.name) }
                )
            }
            composable(SaveBiteScreen.Register.name) {
                RegisterScreen(
                    onBack = { navController.navigateUp() },
                    // A new merchant has no store yet, so goes to Mijn winkel
                    onRegistered = { role ->
                        navController.navigateAndClear(
                            if (role == Role.CUSTOMER) SaveBiteScreen.Discover else SaveBiteScreen.MyStore
                        )
                    }
                )
            }
            composable(SaveBiteScreen.MyStore.name) {
                MyStoreScreen(onSaved = { navController.navigateAndClear(SaveBiteScreen.MyBags) })
            }
            composable(SaveBiteScreen.MyBags.name) {
                MyBagsScreen(
                    onNewBag = { navController.navigate(SaveBiteScreen.BagForm.name) },
                    // Same form, with the bag to edit as argument (lab Navigation: route with argument)
                    onEditBag = { bagId ->
                        navController.navigate("${SaveBiteScreen.BagForm.name}?$BAG_ID=${Uri.encode(bagId)}")
                    },
                    onCodeCheck = { navController.navigate(SaveBiteScreen.CodeCheck.name) { launchSingleTop = true } },
                    onGoToStore = {
                        navController.navigate(SaveBiteScreen.MyStore.name) {
                            popUpTo(SaveBiteScreen.MyBags.name)
                            launchSingleTop = true
                        }
                    }
                )
            }
            composable(
                route = bagFormRoute,
                arguments = listOf(navArgument(BAG_ID) {
                    type = NavType.StringType
                    nullable = true
                    defaultValue = null
                })
            ) {
                BagFormScreen(
                    onBack = { navController.navigateUp() },
                    onSaved = { navController.popBackStack() }
                )
            }
            composable(SaveBiteScreen.Map.name) {
                MapScreen(onBagClick = { navController.navigateToBag(it) })
            }
            composable(SaveBiteScreen.Discover.name) {
                DiscoverScreen(onBagClick = { navController.navigateToBag(it) })
            }
            composable(
                route = bagDetailRoute,
                arguments = listOf(navArgument(DETAIL_BAG_ID) {
                    type = NavType.StringType
                    // An argument after "?" needs a default; the detail is always opened with a bag
                    defaultValue = ""
                })
            ) {
                BagDetailScreen(
                    onBack = { navController.navigateUp() },
                    // Like a tab: Back from Bestellingen goes to Ontdekken, not to the detail
                    onOrders = {
                        navController.navigate(SaveBiteScreen.Orders.name) {
                            popUpTo(SaveBiteScreen.Discover.name)
                            launchSingleTop = true
                        }
                    }
                )
            }
            composable(SaveBiteScreen.CodeCheck.name) {
                CodeCheckScreen(onBack = { navController.navigateUp() })
            }
            composable(SaveBiteScreen.Orders.name) {
                OrdersScreen()
            }
            val builtScreens = listOf(
                SaveBiteScreen.Start, SaveBiteScreen.Login, SaveBiteScreen.Register, SaveBiteScreen.MyStore,
                SaveBiteScreen.MyBags, SaveBiteScreen.BagForm, SaveBiteScreen.Map, SaveBiteScreen.Discover,
                SaveBiteScreen.BagDetail, SaveBiteScreen.Orders, SaveBiteScreen.CodeCheck
            )
            (SaveBiteScreen.entries - builtScreens).forEach { screen ->
                composable(screen.name) { PlaceholderScreen(screen) }
            }
        }
    }
}

/** Opens the detail of a bag (K7). launchSingleTop: a double tap opens it only once. */
private fun NavHostController.navigateToBag(bagId: String) {
    navigate("${SaveBiteScreen.BagDetail.name}?$DETAIL_BAG_ID=${Uri.encode(bagId)}") { launchSingleTop = true }
}

/** Opens [screen] and clears the back stack, so Back cannot return to the previous flow. */
private fun NavHostController.navigateAndClear(screen: SaveBiteScreen) {
    navigate(screen.name) {
        popUpTo(graph.id) { inclusive = true }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SaveBiteTopBar(title: String, onLogout: () -> Unit) {
    TopAppBar(
        title = { Text(title, style = MaterialTheme.typography.headlineSmall) },
        actions = {
            OutlinedIconButton(
                onClick = onLogout,
                shape = MaterialTheme.shapes.small,
                border = BorderStroke(2.dp, Ink),
                modifier = Modifier.padding(end = 8.dp)
            ) {
                Icon(
                    Icons.AutoMirrored.Filled.ExitToApp,
                    contentDescription = stringResource(R.string.logout)
                )
            }
        },
        colors = TopAppBarDefaults.topAppBarColors(containerColor = Cream)
    )
}

@Composable
private fun SaveBiteBottomBar(
    tabs: List<SaveBiteScreen>,
    current: SaveBiteScreen,
    onTabClick: (SaveBiteScreen) -> Unit
) {
    Box(Modifier.navigationBarsPadding().padding(horizontal = 12.dp, vertical = 8.dp)) {
        NavigationBar(
            containerColor = Ink,
            windowInsets = WindowInsets(0),
            modifier = Modifier.clip(RoundedCornerShape(20.dp))
        ) {
            tabs.forEach { tab ->
                NavigationBarItem(
                    selected = tab == current,
                    onClick = { onTabClick(tab) },
                    icon = { Icon(tab.icon!!, contentDescription = null, Modifier.size(22.dp)) },
                    label = { Text(stringResource(tab.title)) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = Ink,
                        selectedTextColor = Mustard,
                        indicatorColor = Mustard,
                        unselectedIconColor = Cream,
                        unselectedTextColor = Cream
                    )
                )
            }
        }
    }
}

@Composable
// shortcut: placeholder until each screen is built in its own week
fun PlaceholderScreen(screen: SaveBiteScreen) {
    Column(
        modifier = Modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(stringResource(screen.title), style = MaterialTheme.typography.headlineMedium)
    }
}
