package com.techlogix.fieldsupport.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.techlogix.fieldsupport.data.local.OrderStatus
import com.techlogix.fieldsupport.data.local.ServiceOrderEntity
import com.techlogix.fieldsupport.data.local.UserSession
import com.techlogix.fieldsupport.data.repository.FieldSupportRepository
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.Locale

data class ReportTarget(
    val folio: String,
    val title: String,
    val client: String,
    val equipment: String
)

class FieldSupportViewModel(
    private val repository: FieldSupportRepository
) : ViewModel() {

    val isDarkMode: StateFlow<Boolean> = repository.isDarkMode
    val userSession: StateFlow<UserSession> = repository.userSession

    val assignedOrders: StateFlow<List<ServiceOrderEntity>> = repository.assignedOrders
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val completedOrders: StateFlow<List<ServiceOrderEntity>> = repository.completedOrders
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val pendingSyncCount: StateFlow<Int> = repository.pendingSyncCount
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    val filteredAssignedOrders: StateFlow<List<ServiceOrderEntity>> =
        combine(assignedOrders, searchQuery) { orders, query ->
            val q = query.trim().lowercase(Locale.getDefault())
            if (q.isEmpty()) {
                orders
            } else {
                orders.filter { order ->
                    order.folio.lowercase(Locale.getDefault()).contains(q) ||
                        order.client.lowercase(Locale.getDefault()).contains(q) ||
                        order.equipment.lowercase(Locale.getDefault()).contains(q) ||
                        order.title.lowercase(Locale.getDefault()).contains(q)
                }
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val inProgressCount: StateFlow<Int> =
        combine(assignedOrders) { (orders) ->
            orders.count { it.status == OrderStatus.IN_PROGRESS }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 1)

    private val _reportTarget = MutableStateFlow(
        ReportTarget(
            folio = "OT-2048",
            title = "Mantenimiento de red",
            client = "Hospital San Rafael",
            equipment = "Switch Cisco - Piso 2"
        )
    )
    val reportTarget: StateFlow<ReportTarget> = _reportTarget.asStateFlow()

    private val _isLoggingIn = MutableStateFlow(false)
    val isLoggingIn: StateFlow<Boolean> = _isLoggingIn.asStateFlow()

    private val _loginError = MutableStateFlow<String?>(null)
    val loginError: StateFlow<String?> = _loginError.asStateFlow()

    private val _isAiGenerating = MutableStateFlow(false)
    val isAiGenerating: StateFlow<Boolean> = _isAiGenerating.asStateFlow()

    private val _isSyncing = MutableStateFlow(false)
    val isSyncing: StateFlow<Boolean> = _isSyncing.asStateFlow()

    private val _isSavingReport = MutableStateFlow(false)
    val isSavingReport: StateFlow<Boolean> = _isSavingReport.asStateFlow()

    private val _statusBannerMessage = MutableStateFlow<String?>(null)
    val statusBannerMessage: StateFlow<String?> = _statusBannerMessage.asStateFlow()

    private val _localStorageLabel = MutableStateFlow("0 KB")
    val localStorageLabel: StateFlow<String> = _localStorageLabel.asStateFlow()

    init {
        viewModelScope.launch {
            repository.ensureSeedData()
            refreshStorageStats()
        }
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun selectOrderForReport(order: ServiceOrderEntity) {
        _reportTarget.value = ReportTarget(
            folio = order.folio,
            title = order.title,
            client = order.client,
            equipment = order.equipment
        )
    }

    fun selectNewReportTarget() {
        val primary = assignedOrders.value.firstOrNull()
        if (primary != null) {
            selectOrderForReport(primary)
        } else {
            _reportTarget.value = ReportTarget(
                folio = "OT-2048",
                title = "Mantenimiento de red",
                client = "Hospital San Rafael",
                equipment = "Switch Cisco - Piso 2"
            )
        }
    }

    fun login(
        email: String,
        password: String,
        onSuccess: () -> Unit
    ) {
        if (_isLoggingIn.value) return
        val cleanEmail = email.trim()
        if (cleanEmail.isNotEmpty() && !cleanEmail.contains("@")) {
            _loginError.value = "Ingresa un correo corporativo válido (ej. tecnico@techlogix.com)"
            return
        }
        _loginError.value = null
        _isLoggingIn.value = true

        viewModelScope.launch {
            val result = repository.login(
                email = cleanEmail.ifBlank { "tecnico@techlogix.com" },
                password = password.ifBlank { "123456" }
            )
            _isLoggingIn.value = false
            result.onSuccess {
                refreshStorageStats()
                onSuccess()
            }.onFailure { err ->
                _loginError.value = err.message ?: "Error al iniciar sesión"
            }
        }
    }

    fun clearLoginError() {
        _loginError.value = null
    }

    fun logout(onComplete: () -> Unit) {
        repository.logout()
        _searchQuery.value = ""
        onComplete()
    }

    fun toggleDarkMode(enabled: Boolean) {
        repository.setDarkMode(enabled)
    }

    fun requestAiDiagnosis(
        rawNotes: String,
        onGenerated: (text: String, liveGemini: Boolean) -> Unit
    ) {
        if (_isAiGenerating.value) return
        val target = _reportTarget.value
        _isAiGenerating.value = true

        viewModelScope.launch {
            val result = repository.generateAiSummary(
                folio = target.folio,
                serviceTitle = target.title,
                clientName = target.client,
                equipment = target.equipment,
                rawNotes = rawNotes
            )
            _isAiGenerating.value = false
            onGenerated(result.formattedReport, result.usedLiveGemini)
        }
    }

    fun submitServiceReport(
        workDescription: String,
        aiDiagnosisSummary: String,
        photoLabels: List<String>,
        gpsCoordinates: String,
        hasSignature: Boolean,
        onSaved: () -> Unit
    ) {
        if (_isSavingReport.value) return
        val target = _reportTarget.value
        _isSavingReport.value = true

        viewModelScope.launch {
            repository.saveServiceReport(
                folio = target.folio,
                title = target.title,
                client = target.client,
                equipment = target.equipment,
                workDescription = workDescription,
                aiDiagnosisSummary = aiDiagnosisSummary,
                photoCount = photoLabels.size,
                photoLabels = photoLabels,
                gpsCoordinates = gpsCoordinates,
                hasSignature = hasSignature
            )
            refreshStorageStats()
            _isSavingReport.value = false
            _statusBannerMessage.value =
                "Reporte ${target.folio} guardado en Room (pendiente de sincronización)."
            onSaved()
        }
    }

    fun syncNow() {
        if (_isSyncing.value) return
        _isSyncing.value = true

        viewModelScope.launch {
            delay(500L)
            val result = repository.syncPendingReports()
            refreshStorageStats()
            _isSyncing.value = false
            _statusBannerMessage.value = result.message
        }
    }

    fun deletePendingReport(reportId: Long) {
        viewModelScope.launch {
            repository.deleteLocalReport(reportId)
            refreshStorageStats()
            _statusBannerMessage.value = "Reporte local pendiente eliminado."
        }
    }

    fun clearStatusBanner() {
        _statusBannerMessage.value = null
    }

    fun refreshStorageStats() {
        val bytes = repository.getLocalStorageBytes()
        _localStorageLabel.value = formatBytes(bytes)
    }

    private fun formatBytes(bytes: Long): String {
        return when {
            bytes < 1024L -> "$bytes B"
            bytes < 1024L * 1024L -> String.format(Locale.getDefault(), "%.1f KB", bytes / 1024.0)
            else -> String.format(Locale.getDefault(), "%.2f MB", bytes / (1024.0 * 1024.0))
        }
    }

    companion object {
        fun provideFactory(repository: FieldSupportRepository): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    if (modelClass.isAssignableFrom(FieldSupportViewModel::class.java)) {
                        return FieldSupportViewModel(repository) as T
                    }
                    throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
                }
            }
    }
}
