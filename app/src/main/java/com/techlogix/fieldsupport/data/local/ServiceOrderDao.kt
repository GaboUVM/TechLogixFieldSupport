package com.techlogix.fieldsupport.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface ServiceOrderDao {

    @Query(
        "SELECT * FROM service_orders " +
            "WHERE status IN ('IN_PROGRESS', 'ASSIGNED') " +
            "ORDER BY CASE status WHEN 'IN_PROGRESS' THEN 0 ELSE 1 END, id ASC"
    )
    fun observeAssignedOrders(): Flow<List<ServiceOrderEntity>>

    @Query(
        "SELECT * FROM service_orders " +
            "WHERE status = 'COMPLETED' " +
            "ORDER BY isSynced ASC, updatedAtMillis DESC, id ASC"
    )
    fun observeCompletedOrders(): Flow<List<ServiceOrderEntity>>

    @Query("SELECT * FROM service_orders WHERE status = 'COMPLETED' AND isSynced = 0")
    suspend fun getPendingSyncReports(): List<ServiceOrderEntity>

    @Query("SELECT COUNT(*) FROM service_orders")
    suspend fun countAll(): Int

    @Query("SELECT COUNT(*) FROM service_orders WHERE status = 'COMPLETED' AND isSynced = 0")
    fun observePendingSyncCount(): Flow<Int>

    @Query("SELECT * FROM service_orders WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): ServiceOrderEntity?

    @Query("SELECT * FROM service_orders WHERE folio = :folio AND status != 'COMPLETED' LIMIT 1")
    suspend fun getActiveByFolio(folio: String): ServiceOrderEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(order: ServiceOrderEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(orders: List<ServiceOrderEntity>)

    @Update
    suspend fun update(order: ServiceOrderEntity)

    @Query("UPDATE service_orders SET isSynced = 1, updatedAtMillis = :timestamp WHERE id IN (:ids)")
    suspend fun markSynced(ids: List<Long>, timestamp: Long)

    @Query("DELETE FROM service_orders WHERE id = :id")
    suspend fun deleteById(id: Long)
}
