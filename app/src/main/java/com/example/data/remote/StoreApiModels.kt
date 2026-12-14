package com.example.data.remote

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class StoreConfigDto(
    @Json(name = "storeName") val storeName: String? = null,
    @Json(name = "logoUrl") val logoUrl: String? = null,
    @Json(name = "minOrderAmountInr") val minOrderAmountInr: Double? = null,
    @Json(name = "deliveryChargeInr") val deliveryChargeInr: Double? = null,
    @Json(name = "supportPhone") val supportPhone: String? = null
)

@JsonClass(generateAdapter = true)
data class CategoryDto(
    @Json(name = "id") val id: String,
    @Json(name = "name") val name: String,
    @Json(name = "imageUrl") val imageUrl: String? = null,
    @Json(name = "sortOrder") val sortOrder: Int = 0
)

@JsonClass(generateAdapter = true)
data class ProductDto(
    @Json(name = "id") val id: String,
    @Json(name = "name") val name: String,
    @Json(name = "description") val description: String = "",
    @Json(name = "categoryId") val categoryId: String,
    @Json(name = "categoryName") val categoryName: String = "",
    @Json(name = "price") val price: Double,
    @Json(name = "mrp") val mrp: Double? = null,
    @Json(name = "unit") val unit: String = "",
    @Json(name = "imageUrl") val imageUrl: String? = null,
    @Json(name = "inStock") val inStock: Boolean = true,
    @Json(name = "stockCount") val stockCount: Int? = null
)

@JsonClass(generateAdapter = true)
data class CatalogResponseDto(
    @Json(name = "storeConfig") val storeConfig: StoreConfigDto? = null,
    @Json(name = "categories") val categories: List<CategoryDto> = emptyList(),
    @Json(name = "products") val products: List<ProductDto> = emptyList()
)

@JsonClass(generateAdapter = true)
data class CustomerAuthRequestDto(
    @Json(name = "name") val name: String = "",
    @Json(name = "email") val email: String,
    @Json(name = "phone") val phone: String = "",
    @Json(name = "address") val address: String = "",
    @Json(name = "password") val password: String = ""
)

@JsonClass(generateAdapter = true)
data class CustomerAuthResponseDto(
    @Json(name = "customerId") val customerId: String,
    @Json(name = "name") val name: String,
    @Json(name = "email") val email: String,
    @Json(name = "phone") val phone: String = "",
    @Json(name = "address") val address: String = "",
    @Json(name = "token") val token: String = "",
    @Json(name = "rewardPoints") val rewardPoints: Int = 0
)

@JsonClass(generateAdapter = true)
data class OrderItemPayloadDto(
    @Json(name = "productId") val productId: String,
    @Json(name = "productName") val productName: String,
    @Json(name = "unit") val unit: String = "",
    @Json(name = "unitPrice") val unitPrice: Double,
    @Json(name = "quantity") val quantity: Int
)

@JsonClass(generateAdapter = true)
data class OrderSubmissionDto(
    @Json(name = "customerId") val customerId: String,
    @Json(name = "customerName") val customerName: String,
    @Json(name = "customerPhone") val customerPhone: String,
    @Json(name = "deliveryArea") val deliveryArea: String,
    @Json(name = "deliveryAddress") val deliveryAddress: String,
    @Json(name = "notes") val notes: String = "",
    @Json(name = "paymentMethod") val paymentMethod: String = "Cash on Delivery",
    @Json(name = "items") val items: List<OrderItemPayloadDto>,
    @Json(name = "subtotal") val subtotal: Double,
    @Json(name = "deliveryCharge") val deliveryCharge: Double = 20.0,
    @Json(name = "rewardsRedeemed") val rewardsRedeemed: Double = 0.0,
    @Json(name = "totalPayable") val totalPayable: Double
)

@JsonClass(generateAdapter = true)
data class OrderResponseDto(
    @Json(name = "orderId") val orderId: String,
    @Json(name = "status") val status: String,
    @Json(name = "message") val message: String = "",
    @Json(name = "updatedAtMillis") val updatedAtMillis: Long? = null
)

@JsonClass(generateAdapter = true)
data class DemandSubmissionDto(
    @Json(name = "customerId") val customerId: String,
    @Json(name = "customerName") val customerName: String,
    @Json(name = "customerPhone") val customerPhone: String,
    @Json(name = "itemName") val itemName: String,
    @Json(name = "categoryName") val categoryName: String,
    @Json(name = "preferredPrice") val preferredPrice: Double? = null,
    @Json(name = "quantityNote") val quantityNote: String = "",
    @Json(name = "details") val details: String = ""
)

@JsonClass(generateAdapter = true)
data class DemandResponseDto(
    @Json(name = "requestId") val requestId: String,
    @Json(name = "status") val status: String,
    @Json(name = "message") val message: String = ""
)

@JsonClass(generateAdapter = true)
data class RewardTransactionDto(
    @Json(name = "txId") val txId: String,
    @Json(name = "title") val title: String,
    @Json(name = "pointsDelta") val pointsDelta: Int,
    @Json(name = "rupeeValue") val rupeeValue: Double,
    @Json(name = "type") val type: String,
    @Json(name = "createdAtMillis") val createdAtMillis: Long = System.currentTimeMillis()
)

@JsonClass(generateAdapter = true)
data class RewardsSummaryDto(
    @Json(name = "pointsBalance") val pointsBalance: Int = 0,
    @Json(name = "transactions") val transactions: List<RewardTransactionDto> = emptyList()
)
