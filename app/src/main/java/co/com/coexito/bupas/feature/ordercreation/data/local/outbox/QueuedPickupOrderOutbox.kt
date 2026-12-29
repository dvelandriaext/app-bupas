package co.com.coexito.bupas.feature.ordercreation.data.local.outbox

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Entity(
    tableName = "queued_pickup_orders",
    indices = [
        Index(value = ["status"]),
        Index(value = ["createdAtEpochMs"])
    ]
)
data class QueuedPickupOrderEntity(
    @PrimaryKey
    val idempotencyKey: String,
    val customerNit: String,
    val customerName: String,
    val addressSummary: String,
    val cediName: String,
    val sellerDisplay: String,
    val classificationCode: String,
    val devolutionDescription: String,
    val orderTypeOmDescription: String,
    val totalUnits: Int,
    val estimatedWeightKg: Double,
    val estimatedValue: Double,
    val payloadJson: String,
    val status: String,
    val retryCount: Int,
    val lastErrorMessage: String?,
    val createdAtEpochMs: Long,
    val updatedAtEpochMs: Long,
    val createdOrderId: Long?,
    val createdSourceOrder: String?
)

@Dao
interface QueuedPickupOrderDao {

    @Query("SELECT * FROM queued_pickup_orders ORDER BY createdAtEpochMs DESC")
    fun observeAll(): Flow<List<QueuedPickupOrderEntity>>

    @Query("SELECT * FROM queued_pickup_orders WHERE status IN ('PENDING', 'ERROR') ORDER BY createdAtEpochMs ASC")
    suspend fun getPendingOrError(): List<QueuedPickupOrderEntity>

    @Query("SELECT * FROM queued_pickup_orders WHERE idempotencyKey = :idempotencyKey LIMIT 1")
    suspend fun getByKey(idempotencyKey: String): QueuedPickupOrderEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: QueuedPickupOrderEntity)

    @Query("DELETE FROM queued_pickup_orders WHERE idempotencyKey = :idempotencyKey")
    suspend fun deleteByKey(idempotencyKey: String)
}
