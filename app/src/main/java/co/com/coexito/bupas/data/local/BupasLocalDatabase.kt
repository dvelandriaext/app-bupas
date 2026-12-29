package co.com.coexito.bupas.data.local

import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import co.com.coexito.bupas.feature.ordercreation.data.local.outbox.QueuedPickupOrderDao
import co.com.coexito.bupas.feature.ordercreation.data.local.outbox.QueuedPickupOrderEntity
import co.com.coexito.bupas.data.local.sync.CommercialCatalogDao
import co.com.coexito.bupas.data.local.sync.CustomerSyncDao
import co.com.coexito.bupas.data.local.sync.PricingSyncDao
import co.com.coexito.bupas.data.local.sync.SyncBranchEntity
import co.com.coexito.bupas.data.local.sync.SyncClassificationTypeEntity
import co.com.coexito.bupas.data.local.sync.SyncCustomerEntity
import co.com.coexito.bupas.data.local.sync.SyncCustomerSellerEntity
import co.com.coexito.bupas.data.local.sync.SyncDevolutionTypeEntity
import co.com.coexito.bupas.data.local.sync.SyncMetadataDao
import co.com.coexito.bupas.data.local.sync.SyncOrderTypeEntity
import co.com.coexito.bupas.data.local.sync.SyncPickupAddressEntity
import co.com.coexito.bupas.data.local.sync.SyncPriceListEntity
import co.com.coexito.bupas.data.local.sync.SyncReferenceEntity
import co.com.coexito.bupas.data.local.sync.SyncReferencePriceListEntity
import co.com.coexito.bupas.data.local.sync.SyncResourceStateEntity

@Entity(
    tableName = "cached_orders",
    indices = [
        Index(value = ["fechaRecoleccion"]),
        Index(value = ["estado"]),
        Index(value = ["nitCliente"]),
        Index(value = ["syncGenerationId"])
    ]
)
data class CachedOrderEntity(
    @PrimaryKey
    val numeroSolicitud: String,
    val orderJson: String,
    val updatedAtEpochMs: Long,
    val fechaRecoleccion: String = "",
    val estado: String = "",
    val nitCliente: String = "",
    val syncGenerationId: String = ""
)

@Entity(tableName = "field_collection_drafts")
data class FieldCollectionDraftEntity(
    @PrimaryKey
    val numeroSolicitud: String,
    val draftJson: String,
    val pendingSync: Boolean,
    val updatedAtEpochMs: Long
)

@Entity(tableName = "cached_client_price_lists")
data class CachedClientPriceListEntity(
    @PrimaryKey
    val nitCliente: String,
    val priceListJson: String,
    val updatedAtEpochMs: Long
)

@Dao
interface FieldCollectionDraftDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCachedOrder(entity: CachedOrderEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCachedOrders(entities: List<CachedOrderEntity>)

    @Query("SELECT * FROM cached_orders WHERE UPPER(numeroSolicitud) = UPPER(:numeroSolicitud) LIMIT 1")
    suspend fun getCachedOrder(numeroSolicitud: String): CachedOrderEntity?

    @Query("SELECT * FROM cached_orders ORDER BY fechaRecoleccion DESC, updatedAtEpochMs DESC")
    suspend fun getAllCachedOrders(): List<CachedOrderEntity>

    @Query(
        """
        DELETE FROM cached_orders
        WHERE syncGenerationId != :generationId
          AND UPPER(numeroSolicitud) NOT IN (
              SELECT UPPER(numeroSolicitud) FROM field_collection_drafts WHERE pendingSync = 1
          )
        """
    )
    suspend fun deleteStaleOrdersProtectingDrafts(generationId: String)

    @Query(
        """
        DELETE FROM cached_orders
        WHERE UPPER(numeroSolicitud) NOT IN (
            SELECT UPPER(numeroSolicitud) FROM field_collection_drafts WHERE pendingSync = 1
        )
        """
    )
    suspend fun clearCachedOrdersProtectingDrafts()

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDraft(entity: FieldCollectionDraftEntity)

    @Query("SELECT * FROM field_collection_drafts WHERE UPPER(numeroSolicitud) = UPPER(:numeroSolicitud) LIMIT 1")
    suspend fun getDraft(numeroSolicitud: String): FieldCollectionDraftEntity?

    @Query("SELECT * FROM field_collection_drafts WHERE pendingSync = 1 ORDER BY updatedAtEpochMs ASC")
    suspend fun getAllPendingDrafts(): List<FieldCollectionDraftEntity>

    @Query("DELETE FROM field_collection_drafts WHERE UPPER(numeroSolicitud) = UPPER(:numeroSolicitud)")
    suspend fun deleteDraft(numeroSolicitud: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertClientPriceList(entity: CachedClientPriceListEntity)

    @Query("SELECT * FROM cached_client_price_lists WHERE nitCliente = :nitCliente LIMIT 1")
    suspend fun getClientPriceList(nitCliente: String): CachedClientPriceListEntity?

    @Query("DELETE FROM cached_client_price_lists")
    suspend fun clearClientPriceLists()
}

@Database(
    entities = [
        CachedOrderEntity::class,
        FieldCollectionDraftEntity::class,
        CachedClientPriceListEntity::class,
        SyncResourceStateEntity::class,
        SyncBranchEntity::class,
        SyncClassificationTypeEntity::class,
        SyncOrderTypeEntity::class,
        SyncDevolutionTypeEntity::class,
        SyncCustomerEntity::class,
        SyncCustomerSellerEntity::class,
        SyncPickupAddressEntity::class,
        SyncPriceListEntity::class,
        SyncReferenceEntity::class,
        SyncReferencePriceListEntity::class,
        QueuedPickupOrderEntity::class
    ],
    version = 3,
    exportSchema = true
)
abstract class BupasDatabase : RoomDatabase() {
    abstract fun fieldCollectionDraftDao(): FieldCollectionDraftDao
    abstract fun syncMetadataDao(): SyncMetadataDao
    abstract fun commercialCatalogDao(): CommercialCatalogDao
    abstract fun customerSyncDao(): CustomerSyncDao
    abstract fun pricingSyncDao(): PricingSyncDao
    abstract fun queuedPickupOrderDao(): QueuedPickupOrderDao

    companion object {
        const val DATABASE_NAME = "bupas_local.db"

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE cached_orders ADD COLUMN fechaRecoleccion TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE cached_orders ADD COLUMN estado TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE cached_orders ADD COLUMN nitCliente TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE cached_orders ADD COLUMN syncGenerationId TEXT NOT NULL DEFAULT ''")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_cached_orders_fechaRecoleccion ON cached_orders (fechaRecoleccion)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_cached_orders_estado ON cached_orders (estado)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_cached_orders_nitCliente ON cached_orders (nitCliente)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_cached_orders_syncGenerationId ON cached_orders (syncGenerationId)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS sync_resource_state (
                        ownerUsername TEXT NOT NULL,
                        resourceName TEXT NOT NULL,
                        status TEXT NOT NULL,
                        manifestGeneratedAt TEXT NOT NULL,
                        syncGenerationId TEXT NOT NULL,
                        lastCompletedPage INTEGER NOT NULL,
                        totalPages INTEGER NOT NULL,
                        totalElements INTEGER NOT NULL,
                        syncedItems INTEGER NOT NULL,
                        lastSyncedAtEpochMs INTEGER NOT NULL,
                        errorMessage TEXT,
                        PRIMARY KEY(ownerUsername, resourceName)
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_sync_resource_state_ownerUsername ON sync_resource_state (ownerUsername)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_sync_resource_state_status ON sync_resource_state (status)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS sync_branches (
                        id INTEGER NOT NULL PRIMARY KEY,
                        code TEXT NOT NULL,
                        branchName TEXT NOT NULL,
                        organizationCode TEXT NOT NULL,
                        regionalCode TEXT NOT NULL,
                        cityCode TEXT NOT NULL,
                        subInventory TEXT NOT NULL,
                        branchType TEXT NOT NULL,
                        status TEXT NOT NULL,
                        syncGenerationId TEXT NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_sync_branches_code ON sync_branches (code)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_sync_branches_branchName ON sync_branches (branchName)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_sync_branches_syncGenerationId ON sync_branches (syncGenerationId)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS sync_classification_types (
                        classificationTypeId INTEGER NOT NULL PRIMARY KEY,
                        code TEXT NOT NULL,
                        name TEXT NOT NULL,
                        description TEXT NOT NULL,
                        actaPrefix TEXT NOT NULL,
                        defaultForRole INTEGER NOT NULL,
                        allowChange INTEGER NOT NULL,
                        changeInfoMessage TEXT,
                        syncGenerationId TEXT NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_sync_classification_types_defaultForRole ON sync_classification_types (defaultForRole)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_sync_classification_types_code ON sync_classification_types (code)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_sync_classification_types_syncGenerationId ON sync_classification_types (syncGenerationId)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS sync_order_types (
                        orderTypeOmId INTEGER NOT NULL PRIMARY KEY,
                        code TEXT NOT NULL,
                        description TEXT NOT NULL,
                        syncGenerationId TEXT NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_sync_order_types_code ON sync_order_types (code)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_sync_order_types_syncGenerationId ON sync_order_types (syncGenerationId)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS sync_devolution_types (
                        devolutionTypeId INTEGER NOT NULL PRIMARY KEY,
                        code TEXT NOT NULL,
                        description TEXT NOT NULL,
                        syncGenerationId TEXT NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_sync_devolution_types_code ON sync_devolution_types (code)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_sync_devolution_types_syncGenerationId ON sync_devolution_types (syncGenerationId)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS sync_customers (
                        clientId INTEGER NOT NULL PRIMARY KEY,
                        nit TEXT NOT NULL,
                        businessName TEXT NOT NULL,
                        partySiteName TEXT NOT NULL,
                        customerLabel TEXT NOT NULL,
                        facturationAccount TEXT NOT NULL,
                        address TEXT NOT NULL,
                        city TEXT NOT NULL,
                        departament TEXT NOT NULL,
                        email TEXT NOT NULL,
                        sellerId INTEGER,
                        sellerCode TEXT NOT NULL,
                        sellerName TEXT NOT NULL,
                        priceListId INTEGER,
                        priceListDescription TEXT NOT NULL,
                        specialPrice TEXT NOT NULL,
                        initialCediId INTEGER,
                        syncGenerationId TEXT NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_sync_customers_nit ON sync_customers (nit)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_sync_customers_businessName ON sync_customers (businessName)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_sync_customers_priceListId ON sync_customers (priceListId)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_sync_customers_sellerId ON sync_customers (sellerId)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_sync_customers_syncGenerationId ON sync_customers (syncGenerationId)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS sync_customer_sellers (
                        customerNit TEXT NOT NULL,
                        sellerId INTEGER NOT NULL,
                        sellerCode TEXT NOT NULL,
                        sellerName TEXT NOT NULL,
                        email TEXT NOT NULL,
                        branchCode TEXT NOT NULL,
                        branchName TEXT NOT NULL,
                        syncGenerationId TEXT NOT NULL,
                        PRIMARY KEY(customerNit, sellerId)
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_sync_customer_sellers_customerNit ON sync_customer_sellers (customerNit)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_sync_customer_sellers_sellerId ON sync_customer_sellers (sellerId)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_sync_customer_sellers_syncGenerationId ON sync_customer_sellers (syncGenerationId)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS sync_pickup_addresses (
                        addressKey TEXT NOT NULL PRIMARY KEY,
                        customerErpId INTEGER,
                        bupasAddressId INTEGER,
                        addressSource TEXT NOT NULL,
                        nit TEXT NOT NULL,
                        businessName TEXT NOT NULL,
                        departmentId INTEGER,
                        departmentName TEXT NOT NULL,
                        cityId INTEGER,
                        cityName TEXT NOT NULL,
                        address TEXT NOT NULL,
                        billingAccount TEXT NOT NULL,
                        primaryEmail TEXT NOT NULL,
                        alternateEmail TEXT,
                        cediId INTEGER,
                        cediCode TEXT NOT NULL,
                        cediName TEXT NOT NULL,
                        customerBranchId INTEGER,
                        customerBranchCode TEXT NOT NULL,
                        latitude TEXT,
                        longitude TEXT,
                        locationObservations TEXT,
                        syncStatus TEXT,
                        pendingSync INTEGER NOT NULL,
                        syncMessage TEXT,
                        syncGenerationId TEXT NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_sync_pickup_addresses_nit ON sync_pickup_addresses (nit)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_sync_pickup_addresses_customerErpId ON sync_pickup_addresses (customerErpId)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_sync_pickup_addresses_cityName ON sync_pickup_addresses (cityName)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_sync_pickup_addresses_syncGenerationId ON sync_pickup_addresses (syncGenerationId)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS sync_price_lists (
                        id INTEGER NOT NULL PRIMARY KEY,
                        description TEXT NOT NULL,
                        specialPrice TEXT NOT NULL,
                        status TEXT NOT NULL,
                        syncGenerationId TEXT NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_sync_price_lists_specialPrice ON sync_price_lists (specialPrice)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_sync_price_lists_syncGenerationId ON sync_price_lists (syncGenerationId)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS sync_references (
                        referenceId INTEGER NOT NULL PRIMARY KEY,
                        referenceCode TEXT NOT NULL,
                        description TEXT NOT NULL,
                        unitMeasure TEXT NOT NULL,
                        bupasType TEXT NOT NULL,
                        bupaModality TEXT NOT NULL,
                        bupasGroup TEXT NOT NULL,
                        initialQuantity INTEGER NOT NULL,
                        unitWeight REAL NOT NULL,
                        unitPurchaseValue REAL,
                        imageUrl TEXT,
                        syncGenerationId TEXT NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_sync_references_referenceCode ON sync_references (referenceCode)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_sync_references_bupasGroup ON sync_references (bupasGroup)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_sync_references_description ON sync_references (description)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_sync_references_syncGenerationId ON sync_references (syncGenerationId)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS sync_reference_price_lists (
                        id INTEGER NOT NULL PRIMARY KEY,
                        referenceId INTEGER NOT NULL,
                        referenceCode TEXT NOT NULL,
                        referenceDescription TEXT NOT NULL,
                        priceListId INTEGER NOT NULL,
                        priceListDescription TEXT NOT NULL,
                        price REAL NOT NULL,
                        previousPrice REAL,
                        status TEXT NOT NULL,
                        syncGenerationId TEXT NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_sync_reference_price_lists_priceListId_referenceId ON sync_reference_price_lists (priceListId, referenceId)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_sync_reference_price_lists_referenceCode ON sync_reference_price_lists (referenceCode)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_sync_reference_price_lists_syncGenerationId ON sync_reference_price_lists (syncGenerationId)")
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS queued_pickup_orders (
                        idempotencyKey TEXT NOT NULL PRIMARY KEY,
                        customerNit TEXT NOT NULL,
                        customerName TEXT NOT NULL,
                        addressSummary TEXT NOT NULL,
                        cediName TEXT NOT NULL,
                        sellerDisplay TEXT NOT NULL,
                        classificationCode TEXT NOT NULL,
                        devolutionDescription TEXT NOT NULL,
                        orderTypeOmDescription TEXT NOT NULL,
                        totalUnits INTEGER NOT NULL,
                        estimatedWeightKg REAL NOT NULL,
                        estimatedValue REAL NOT NULL,
                        payloadJson TEXT NOT NULL,
                        status TEXT NOT NULL,
                        retryCount INTEGER NOT NULL,
                        lastErrorMessage TEXT,
                        createdAtEpochMs INTEGER NOT NULL,
                        updatedAtEpochMs INTEGER NOT NULL,
                        createdOrderId INTEGER,
                        createdSourceOrder TEXT
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_queued_pickup_orders_status ON queued_pickup_orders (status)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_queued_pickup_orders_createdAtEpochMs ON queued_pickup_orders (createdAtEpochMs)")
            }
        }

        /**
         * Migraciones incrementales versionadas. Al agregar una versión nueva,
         * añada aquí su [Migration] en lugar de recurrir a migraciones destructivas.
         */
        val MIGRATIONS: Array<Migration> = arrayOf(MIGRATION_1_2, MIGRATION_2_3)
    }
}
