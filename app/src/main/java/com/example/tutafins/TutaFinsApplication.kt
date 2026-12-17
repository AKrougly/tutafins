package com.example.tutafins

import android.app.Application
import com.example.tutafins.data.db.AppDatabase
import com.example.tutafins.data.repository.AccountRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob

class TutaFinsApplication : Application() {
    private val applicationScope = CoroutineScope(SupervisorJob())

    val database by lazy { AppDatabase.getDatabase(this, applicationScope) }
    val repository by lazy { AccountRepository(database.accountDao(), database.transactionDao(), database.catalogDao()) }
}
