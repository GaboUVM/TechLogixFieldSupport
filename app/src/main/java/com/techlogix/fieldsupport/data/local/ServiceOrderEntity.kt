package com.techlogix.fieldsupport.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "service_orders")
data class ServiceOrderEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val folio: String,
    val title: String,
    val client: String,
    val schedule: String,
    val equipment: String,
    val status: String, // OrderStatus.IN_PROGRESS, ASSIGNED, COMPLETED
    val completedDateLabel: String = "",
    val workDescription: String = "",
    val aiDiagnosisSummary: String = "",
    val photoCount: Int = 0,
    val photoLabels: String = "",
    val gpsCoordinates: String = "",
    val hasSignature: Boolean = false,
    val isSynced: Boolean = true,
    val updatedAtMillis: Long = System.currentTimeMillis()
)
