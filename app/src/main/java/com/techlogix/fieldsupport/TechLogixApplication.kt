package com.techlogix.fieldsupport

import android.app.Application
import com.techlogix.fieldsupport.data.local.TechLogixDatabase
import com.techlogix.fieldsupport.data.local.UserPreferencesManager
import com.techlogix.fieldsupport.data.remote.AiDiagnosisService
import com.techlogix.fieldsupport.data.remote.FirebaseCloudService
import com.techlogix.fieldsupport.data.repository.FieldSupportRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class TechLogixApplication : Application() {

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    lateinit var repository: FieldSupportRepository
        private set

    override fun onCreate() {
        super.onCreate()
        val database = TechLogixDatabase.getInstance(this)
        val preferences = UserPreferencesManager(this)
        val cloudService = FirebaseCloudService()
        val aiService = AiDiagnosisService()

        repository = FieldSupportRepository(
            dao = database.serviceOrderDao(),
            preferences = preferences,
            cloudService = cloudService,
            aiDiagnosisService = aiService
        )

        appScope.launch {
            repository.ensureSeedData()
        }
    }
}
