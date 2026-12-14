package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.security.MessageDigest
import java.security.SecureRandom

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "azmat_store_prefs")

data class StorePreferences(
    val backendBaseUrl: String = DEFAULT_WEB_APP_URL,
    val storeLogoUrl: String = "",
    val minOrderAmountInr: Double = DEFAULT_MIN_ORDER_INR,
    val deliveryChargeInr: Double = DEFAULT_DELIVERY_CHARGE_INR,
    val lastSyncMillis: Long = 0L,
    val lastSyncMessage: String = "",
    val customerId: String = "",
    val customerName: String = "",
    val customerEmail: String = "",
    val customerPhone: String = "",
    val customerAddress: String = "",
    val preferredDeliveryArea: String = "",
    val authToken: String = "",
    val isSignedIn: Boolean = false,
    val rewardPointsBalance: Int = 0,
    val languageCode: String = "en",
    val storeWhatsappNumber: String = "",
    val orderNotificationsEnabled: Boolean = true,
    val hasAdminPin: Boolean = false
) {
    companion object {
        const val DEFAULT_WEB_APP_URL = "https://azmat-bhandi-store.ai.studio/"
        const val DEFAULT_MIN_ORDER_INR = 150.0
        const val DEFAULT_DELIVERY_CHARGE_INR = 20.0
    }
}

class UserPreferencesDataStore(private val context: Context) {

    private object Keys {
        val BACKEND_BASE_URL = stringPreferencesKey("backend_base_url")
        val STORE_LOGO_URL = stringPreferencesKey("store_logo_url")
        val MIN_ORDER_INR = doublePreferencesKey("min_order_inr")
        val DELIVERY_CHARGE_INR = doublePreferencesKey("delivery_charge_inr")
        val LAST_SYNC_MILLIS = longPreferencesKey("last_sync_millis")
        val LAST_SYNC_MESSAGE = stringPreferencesKey("last_sync_message")
        val CUSTOMER_ID = stringPreferencesKey("customer_id")
        val CUSTOMER_NAME = stringPreferencesKey("customer_name")
        val CUSTOMER_EMAIL = stringPreferencesKey("customer_email")
        val CUSTOMER_PHONE = stringPreferencesKey("customer_phone")
        val CUSTOMER_ADDRESS = stringPreferencesKey("customer_address")
        val PREFERRED_AREA = stringPreferencesKey("preferred_area")
        val AUTH_TOKEN = stringPreferencesKey("auth_token")
        val IS_SIGNED_IN = booleanPreferencesKey("is_signed_in")
        val REWARD_POINTS = intPreferencesKey("reward_points")
        val LANGUAGE_CODE = stringPreferencesKey("language_code")
        val STORE_WHATSAPP_NUMBER = stringPreferencesKey("store_whatsapp_number")
        val ORDER_NOTIFICATIONS = booleanPreferencesKey("order_notifications_enabled")
        val ADMIN_PIN_HASH = stringPreferencesKey("admin_pin_hash")
        val ADMIN_PIN_SALT = stringPreferencesKey("admin_pin_salt")
    }

    val preferencesFlow: Flow<StorePreferences> = context.dataStore.data.map { prefs ->
        StorePreferences(
            backendBaseUrl = prefs[Keys.BACKEND_BASE_URL]?.takeIf { it.isNotBlank() }
                ?: StorePreferences.DEFAULT_WEB_APP_URL,
            storeLogoUrl = prefs[Keys.STORE_LOGO_URL] ?: "",
            minOrderAmountInr = prefs[Keys.MIN_ORDER_INR]?.coerceAtLeast(150.0)
                ?: StorePreferences.DEFAULT_MIN_ORDER_INR,
            deliveryChargeInr = prefs[Keys.DELIVERY_CHARGE_INR]?.coerceAtLeast(0.0)
                ?: StorePreferences.DEFAULT_DELIVERY_CHARGE_INR,
            lastSyncMillis = prefs[Keys.LAST_SYNC_MILLIS] ?: 0L,
            lastSyncMessage = prefs[Keys.LAST_SYNC_MESSAGE] ?: "",
            customerId = prefs[Keys.CUSTOMER_ID] ?: "",
            customerName = prefs[Keys.CUSTOMER_NAME] ?: "",
            customerEmail = prefs[Keys.CUSTOMER_EMAIL] ?: "",
            customerPhone = prefs[Keys.CUSTOMER_PHONE] ?: "",
            customerAddress = prefs[Keys.CUSTOMER_ADDRESS] ?: "",
            preferredDeliveryArea = prefs[Keys.PREFERRED_AREA] ?: "",
            authToken = prefs[Keys.AUTH_TOKEN] ?: "",
            isSignedIn = prefs[Keys.IS_SIGNED_IN] ?: false,
            rewardPointsBalance = prefs[Keys.REWARD_POINTS] ?: 0,
            languageCode = prefs[Keys.LANGUAGE_CODE]?.takeIf { it.isNotBlank() } ?: "en",
            storeWhatsappNumber = prefs[Keys.STORE_WHATSAPP_NUMBER] ?: "",
            orderNotificationsEnabled = prefs[Keys.ORDER_NOTIFICATIONS] ?: true,
            hasAdminPin = !prefs[Keys.ADMIN_PIN_HASH].isNullOrBlank()
        )
    }

    suspend fun updateBackendBaseUrl(url: String) {
        val normalized = normalizeBaseUrl(url)
        context.dataStore.edit { prefs ->
            prefs[Keys.BACKEND_BASE_URL] = normalized
        }
    }

    suspend fun updateLanguage(languageCode: String) {
        context.dataStore.edit { prefs ->
            prefs[Keys.LANGUAGE_CODE] = languageCode
        }
    }

    suspend fun updateStoreWhatsappNumber(phone: String) {
        val cleaned = phone.filter { it.isDigit() || it == '+' }.trim()
        context.dataStore.edit { prefs ->
            prefs[Keys.STORE_WHATSAPP_NUMBER] = cleaned
        }
    }

    suspend fun setOrderNotificationsEnabled(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[Keys.ORDER_NOTIFICATIONS] = enabled
        }
    }

    suspend fun setAdminPin(pin: String) {
        val saltBytes = ByteArray(16).also { SecureRandom().nextBytes(it) }
        val saltHex = saltBytes.joinToString("") { "%02x".format(it) }
        val hash = sha256(saltHex + pin)
        context.dataStore.edit { prefs ->
            prefs[Keys.ADMIN_PIN_SALT] = saltHex
            prefs[Keys.ADMIN_PIN_HASH] = hash
        }
    }

    suspend fun verifyAdminPin(pin: String): Boolean {
        var verified = false
        context.dataStore.edit { prefs ->
            val salt = prefs[Keys.ADMIN_PIN_SALT] ?: ""
            val expected = prefs[Keys.ADMIN_PIN_HASH] ?: ""
            if (salt.isNotBlank() && expected.isNotBlank()) {
                verified = sha256(salt + pin) == expected
            }
        }
        return verified
    }

    suspend fun updateSyncMetadata(
        timestampMillis: Long,
        message: String,
        logoUrl: String? = null,
        minOrderInr: Double? = null
    ) {
        context.dataStore.edit { prefs ->
            prefs[Keys.LAST_SYNC_MILLIS] = timestampMillis
            prefs[Keys.LAST_SYNC_MESSAGE] = message
            if (!logoUrl.isNullOrBlank()) {
                prefs[Keys.STORE_LOGO_URL] = logoUrl
            }
            if (minOrderInr != null && minOrderInr >= 150.0) {
                prefs[Keys.MIN_ORDER_INR] = minOrderInr
            }
        }
    }

    suspend fun saveCustomerSession(
        customerId: String,
        name: String,
        email: String,
        phone: String,
        address: String,
        authToken: String,
        rewardPoints: Int? = null
    ) {
        context.dataStore.edit { prefs ->
            prefs[Keys.CUSTOMER_ID] = customerId
            prefs[Keys.CUSTOMER_NAME] = name
            prefs[Keys.CUSTOMER_EMAIL] = email
            prefs[Keys.CUSTOMER_PHONE] = phone
            prefs[Keys.CUSTOMER_ADDRESS] = address
            prefs[Keys.AUTH_TOKEN] = authToken
            prefs[Keys.IS_SIGNED_IN] = true
            if (rewardPoints != null) {
                prefs[Keys.REWARD_POINTS] = rewardPoints
            }
        }
    }

    suspend fun updateCustomerAddressPhoneAndArea(phone: String, address: String, area: String) {
        context.dataStore.edit { prefs ->
            prefs[Keys.CUSTOMER_PHONE] = phone
            prefs[Keys.CUSTOMER_ADDRESS] = address
            if (area.isNotBlank()) {
                prefs[Keys.PREFERRED_AREA] = area
            }
        }
    }

    suspend fun adjustRewardPoints(delta: Int) {
        context.dataStore.edit { prefs ->
            val current = prefs[Keys.REWARD_POINTS] ?: 0
            prefs[Keys.REWARD_POINTS] = (current + delta).coerceAtLeast(0)
        }
    }

    suspend fun setRewardPoints(points: Int) {
        context.dataStore.edit { prefs ->
            prefs[Keys.REWARD_POINTS] = points.coerceAtLeast(0)
        }
    }

    suspend fun signOut() {
        context.dataStore.edit { prefs ->
            prefs[Keys.IS_SIGNED_IN] = false
            prefs[Keys.AUTH_TOKEN] = ""
            prefs[Keys.CUSTOMER_ID] = ""
        }
    }

    suspend fun clearCustomerProfileData() {
        context.dataStore.edit { prefs ->
            prefs[Keys.IS_SIGNED_IN] = false
            prefs[Keys.AUTH_TOKEN] = ""
            prefs[Keys.CUSTOMER_ID] = ""
            prefs[Keys.CUSTOMER_NAME] = ""
            prefs[Keys.CUSTOMER_EMAIL] = ""
            prefs[Keys.CUSTOMER_PHONE] = ""
            prefs[Keys.CUSTOMER_ADDRESS] = ""
            prefs[Keys.PREFERRED_AREA] = ""
        }
    }

    companion object {
        fun normalizeBaseUrl(rawUrl: String): String {
            val trimmed = rawUrl.trim()
            if (trimmed.isEmpty()) return StorePreferences.DEFAULT_WEB_APP_URL
            val withHttps = when {
                trimmed.startsWith("https://", ignoreCase = true) -> "https://" + trimmed.substring(8)
                trimmed.startsWith("http://", ignoreCase = true) -> "https://" + trimmed.substring(7)
                else -> "https://$trimmed"
            }
            return if (withHttps.endsWith("/")) withHttps else "$withHttps/"
        }

        fun sha256(input: String): String {
            val bytes = MessageDigest.getInstance("SHA-256").digest(input.toByteArray())
            return bytes.joinToString("") { "%02x".format(it) }
        }
    }
}
