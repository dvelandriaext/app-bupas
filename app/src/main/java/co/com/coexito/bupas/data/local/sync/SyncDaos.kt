package co.com.coexito.bupas.data.local.sync

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface SyncMetadataDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertResourceState(entity: SyncResourceStateEntity)

    @Query("SELECT * FROM sync_resource_state WHERE UPPER(ownerUsername) = UPPER(:username)")
    fun observeResourceStates(username: String): Flow<List<SyncResourceStateEntity>>

    @Query("SELECT * FROM sync_resource_state WHERE UPPER(ownerUsername) = UPPER(:username)")
    suspend fun getResourceStates(username: String): List<SyncResourceStateEntity>

    @Query(
        """
        SELECT * FROM sync_resource_state
        WHERE UPPER(ownerUsername) = UPPER(:username) AND resourceName = :resourceName
        LIMIT 1
        """
    )
    suspend fun getResourceState(username: String, resourceName: String): SyncResourceStateEntity?

    @Query("SELECT DISTINCT ownerUsername FROM sync_resource_state")
    suspend fun getRecordedOwners(): List<String>

    @Query("DELETE FROM sync_resource_state")
    suspend fun clearAllMetadata()
}

@Dao
interface CommercialCatalogDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertBranches(entities: List<SyncBranchEntity>)

    @Query("DELETE FROM sync_branches WHERE syncGenerationId != :generationId")
    suspend fun deleteStaleBranches(generationId: String)

    @Query("DELETE FROM sync_branches")
    suspend fun clearBranches()

    @Query("SELECT * FROM sync_branches ORDER BY code ASC, id ASC")
    suspend fun getAllBranches(): List<SyncBranchEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertClassificationTypes(entities: List<SyncClassificationTypeEntity>)

    @Query("DELETE FROM sync_classification_types WHERE syncGenerationId != :generationId")
    suspend fun deleteStaleClassificationTypes(generationId: String)

    @Query("DELETE FROM sync_classification_types")
    suspend fun clearClassificationTypes()

    @Query("SELECT * FROM sync_classification_types ORDER BY defaultForRole DESC, classificationTypeId ASC")
    suspend fun getAllClassificationTypes(): List<SyncClassificationTypeEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertOrderTypes(entities: List<SyncOrderTypeEntity>)

    @Query("DELETE FROM sync_order_types WHERE syncGenerationId != :generationId")
    suspend fun deleteStaleOrderTypes(generationId: String)

    @Query("DELETE FROM sync_order_types")
    suspend fun clearOrderTypes()

    @Query("SELECT * FROM sync_order_types ORDER BY code ASC, orderTypeOmId ASC")
    suspend fun getAllOrderTypes(): List<SyncOrderTypeEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDevolutionTypes(entities: List<SyncDevolutionTypeEntity>)

    @Query("DELETE FROM sync_devolution_types WHERE syncGenerationId != :generationId")
    suspend fun deleteStaleDevolutionTypes(generationId: String)

    @Query("DELETE FROM sync_devolution_types")
    suspend fun clearDevolutionTypes()

    @Query("SELECT * FROM sync_devolution_types ORDER BY devolutionTypeId ASC")
    suspend fun getAllDevolutionTypes(): List<SyncDevolutionTypeEntity>
}

@Dao
interface CustomerSyncDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCustomers(entities: List<SyncCustomerEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCustomerSellers(entities: List<SyncCustomerSellerEntity>)

    @Query("DELETE FROM sync_customers WHERE syncGenerationId != :generationId")
    suspend fun deleteStaleCustomers(generationId: String)

    @Query("DELETE FROM sync_customer_sellers WHERE syncGenerationId != :generationId")
    suspend fun deleteStaleCustomerSellers(generationId: String)

    @Query("DELETE FROM sync_customers")
    suspend fun clearCustomers()

    @Query("DELETE FROM sync_customer_sellers")
    suspend fun clearCustomerSellers()

    @Query(
        """
        SELECT * FROM sync_customers
        WHERE :query = ''
           OR nit LIKE '%' || :query || '%'
           OR businessName LIKE '%' || :query || '%'
           OR customerLabel LIKE '%' || :query || '%'
        ORDER BY businessName ASC, nit ASC
        LIMIT :limit
        """
    )
    suspend fun searchCustomers(query: String, limit: Int = 100): List<SyncCustomerEntity>

    @Query("SELECT * FROM sync_customers WHERE UPPER(TRIM(nit)) = UPPER(TRIM(:nit)) LIMIT 1")
    suspend fun findCustomerByNit(nit: String): SyncCustomerEntity?

    @Query("SELECT * FROM sync_customer_sellers WHERE UPPER(TRIM(customerNit)) = UPPER(TRIM(:nit))")
    suspend fun getSellersByNit(nit: String): List<SyncCustomerSellerEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAddresses(entities: List<SyncPickupAddressEntity>)

    @Query("DELETE FROM sync_pickup_addresses WHERE syncGenerationId != :generationId")
    suspend fun deleteStaleAddresses(generationId: String)

    @Query("DELETE FROM sync_pickup_addresses")
    suspend fun clearAddresses()

    @Query(
        """
        SELECT * FROM sync_pickup_addresses
        WHERE UPPER(TRIM(nit)) = UPPER(TRIM(:nit))
        ORDER BY addressSource ASC, customerErpId ASC, bupasAddressId ASC
        """
    )
    suspend fun getAddressesByNit(nit: String): List<SyncPickupAddressEntity>
}

@Dao
interface PricingSyncDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPriceLists(entities: List<SyncPriceListEntity>)

    @Query("DELETE FROM sync_price_lists WHERE syncGenerationId != :generationId")
    suspend fun deleteStalePriceLists(generationId: String)

    @Query("DELETE FROM sync_price_lists")
    suspend fun clearPriceLists()

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertReferences(entities: List<SyncReferenceEntity>)

    @Query("DELETE FROM sync_references WHERE syncGenerationId != :generationId")
    suspend fun deleteStaleReferences(generationId: String)

    @Query("DELETE FROM sync_references")
    suspend fun clearReferences()

    @Query("SELECT * FROM sync_references ORDER BY referenceCode ASC")
    suspend fun getAllReferences(): List<SyncReferenceEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertReferencePriceLists(entities: List<SyncReferencePriceListEntity>)

    @Query("DELETE FROM sync_reference_price_lists WHERE syncGenerationId != :generationId")
    suspend fun deleteStaleReferencePriceLists(generationId: String)

    @Query("DELETE FROM sync_reference_price_lists")
    suspend fun clearReferencePriceLists()

    @Query(
        """
        SELECT r.referenceId AS referenceId,
               r.referenceCode AS referenceCode,
               r.description AS description,
               r.unitMeasure AS unitMeasure,
               r.bupasType AS bupasType,
               r.bupaModality AS bupaModality,
               r.bupasGroup AS bupasGroup,
               r.unitWeight AS unitWeight,
               rpl.price AS unitPurchaseValue,
               r.imageUrl AS imageUrl
        FROM sync_references r
        INNER JOIN sync_reference_price_lists rpl ON rpl.referenceId = r.referenceId
        WHERE rpl.priceListId = :priceListId
          AND rpl.price > 0
        ORDER BY r.referenceCode ASC
        """
    )
    suspend fun getPricedReferencesByPriceListId(priceListId: Long): List<SyncPricedReferenceTuple>

    @Query(
        """
        SELECT r.referenceId AS referenceId,
               r.referenceCode AS referenceCode,
               r.description AS description,
               r.unitMeasure AS unitMeasure,
               r.bupasType AS bupasType,
               r.bupaModality AS bupaModality,
               r.bupasGroup AS bupasGroup,
               r.unitWeight AS unitWeight,
               rpl.price AS unitPurchaseValue,
               r.imageUrl AS imageUrl
        FROM sync_references r
        INNER JOIN sync_reference_price_lists rpl ON rpl.referenceId = r.referenceId
        INNER JOIN sync_customers c ON c.priceListId = rpl.priceListId
        WHERE UPPER(TRIM(c.nit)) = UPPER(TRIM(:nit))
          AND rpl.price > 0
        GROUP BY r.referenceId
        ORDER BY r.referenceCode ASC
        """
    )
    suspend fun getPricedReferencesByCustomerNit(nit: String): List<SyncPricedReferenceTuple>
}
