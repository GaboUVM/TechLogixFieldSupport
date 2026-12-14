package com.techlogix.fieldsupport.data.repository

import com.techlogix.fieldsupport.data.local.OrderStatus
import com.techlogix.fieldsupport.data.local.ServiceOrderDao
import com.techlogix.fieldsupport.data.local.ServiceOrderEntity
import com.techlogix.fieldsupport.data.local.UserPreferencesManager
import com.techlogix.fieldsupport.data.local.UserSession
import com.techlogix.fieldsupport.data.remote.AiDiagnosisResult
import com.techlogix.fieldsupport.data.remote.AiDiagnosisService
import com.techlogix.fieldsupport.data.remote.CloudSyncResult
import com.techlogix.fieldsupport.data.remote.FirebaseCloudService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class FieldSupportRepository(
    private val dao: ServiceOrderDao,
    private val preferences: UserPreferencesManager,
    private val cloudService: FirebaseCloudService,
    private val aiDiagnosisService: AiDiagnosisService
) {

    val assignedOrders: Flow<List<ServiceOrderEntity>> = dao.observeAssignedOrders()
    val completedOrders: Flow<List<ServiceOrderEntity>> = dao.observeCompletedOrders()
    val pendingSyncCount: Flow<Int> = dao.observePendingSyncCount()
    val isDarkMode: StateFlow<Boolean> = preferences.isDarkMode
    val userSession: StateFlow<UserSession> = preferences.session

    suspend fun ensureSeedData() = withContext(Dispatchers.IO) {
        if (dao.countAll() > 0) return@withContext

        val now = System.currentTimeMillis()
        val seedOrders = listOf(
            // Assigned orders (HomeScreen)
            ServiceOrderEntity(
                folio = "OT-2048",
                title = "Mantenimiento de red",
                client = "Hospital San Rafael",
                schedule = "09:00 - 10:30",
                equipment = "Switch Cisco - Piso 2",
                status = OrderStatus.IN_PROGRESS,
                isSynced = true,
                updatedAtMillis = now - 1_000L
            ),
            ServiceOrderEntity(
                folio = "OT-2049",
                title = "Diagnóstico de impresora",
                client = "Grupo Albor - Sucursal Norte",
                schedule = "11:00 - 12:00",
                equipment = "HP LaserJet - Recepción",
                status = OrderStatus.ASSIGNED,
                isSynced = true,
                updatedAtMillis = now - 2_000L
            ),
            ServiceOrderEntity(
                folio = "OT-2050",
                title = "Instalación de punto de acceso",
                client = "Logística del Centro",
                schedule = "14:00 - 15:30",
                equipment = "Ubiquiti AP - Almacén B",
                status = OrderStatus.ASSIGNED,
                isSynced = true,
                updatedAtMillis = now - 3_000L
            ),
            // Completed orders (HistoryScreen)
            ServiceOrderEntity(
                folio = "OT-2048",
                title = "Mantenimiento de red",
                client = "Hospital San Rafael",
                schedule = "09:00 - 10:30",
                equipment = "Switch Cisco - Piso 2",
                status = OrderStatus.COMPLETED,
                completedDateLabel = "Hoy - 09:38",
                workDescription = "Mantenimiento preventivo de puertos SFP/RJ45, verificación de VLAN hospitalaria y prueba de enlace redundante.",
                photoCount = 2,
                gpsCoordinates = "19.4326, -99.1332",
                hasSignature = true,
                isSynced = true,
                updatedAtMillis = now - 60_000L
            ),
            ServiceOrderEntity(
                folio = "OT-2041",
                title = "Reemplazo de disco SSD",
                client = "Grupo Albor - Sede Central",
                schedule = "15:00 - 16:30",
                equipment = "Workstation Dell OptiPlex",
                status = OrderStatus.COMPLETED,
                completedDateLabel = "02 nov - 16:20",
                workDescription = "Sustitución de SSD NVMe de 512 GB, clonación de imagen corporativa y verificación de cifrado BitLocker.",
                photoCount = 3,
                gpsCoordinates = "19.4284, -99.1676",
                hasSignature = true,
                isSynced = true,
                updatedAtMillis = now - 86_400_000L
            ),
            ServiceOrderEntity(
                folio = "OT-2036",
                title = "Configuración de router",
                client = "Logística del Centro",
                schedule = "10:30 - 12:00",
                equipment = "Router MikroTik RB4011",
                status = OrderStatus.COMPLETED,
                completedDateLabel = "02 nov - 11:45",
                workDescription = "Ajuste de políticas VPN IPsec, failover de ISP secundario y monitoreo SNMP.",
                photoCount = 1,
                gpsCoordinates = "19.4012, -99.1520",
                hasSignature = true,
                isSynced = true,
                updatedAtMillis = now - 90_000_000L
            )
        )
        dao.insertAll(seedOrders)
    }

    suspend fun login(email: String, password: String): Result<UserSession> =
        withContext(Dispatchers.IO) {
            val result = cloudService.authenticate(email, password)
            if (result.success) {
                preferences.saveSession(
                    name = result.displayName,
                    email = result.email,
                    token = result.token,
                    authProvider = result.providerLabel
                )
                ensureSeedData()
                Result.success(preferences.session.value)
            } else {
                Result.failure(IllegalStateException("No fue posible iniciar sesión."))
            }
        }

    fun logout() {
        cloudService.signOut()
        preferences.clearSession()
    }

    fun setDarkMode(enabled: Boolean) {
        preferences.setDarkMode(enabled)
    }

    fun getLocalStorageBytes(): Long = preferences.calculateLocalStorageBytes()

    suspend fun generateAiSummary(
        folio: String,
        serviceTitle: String,
        clientName: String,
        equipment: String,
        rawNotes: String
    ): AiDiagnosisResult {
        return aiDiagnosisService.generateTechnicalSummary(
            folio = folio,
            serviceTitle = serviceTitle,
            clientName = clientName,
            equipment = equipment,
            rawNotes = rawNotes
        )
    }

    suspend fun saveServiceReport(
        folio: String,
        title: String,
        client: String,
        equipment: String,
        workDescription: String,
        aiDiagnosisSummary: String,
        photoCount: Int,
        photoLabels: List<String>,
        gpsCoordinates: String,
        hasSignature: Boolean
    ): ServiceOrderEntity = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val timeFormat = SimpleDateFormat("HH:mm", Locale.getDefault())
        val dateLabel = "Hoy - ${timeFormat.format(Date(now))}"

        // If an active order matches this folio, update its status to IN_PROGRESS / reflect latest update
        val activeOrder = dao.getActiveByFolio(folio)
        if (activeOrder != null && activeOrder.status == OrderStatus.ASSIGNED) {
            dao.update(
                activeOrder.copy(
                    status = OrderStatus.IN_PROGRESS,
                    updatedAtMillis = now
                )
            )
        }

        val completedReport = ServiceOrderEntity(
            folio = folio.ifBlank { generateNewFolio() },
            title = title.ifBlank { "Servicio técnico en campo" },
            client = client.ifBlank { "Cliente Corporativo" },
            schedule = activeOrder?.schedule ?: "En sitio",
            equipment = equipment.ifBlank { activeOrder?.equipment ?: "Equipo TI" },
            status = OrderStatus.COMPLETED,
            completedDateLabel = dateLabel,
            workDescription = workDescription.trim(),
            aiDiagnosisSummary = aiDiagnosisSummary.trim(),
            photoCount = photoCount,
            photoLabels = photoLabels.joinToString("|"),
            gpsCoordinates = gpsCoordinates.trim(),
            hasSignature = hasSignature,
            isSynced = false, // Saved locally offline-first; synced via "Sincronizar Ahora"
            updatedAtMillis = now
        )
        val insertedId = dao.insert(completedReport)
        completedReport.copy(id = insertedId)
    }

    suspend fun syncPendingReports(): CloudSyncResult = withContext(Dispatchers.IO) {
        val pending = dao.getPendingSyncReports()
        val syncResult = cloudService.syncPendingReports(pending)
        if (syncResult.syncedIds.isNotEmpty()) {
            dao.markSynced(syncResult.syncedIds, System.currentTimeMillis())
        }
        syncResult
    }

    suspend fun deleteLocalReport(reportId: Long) = withContext(Dispatchers.IO) {
        dao.deleteById(reportId)
    }

    private fun generateNewFolio(): String {
        val suffix = (2051..2999).random()
        return "OT-$suffix"
    }
}
