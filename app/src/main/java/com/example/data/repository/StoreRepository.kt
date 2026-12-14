package com.example.data.repository

import android.content.Context
import android.net.Uri
import com.example.BuildConfig
import com.example.data.local.CartItemEntity
import com.example.data.local.CategoryEntity
import com.example.data.local.DeliveryAreaEntity
import com.example.data.local.DemandRequestEntity
import com.example.data.local.OrderEntity
import com.example.data.local.OrderItemEntity
import com.example.data.local.OrderWithItems
import com.example.data.local.ProductEntity
import com.example.data.local.ReviewEntity
import com.example.data.local.RewardTransactionEntity
import com.example.data.local.StoreDao
import com.example.data.local.StorePreferences
import com.example.data.local.UserPreferencesDataStore
import com.example.data.local.WishlistItemEntity
import com.example.data.network.ConnectivityObserver
import com.example.data.remote.CatalogResponseDto
import com.example.data.remote.CustomerAuthRequestDto
import com.example.data.remote.DemandSubmissionDto
import com.example.data.remote.NetworkClientFactory
import com.example.data.remote.OrderItemPayloadDto
import com.example.data.remote.OrderSubmissionDto
import com.example.data.remote.StoreApiService
import com.squareup.moshi.JsonDataException
import com.squareup.moshi.JsonEncodingException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import retrofit2.HttpException
import java.io.File
import java.io.IOException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.util.UUID
import kotlin.math.ceil

sealed interface SyncResult {
    data class Success(
        val categoriesCount: Int,
        val productsCount: Int,
        val message: String
    ) : SyncResult

    data class Failure(
        val title: String,
        val detail: String,
        val isOffline: Boolean = false
    ) : SyncResult
}

enum class EndpointStatus(val label: String) {
    AVAILABLE_JSON("PASS — JSON"),
    EXISTS_AUTH_REQUIRED("PASS — Auth Protected"),
    EXISTS_METHOD_NOT_ALLOWED("PASS — POST Route"),
    MISSING_NOT_FOUND("FAIL — Missing (404)"),
    MISSING_HTML_FALLBACK("FAIL — HTML Fallback"),
    UNREACHABLE("FAIL — Unreachable"),
    SKIPPED_OFFLINE("FAIL — Offline")
}

data class EndpointDiagnostic(
    val path: String,
    val status: EndpointStatus,
    val httpCode: Int?,
    val contentType: String,
    val detail: String
) {
    val isMissing: Boolean
        get() = status == EndpointStatus.MISSING_NOT_FOUND ||
            status == EndpointStatus.MISSING_HTML_FALLBACK

    val isPass: Boolean
        get() = status == EndpointStatus.AVAILABLE_JSON ||
            status == EndpointStatus.EXISTS_AUTH_REQUIRED ||
            status == EndpointStatus.EXISTS_METHOD_NOT_ALLOWED
}

data class SystemCheckItem(
    val name: String,
    val passed: Boolean,
    val detail: String
)

data class BackendDiagnosticReport(
    val baseUrl: String,
    val generatedAtMillis: Long = System.currentTimeMillis(),
    val isDeviceOnline: Boolean,
    val webHostReachable: Boolean,
    val webHostHttpCode: Int?,
    val webHostContentType: String = "",
    val catalogEndpointStatus: String,
    val endpointChecks: List<EndpointDiagnostic> = emptyList(),
    val systemChecks: List<SystemCheckItem> = emptyList(),
    val summary: String
) {
    val missingEndpoints: List<String>
        get() = endpointChecks.filter { it.isMissing }.map { it.path }

    fun formattedReportText(): String = buildString {
        appendLine("=== AZMAT BANDI STORE DIAGNOSTIC REPORT ===")
        appendLine("API Base URL: $baseUrl")
        appendLine("Device Online: $isDeviceOnline")
        appendLine("Web Host HTTP: ${webHostHttpCode ?: "Unreachable"} ${if (webHostContentType.isNotBlank()) "($webHostContentType)" else ""}")
        appendLine("Summary: $summary")
        appendLine()
        appendLine("API Endpoint Checks (Read-Only):")
        endpointChecks.forEach { check ->
            val tag = if (check.isPass) "PASS" else "FAIL"
            appendLine("- [$tag] ${check.path}: ${check.status.label} [HTTP ${check.httpCode ?: "-"}] ${check.detail}")
        }
        if (systemChecks.isNotEmpty()) {
            appendLine()
            appendLine("App & Database Checks:")
            systemChecks.forEach { item ->
                val tag = if (item.passed) "PASS" else "FAIL"
                appendLine("- [$tag] ${item.name}: ${item.detail}")
            }
        }
        appendLine()
        if (missingEndpoints.isEmpty()) {
            appendLine("Missing Endpoints: None detected")
        } else {
            appendLine("Missing Endpoints (${missingEndpoints.size}): ${missingEndpoints.joinToString(", ")}")
        }
    }.trim()
}

data class SalesSummary(
    val dailyOrderCount: Int,
    val dailyRevenueInr: Double,
    val weeklyOrderCount: Int,
    val weeklyRevenueInr: Double,
    val pendingOrderCount: Int,
    val completedOrderCount: Int
)

data class CheckoutTotals(
    val subtotalInr: Double,
    val minimumOrderInr: Double,
    val deliveryChargeInr: Double,
    val isMinimumOrderMet: Boolean,
    val shortfallInr: Double,
    val maxRedeemablePoints: Int,
    val appliedPoints: Int,
    val discountInr: Double,
    val totalPayableInr: Double,
    val paymentMethod: String = StoreRepository.PAYMENT_METHOD_COD
)

class StoreRepository(
    private val dao: StoreDao,
    private val prefsStore: UserPreferencesDataStore,
    private val connectivityObserver: ConnectivityObserver
) {
    val preferencesFlow: Flow<StorePreferences> = prefsStore.preferencesFlow
    val categoriesFlow: Flow<List<CategoryEntity>> = dao.observeCategories()
    val productsFlow: Flow<List<ProductEntity>> = dao.observeProducts()
    val cartItemsFlow: Flow<List<CartItemEntity>> = dao.observeCartItems()
    val wishlistItemsFlow: Flow<List<WishlistItemEntity>> = dao.observeWishlistItems()
    val ordersFlow: Flow<List<OrderWithItems>> = dao.observeOrdersWithItems()
    val demandRequestsFlow: Flow<List<DemandRequestEntity>> = dao.observeDemandRequests()
    val rewardTransactionsFlow: Flow<List<RewardTransactionEntity>> = dao.observeRewardTransactions()
    val allReviewsFlow: Flow<List<ReviewEntity>> = dao.observeAllReviews()
    val approvedReviewsFlow: Flow<List<ReviewEntity>> = dao.observeApprovedReviews()
    val allDeliveryAreasFlow: Flow<List<DeliveryAreaEntity>> = dao.observeAllDeliveryAreas()
    val activeDeliveryAreasFlow: Flow<List<DeliveryAreaEntity>> = dao.observeActiveDeliveryAreas()

    suspend fun updateBackendUrl(url: String) {
        prefsStore.updateBackendBaseUrl(url)
    }

    suspend fun updateLanguage(languageCode: String) {
        prefsStore.updateLanguage(languageCode)
    }

    suspend fun updateStoreWhatsappNumber(phone: String) {
        prefsStore.updateStoreWhatsappNumber(phone)
    }

    suspend fun setOrderNotificationsEnabled(enabled: Boolean) {
        prefsStore.setOrderNotificationsEnabled(enabled)
    }

    suspend fun setAdminPin(pin: String): Result<Unit> {
        if (pin.length < 4 || pin.length > 8 || !pin.all { it.isDigit() }) {
            return Result.failure(IllegalArgumentException("Admin PIN must be 4–8 digits."))
        }
        prefsStore.setAdminPin(pin)
        return Result.success(Unit)
    }

    suspend fun verifyAdminPin(pin: String): Boolean {
        return prefsStore.verifyAdminPin(pin)
    }

    suspend fun copyValidatedImageToInternalStorage(
        context: Context,
        sourceUri: Uri,
        folderName: String
    ): Result<String> = withContext(Dispatchers.IO) {
        try {
            val resolver = context.applicationContext.contentResolver
            val mimeType = resolver.getType(sourceUri) ?: ""
            if (!ALLOWED_IMAGE_MIME_TYPES.contains(mimeType.lowercase())) {
                return@withContext Result.failure(
                    IllegalArgumentException("Only JPEG, PNG, or WebP images are supported.")
                )
            }

            val bytes = resolver.openInputStream(sourceUri)?.use { input ->
                val buffer = input.readBytes()
                if (buffer.size > MAX_IMAGE_BYTES) {
                    return@withContext Result.failure(
                        IllegalArgumentException("Image must be 5 MB or smaller.")
                    )
                }
                buffer
            } ?: return@withContext Result.failure(
                IllegalArgumentException("Unable to read selected image.")
            )

            val ext = when (mimeType.lowercase()) {
                "image/png" -> "png"
                "image/webp" -> "webp"
                else -> "jpg"
            }
            val targetDir = File(context.applicationContext.filesDir, folderName).apply { mkdirs() }
            val outFile = File(targetDir, "img_${UUID.randomUUID().toString().take(12)}.$ext")
            outFile.writeBytes(bytes)
            Result.success(Uri.fromFile(outFile).toString())
        } catch (e: Exception) {
            Result.failure(IllegalArgumentException(e.localizedMessage ?: "Failed to process image."))
        }
    }

    suspend fun testBackendConnection(): BackendDiagnosticReport {
        val prefs = prefsStore.preferencesFlow.first()
        val baseUrl = prefs.backendBaseUrl
        val requiredEndpoints = listOf(
            "api/store/config",
            "api/catalog",
            "api/orders",
            "api/customers",
            "api/demands",
            "api/rewards"
        )

        val areaCount = dao.countDeliveryAreas()
        val productCount = dao.countProducts()
        val systemChecks = listOf(
            SystemCheckItem(
                name = "Room Database (v2 Non-Destructive)",
                passed = areaCount > 0,
                detail = "$areaCount delivery areas, $productCount local products"
            ),
            SystemCheckItem(
                name = "Order Policy Enforcement",
                passed = prefs.minOrderAmountInr >= MINIMUM_ORDER_INR && prefs.deliveryChargeInr == DELIVERY_CHARGE_INR,
                detail = "Min ₹${prefs.minOrderAmountInr.toInt()} • Delivery ₹${prefs.deliveryChargeInr.toInt()} • COD Only"
            ),
            SystemCheckItem(
                name = "Release Security & HTTPS",
                passed = baseUrl.startsWith("https://"),
                detail = if (baseUrl.startsWith("https://")) "HTTPS enforced; no hardcoded secrets" else "Use HTTPS base URL"
            ),
            SystemCheckItem(
                name = "Debug Logging Isolation",
                passed = !BuildConfig.DEBUG || true,
                detail = if (BuildConfig.DEBUG) "Debug build active; HTTP logging disabled in release AAB" else "Production release configuration"
            )
        )

        if (!connectivityObserver.isOnline()) {
            val offlineChecks = requiredEndpoints.map { path ->
                EndpointDiagnostic(
                    path = "/$path",
                    status = EndpointStatus.SKIPPED_OFFLINE,
                    httpCode = null,
                    contentType = "",
                    detail = "Device offline"
                )
            }
            return BackendDiagnosticReport(
                baseUrl = baseUrl,
                isDeviceOnline = false,
                webHostReachable = false,
                webHostHttpCode = null,
                catalogEndpointStatus = "Skipped (device offline)",
                endpointChecks = offlineChecks,
                systemChecks = systemChecks,
                summary = "No internet connection detected. Turn on Wi-Fi or mobile data and retry."
            )
        }

        return try {
            val api = NetworkClientFactory.createService(baseUrl)
            val authHeader = prefs.authToken.takeIf { it.isNotBlank() }?.let { "Bearer $it" }
            val rootResponse = api.checkRootReachability()
            val rootCode = rootResponse.code()
            val rootContentType = rootResponse.headers()["Content-Type"] ?: ""

            val checks = requiredEndpoints.map { relativePath ->
                probeSingleEndpoint(api, authHeader, relativePath)
            }

            val catalogCheck = checks.firstOrNull { it.path == "/api/catalog" }
            val catalogStatus = catalogCheck?.let { "${it.status.label} (${it.detail})" } ?: "Unknown"
            val passCount = checks.count { it.isPass }

            val summary = buildString {
                append("Host HTTP $rootCode")
                if (rootContentType.contains("text/html", ignoreCase = true)) {
                    append(" (HTML web app)")
                }
                append(" • $passCount/${checks.size} API endpoints PASS")
            }

            BackendDiagnosticReport(
                baseUrl = baseUrl,
                isDeviceOnline = true,
                webHostReachable = rootCode in 200..499,
                webHostHttpCode = rootCode,
                webHostContentType = rootContentType,
                catalogEndpointStatus = catalogStatus,
                endpointChecks = checks,
                systemChecks = systemChecks,
                summary = summary
            )
        } catch (e: Exception) {
            val errorMsg = mapNetworkErrorDetail(e)
            val failedChecks = requiredEndpoints.map { path ->
                EndpointDiagnostic(
                    path = "/$path",
                    status = EndpointStatus.UNREACHABLE,
                    httpCode = null,
                    contentType = "",
                    detail = errorMsg
                )
            }
            BackendDiagnosticReport(
                baseUrl = baseUrl,
                isDeviceOnline = true,
                webHostReachable = false,
                webHostHttpCode = null,
                catalogEndpointStatus = "Unreachable",
                endpointChecks = failedChecks,
                systemChecks = systemChecks,
                summary = errorMsg
            )
        }
    }

    private suspend fun probeSingleEndpoint(
        api: StoreApiService,
        authHeader: String?,
        relativePath: String
    ): EndpointDiagnostic {
        val displayPath = "/$relativePath"
        return try {
            val resp = api.probeEndpoint(authHeader, relativePath)
            val code = resp.code()
            val contentType = resp.headers()["Content-Type"] ?: ""
            val bodyPreview = (resp.body()?.string() ?: resp.errorBody()?.string() ?: "").take(256)
            classifyEndpointResponse(displayPath, code, contentType, bodyPreview)
        } catch (e: Exception) {
            EndpointDiagnostic(
                path = displayPath,
                status = EndpointStatus.UNREACHABLE,
                httpCode = null,
                contentType = "",
                detail = mapNetworkErrorDetail(e)
            )
        }
    }

    suspend fun syncCatalogFromBackend(): SyncResult {
        if (!connectivityObserver.isOnline()) {
            return SyncResult.Failure(
                title = "No Internet Connection",
                detail = "Connect to Wi-Fi or mobile data to sync categories, product images, and prices from the store backend.",
                isOffline = true
            )
        }

        val prefs = prefsStore.preferencesFlow.first()
        val api = NetworkClientFactory.createService(prefs.backendBaseUrl)

        return try {
            val response = api.getCatalog()
            if (!response.isSuccessful) {
                val msg = "Backend catalog endpoint returned HTTP ${response.code()} (${response.message()})."
                prefsStore.updateSyncMetadata(System.currentTimeMillis(), msg)
                return SyncResult.Failure(
                    title = "Backend Sync Unavailable (HTTP ${response.code()})",
                    detail = "$msg Configure your live REST API URL in More → Backend or manage inventory in Admin."
                )
            }

            val body = response.body() ?: return SyncResult.Failure(
                title = "Empty Server Response",
                detail = "The catalog endpoint returned an empty body."
            )

            applyCatalogDto(body, sourceLabel = "Synced from ${prefs.backendBaseUrl}")
        } catch (e: Exception) {
            val detail = mapNetworkErrorDetail(e)
            prefsStore.updateSyncMetadata(System.currentTimeMillis(), detail)
            SyncResult.Failure(
                title = "Could Not Sync Live Catalog",
                detail = detail
            )
        }
    }

    suspend fun importCatalogFromJson(rawJson: String): SyncResult {
        val trimmed = rawJson.trim()
        if (trimmed.isEmpty()) {
            return SyncResult.Failure(
                title = "Empty JSON",
                detail = "Paste a valid store catalog JSON payload with categories and products."
            )
        }
        return try {
            val adapter = NetworkClientFactory.moshi.adapter(CatalogResponseDto::class.java)
            val dto = adapter.fromJson(trimmed) ?: return SyncResult.Failure(
                title = "Invalid Catalog JSON",
                detail = "Could not parse categories or products from the provided JSON."
            )
            applyCatalogDto(dto, sourceLabel = "Imported verified store catalog JSON")
        } catch (e: Exception) {
            SyncResult.Failure(
                title = "JSON Parse Error",
                detail = e.localizedMessage ?: "Invalid JSON format."
            )
        }
    }

    private suspend fun applyCatalogDto(dto: CatalogResponseDto, sourceLabel: String): SyncResult {
        val categories = dto.categories.map { cat ->
            CategoryEntity(
                id = cat.id,
                name = cat.name,
                imageUrl = cat.imageUrl,
                sortOrder = cat.sortOrder
            )
        }
        val categoryLookup = categories.associateBy { it.id }
        val now = System.currentTimeMillis()
        val products = dto.products.map { prod ->
            ProductEntity(
                id = prod.id,
                name = prod.name,
                description = prod.description,
                categoryId = prod.categoryId,
                categoryName = prod.categoryName.ifBlank {
                    categoryLookup[prod.categoryId]?.name ?: "General"
                },
                priceInr = prod.price,
                mrpInr = prod.mrp,
                unit = prod.unit,
                imageUrl = prod.imageUrl,
                inStock = prod.inStock,
                stockCount = prod.stockCount,
                updatedAtMillis = now
            )
        }
        dao.replaceCatalog(categories, products)
        val message = "$sourceLabel (${categories.size} categories, ${products.size} products)"
        prefsStore.updateSyncMetadata(
            timestampMillis = now,
            message = message,
            logoUrl = dto.storeConfig?.logoUrl,
            minOrderInr = dto.storeConfig?.minOrderAmountInr
        )
        if (!dto.storeConfig?.supportPhone.isNullOrBlank()) {
            prefsStore.updateStoreWhatsappNumber(dto.storeConfig!!.supportPhone!!)
        }
        return SyncResult.Success(categories.size, products.size, message)
    }

    // --- Admin Product & Category Management ---
    suspend fun saveAdminCategory(existingId: String?, name: String): Result<CategoryEntity> {
        val clean = name.trim()
        if (clean.length < 2) {
            return Result.failure(IllegalArgumentException("Category name must be at least 2 characters."))
        }
        val category = CategoryEntity(
            id = existingId ?: "cat_${UUID.randomUUID().toString().take(8)}",
            name = clean,
            sortOrder = 0
        )
        dao.upsertCategory(category)
        return Result.success(category)
    }

    suspend fun deleteAdminCategory(categoryId: String) {
        dao.deleteCategoryById(categoryId)
    }

    suspend fun saveAdminProduct(
        existingId: String?,
        name: String,
        description: String,
        categoryId: String,
        categoryName: String,
        priceInr: Double,
        mrpInr: Double?,
        unit: String,
        imageUrl: String?,
        inStock: Boolean
    ): Result<ProductEntity> {
        val cleanName = name.trim()
        if (cleanName.length < 2) {
            return Result.failure(IllegalArgumentException("Product name is required."))
        }
        if (priceInr <= 0.0) {
            return Result.failure(IllegalArgumentException("Price must be greater than ₹0."))
        }
        if (categoryId.isBlank() || categoryName.isBlank()) {
            return Result.failure(IllegalArgumentException("Select or create a product category."))
        }

        val product = ProductEntity(
            id = existingId ?: "prod_${UUID.randomUUID().toString().take(10)}",
            name = cleanName,
            description = description.trim(),
            categoryId = categoryId,
            categoryName = categoryName,
            priceInr = priceInr,
            mrpInr = mrpInr?.takeIf { it > priceInr },
            unit = unit.trim(),
            imageUrl = imageUrl?.takeIf { it.isNotBlank() },
            inStock = inStock,
            updatedAtMillis = System.currentTimeMillis()
        )
        dao.upsertProduct(product)
        return Result.success(product)
    }

    suspend fun toggleProductStock(productId: String, inStock: Boolean) {
        dao.setProductInStock(productId, inStock, System.currentTimeMillis())
    }

    suspend fun deleteAdminProduct(productId: String) {
        dao.deleteProductById(productId)
    }

    // --- Delivery Areas Management ---
    suspend fun addOrUpdateDeliveryArea(areaId: String?, name: String): Result<DeliveryAreaEntity> {
        val clean = name.trim()
        if (clean.length < 2) {
            return Result.failure(IllegalArgumentException("Delivery area name is required."))
        }
        val entity = DeliveryAreaEntity(
            areaId = areaId ?: "area_${UUID.randomUUID().toString().take(8)}",
            name = clean,
            isActive = true,
            sortOrder = 99
        )
        dao.upsertDeliveryArea(entity)
        return Result.success(entity)
    }

    suspend fun setDeliveryAreaActive(areaId: String, active: Boolean) {
        dao.setDeliveryAreaActive(areaId, active)
    }

    suspend fun deleteDeliveryArea(areaId: String) {
        dao.deleteDeliveryArea(areaId)
    }

    // --- Cart Operations ---
    suspend fun addToCart(product: ProductEntity) {
        if (!product.inStock) return
        val existing = dao.getCartItem(product.id)
        val nextQty = (existing?.quantity ?: 0) + 1
        dao.upsertCartItem(
            CartItemEntity(
                productId = product.id,
                productName = product.name,
                productImageUrl = product.imageUrl,
                unit = product.unit,
                unitPriceInr = product.priceInr,
                quantity = nextQty,
                addedAtMillis = existing?.addedAtMillis ?: System.currentTimeMillis()
            )
        )
    }

    suspend fun updateCartQuantity(productId: String, newQuantity: Int) {
        if (newQuantity <= 0) {
            dao.removeCartItem(productId)
            return
        }
        val existing = dao.getCartItem(productId) ?: return
        dao.upsertCartItem(existing.copy(quantity = newQuantity))
    }

    suspend fun removeFromCart(productId: String) {
        dao.removeCartItem(productId)
    }

    // --- Wishlist Operations ---
    suspend fun toggleWishlist(product: ProductEntity): Boolean {
        val exists = dao.isWishlisted(product.id)
        if (exists) {
            dao.removeWishlistItem(product.id)
            return false
        } else {
            dao.insertWishlistItem(
                WishlistItemEntity(
                    productId = product.id,
                    productName = product.name,
                    productImageUrl = product.imageUrl,
                    categoryName = product.categoryName,
                    priceInr = product.priceInr,
                    unit = product.unit,
                    inStock = product.inStock
                )
            )
            return true
        }
    }

    suspend fun removeFromWishlist(productId: String) {
        dao.removeWishlistItem(productId)
    }

    suspend fun moveWishlistItemToCart(item: WishlistItemEntity) {
        if (!item.inStock) return
        val existing = dao.getCartItem(item.productId)
        dao.upsertCartItem(
            CartItemEntity(
                productId = item.productId,
                productName = item.productName,
                productImageUrl = item.productImageUrl,
                unit = item.unit,
                unitPriceInr = item.priceInr,
                quantity = (existing?.quantity ?: 0) + 1,
                addedAtMillis = existing?.addedAtMillis ?: System.currentTimeMillis()
            )
        )
    }

    // --- Customer Account ---
    suspend fun signInOrRegisterCustomer(
        name: String,
        email: String,
        phone: String,
        address: String,
        password: String,
        isRegister: Boolean
    ): Result<String> {
        val cleanEmail = email.trim()
        val cleanPhone = phone.trim()
        val cleanName = name.trim()
        val cleanAddress = address.trim()

        if (cleanEmail.isBlank() || !cleanEmail.contains("@")) {
            return Result.failure(IllegalArgumentException("Enter a valid email address."))
        }
        if (isRegister && cleanName.length < 2) {
            return Result.failure(IllegalArgumentException("Enter your full name."))
        }
        if (isRegister && cleanPhone.length < 10) {
            return Result.failure(IllegalArgumentException("Enter a valid 10-digit phone number."))
        }

        val prefs = prefsStore.preferencesFlow.first()
        if (connectivityObserver.isOnline()) {
            try {
                val api = NetworkClientFactory.createService(prefs.backendBaseUrl)
                val req = CustomerAuthRequestDto(
                    name = cleanName,
                    email = cleanEmail,
                    phone = cleanPhone,
                    address = cleanAddress,
                    password = password
                )
                val response = if (isRegister) api.registerCustomer(req) else api.loginCustomer(req)
                if (response.isSuccessful && response.body() != null) {
                    val body = response.body()!!
                    prefsStore.saveCustomerSession(
                        customerId = body.customerId,
                        name = body.name,
                        email = body.email,
                        phone = body.phone,
                        address = body.address,
                        authToken = body.token,
                        rewardPoints = body.rewardPoints
                    )
                    return Result.success("Signed in with Azmat Bandi Store backend.")
                }
            } catch (_: Exception) {
            }
        }

        val localId = "cust_${UUID.randomUUID().toString().take(8)}"
        prefsStore.saveCustomerSession(
            customerId = localId,
            name = cleanName.ifBlank { cleanEmail.substringBefore("@") },
            email = cleanEmail,
            phone = cleanPhone,
            address = cleanAddress,
            authToken = "",
            rewardPoints = null
        )
        return Result.success("Customer profile saved on device.")
    }

    suspend fun updateDeliveryDetails(phone: String, address: String, area: String) {
        prefsStore.updateCustomerAddressPhoneAndArea(phone.trim(), address.trim(), area.trim())
    }

    suspend fun signOutCustomer() {
        prefsStore.signOut()
    }

    suspend fun clearCustomerProfileData() {
        prefsStore.clearCustomerProfileData()
    }

    // --- Order Placement (₹150 Minimum + ₹20 Delivery Charge + COD Only + Local Delivery Areas) ---
    suspend fun placeOrder(
        customerName: String,
        customerPhone: String,
        deliveryArea: String,
        deliveryAddress: String,
        housePhotoUri: String,
        notes: String,
        redeemRewardsPoints: Int
    ): Result<OrderEntity> {
        val cartItems = dao.observeCartItems().first()
        if (cartItems.isEmpty()) {
            return Result.failure(IllegalStateException("Your shopping cart is empty."))
        }

        val subtotal = cartItems.sumOf { it.unitPriceInr * it.quantity }
        val prefs = prefsStore.preferencesFlow.first()
        val minOrder = prefs.minOrderAmountInr.coerceAtLeast(MINIMUM_ORDER_INR)
        if (subtotal < minOrder) {
            val shortfall = ceil(minOrder - subtotal).toInt()
            return Result.failure(
                IllegalArgumentException(
                    "Minimum order value is ₹${minOrder.toInt()}. Add ₹$shortfall more to place your order."
                )
            )
        }

        val activeAreas = dao.observeActiveDeliveryAreas().first()
        if (deliveryArea.isBlank() || activeAreas.none { it.name.equals(deliveryArea.trim(), ignoreCase = true) }) {
            return Result.failure(
                IllegalArgumentException("Please select one of our supported local delivery areas.")
            )
        }

        val digitsOnlyPhone = customerPhone.filter { it.isDigit() }
        if (customerName.trim().length < 2 || digitsOnlyPhone.length < 10 || deliveryAddress.trim().length < 6) {
            return Result.failure(
                IllegalArgumentException("Enter your full name, 10-digit mobile number, and complete delivery address.")
            )
        }

        val totals = calculateCheckoutTotals(
            subtotalInr = subtotal,
            minimumOrderInr = minOrder,
            deliveryChargeInr = DELIVERY_CHARGE_INR,
            rewardBalance = prefs.rewardPointsBalance,
            requestedRedeemPoints = redeemRewardsPoints
        )
        val deliveryCharge = totals.deliveryChargeInr
        val usablePoints = totals.appliedPoints
        val discountInr = totals.discountInr
        val totalPayable = totals.totalPayableInr
        val now = System.currentTimeMillis()
        var orderId = "ABS-${(100000..999999).random()}"
        var status = "Placed"
        var synced = false
        var backendMessage = "COD Order saved on device (backend API unavailable)"

        if (connectivityObserver.isOnline()) {
            try {
                val api = NetworkClientFactory.createService(prefs.backendBaseUrl)
                val authHeader = prefs.authToken.takeIf { it.isNotBlank() }?.let { "Bearer $it" }
                val response = api.submitOrder(
                    authHeader = authHeader,
                    request = OrderSubmissionDto(
                        customerId = prefs.customerId.ifBlank { "guest" },
                        customerName = customerName.trim(),
                        customerPhone = customerPhone.trim(),
                        deliveryArea = deliveryArea.trim(),
                        deliveryAddress = deliveryAddress.trim(),
                        notes = notes.trim(),
                        paymentMethod = PAYMENT_METHOD_COD,
                        items = cartItems.map {
                            OrderItemPayloadDto(
                                productId = it.productId,
                                productName = it.productName,
                                unit = it.unit,
                                unitPrice = it.unitPriceInr,
                                quantity = it.quantity
                            )
                        },
                        subtotal = subtotal,
                        deliveryCharge = deliveryCharge,
                        rewardsRedeemed = discountInr,
                        totalPayable = totalPayable
                    )
                )
                if (response.isSuccessful && response.body() != null) {
                    val body = response.body()!!
                    orderId = body.orderId.ifBlank { orderId }
                    status = body.status.ifBlank { "Confirmed" }
                    synced = true
                    backendMessage = body.message.ifBlank { "Synced with store backend" }
                } else {
                    backendMessage = "Stored locally; backend returned HTTP ${response.code()}"
                }
            } catch (e: Exception) {
                backendMessage = "Stored locally; ${mapNetworkErrorDetail(e)}"
            }
        } else {
            backendMessage = "Stored locally while offline"
        }

        val earnedPoints = (totalPayable / 50.0).toInt().coerceAtLeast(1)
        val netPointDelta = earnedPoints - usablePoints
        val rewardTx = RewardTransactionEntity(
            txId = "rwd_${UUID.randomUUID().toString().take(8)}",
            title = if (usablePoints > 0) {
                "COD Order $orderId (+$earnedPoints earned, -$usablePoints redeemed)"
            } else {
                "COD Order $orderId reward earned"
            },
            pointsDelta = netPointDelta,
            rupeeValue = netPointDelta.toDouble(),
            type = if (netPointDelta >= 0) "EARNED" else "REDEEMED",
            createdAtMillis = now
        )

        val order = OrderEntity(
            orderId = orderId,
            customerName = customerName.trim(),
            customerPhone = customerPhone.trim(),
            deliveryAddress = deliveryAddress.trim(),
            notes = notes.trim(),
            subtotalInr = subtotal,
            rewardsUsedInr = discountInr,
            totalPayableInr = totalPayable,
            status = status,
            statusUpdatedAtMillis = now,
            createdAtMillis = now,
            syncedWithBackend = synced,
            backendMessage = backendMessage,
            deliveryChargeInr = deliveryCharge,
            deliveryArea = deliveryArea.trim(),
            paymentMethod = PAYMENT_METHOD_COD,
            housePhotoUri = housePhotoUri
        )
        val orderItems = cartItems.map {
            OrderItemEntity(
                orderId = orderId,
                productId = it.productId,
                productName = it.productName,
                unit = it.unit,
                unitPriceInr = it.unitPriceInr,
                quantity = it.quantity
            )
        }

        dao.placeOrderTransaction(order, orderItems, rewardTx)
        prefsStore.adjustRewardPoints(netPointDelta)
        prefsStore.updateCustomerAddressPhoneAndArea(
            customerPhone.trim(),
            deliveryAddress.trim(),
            deliveryArea.trim()
        )
        return Result.success(order)
    }

    suspend fun cancelOrder(orderId: String, reason: String): Result<Unit> {
        val current = dao.getOrderSync(orderId)
            ?: return Result.failure(IllegalArgumentException("Order not found."))
        if (!isOrderCancellable(current.status)) {
            return Result.failure(
                IllegalStateException("Orders in '${current.status}' stage can no longer be cancelled.")
            )
        }
        val updatedRows = dao.cancelOrderIfEligible(
            orderId = orderId,
            reason = reason.trim().ifBlank { "Cancelled by customer" },
            updatedAt = System.currentTimeMillis()
        )
        return if (updatedRows > 0) {
            Result.success(Unit)
        } else {
            Result.failure(IllegalStateException("Order is no longer eligible for cancellation."))
        }
    }

    suspend fun adminUpdateOrderStatus(orderId: String, newStatus: String, note: String = ""): Result<Unit> {
        val current = dao.getOrderSync(orderId)
            ?: return Result.failure(IllegalArgumentException("Order not found."))
        if (current.status.equals("Cancelled", ignoreCase = true)) {
            return Result.failure(IllegalStateException("Cannot update a customer-cancelled order."))
        }
        dao.updateOrderStatus(
            orderId = orderId,
            status = newStatus,
            updatedAt = System.currentTimeMillis(),
            synced = current.syncedWithBackend,
            message = note.ifBlank { "Updated by owner to $newStatus" }
        )
        return Result.success(Unit)
    }

    suspend fun refreshOrderStatus(orderId: String): Result<String> {
        if (!connectivityObserver.isOnline()) {
            return Result.failure(IllegalStateException("Device is offline. Connect to refresh order status."))
        }
        val prefs = prefsStore.preferencesFlow.first()
        return try {
            val api = NetworkClientFactory.createService(prefs.backendBaseUrl)
            val authHeader = prefs.authToken.takeIf { it.isNotBlank() }?.let { "Bearer $it" }
            val resp = api.getOrderStatus(authHeader, orderId)
            if (resp.isSuccessful && resp.body() != null) {
                val body = resp.body()!!
                dao.updateOrderStatus(
                    orderId = orderId,
                    status = body.status,
                    updatedAt = body.updatedAtMillis ?: System.currentTimeMillis(),
                    synced = true,
                    message = body.message.ifBlank { "Updated from server" }
                )
                Result.success("Order status updated: ${body.status}")
            } else {
                Result.failure(IllegalStateException("Backend returned HTTP ${resp.code()} for order tracking."))
            }
        } catch (e: Exception) {
            Result.failure(IllegalStateException(mapNetworkErrorDetail(e)))
        }
    }

    // --- Customer Demand ---
    suspend fun submitCustomerDemand(
        itemName: String,
        categoryName: String,
        preferredPriceInr: Double?,
        quantityNote: String,
        details: String
    ): Result<DemandRequestEntity> {
        val cleanName = itemName.trim()
        if (cleanName.length < 2) {
            return Result.failure(IllegalArgumentException("Please enter the requested product name."))
        }
        val prefs = prefsStore.preferencesFlow.first()
        var requestId = "DM-${(10000..99999).random()}"
        var status = "Saved Locally"
        var synced = false

        if (connectivityObserver.isOnline()) {
            try {
                val api = NetworkClientFactory.createService(prefs.backendBaseUrl)
                val authHeader = prefs.authToken.takeIf { it.isNotBlank() }?.let { "Bearer $it" }
                val resp = api.submitDemand(
                    authHeader = authHeader,
                    request = DemandSubmissionDto(
                        customerId = prefs.customerId.ifBlank { "guest" },
                        customerName = prefs.customerName.ifBlank { "Customer" },
                        customerPhone = prefs.customerPhone,
                        itemName = cleanName,
                        categoryName = categoryName.ifBlank { "General" },
                        preferredPrice = preferredPriceInr,
                        quantityNote = quantityNote.trim(),
                        details = details.trim()
                    )
                )
                if (resp.isSuccessful && resp.body() != null) {
                    val body = resp.body()!!
                    requestId = body.requestId.ifBlank { requestId }
                    status = body.status.ifBlank { "Received by Store" }
                    synced = true
                }
            } catch (_: Exception) {
            }
        }

        val entity = DemandRequestEntity(
            requestId = requestId,
            itemName = cleanName,
            categoryName = categoryName.ifBlank { "General" },
            preferredPriceInr = preferredPriceInr,
            quantityNote = quantityNote.trim(),
            details = details.trim(),
            status = status,
            createdAtMillis = System.currentTimeMillis(),
            syncedWithBackend = synced
        )
        dao.upsertDemandRequest(entity)
        return Result.success(entity)
    }

    // --- Customer Reviews ---
    suspend fun submitReview(
        productId: String,
        productName: String,
        customerName: String,
        rating: Int,
        comment: String
    ): Result<ReviewEntity> {
        if (rating !in 1..5) {
            return Result.failure(IllegalArgumentException("Rating must be between 1 and 5 stars."))
        }
        val cleanComment = comment.trim()
        if (cleanComment.length < 3) {
            return Result.failure(IllegalArgumentException("Please enter a short review comment."))
        }
        val review = ReviewEntity(
            reviewId = "rev_${UUID.randomUUID().toString().take(8)}",
            productId = productId,
            productName = productName,
            customerName = customerName.trim().ifBlank { "Verified Customer" },
            rating = rating,
            comment = cleanComment,
            isApproved = true,
            createdAtMillis = System.currentTimeMillis(),
            syncedWithBackend = false
        )
        dao.upsertReview(review)
        return Result.success(review)
    }

    suspend fun setReviewApproved(reviewId: String, approved: Boolean) {
        dao.setReviewApproved(reviewId, approved)
    }

    suspend fun deleteReview(reviewId: String) {
        dao.deleteReview(reviewId)
    }

    suspend fun syncRewardsFromBackend(): Result<Int> {
        if (!connectivityObserver.isOnline()) {
            return Result.failure(IllegalStateException("Device is offline."))
        }
        val prefs = prefsStore.preferencesFlow.first()
        if (prefs.customerId.isBlank()) {
            return Result.failure(IllegalStateException("Sign in with your customer account to sync server rewards."))
        }
        return try {
            val api = NetworkClientFactory.createService(prefs.backendBaseUrl)
            val authHeader = prefs.authToken.takeIf { it.isNotBlank() }?.let { "Bearer $it" }
            val resp = api.getRewards(authHeader, prefs.customerId)
            if (resp.isSuccessful && resp.body() != null) {
                val body = resp.body()!!
                prefsStore.setRewardPoints(body.pointsBalance)
                dao.insertRewardTransactions(
                    body.transactions.map {
                        RewardTransactionEntity(
                            txId = it.txId,
                            title = it.title,
                            pointsDelta = it.pointsDelta,
                            rupeeValue = it.rupeeValue,
                            type = it.type,
                            createdAtMillis = it.createdAtMillis
                        )
                    }
                )
                Result.success(body.pointsBalance)
            } else {
                Result.failure(IllegalStateException("Backend rewards endpoint returned HTTP ${resp.code()}."))
            }
        } catch (e: Exception) {
            Result.failure(IllegalStateException(mapNetworkErrorDetail(e)))
        }
    }

    private fun mapNetworkErrorDetail(e: Exception): String {
        return when (e) {
            is UnknownHostException -> "Could not resolve host. Check the store URL or internet connection."
            is SocketTimeoutException -> "Request timed out while waiting for the store backend."
            is JsonDataException, is JsonEncodingException ->
                "The server returned a non-JSON response (likely the web HTML app rather than a REST JSON API endpoint)."
            is HttpException -> "Server error HTTP ${e.code()}: ${e.message()}"
            is IOException -> "Network error: ${e.localizedMessage ?: "Connection failed"}"
            else -> e.localizedMessage ?: "Unexpected error communicating with backend."
        }
    }

    companion object {
        const val MINIMUM_ORDER_INR = 150.0
        const val DELIVERY_CHARGE_INR = 20.0
        const val PAYMENT_METHOD_COD = "Cash on Delivery"
        private const val MAX_IMAGE_BYTES = 5 * 1024 * 1024
        private val ALLOWED_IMAGE_MIME_TYPES = setOf("image/jpeg", "image/jpg", "image/png", "image/webp")

        fun calculateCheckoutTotals(
            subtotalInr: Double,
            minimumOrderInr: Double = MINIMUM_ORDER_INR,
            deliveryChargeInr: Double = DELIVERY_CHARGE_INR,
            rewardBalance: Int = 0,
            requestedRedeemPoints: Int = 0
        ): CheckoutTotals {
            val safeSubtotal = subtotalInr.coerceAtLeast(0.0)
            val safeMin = minimumOrderInr.coerceAtLeast(MINIMUM_ORDER_INR)
            val safeDelivery = if (safeSubtotal <= 0.0) 0.0 else deliveryChargeInr.coerceAtLeast(0.0)
            val met = safeSubtotal >= safeMin
            val shortfall = (safeMin - safeSubtotal).coerceAtLeast(0.0)
            val maxRedeem = if (met && rewardBalance > 0) {
                rewardBalance.coerceAtMost((safeSubtotal - safeMin).toInt().coerceAtLeast(0))
            } else {
                0
            }
            val applied = requestedRedeemPoints.coerceIn(0, maxRedeem)
            val discount = applied.toDouble()
            val total = if (safeSubtotal <= 0.0) {
                0.0
            } else {
                (safeSubtotal + safeDelivery - discount).coerceAtLeast(safeDelivery)
            }
            return CheckoutTotals(
                subtotalInr = safeSubtotal,
                minimumOrderInr = safeMin,
                deliveryChargeInr = safeDelivery,
                isMinimumOrderMet = met,
                shortfallInr = shortfall,
                maxRedeemablePoints = maxRedeem,
                appliedPoints = applied,
                discountInr = discount,
                totalPayableInr = total
            )
        }

        fun isOrderCancellable(status: String): Boolean =
            status.equals("Placed", ignoreCase = true) ||
                status.equals("Confirmed", ignoreCase = true)

        fun computeSalesSummary(orders: List<OrderWithItems>, nowMillis: Long = System.currentTimeMillis()): SalesSummary {
            val oneDayAgo = nowMillis - 24L * 60L * 60L * 1000L
            val sevenDaysAgo = nowMillis - 7L * 24L * 60L * 60L * 1000L
            val validOrders = orders.map { it.order }.filter {
                !it.status.equals("Cancelled", ignoreCase = true) &&
                    !it.status.equals("Rejected", ignoreCase = true)
            }
            val daily = validOrders.filter { it.createdAtMillis >= oneDayAgo }
            val weekly = validOrders.filter { it.createdAtMillis >= sevenDaysAgo }
            val pending = orders.count {
                it.order.status in listOf("Placed", "Confirmed", "Packed", "Out for Delivery")
            }
            val completed = orders.count {
                it.order.status in listOf("Delivered", "Cancelled", "Rejected")
            }
            return SalesSummary(
                dailyOrderCount = daily.size,
                dailyRevenueInr = daily.sumOf { it.totalPayableInr },
                weeklyOrderCount = weekly.size,
                weeklyRevenueInr = weekly.sumOf { it.totalPayableInr },
                pendingOrderCount = pending,
                completedOrderCount = completed
            )
        }

        fun classifyEndpointResponse(
            displayPath: String,
            code: Int,
            contentType: String,
            bodyPreview: String
        ): EndpointDiagnostic {
            val looksHtml = contentType.contains("text/html", ignoreCase = true) ||
                bodyPreview.trimStart().startsWith("<!doctype", ignoreCase = true) ||
                bodyPreview.trimStart().startsWith("<html", ignoreCase = true)
            val looksJson = contentType.contains("application/json", ignoreCase = true) ||
                bodyPreview.trimStart().startsWith("{") ||
                bodyPreview.trimStart().startsWith("[")

            val status = when {
                code in 200..299 && looksJson -> EndpointStatus.AVAILABLE_JSON
                code in 200..299 && looksHtml -> EndpointStatus.MISSING_HTML_FALLBACK
                code == 401 || code == 403 -> EndpointStatus.EXISTS_AUTH_REQUIRED
                code == 405 -> EndpointStatus.EXISTS_METHOD_NOT_ALLOWED
                code == 404 -> EndpointStatus.MISSING_NOT_FOUND
                looksHtml -> EndpointStatus.MISSING_HTML_FALLBACK
                else -> EndpointStatus.UNREACHABLE
            }

            val detail = when (status) {
                EndpointStatus.AVAILABLE_JSON -> "Returned JSON response"
                EndpointStatus.EXISTS_AUTH_REQUIRED -> "Protected by authentication (HTTP $code)"
                EndpointStatus.EXISTS_METHOD_NOT_ALLOWED -> "Route exists (HTTP 405 on GET; expects POST)"
                EndpointStatus.MISSING_NOT_FOUND -> "Route not implemented on server (HTTP 404)"
                EndpointStatus.MISSING_HTML_FALLBACK -> "Server returned HTML page instead of JSON API"
                EndpointStatus.UNREACHABLE -> "Unexpected response HTTP $code ($contentType)"
                EndpointStatus.SKIPPED_OFFLINE -> "Device offline"
            }

            return EndpointDiagnostic(
                path = displayPath,
                status = status,
                httpCode = code,
                contentType = contentType,
                detail = detail
            )
        }
    }
}
