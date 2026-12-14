package com.example.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "categories")
data class CategoryEntity(
    @PrimaryKey val id: String,
    val name: String,
    val imageUrl: String? = null,
    val sortOrder: Int = 0
)

@Entity(
    tableName = "products",
    indices = [Index("categoryId")]
)
data class ProductEntity(
    @PrimaryKey val id: String,
    val name: String,
    val description: String = "",
    val categoryId: String,
    val categoryName: String,
    val priceInr: Double,
    val mrpInr: Double? = null,
    val unit: String = "",
    val imageUrl: String? = null,
    val inStock: Boolean = true,
    val stockCount: Int? = null,
    val updatedAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "cart_items")
data class CartItemEntity(
    @PrimaryKey val productId: String,
    val productName: String,
    val productImageUrl: String? = null,
    val unit: String = "",
    val unitPriceInr: Double,
    val quantity: Int,
    val addedAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "wishlist_items")
data class WishlistItemEntity(
    @PrimaryKey val productId: String,
    val productName: String,
    val productImageUrl: String? = null,
    val categoryName: String,
    val priceInr: Double,
    val unit: String = "",
    val inStock: Boolean = true,
    val addedAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "orders")
data class OrderEntity(
    @PrimaryKey val orderId: String,
    val customerName: String,
    val customerPhone: String,
    val deliveryAddress: String,
    val notes: String = "",
    val subtotalInr: Double,
    val rewardsUsedInr: Double = 0.0,
    val totalPayableInr: Double,
    val status: String,
    val statusUpdatedAtMillis: Long,
    val createdAtMillis: Long,
    val syncedWithBackend: Boolean = false,
    val backendMessage: String = "",
    val deliveryChargeInr: Double = 20.0,
    val deliveryArea: String = "",
    val paymentMethod: String = "Cash on Delivery",
    val housePhotoUri: String = "",
    val cancellationReason: String = ""
)

@Entity(
    tableName = "order_items",
    foreignKeys = [
        ForeignKey(
            entity = OrderEntity::class,
            parentColumns = ["orderId"],
            childColumns = ["orderId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("orderId")]
)
data class OrderItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val orderId: String,
    val productId: String,
    val productName: String,
    val unit: String = "",
    val unitPriceInr: Double,
    val quantity: Int
)

@Entity(tableName = "demand_requests")
data class DemandRequestEntity(
    @PrimaryKey val requestId: String,
    val itemName: String,
    val categoryName: String,
    val preferredPriceInr: Double? = null,
    val quantityNote: String = "",
    val details: String = "",
    val status: String = "Submitted",
    val createdAtMillis: Long = System.currentTimeMillis(),
    val syncedWithBackend: Boolean = false
)

@Entity(tableName = "reward_transactions")
data class RewardTransactionEntity(
    @PrimaryKey val txId: String,
    val title: String,
    val pointsDelta: Int,
    val rupeeValue: Double,
    val type: String,
    val createdAtMillis: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "reviews",
    indices = [Index("productId")]
)
data class ReviewEntity(
    @PrimaryKey val reviewId: String,
    val productId: String,
    val productName: String,
    val customerName: String,
    val rating: Int,
    val comment: String,
    val isApproved: Boolean = true,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val syncedWithBackend: Boolean = false
)

@Entity(tableName = "delivery_areas")
data class DeliveryAreaEntity(
    @PrimaryKey val areaId: String,
    val name: String,
    val isActive: Boolean = true,
    val sortOrder: Int = 0
)
