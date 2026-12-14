package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Menu
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.ShoppingCart
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.data.network.ConnectivityStatus
import com.example.ui.StoreViewModel
import com.example.ui.components.BrandTopHeader
import com.example.ui.components.OfflineConnectivityBanner
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.i18n.stringsFor
import com.example.ui.screens.CartScreen
import com.example.ui.screens.MoreHubScreen
import com.example.ui.screens.OrdersScreen
import com.example.ui.screens.ShopScreen
import com.example.ui.screens.WishlistScreen
import com.example.ui.theme.AzmatBandiStoreTheme

object Routes {
    const val SHOP = "shop"
    const val WISHLIST = "wishlist"
    const val CART = "cart"
    const val ORDERS = "orders"
    const val MORE = "more"
}

private data class NavDestinationItem(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            AzmatBandiStoreTheme {
                AzmatStoreApp()
            }
        }
    }
}

@Composable
fun AzmatStoreApp(
    viewModel: StoreViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }
    var moreInitialTab by rememberSaveable { mutableIntStateOf(0) }

    val activeLanguage = uiState.currentLanguage
    val activeStrings = remember(activeLanguage) { stringsFor(activeLanguage) }
    val layoutDirection = if (activeLanguage.isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route ?: Routes.SHOP

    LaunchedEffect(uiState.snackbarMessage) {
        val message = uiState.snackbarMessage
        if (!message.isNullOrBlank()) {
            snackbarHostState.showSnackbar(message)
            viewModel.clearSnackbar()
        }
    }

    val destinations = listOf(
        NavDestinationItem(Routes.SHOP, activeStrings.navShop, Icons.Rounded.Storefront, Icons.Outlined.Storefront),
        NavDestinationItem(Routes.WISHLIST, activeStrings.navWishlist, Icons.Rounded.Favorite, Icons.Outlined.FavoriteBorder),
        NavDestinationItem(Routes.CART, activeStrings.navCart, Icons.Rounded.ShoppingCart, Icons.Outlined.ShoppingCart),
        NavDestinationItem(Routes.ORDERS, activeStrings.navOrders, Icons.Rounded.ReceiptLong, Icons.Outlined.ReceiptLong),
        NavDestinationItem(Routes.MORE, activeStrings.navMore, Icons.Rounded.Menu, Icons.Outlined.Menu)
    )

    fun navigateTo(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    CompositionLocalProvider(
        LocalAppStrings provides activeStrings,
        LocalLayoutDirection provides layoutDirection
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useNavigationRail = maxWidth >= 600.dp

            Scaffold(
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                topBar = {
                    Column {
                        BrandTopHeader(
                            logoUrl = uiState.preferences.storeLogoUrl,
                            connectivityStatus = uiState.connectivityStatus,
                            isSyncing = uiState.isSyncing,
                            currentLanguage = activeLanguage,
                            onLanguageSelected = viewModel::updateLanguage,
                            onSyncClick = { viewModel.syncCatalogFromBackend() }
                        )
                        OfflineConnectivityBanner(
                            isOffline = uiState.connectivityStatus == ConnectivityStatus.OFFLINE
                        )
                    }
                },
                bottomBar = {
                    if (!useNavigationRail) {
                        NavigationBar {
                            destinations.forEach { dest ->
                                val selected = currentRoute == dest.route
                                val badgeCount = when (dest.route) {
                                    Routes.CART -> uiState.cartItemCount
                                    Routes.WISHLIST -> uiState.wishlistItems.size
                                    else -> 0
                                }
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { navigateTo(dest.route) },
                                    icon = {
                                        BadgedBox(
                                            badge = {
                                                if (badgeCount > 0) {
                                                    Badge { Text("$badgeCount") }
                                                }
                                            }
                                        ) {
                                            Icon(
                                                imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                                contentDescription = dest.label
                                            )
                                        }
                                    },
                                    label = { Text(dest.label, maxLines = 1) },
                                    modifier = Modifier.testTag("nav_${dest.route}")
                                )
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    if (useNavigationRail) {
                        NavigationRail(modifier = Modifier.fillMaxHeight()) {
                            destinations.forEach { dest ->
                                val selected = currentRoute == dest.route
                                val badgeCount = when (dest.route) {
                                    Routes.CART -> uiState.cartItemCount
                                    Routes.WISHLIST -> uiState.wishlistItems.size
                                    else -> 0
                                }
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { navigateTo(dest.route) },
                                    icon = {
                                        BadgedBox(
                                            badge = {
                                                if (badgeCount > 0) {
                                                    Badge { Text("$badgeCount") }
                                                }
                                            }
                                        ) {
                                            Icon(
                                                imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                                contentDescription = dest.label
                                            )
                                        }
                                    },
                                    label = { Text(dest.label, maxLines = 1) },
                                    modifier = Modifier.testTag("rail_${dest.route}")
                                )
                            }
                        }
                    }

                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.TopCenter
                    ) {
                        NavHost(
                            navController = navController,
                            startDestination = Routes.SHOP,
                            modifier = Modifier
                                .fillMaxSize()
                                .widthIn(max = 860.dp)
                        ) {
                            composable(Routes.SHOP) {
                                ShopScreen(
                                    uiState = uiState,
                                    onSearchChange = viewModel::updateSearchQuery,
                                    onCategorySelected = viewModel::selectCategory,
                                    onSyncCatalog = viewModel::syncCatalogFromBackend,
                                    onTestConnection = viewModel::testBackendConnection,
                                    onImportJson = viewModel::importCatalogJson,
                                    onAddToCart = viewModel::addToCart,
                                    onUpdateCartQuantity = viewModel::updateCartQuantity,
                                    onToggleWishlist = viewModel::toggleWishlist,
                                    onSubmitReview = viewModel::submitReview,
                                    onOpenBackendSettings = {
                                        moreInitialTab = 4
                                        navigateTo(Routes.MORE)
                                    }
                                )
                            }

                            composable(Routes.WISHLIST) {
                                WishlistScreen(
                                    uiState = uiState,
                                    onMoveToCart = viewModel::moveWishlistItemToCart,
                                    onRemoveFromWishlist = viewModel::removeFromWishlist,
                                    onBrowseShop = { navigateTo(Routes.SHOP) }
                                )
                            }

                            composable(Routes.CART) {
                                CartScreen(
                                    uiState = uiState,
                                    onUpdateQuantity = viewModel::updateCartQuantity,
                                    onRemoveItem = viewModel::removeFromCart,
                                    onProcessPickedImage = viewModel::processPickedImage,
                                    onShowMessage = viewModel::showMessage,
                                    onPlaceOrder = viewModel::placeOrder,
                                    onBrowseShop = { navigateTo(Routes.SHOP) },
                                    onOrderPlacedNavigate = { _ -> navigateTo(Routes.ORDERS) }
                                )
                            }

                            composable(Routes.ORDERS) {
                                OrdersScreen(
                                    uiState = uiState,
                                    onRefreshOrderStatus = viewModel::refreshOrderStatus,
                                    onCancelOrder = viewModel::cancelOrder,
                                    onShowMessage = viewModel::showMessage,
                                    onBrowseShop = { navigateTo(Routes.SHOP) }
                                )
                            }

                            composable(Routes.MORE) {
                                MoreHubScreen(
                                    uiState = uiState,
                                    initialTab = moreInitialTab,
                                    onLanguageSelected = viewModel::updateLanguage,
                                    onSignInOrRegister = viewModel::signInOrRegister,
                                    onUpdateDeliveryDetails = viewModel::updateDeliveryDetails,
                                    onSignOut = viewModel::signOut,
                                    onClearCustomerProfileData = viewModel::clearCustomerProfileData,
                                    onSubmitDemand = viewModel::submitDemand,
                                    onSyncRewards = viewModel::syncRewards,
                                    onUpdateBackendUrl = viewModel::updateBackendUrl,
                                    onTestConnection = viewModel::testBackendConnection,
                                    onSyncCatalog = viewModel::syncCatalogFromBackend,
                                    onSetupAdminPin = viewModel::setupAdminPin,
                                    onUnlockAdminWithPin = viewModel::unlockAdminWithPin,
                                    onLockAdmin = viewModel::lockAdmin,
                                    onSaveCategory = viewModel::saveAdminCategory,
                                    onDeleteCategory = viewModel::deleteAdminCategory,
                                    onSaveProduct = viewModel::saveAdminProduct,
                                    onToggleProductStock = viewModel::toggleProductStock,
                                    onDeleteProduct = viewModel::deleteAdminProduct,
                                    onUpdateOrderStatus = viewModel::adminUpdateOrderStatus,
                                    onAddDeliveryArea = viewModel::addOrUpdateDeliveryArea,
                                    onToggleDeliveryArea = viewModel::setDeliveryAreaActive,
                                    onDeleteDeliveryArea = viewModel::deleteDeliveryArea,
                                    onSetReviewApproved = viewModel::setReviewApproved,
                                    onDeleteReview = viewModel::deleteReview,
                                    onUpdateStoreWhatsapp = viewModel::updateStoreWhatsappNumber,
                                    onSetOrderNotifications = viewModel::setOrderNotificationsEnabled,
                                    onProcessPickedImage = viewModel::processPickedImage
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
