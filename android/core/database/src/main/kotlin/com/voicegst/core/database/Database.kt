package com.voicegst.core.database

import androidx.room.*
import kotlinx.coroutines.flow.Flow

/** Room is the on-device source of truth (offline-first, implementguide.md §10). */
@Entity(tableName = "products")
data class ProductEntity(
    @PrimaryKey val id: Long,
    val name: String,
    val hsn: String,
    val unit: String,
    val salePrice: Double,
    val gstRate: Double,
)

@Entity(tableName = "invoices")
data class InvoiceEntity(
    @PrimaryKey val clientUuid: String,
    val invoiceNo: String,
    val grandTotal: Double,
    val paymentStatus: String,
    val syncStatus: String, // PENDING | SYNCED
    val createdAt: Long,
)

@Dao
interface ProductDao {
    @Query("SELECT * FROM products ORDER BY name")
    fun observeAll(): Flow<List<ProductEntity>>

    @Query("SELECT * FROM products WHERE name LIKE '%' || :q || '%'")
    suspend fun search(q: String): List<ProductEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(p: ProductEntity)
}

@Dao
interface InvoiceDao {
    @Query("SELECT * FROM invoices ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<InvoiceEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(i: InvoiceEntity)

    @Query("SELECT * FROM invoices WHERE syncStatus = 'PENDING'")
    suspend fun pendingSync(): List<InvoiceEntity>
}

@Database(entities = [ProductEntity::class, InvoiceEntity::class], version = 1, exportSchema = false)
abstract class VoiceGstDatabase : RoomDatabase() {
    abstract fun productDao(): ProductDao
    abstract fun invoiceDao(): InvoiceDao
}
