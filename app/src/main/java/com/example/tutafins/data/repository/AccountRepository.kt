package com.example.tutafins.data.repository

import com.example.tutafins.data.db.AccountDao
import com.example.tutafins.data.db.AccountEntity
import kotlinx.coroutines.flow.Flow

class AccountRepository(private val accountDao: AccountDao) {
    val allAccounts: Flow<List<AccountEntity>> = accountDao.getAllAccounts()
    val totalBalance: Flow<Double?> = accountDao.getTotalBalance()

    suspend fun insertAccount(account: AccountEntity): Long {
        return accountDao.insertAccount(account)
    }

    suspend fun updateAccount(account: AccountEntity) {
        accountDao.updateAccount(account)
    }

    suspend fun deposit(accountId: Long, amount: Double) {
        accountDao.deposit(accountId, amount)
    }
}
