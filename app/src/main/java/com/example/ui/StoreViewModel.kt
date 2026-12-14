package com.example.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.CartItemEntity
import com.example.data.local.CategoryEntity
import com.example.data.local.DeliveryAreaEntity
import com.example.data.local.DemandRequestEntity
import com.example.data.local.OrderEntity
import com.example.data.local.OrderWithItems
import com.example.data.local.ProductEntity
import com.example.data.local.ReviewEntity
import com.example.data.local.RewardTransactionEntity
import com.example.data.local.StoreDatabase
import com.example.data.local.StorePreferences
import com.example.data.local.UserPreferencesDataStore
import com.example.data.local.WishlistItemEntity
import com.example.data.network.ConnectivityObserver
import com.example.data.network.ConnectivityStatus
import com.example.data.repository.BackendDiagnosticReport
import com.example.data.repository.SalesSummary
import com.example.data.repository.StoreRepository
import com.example.data.repository.SyncResult
import com.example.ui.i18n.AppLanguage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class StoreUiState(
    val connectivityStatus: ConnectivityStatus = ConnectivityStatus.ONLINE,
    val preferences: StorePreferences = StorePreferences(),
    val categories: List<CategoryEntity> = emptyList(),
    val products: List<ProductEntity> = emptyList(),
    val selectedCategoryId: String? = null,
    val searchQuery: String = "",
    val cartItems: List<CartItemEntity> = emptyList(),
    val wishlistItems: List<WishlistItemEntity> = emptyList(),
    val orders: List<OrderWithItems> = emptyList(),
    val demandRequests: List<DemandRequestEntity> = emptyList(),
    val rewardTransactions: List<RewardTransactionEntity> = emptyList(),
    val reviews: List<ReviewEntity> = emptyList(),
    val deliveryAreas: List<DeliveryAreaEntity> = emptyList(),
    val isAdminUnlocked: Boolean = false,
    val isSyncing: Boolean = false,
    val isPlacingOrder: Boolean = false,
    val isAuthenticating: Boolean = false,
    val authErrorMessage: String? = null,
    val refreshingOrderId: String? = null,
    val isSubmittingDemand: Boolean = false,
    val isSyncingRewards: Boolean = false,
    val syncErrorTitle: String? = null,
    val syncErrorDetail: String? = null,
    val isTestingConnection: Boolean = false,
    val diagnosticReport: BackendDiagnosticReport? = null,
    val snackbarMessage: String? = null
) {
    val currentLanguage: AppLanguage
        get() = AppLanguage.fromCode(preferences.languageCode)

    val activeDeliveryAreas: List<DeliveryAreaEntity>
        get() = deliveryAreas.filter { it.isActive }

    val approvedReviews: List<ReviewEntity>
        get() = reviews.filter { it.isApproved }

    val wishlistProductIds: Set<String>
        get() = wishlistItems.map { it.productId }.toSet()

    val cartQuantitiesByProductId: Map<String, Int>
        get() = cartItems.associate { it.productId to it.quantity }

    val filteredProducts: List<ProductEntity>
        get() = products.filter { product ->
            val matchesCategory = selectedCategoryId == null || product.categoryId == selectedCategoryId
            val query = searchQuery.trim()
            val matchesQuery = query.isEmpty() ||
                product.name.contains(query, ignoreCase = true) ||
                product.categoryName.contains(query, ignoreCase = true) ||
                product.description.contains(query, ignoreCase = true)
            matchesCategory && matchesQuery
        }

    val cartItemCount: Int
        get() = cartItems.sumOf { it.quantity }

    val cartSubtotalInr: Double
        get() = cartItems.sumOf { it.unitPriceInr * it.quantity }

    val deliveryChargeInr: Double
        get() = if (cartItems.isEmpty()) 0.0 else StoreRepository.DELIVERY_CHARGE_INR

    val minimumOrderInr: Double
        get() = preferences.minOrderAmountInr.coerceAtLeast(StoreRepository.MINIMUM_ORDER_INR)

    val minOrderShortfallInr: Double
        get() = (minimumOrderInr - cartSubtotalInr).coerceAtLeast(0.0)

    val isMinimumOrderMet: Boolean
        get() = cartSubtotalInr >= minimumOrderInr

    val minimumOrderProgress: Float
        get() = if (minimumOrderInr <= 0.0) 1f else (cartSubtotalInr / minimumOrderInr).toFloat().coerceIn(0f, 1f)

    val salesSummary: SalesSummary
        get() = StoreRepository.computeSalesSummary(orders)
}

private data class TransientUiFlags(
    val selectedCategoryId: String? = null,
    val searchQuery: String = "",
    val isAdminUnlocked: Boolean = false,
    val isSyncing: Boolean = false,
    val isPlacingOrder: Boolean = false,
    val isAuthenticating: Boolean = false,
    val authErrorMessage: String? = null,
    val refreshingOrderId: String? = null,
    val isSubmittingDemand: Boolean = false,
    val isSyncingRewards: Boolean = false,
    val syncErrorTitle: String? = null,
    val syncErrorDetail: String? = null,
    val isTestingConnection: Boolean = false,
    val diagnosticReport: BackendDiagnosticReport? = null,
    val snackbarMessage: String? = null
)

private data class CatalogAndListData(
    val preferences: StorePreferences,
    val categories: List<CategoryEntity>,
    val products: List<ProductEntity>,
    val cartItems: List<CartItemEntity>,
    val wishlistItems: List<WishlistItemEntity>
)

private data class UserActivityData(
    val orders: List<OrderWithItems>,
    val demandRequests: List<DemandRequestEntity>,
    val rewardTransactions: List<RewardTransactionEntity>,
    val reviews: List<ReviewEntity>,
    val deliveryAreas: List<DeliveryAreaEntity>
)

class StoreViewModel @JvmOverloads constructor(
    application: Application
) : AndroidViewModel(application) {

    private val database = StoreDatabase.getInstance(application)
    private val prefsStore = UserPreferencesDataStore(application)
    private val connectivityObserver = ConnectivityObserver(application)
    private val repository = StoreRepository(
        dao = database.storeDao(),
        prefsStore = prefsStore,
        connectivityObserver = connectivityObserver
    )

    private val transientFlags = MutableStateFlow(TransientUiFlags())

    private val catalogFlow = combine(
        repository.preferencesFlow,
        repository.categoriesFlow,
        repository.productsFlow,
        repository.cartItemsFlow,
        repository.wishlistItemsFlow
    ) { prefs, categories, products, cart, wishlist ->
        CatalogAndListData(prefs, categories, products, cart, wishlist)
    }

    private val activityFlow = combine(
        repository.ordersFlow,
        repository.demandRequestsFlow,
        repository.rewardTransactionsFlow,
        repository.allReviewsFlow,
        repository.allDeliveryAreasFlow
    ) { orders, demands, rewards, reviews, areas ->
        UserActivityData(orders, demands, rewards, reviews, areas)
    }

    val uiState: StateFlow<StoreUiState> = combine(
        connectivityObserver.status,
        catalogFlow,
        activityFlow,
        transientFlags
    ) { connectivity, catalog, activity, flags ->
        StoreUiState(
            connectivityStatus = connectivity,
            preferences = catalog.preferences,
            categories = catalog.categories,
            products = catalog.products,
            selectedCategoryId = flags.selectedCategoryId,
            searchQuery = flags.searchQuery,
            cartItems = catalog.cartItems,
            wishlistItems = catalog.wishlistItems,
            orders = activity.orders,
            demandRequests = activity.demandRequests,
            rewardTransactions = activity.rewardTransactions,
            reviews = activity.reviews,
            deliveryAreas = activity.deliveryAreas,
            isAdminUnlocked = flags.isAdminUnlocked,
            isSyncing = flags.isSyncing,
            isPlacingOrder = flags.isPlacingOrder,
            isAuthenticating = flags.isAuthenticating,
            authErrorMessage = flags.authErrorMessage,
            refreshingOrderId = flags.refreshingOrderId,
            isSubmittingDemand = flags.isSubmittingDemand,
            isSyncingRewards = flags.isSyncingRewards,
            syncErrorTitle = flags.syncErrorTitle,
            syncErrorDetail = flags.syncErrorDetail,
            isTestingConnection = flags.isTestingConnection,
            diagnosticReport = flags.diagnosticReport,
            snackbarMessage = flags.snackbarMessage
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = StoreUiState()
    )

    override fun onCleared() {
        super.onCleared()
        connectivityObserver.unregister()
    }

    fun selectCategory(categoryId: String?) {
        transientFlags.update { it.copy(selectedCategoryId = categoryId) }
    }

    fun updateSearchQuery(query: String) {
        transientFlags.update { it.copy(searchQuery = query) }
    }

    fun clearSnackbar() {
        transientFlags.update { it.copy(snackbarMessage = null) }
    }

    fun showMessage(message: String) {
        transientFlags.update { it.copy(snackbarMessage = message) }
    }

    fun updateLanguage(language: AppLanguage) {
        viewModelScope.launch {
            repository.updateLanguage(language.code)
        }
    }

    fun syncCatalogFromBackend() {
        if (transientFlags.value.isSyncing) return
        viewModelScope.launch {
            transientFlags.update {
                it.copy(isSyncing = true, syncErrorTitle = null, syncErrorDetail = null)
            }
            when (val result = repository.syncCatalogFromBackend()) {
                is SyncResult.Success -> {
                    transientFlags.update {
                        it.copy(
                            isSyncing = false,
                            snackbarMessage = "Synced ${result.productsCount} products across ${result.categoriesCount} categories."
                        )
                    }
                }
                is SyncResult.Failure -> {
                    transientFlags.update {
                        it.copy(
                            isSyncing = false,
                            syncErrorTitle = result.title,
                            syncErrorDetail = result.detail,
                            snackbarMessage = result.title
                        )
                    }
                }
            }
        }
    }

    fun importCatalogJson(rawJson: String, onDone: (Boolean) -> Unit = {}) {
        viewModelScope.launch {
            transientFlags.update { it.copy(isSyncing = true) }
            when (val result = repository.importCatalogFromJson(rawJson)) {
                is SyncResult.Success -> {
                    transientFlags.update {
                        it.copy(
                            isSyncing = false,
                            syncErrorTitle = null,
                            syncErrorDetail = null,
                            snackbarMessage = result.message
                        )
                    }
                    onDone(true)
                }
                is SyncResult.Failure -> {
                    transientFlags.update {
                        it.copy(
                            isSyncing = false,
                            snackbarMessage = "${result.title}: ${result.detail}"
                        )
                    }
                    onDone(false)
                }
            }
        }
    }

    fun updateBackendUrl(url: String) {
        viewModelScope.launch {
            repository.updateBackendUrl(url)
            transientFlags.update {
                it.copy(
                    diagnosticReport = null,
                    snackbarMessage = "Backend URL updated. Run Test API to verify."
                )
            }
        }
    }

    fun testBackendConnection() {
        viewModelScope.launch {
            transientFlags.update { it.copy(isTestingConnection = true) }
            val report = repository.testBackendConnection()
            transientFlags.update {
                it.copy(
                    isTestingConnection = false,
                    diagnosticReport = report,
                    snackbarMessage = report.summary
                )
            }
        }
    }

    fun processPickedImage(uri: Uri, folderName: String, onResult: (String?) -> Unit) {
        viewModelScope.launch {
            val res = repository.copyValidatedImageToInternalStorage(getApplication(), uri, folderName)
            res.fold(
                onSuccess = { savedUri -> onResult(savedUri) },
                onFailure = { err ->
                    transientFlags.update {
                        it.copy(snackbarMessage = err.localizedMessage ?: "Invalid image file")
                    }
                    onResult(null)
                }
            )
        }
    }

    // --- Cart & Wishlist ---
    fun addToCart(product: ProductEntity) {
        viewModelScope.launch {
            repository.addToCart(product)
            transientFlags.update { it.copy(snackbarMessage = "Added ${product.name} to cart") }
        }
    }

    fun updateCartQuantity(productId: String, quantity: Int) {
        viewModelScope.launch {
            repository.updateCartQuantity(productId, quantity)
        }
    }

    fun removeFromCart(productId: String) {
        viewModelScope.launch {
            repository.removeFromCart(productId)
        }
    }

    fun toggleWishlist(product: ProductEntity) {
        viewModelScope.launch {
            val added = repository.toggleWishlist(product)
            transientFlags.update {
                it.copy(
                    snackbarMessage = if (added) "${product.name} saved to wishlist"
                    else "${product.name} removed from wishlist"
                )
            }
        }
    }

    fun removeFromWishlist(productId: String) {
        viewModelScope.launch {
            repository.removeFromWishlist(productId)
        }
    }

    fun moveWishlistItemToCart(item: WishlistItemEntity) {
        viewModelScope.launch {
            repository.moveWishlistItemToCart(item)
            transientFlags.update { it.copy(snackbarMessage = "Moved ${item.productName} to cart") }
        }
    }

    // --- Customer Account ---
    fun signInOrRegister(
        name: String,
        email: String,
        phone: String,
        address: String,
        password: String,
        isRegister: Boolean,
        onComplete: (Boolean, String) -> Unit
    ) {
        if (transientFlags.value.isAuthenticating) return
        viewModelScope.launch {
            transientFlags.update { it.copy(isAuthenticating = true, authErrorMessage = null) }
            val result = repository.signInOrRegisterCustomer(
                name = name,
                email = email,
                phone = phone,
                address = address,
                password = password,
                isRegister = isRegister
            )
            result.fold(
                onSuccess = { msg ->
                    transientFlags.update {
                        it.copy(isAuthenticating = false, authErrorMessage = null, snackbarMessage = msg)
                    }
                    onComplete(true, msg)
                },
                onFailure = { err ->
                    val msg = err.localizedMessage ?: "Account error"
                    transientFlags.update {
                        it.copy(isAuthenticating = false, authErrorMessage = msg, snackbarMessage = msg)
                    }
                    onComplete(false, msg)
                }
            )
        }
    }

    fun updateDeliveryDetails(phone: String, address: String, area: String) {
        viewModelScope.launch {
            repository.updateDeliveryDetails(phone, address, area)
            transientFlags.update { it.copy(snackbarMessage = "Delivery details saved") }
        }
    }

    fun signOut() {
        viewModelScope.launch {
            repository.signOutCustomer()
            transientFlags.update { it.copy(authErrorMessage = null, snackbarMessage = "Signed out") }
        }
    }

    fun clearCustomerProfileData() {
        viewModelScope.launch {
            repository.clearCustomerProfileData()
            transientFlags.update {
                it.copy(
                    authErrorMessage = null,
                    snackbarMessage = "Saved customer profile data deleted from device"
                )
            }
        }
    }

    // --- Orders & Tracking ---
    fun placeOrder(
        customerName: String,
        customerPhone: String,
        deliveryArea: String,
        deliveryAddress: String,
        housePhotoUri: String,
        notes: String,
        redeemPoints: Int,
        onOrderPlaced: (OrderEntity) -> Unit
    ) {
        if (transientFlags.value.isPlacingOrder) return
        viewModelScope.launch {
            transientFlags.update { it.copy(isPlacingOrder = true) }
            val result = repository.placeOrder(
                customerName = customerName,
                customerPhone = customerPhone,
                deliveryArea = deliveryArea,
                deliveryAddress = deliveryAddress,
                housePhotoUri = housePhotoUri,
                notes = notes,
                redeemRewardsPoints = redeemPoints
            )
            result.fold(
                onSuccess = { order ->
                    transientFlags.update {
                        it.copy(
                            isPlacingOrder = false,
                            snackbarMessage = "COD Order ${order.orderId} placed"
                        )
                    }
                    onOrderPlaced(order)
                },
                onFailure = { err ->
                    transientFlags.update {
                        it.copy(
                            isPlacingOrder = false,
                            snackbarMessage = err.localizedMessage ?: "Unable to place order"
                        )
                    }
                }
            )
        }
    }

    fun cancelOrder(orderId: String, reason: String) {
        viewModelScope.launch {
            val res = repository.cancelOrder(orderId, reason)
            val msg = res.fold(
                onSuccess = { "Order $orderId cancelled" },
                onFailure = { it.localizedMessage ?: "Cannot cancel order" }
            )
            transientFlags.update { it.copy(snackbarMessage = msg) }
        }
    }

    fun refreshOrderStatus(orderId: String) {
        if (transientFlags.value.refreshingOrderId != null) return
        viewModelScope.launch {
            transientFlags.update { it.copy(refreshingOrderId = orderId) }
            val result = repository.refreshOrderStatus(orderId)
            val msg = result.getOrElse { it.localizedMessage ?: "Failed to refresh tracking" }
            transientFlags.update { it.copy(refreshingOrderId = null, snackbarMessage = msg) }
        }
    }

    // --- Demand & Reviews & Rewards ---
    fun submitDemand(
        itemName: String,
        categoryName: String,
        preferredPriceInr: Double?,
        quantityNote: String,
        details: String,
        onDone: (Boolean) -> Unit
    ) {
        if (transientFlags.value.isSubmittingDemand) return
        viewModelScope.launch {
            transientFlags.update { it.copy(isSubmittingDemand = true) }
            val result = repository.submitCustomerDemand(
                itemName = itemName,
                categoryName = categoryName,
                preferredPriceInr = preferredPriceInr,
                quantityNote = quantityNote,
                details = details
            )
            result.fold(
                onSuccess = { req ->
                    transientFlags.update {
                        it.copy(
                            isSubmittingDemand = false,
                            snackbarMessage = if (req.syncedWithBackend) {
                                "Demand ${req.requestId} sent to store backend"
                            } else {
                                "Demand ${req.requestId} saved on device"
                            }
                        )
                    }
                    onDone(true)
                },
                onFailure = { err ->
                    transientFlags.update {
                        it.copy(
                            isSubmittingDemand = false,
                            snackbarMessage = err.localizedMessage ?: "Failed to submit demand"
                        )
                    }
                    onDone(false)
                }
            )
        }
    }

    fun submitReview(
        productId: String,
        productName: String,
        customerName: String,
        rating: Int,
        comment: String,
        onDone: (Boolean) -> Unit
    ) {
        viewModelScope.launch {
            val res = repository.submitReview(productId, productName, customerName, rating, comment)
            res.fold(
                onSuccess = {
                    transientFlags.update { it.copy(snackbarMessage = "Thank you for your review!") }
                    onDone(true)
                },
                onFailure = { err ->
                    transientFlags.update {
                        it.copy(snackbarMessage = err.localizedMessage ?: "Review error")
                    }
                    onDone(false)
                }
            )
        }
    }

    fun syncRewards() {
        if (transientFlags.value.isSyncingRewards) return
        viewModelScope.launch {
            transientFlags.update { it.copy(isSyncingRewards = true) }
            val result = repository.syncRewardsFromBackend()
            val msg = result.fold(
                onSuccess = { pts -> "Synced $pts reward points from backend" },
                onFailure = { err -> err.localizedMessage ?: "Could not sync rewards" }
            )
            transientFlags.update { it.copy(isSyncingRewards = false, snackbarMessage = msg) }
        }
    }

    // --- Owner-Only Admin Authentication & Operations ---
    fun setupAdminPin(pin: String, onComplete: (Boolean) -> Unit) {
        viewModelScope.launch {
            val res = repository.setAdminPin(pin)
            res.fold(
                onSuccess = {
                    transientFlags.update {
                        it.copy(isAdminUnlocked = true, snackbarMessage = "Owner Admin PIN configured & unlocked")
                    }
                    onComplete(true)
                },
                onFailure = { err ->
                    transientFlags.update {
                        it.copy(snackbarMessage = err.localizedMessage ?: "Invalid PIN")
                    }
                    onComplete(false)
                }
            )
        }
    }

    fun unlockAdminWithPin(pin: String, onComplete: (Boolean) -> Unit) {
        viewModelScope.launch {
            val valid = repository.verifyAdminPin(pin)
            transientFlags.update {
                it.copy(
                    isAdminUnlocked = valid,
                    snackbarMessage = if (valid) "Owner Dashboard unlocked" else "Incorrect Admin PIN"
                )
            }
            onComplete(valid)
        }
    }

    fun lockAdmin() {
        transientFlags.update { it.copy(isAdminUnlocked = false, snackbarMessage = "Admin session locked") }
    }

    fun saveAdminCategory(existingId: String?, name: String, onDone: (Boolean) -> Unit = {}) {
        if (!transientFlags.value.isAdminUnlocked) return
        viewModelScope.launch {
            val res = repository.saveAdminCategory(existingId, name)
            res.fold(
                onSuccess = {
                    transientFlags.update { it.copy(snackbarMessage = "Category saved") }
                    onDone(true)
                },
                onFailure = { err ->
                    transientFlags.update { it.copy(snackbarMessage = err.localizedMessage ?: "Category error") }
                    onDone(false)
                }
            )
        }
    }

    fun deleteAdminCategory(categoryId: String) {
        if (!transientFlags.value.isAdminUnlocked) return
        viewModelScope.launch {
            repository.deleteAdminCategory(categoryId)
            transientFlags.update { it.copy(snackbarMessage = "Category deleted") }
        }
    }

    fun saveAdminProduct(
        existingId: String?,
        name: String,
        description: String,
        categoryId: String,
        categoryName: String,
        priceInr: Double,
        mrpInr: Double?,
        unit: String,
        imageUrl: String?,
        inStock: Boolean,
        onDone: (Boolean) -> Unit = {}
    ) {
        if (!transientFlags.value.isAdminUnlocked) return
        viewModelScope.launch {
            val res = repository.saveAdminProduct(
                existingId, name, description, categoryId, categoryName,
                priceInr, mrpInr, unit, imageUrl, inStock
            )
            res.fold(
                onSuccess = {
                    transientFlags.update { it.copy(snackbarMessage = "Product saved to store catalog") }
                    onDone(true)
                },
                onFailure = { err ->
                    transientFlags.update { it.copy(snackbarMessage = err.localizedMessage ?: "Product error") }
                    onDone(false)
                }
            )
        }
    }

    fun toggleProductStock(productId: String, inStock: Boolean) {
        if (!transientFlags.value.isAdminUnlocked) return
        viewModelScope.launch {
            repository.toggleProductStock(productId, inStock)
        }
    }

    fun deleteAdminProduct(productId: String) {
        if (!transientFlags.value.isAdminUnlocked) return
        viewModelScope.launch {
            repository.deleteAdminProduct(productId)
            transientFlags.update { it.copy(snackbarMessage = "Product deleted") }
        }
    }

    fun adminUpdateOrderStatus(orderId: String, newStatus: String) {
        if (!transientFlags.value.isAdminUnlocked) return
        viewModelScope.launch {
            val res = repository.adminUpdateOrderStatus(orderId, newStatus)
            res.fold(
                onSuccess = {
                    transientFlags.update { it.copy(snackbarMessage = "Order $orderId updated to $newStatus") }
                },
                onFailure = { err ->
                    transientFlags.update { it.copy(snackbarMessage = err.localizedMessage ?: "Update failed") }
                }
            )
        }
    }

    fun addOrUpdateDeliveryArea(areaId: String?, name: String) {
        if (!transientFlags.value.isAdminUnlocked) return
        viewModelScope.launch {
            val res = repository.addOrUpdateDeliveryArea(areaId, name)
            res.fold(
                onSuccess = {
                    transientFlags.update { it.copy(snackbarMessage = "Delivery area saved") }
                },
                onFailure = { err ->
                    transientFlags.update { it.copy(snackbarMessage = err.localizedMessage ?: "Area error") }
                }
            )
        }
    }

    fun setDeliveryAreaActive(areaId: String, active: Boolean) {
        if (!transientFlags.value.isAdminUnlocked) return
        viewModelScope.launch {
            repository.setDeliveryAreaActive(areaId, active)
        }
    }

    fun deleteDeliveryArea(areaId: String) {
        if (!transientFlags.value.isAdminUnlocked) return
        viewModelScope.launch {
            repository.deleteDeliveryArea(areaId)
            transientFlags.update { it.copy(snackbarMessage = "Delivery area removed") }
        }
    }

    fun setReviewApproved(reviewId: String, approved: Boolean) {
        if (!transientFlags.value.isAdminUnlocked) return
        viewModelScope.launch {
            repository.setReviewApproved(reviewId, approved)
        }
    }

    fun deleteReview(reviewId: String) {
        if (!transientFlags.value.isAdminUnlocked) return
        viewModelScope.launch {
            repository.deleteReview(reviewId)
        }
    }

    fun updateStoreWhatsappNumber(phone: String) {
        if (!transientFlags.value.isAdminUnlocked) return
        viewModelScope.launch {
            repository.updateStoreWhatsappNumber(phone)
            transientFlags.update { it.copy(snackbarMessage = "Store WhatsApp number updated") }
        }
    }

    fun setOrderNotificationsEnabled(enabled: Boolean) {
        if (!transientFlags.value.isAdminUnlocked) return
        viewModelScope.launch {
            repository.setOrderNotificationsEnabled(enabled)
            transientFlags.update {
                it.copy(snackbarMessage = if (enabled) "Order notifications enabled" else "Order notifications paused")
            }
        }
    }
}
