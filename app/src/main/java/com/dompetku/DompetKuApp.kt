package com.dompetku

import android.app.Application
import com.dompetku.data.database.DompetKuDatabase
import com.dompetku.data.preferences.UserPreferences
import com.dompetku.data.repository.FinanceRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class DompetKuApp : Application() {
    val database: DompetKuDatabase by lazy { DompetKuDatabase.getInstance(this) }
    val repository: FinanceRepository by lazy { FinanceRepository(database) }
    val userPreferences: UserPreferences by lazy { UserPreferences(this) }

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        appScope.launch {
            repository.ensureSeeded()
            repository.processDueRecurringTransactions()
        }
    }
}
