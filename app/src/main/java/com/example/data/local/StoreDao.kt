package com.example.data.local

import androidx.room.Dao
import androidx.room.Embedded
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Relation
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

data class OrderWithItems(
    @Embedded val order: OrderEntity,
    @Relation(
        parentColumn = "orderId",
        entityColumn = "orderId"
    )
    val items: List<OrderItemEntity>
)

@Dao
interface StoreDao {

    // --- Categories & Products ---
    @Query("SELECT * FROM categories ORDER BY sortOrder ASC, name ASC")
    fun observeCategories(): Flow<List<CategoryEntity>>

    @Query("SELECT * FROM products ORDER BY name ASC")
    fun observeProducts(): Flow<List<ProductEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCategories(categories: List<CategoryEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCategory(category: CategoryEntity)

    @Query("DELETE FROM categories WHERE id = :categoryId")
    suspend fun deleteCategoryById(categoryId: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProducts(products: List<ProductEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProduct(product: ProductEntity)

    @Query("DELETE FROM products WHERE id = :productId")
    suspend fun deleteProductById(productId: String)

    @Query("UPDATE products SET inStock = :inStock, updatedAtMillis = :updatedAt WHERE id = :productId")
    suspend fun setProductInStock(productId: String, inStock: Boolean, updatedAt: Long)

    @Query("DELETE FROM categories")
    suspend fun clearCategories()

    @Query("DELETE FROM products")
    suspend fun clearProducts()

    @Transaction
    suspend fun replaceCatalog(categories: List<CategoryEntity>, products: List<ProductEntity>) {
        clearProducts()
        clearCategories()
        upsertCategories(categories)
        upsertProducts(products)
    }

    // --- Cart ---
    @Query("SELECT * FROM cart_items ORDER BY addedAtMillis DESC")
    fun observeCartItems(): Flow<List<CartItemEntity>>

    @Query("SELECT * FROM cart_items WHERE productId = :productId LIMIT 1")
    suspend fun getCartItem(productId: String): CartItemEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCartItem(item: CartItemEntity)

    @Query("DELETE FROM cart_items WHERE productId = :productId")
    suspend fun removeCartItem(productId: String)

    @Query("DELETE FROM cart_items")
    suspend fun clearCart()

    // --- Wishlist ---
    @Query("SELECT * FROM wishlist_items ORDER BY addedAtMillis DESC")
    fun observeWishlistItems(): Flow<List<WishlistItemEntity>>

    @Query("SELECT EXISTS(SELECT 1 FROM wishlist_items WHERE productId = :productId)")
    suspend fun isWishlisted(productId: String): Boolean

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWishlistItem(item: WishlistItemEntity)

    @Query("DELETE FROM wishlist_items WHERE productId = :productId")
    suspend fun removeWishlistItem(productId: String)

    // --- Orders & Tracking ---
    @Transaction
    @Query("SELECT * FROM orders ORDER BY createdAtMillis DESC")
    fun observeOrdersWithItems(): Flow<List<OrderWithItems>>

    @Transaction
    @Query("SELECT * FROM orders WHERE orderId = :orderId LIMIT 1")
    fun observeOrderById(orderId: String): Flow<OrderWithItems?>

    @Query("SELECT * FROM orders WHERE orderId = :orderId LIMIT 1")
    suspend fun getOrderSync(orderId: String): OrderEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrder(order: OrderEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrderItems(items: List<OrderItemEntity>)

    @Query(
        "UPDATE orders SET status = :status, statusUpdatedAtMillis = :updatedAt, " +
            "syncedWithBackend = :synced, backendMessage = :message WHERE orderId = :orderId"
    )
    suspend fun updateOrderStatus(
        orderId: String,
        status: String,
        updatedAt: Long,
        synced: Boolean,
        message: String
    )

    @Query(
        "UPDATE orders SET status = 'Cancelled', cancellationReason = :reason, " +
            "statusUpdatedAtMillis = :updatedAt WHERE orderId = :orderId " +
            "AND status IN ('Placed', 'Confirmed')"
    )
    suspend fun cancelOrderIfEligible(
        orderId: String,
        reason: String,
        updatedAt: Long
    ): Int

    @Transaction
    suspend fun placeOrderTransaction(
        order: OrderEntity,
        items: List<OrderItemEntity>,
        rewardTransaction: RewardTransactionEntity?
    ) {
        insertOrder(order)
        insertOrderItems(items)
        if (rewardTransaction != null) {
            insertRewardTransaction(rewardTransaction)
        }
        clearCart()
    }

    // --- Customer Demand ---
    @Query("SELECT * FROM demand_requests ORDER BY createdAtMillis DESC")
    fun observeDemandRequests(): Flow<List<DemandRequestEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDemandRequest(request: DemandRequestEntity)

    // --- Rewards ---
    @Query("SELECT * FROM reward_transactions ORDER BY createdAtMillis DESC")
    fun observeRewardTransactions(): Flow<List<RewardTransactionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRewardTransaction(tx: RewardTransactionEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRewardTransactions(txs: List<RewardTransactionEntity>)

    // --- Customer Reviews ---
    @Query("SELECT * FROM reviews ORDER BY createdAtMillis DESC")
    fun observeAllReviews(): Flow<List<ReviewEntity>>

    @Query("SELECT * FROM reviews WHERE isApproved = 1 ORDER BY createdAtMillis DESC")
    fun observeApprovedReviews(): Flow<List<ReviewEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertReview(review: ReviewEntity)

    @Query("UPDATE reviews SET isApproved = :approved WHERE reviewId = :reviewId")
    suspend fun setReviewApproved(reviewId: String, approved: Boolean)

    @Query("DELETE FROM reviews WHERE reviewId = :reviewId")
    suspend fun deleteReview(reviewId: String)

    // --- Delivery Areas ---
    @Query("SELECT * FROM delivery_areas ORDER BY sortOrder ASC, name ASC")
    fun observeAllDeliveryAreas(): Flow<List<DeliveryAreaEntity>>

    @Query("SELECT * FROM delivery_areas WHERE isActive = 1 ORDER BY sortOrder ASC, name ASC")
    fun observeActiveDeliveryAreas(): Flow<List<DeliveryAreaEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDeliveryArea(area: DeliveryAreaEntity)

    @Query("UPDATE delivery_areas SET isActive = :active WHERE areaId = :areaId")
    suspend fun setDeliveryAreaActive(areaId: String, active: Boolean)

    @Query("DELETE FROM delivery_areas WHERE areaId = :areaId")
    suspend fun deleteDeliveryArea(areaId: String)

    @Query("SELECT COUNT(*) FROM delivery_areas")
    suspend fun countDeliveryAreas(): Int

    @Query("SELECT COUNT(*) FROM products")
    suspend fun countProducts(): Int
}
