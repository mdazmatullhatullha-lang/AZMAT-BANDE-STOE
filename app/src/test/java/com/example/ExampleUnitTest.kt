package com.example

import com.example.data.local.OrderEntity
import com.example.data.local.OrderWithItems
import com.example.data.local.UserPreferencesDataStore
import com.example.data.remote.CatalogResponseDto
import com.example.data.remote.NetworkClientFactory
import com.example.data.repository.EndpointStatus
import com.example.data.repository.StoreRepository
import com.example.ui.StoreUiState
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.stringsFor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {

    @Test
    fun `minimum order is 150 INR, delivery charge is 20 INR, and payment is COD only`() {
        assertEquals(150.0, StoreRepository.MINIMUM_ORDER_INR, 0.001)
        assertEquals(20.0, StoreRepository.DELIVERY_CHARGE_INR, 0.001)
        assertEquals("Cash on Delivery", StoreRepository.PAYMENT_METHOD_COD)
    }

    @Test
    fun `normalizeBaseUrl enforces https and trailing slash`() {
        assertEquals(
            "https://azmat-bhandi-store.ai.studio/",
            UserPreferencesDataStore.normalizeBaseUrl("azmat-bhandi-store.ai.studio")
        )
        assertEquals(
            "https://azmat-bhandi-store.ai.studio/",
            UserPreferencesDataStore.normalizeBaseUrl("http://azmat-bhandi-store.ai.studio")
        )
        assertEquals(
            "https://azmat-bhandi-store.ai.studio/",
            UserPreferencesDataStore.normalizeBaseUrl("https://azmat-bhandi-store.ai.studio/")
        )
    }

    @Test
    fun `moshi parses catalog response dto cleanly`() {
        val samplePayload = """
            {
              "categories": [{"id": "cat1", "name": "Groceries", "sortOrder": 1}],
              "products": [{"id": "p1", "name": "Test Item", "categoryId": "cat1", "price": 150.0, "unit": "1 kg", "inStock": true}]
            }
        """.trimIndent()
        val adapter = NetworkClientFactory.moshi.adapter(CatalogResponseDto::class.java)
        val parsed = adapter.fromJson(samplePayload)
        assertNotNull(parsed)
        assertEquals(1, parsed?.categories?.size)
        assertEquals(1, parsed?.products?.size)
        assertEquals(150.0, parsed?.products?.first()?.price ?: 0.0, 0.001)
    }

    @Test
    fun `uiState minimum order progress tracks threshold accurately`() {
        val emptyState = StoreUiState()
        assertFalse(emptyState.isMinimumOrderMet)
        assertEquals(150.0, emptyState.minOrderShortfallInr, 0.001)
        assertEquals(0f, emptyState.minimumOrderProgress, 0.001f)
    }

    @Test
    fun `classifyEndpointResponse distinguishes json, html spa fallback, auth, and 404`() {
        val jsonDiag = StoreRepository.classifyEndpointResponse(
            displayPath = "/api/catalog",
            code = 200,
            contentType = "application/json",
            bodyPreview = "{\"categories\":[]}"
        )
        assertEquals(EndpointStatus.AVAILABLE_JSON, jsonDiag.status)
        assertFalse(jsonDiag.isMissing)

        val htmlDiag = StoreRepository.classifyEndpointResponse(
            displayPath = "/api/catalog",
            code = 200,
            contentType = "text/html",
            bodyPreview = "<!doctype html><html></html>"
        )
        assertEquals(EndpointStatus.MISSING_HTML_FALLBACK, htmlDiag.status)
        assertTrue(htmlDiag.isMissing)

        val notFoundDiag = StoreRepository.classifyEndpointResponse(
            displayPath = "/api/orders",
            code = 404,
            contentType = "application/json",
            bodyPreview = "{\"error\":\"Not found\"}"
        )
        assertEquals(EndpointStatus.MISSING_NOT_FOUND, notFoundDiag.status)
        assertTrue(notFoundDiag.isMissing)

        val authDiag = StoreRepository.classifyEndpointResponse(
            displayPath = "/api/rewards",
            code = 401,
            contentType = "application/json",
            bodyPreview = "{\"error\":\"Unauthorized\"}"
        )
        assertEquals(EndpointStatus.EXISTS_AUTH_REQUIRED, authDiag.status)
        assertFalse(authDiag.isMissing)
    }

    @Test
    fun `isOrderCancellable allows only Placed and Confirmed stages`() {
        assertTrue(StoreRepository.isOrderCancellable("Placed"))
        assertTrue(StoreRepository.isOrderCancellable("Confirmed"))
        assertFalse(StoreRepository.isOrderCancellable("Packed"))
        assertFalse(StoreRepository.isOrderCancellable("Out for Delivery"))
        assertFalse(StoreRepository.isOrderCancellable("Delivered"))
        assertFalse(StoreRepository.isOrderCancellable("Cancelled"))
        assertFalse(StoreRepository.isOrderCancellable("Rejected"))
    }

    @Test
    fun `computeSalesSummary calculates daily, weekly, pending and completed counts accurately`() {
        val now = 1_700_000_000_000L
        val orders = listOf(
            OrderWithItems(
                order = OrderEntity(
                    orderId = "ABS-1",
                    customerName = "A",
                    customerPhone = "9876543210",
                    deliveryAddress = "LB Nagar",
                    notes = "",
                    subtotalInr = 200.0,
                    rewardsUsedInr = 0.0,
                    totalPayableInr = 220.0,
                    status = "Placed",
                    statusUpdatedAtMillis = now,
                    createdAtMillis = now - 1_000L,
                    syncedWithBackend = false,
                    backendMessage = ""
                ),
                items = emptyList()
            ),
            OrderWithItems(
                order = OrderEntity(
                    orderId = "ABS-2",
                    customerName = "B",
                    customerPhone = "9876543211",
                    deliveryAddress = "Kothapet",
                    notes = "",
                    subtotalInr = 300.0,
                    rewardsUsedInr = 0.0,
                    totalPayableInr = 320.0,
                    status = "Delivered",
                    statusUpdatedAtMillis = now,
                    createdAtMillis = now - 3L * 24 * 60 * 60 * 1000L,
                    syncedWithBackend = false,
                    backendMessage = ""
                ),
                items = emptyList()
            ),
            OrderWithItems(
                order = OrderEntity(
                    orderId = "ABS-3",
                    customerName = "C",
                    customerPhone = "9876543212",
                    deliveryAddress = "Dilsukhnagar",
                    notes = "",
                    subtotalInr = 180.0,
                    rewardsUsedInr = 0.0,
                    totalPayableInr = 200.0,
                    status = "Cancelled",
                    statusUpdatedAtMillis = now,
                    createdAtMillis = now - 2_000L,
                    syncedWithBackend = false,
                    backendMessage = ""
                ),
                items = emptyList()
            )
        )
        val summary = StoreRepository.computeSalesSummary(orders, now)
        assertEquals(1, summary.dailyOrderCount)
        assertEquals(220.0, summary.dailyRevenueInr, 0.001)
        assertEquals(2, summary.weeklyOrderCount)
        assertEquals(540.0, summary.weeklyRevenueInr, 0.001)
        assertEquals(1, summary.pendingOrderCount)
        assertEquals(2, summary.completedOrderCount)
    }

    @Test
    fun `sha256 hashing is deterministic and salted`() {
        val h1 = UserPreferencesDataStore.sha256("salt1" + "1234")
        val h2 = UserPreferencesDataStore.sha256("salt1" + "1234")
        val h3 = UserPreferencesDataStore.sha256("salt2" + "1234")
        assertEquals(64, h1.length)
        assertEquals(h1, h2)
        assertNotEquals(h1, h3)
    }

    @Test
    fun `multi-language AppStrings resolves all four supported languages and Urdu RTL`() {
        assertEquals(AppLanguage.ENGLISH, AppLanguage.fromCode("en"))
        assertEquals(AppLanguage.HINDI, AppLanguage.fromCode("hi"))
        assertEquals(AppLanguage.TELUGU, AppLanguage.fromCode("te"))
        assertEquals(AppLanguage.URDU, AppLanguage.fromCode("ur"))
        assertTrue(AppLanguage.URDU.isRtl)
        assertFalse(AppLanguage.ENGLISH.isRtl)
        assertTrue(stringsFor(AppLanguage.HINDI).navShop.isNotBlank())
        assertTrue(stringsFor(AppLanguage.TELUGU).navCart.isNotBlank())
        assertTrue(stringsFor(AppLanguage.URDU).navOrders.isNotBlank())
    }

    @Test
    fun `calculateCheckoutTotals enforces 150 INR minimum order, 20 INR delivery fee, and COD`() {
        val belowMin = StoreRepository.calculateCheckoutTotals(subtotalInr = 120.0, rewardBalance = 50, requestedRedeemPoints = 50)
        assertFalse(belowMin.isMinimumOrderMet)
        assertEquals(30.0, belowMin.shortfallInr, 0.001)
        assertEquals(20.0, belowMin.deliveryChargeInr, 0.001)
        assertEquals(0, belowMin.maxRedeemablePoints)
        assertEquals(0, belowMin.appliedPoints)
        assertEquals(140.0, belowMin.totalPayableInr, 0.001)
        assertEquals("Cash on Delivery", belowMin.paymentMethod)

        val exactMin = StoreRepository.calculateCheckoutTotals(subtotalInr = 150.0, rewardBalance = 25, requestedRedeemPoints = 25)
        assertTrue(exactMin.isMinimumOrderMet)
        assertEquals(0.0, exactMin.shortfallInr, 0.001)
        assertEquals(20.0, exactMin.deliveryChargeInr, 0.001)
        assertEquals(0, exactMin.maxRedeemablePoints)
        assertEquals(170.0, exactMin.totalPayableInr, 0.001)

        val aboveMin = StoreRepository.calculateCheckoutTotals(subtotalInr = 210.0, rewardBalance = 100, requestedRedeemPoints = 100)
        assertTrue(aboveMin.isMinimumOrderMet)
        assertEquals(60, aboveMin.maxRedeemablePoints)
        assertEquals(60, aboveMin.appliedPoints)
        assertEquals(60.0, aboveMin.discountInr, 0.001)
        assertEquals(170.0, aboveMin.totalPayableInr, 0.001) // 210 + 20 delivery - 60 pts = 170
    }

    @Test
    fun `StoreUiState computes cart subtotal, delivery charge, and shortfall from cartItems`() {
        val underMinCart = StoreUiState(
            cartItems = listOf(
                com.example.data.local.CartItemEntity(
                    productId = "p1",
                    productName = "Sugar",
                    productImageUrl = null,
                    unit = "1 kg",
                    unitPriceInr = 45.0,
                    quantity = 2,
                    addedAtMillis = 1L
                )
            )
        )
        assertEquals(90.0, underMinCart.cartSubtotalInr, 0.001)
        assertEquals(20.0, underMinCart.deliveryChargeInr, 0.001)
        assertFalse(underMinCart.isMinimumOrderMet)
        assertEquals(60.0, underMinCart.minOrderShortfallInr, 0.001)

        val validCart = StoreUiState(
            cartItems = listOf(
                com.example.data.local.CartItemEntity(
                    productId = "p1",
                    productName = "Atta",
                    productImageUrl = null,
                    unit = "5 kg",
                    unitPriceInr = 220.0,
                    quantity = 1,
                    addedAtMillis = 1L
                )
            )
        )
        assertEquals(220.0, validCart.cartSubtotalInr, 0.001)
        assertEquals(20.0, validCart.deliveryChargeInr, 0.001)
        assertTrue(validCart.isMinimumOrderMet)
        assertEquals(0.0, validCart.minOrderShortfallInr, 0.001)
        assertEquals(1f, validCart.minimumOrderProgress, 0.001f)
    }

    @Test
    fun `StoreUiState loading and error flags default safely`() {
        val state = StoreUiState()
        assertFalse(state.isSyncing)
        assertFalse(state.isPlacingOrder)
        assertFalse(state.isAuthenticating)
        assertFalse(state.isSubmittingDemand)
        assertFalse(state.isSyncingRewards)
        assertFalse(state.isTestingConnection)
        assertEquals(null, state.refreshingOrderId)
        assertEquals(null, state.authErrorMessage)
    }
}
