package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.PointOfSale
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.data.local.AppDatabase
import com.example.data.local.PreferencesManager
import com.example.data.model.AppLanguage
import com.example.data.model.UserEntity
import com.example.data.repository.StoreRepository
import com.example.ui.screens.AdminSettingsScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.BillingScreen
import com.example.ui.screens.CustomersScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.KhataScreen
import com.example.ui.screens.ProductsScreen
import com.example.ui.screens.ReportsScreen
import com.example.ui.theme.AsisOmorTheme
import com.example.ui.viewmodel.AuthViewModel
import com.example.ui.viewmodel.StoreViewModel
import com.example.util.AppStrings
import com.example.util.UiStrings

private object Routes {
    const val HOME = "home"
    const val PRODUCTS = "products"
    const val BILLING = "billing"
    const val KHATA = "khata"
    const val CUSTOMERS = "customers"
    const val REPORTS = "reports"
    const val ADMIN_SETTINGS = "admin_settings"
}

private data class BottomTabItem(
    val route: String,
    val label: String,
    val icon: ImageVector,
    val testTag: String
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            AsisOmorTheme {
                AsisOmorApp()
            }
        }
    }
}

@Composable
fun AsisOmorApp() {
    val authViewModel: AuthViewModel = viewModel(
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val db = AppDatabase.getInstance(app)
                val prefs = PreferencesManager(app)
                AuthViewModel(StoreRepository(db), prefs)
            }
        }
    )

    val ownerCount by authViewModel.ownerCount.collectAsStateWithLifecycle()
    val activeUsers by authViewModel.activeUsers.collectAsStateWithLifecycle()
    val currentUser by authViewModel.currentUser.collectAsStateWithLifecycle()
    val language by authViewModel.language.collectAsStateWithLifecycle()
    val authError by authViewModel.authError.collectAsStateWithLifecycle()
    val isLoading by authViewModel.isLoading.collectAsStateWithLifecycle()

    val strings = remember(language) { AppStrings.get(language) }

    val user = currentUser
    if (user == null) {
        AuthScreen(
            ownerCount = ownerCount,
            activeUsers = activeUsers,
            language = language,
            strings = strings,
            authError = authError,
            isLoading = isLoading,
            onToggleLanguage = { authViewModel.toggleLanguage() },
            onClearError = { authViewModel.clearError() },
            onCreateOwner = { fullName, username, pin ->
                authViewModel.registerInitialOwner(fullName, username, pin)
            },
            onLogin = { username, pin ->
                authViewModel.login(username, pin)
            }
        )
    } else {
        AuthenticatedShell(
            currentUser = user,
            language = language,
            strings = strings,
            onToggleLanguage = { authViewModel.toggleLanguage() },
            onLogout = { authViewModel.logout() }
        )
    }
}

@Composable
private fun AuthenticatedShell(
    currentUser: UserEntity,
    language: AppLanguage,
    strings: UiStrings,
    onToggleLanguage: () -> Unit,
    onLogout: () -> Unit
) {
    val storeViewModel: StoreViewModel = viewModel(
        key = "store_${currentUser.id}",
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val db = AppDatabase.getInstance(app)
                val prefs = PreferencesManager(app)
                StoreViewModel(StoreRepository(db), prefs)
            }
        }
    )

    val snapshot by storeViewModel.snapshot.collectAsStateWithLifecycle()
    val cart by storeViewModel.cart.collectAsStateWithLifecycle()
    val isWholesale by storeViewModel.posWholesaleMode.collectAsStateWithLifecycle()
    val lastInvoice by storeViewModel.lastSaleInvoice.collectAsStateWithLifecycle()
    val toastMessage by storeViewModel.toastMessage.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(toastMessage) {
        toastMessage?.let {
            snackbarHostState.showSnackbar(it)
            storeViewModel.consumeToast()
        }
    }

    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    var productsFilterMode by remember { mutableStateOf("ALL") }
    var khataTabIndex by remember { mutableIntStateOf(0) }

    val bottomTabs = listOf(
        BottomTabItem(Routes.HOME, strings.navHome, Icons.Default.Home, "nav_home"),
        BottomTabItem(Routes.PRODUCTS, strings.navProducts, Icons.Default.Inventory2, "nav_products"),
        BottomTabItem(Routes.BILLING, strings.navBilling, Icons.Default.PointOfSale, "nav_billing"),
        BottomTabItem(Routes.KHATA, strings.navKhata, Icons.Default.AccountBalanceWallet, "nav_khata"),
        BottomTabItem(Routes.CUSTOMERS, strings.navCustomers, Icons.Default.People, "nav_customers")
    )

    val showBottomBar = currentRoute in bottomTabs.map { it.route }

    fun navigateTab(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            if (showBottomBar) {
                NavigationBar {
                    bottomTabs.forEach { tab ->
                        NavigationBarItem(
                            selected = currentRoute == tab.route,
                            onClick = { navigateTab(tab.route) },
                            icon = { Icon(tab.icon, contentDescription = tab.label) },
                            label = { Text(tab.label, maxLines = 1) },
                            modifier = Modifier.testTag(tab.testTag)
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            NavHost(
                navController = navController,
                startDestination = Routes.HOME
            ) {
                composable(Routes.HOME) {
                    DashboardScreen(
                        snapshot = snapshot,
                        currentUser = currentUser,
                        language = language,
                        strings = strings,
                        onToggleLanguage = onToggleLanguage,
                        onNavigateToBilling = { navigateTab(Routes.BILLING) },
                        onNavigateToProducts = { mode ->
                            productsFilterMode = mode
                            navigateTab(Routes.PRODUCTS)
                        },
                        onNavigateToKhata = { tabIdx ->
                            khataTabIndex = tabIdx
                            navigateTab(Routes.KHATA)
                        },
                        onNavigateToReports = { navController.navigate(Routes.REPORTS) },
                        onNavigateToAdminSettings = { navController.navigate(Routes.ADMIN_SETTINGS) },
                        onLogout = onLogout
                    )
                }

                composable(Routes.PRODUCTS) {
                    ProductsScreen(
                        snapshot = snapshot,
                        currentUser = currentUser,
                        strings = strings,
                        viewModel = storeViewModel,
                        initialFilterMode = productsFilterMode
                    )
                }

                composable(Routes.BILLING) {
                    BillingScreen(
                        snapshot = snapshot,
                        cart = cart,
                        isWholesale = isWholesale,
                        currentUser = currentUser,
                        language = language,
                        strings = strings,
                        viewModel = storeViewModel,
                        lastInvoice = lastInvoice
                    )
                }

                composable(Routes.KHATA) {
                    KhataScreen(
                        snapshot = snapshot,
                        currentUser = currentUser,
                        language = language,
                        strings = strings,
                        viewModel = storeViewModel,
                        initialTabIndex = khataTabIndex
                    )
                }

                composable(Routes.CUSTOMERS) {
                    CustomersScreen(
                        snapshot = snapshot,
                        currentUser = currentUser,
                        language = language,
                        strings = strings,
                        viewModel = storeViewModel,
                        onNavigateToReports = { navController.navigate(Routes.REPORTS) },
                        onNavigateToAdminSettings = { navController.navigate(Routes.ADMIN_SETTINGS) }
                    )
                }

                composable(Routes.REPORTS) {
                    ReportsScreen(
                        snapshot = snapshot,
                        currentUser = currentUser,
                        language = language,
                        strings = strings,
                        viewModel = storeViewModel,
                        onBack = { navController.popBackStack() }
                    )
                }

                composable(Routes.ADMIN_SETTINGS) {
                    AdminSettingsScreen(
                        snapshot = snapshot,
                        currentUser = currentUser,
                        strings = strings,
                        viewModel = storeViewModel,
                        onBack = { navController.popBackStack() }
                    )
                }
            }
        }
    }
}
