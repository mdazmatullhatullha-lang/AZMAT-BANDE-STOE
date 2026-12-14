package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        CategoryEntity::class,
        ProductEntity::class,
        CartItemEntity::class,
        WishlistItemEntity::class,
        OrderEntity::class,
        OrderItemEntity::class,
        DemandRequestEntity::class,
        RewardTransactionEntity::class,
        ReviewEntity::class,
        DeliveryAreaEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class StoreDatabase : RoomDatabase() {
    abstract fun storeDao(): StoreDao

    companion object {
        @Volatile
        private var INSTANCE: StoreDatabase? = null

        val DEFAULT_DELIVERY_AREAS = listOf(
            "area_lb_nagar" to "LB Nagar",
            "area_vanasthalipuram" to "Vanasthalipuram",
            "area_hayathnagar" to "Hayathnagar",
            "area_hasthinapuram" to "Hasthinapuram",
            "area_ntr_nagar" to "NTR Nagar",
            "area_auto_nagar" to "Auto Nagar",
            "area_saroornagar" to "Saroornagar",
            "area_kothapet" to "Kothapet",
            "area_dilsukhnagar" to "Dilsukhnagar",
            "area_nearby_lb_nagar" to "Nearby LB Nagar Colonies"
        )

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // Non-destructive column additions preserving all existing orders
                db.execSQL("ALTER TABLE orders ADD COLUMN deliveryChargeInr REAL NOT NULL DEFAULT 20.0")
                db.execSQL("ALTER TABLE orders ADD COLUMN deliveryArea TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE orders ADD COLUMN paymentMethod TEXT NOT NULL DEFAULT 'Cash on Delivery'")
                db.execSQL("ALTER TABLE orders ADD COLUMN housePhotoUri TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE orders ADD COLUMN cancellationReason TEXT NOT NULL DEFAULT ''")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS reviews (
                        reviewId TEXT NOT NULL PRIMARY KEY,
                        productId TEXT NOT NULL,
                        productName TEXT NOT NULL,
                        customerName TEXT NOT NULL,
                        rating INTEGER NOT NULL,
                        comment TEXT NOT NULL,
                        isApproved INTEGER NOT NULL DEFAULT 1,
                        createdAtMillis INTEGER NOT NULL,
                        syncedWithBackend INTEGER NOT NULL DEFAULT 0
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_reviews_productId ON reviews(productId)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS delivery_areas (
                        areaId TEXT NOT NULL PRIMARY KEY,
                        name TEXT NOT NULL,
                        isActive INTEGER NOT NULL DEFAULT 1,
                        sortOrder INTEGER NOT NULL DEFAULT 0
                    )
                    """.trimIndent()
                )

                seedDefaultDeliveryAreas(db)
            }
        }

        private fun seedDefaultDeliveryAreas(db: SupportSQLiteDatabase) {
            DEFAULT_DELIVERY_AREAS.forEachIndexed { index, (id, name) ->
                db.execSQL(
                    "INSERT OR IGNORE INTO delivery_areas (areaId, name, isActive, sortOrder) VALUES (?, ?, 1, ?)",
                    arrayOf<Any>(id, name, index)
                )
            }
        }

        fun getInstance(context: Context): StoreDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    StoreDatabase::class.java,
                    "azmat_bandi_store.db"
                )
                    .addMigrations(MIGRATION_1_2)
                    .addCallback(object : Callback() {
                        override fun onCreate(db: SupportSQLiteDatabase) {
                            super.onCreate(db)
                            seedDefaultDeliveryAreas(db)
                        }
                    })
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
