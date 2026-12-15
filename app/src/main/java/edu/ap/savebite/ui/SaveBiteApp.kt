package edu.ap.savebite.ui

import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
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
import edu.ap.savebite.ui.location.SearchLocationScreen
import edu.ap.savebite.ui.login.LoginScreen
import edu.ap.savebite.ui.detail.BagDetailScreen
import edu.ap.savebite.ui.detail.BagDetailViewModel
import edu.ap.savebite.ui.discover.DiscoverScreen
import edu.ap.savebite.ui.favorites.FavoritesScreen
import edu.ap.savebite.ui.map.MapScreen
import edu.ap.savebite.ui.orders.OrdersScreen
import edu.ap.savebite.ui.profile.ProfileScreen
import edu.ap.savebite.ui.register.RegisterScreen
import edu.ap.savebite.ui.start.StartScreen
import edu.ap.savebite.ui.store.MyStoreScreen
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
    CodeCheck(R.string.screen_code_check),
    Profile(R.string.screen_profile),
    SearchLocation(R.string.screen_search_location)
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
fun SaveBiteApp(navController: NavHostController = rememberNavController()) {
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
                    onProfile = { navController.navigate(SaveBiteScreen.Profile.name) { launchSingleTop = true } }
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
            composable(SaveBiteScreen.Favorites.name) {
                FavoritesScreen()
            }
            composable(SaveBiteScreen.Profile.name) {
                ProfileScreen(
                    onBack = { navController.navigateUp() },
                    onLoggedOut = { navController.navigateAndClear(SaveBiteScreen.Login) },
                    onChangeLocation = {
                        navController.navigate(SaveBiteScreen.SearchLocation.name) { launchSingleTop = true }
                    }
                )
            }
            composable(SaveBiteScreen.SearchLocation.name) {
                SearchLocationScreen(onBack = { navController.navigateUp() })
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
private fun SaveBiteTopBar(title: String, onProfile: () -> Unit) {
    TopAppBar(
        title = { Text(title, style = MaterialTheme.typography.headlineSmall) },
        actions = {
            OutlinedIconButton(
                onClick = onProfile,
                shape = MaterialTheme.shapes.small,
                border = BorderStroke(2.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.padding(end = 8.dp)
            ) {
                Icon(Icons.Filled.Person, contentDescription = stringResource(R.string.screen_profile))
            }
        },
        colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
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
            containerColor = MaterialTheme.colorScheme.inverseSurface,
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
                        unselectedIconColor = MaterialTheme.colorScheme.inverseOnSurface,
                        unselectedTextColor = MaterialTheme.colorScheme.inverseOnSurface
                    )
                )
            }
        }
    }
}
