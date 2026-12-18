package com.example.tutafins.data.repository

import com.example.tutafins.data.db.AccountDao
import com.example.tutafins.data.db.AccountEntity
import com.example.tutafins.data.db.CatalogDao
import com.example.tutafins.data.db.CatalogWhatEntity
import com.example.tutafins.data.db.CatalogWhereEntity
import com.example.tutafins.data.db.TransactionDao
import com.example.tutafins.data.db.TransactionEntity
import kotlinx.coroutines.flow.Flow
import java.math.BigDecimal

class AccountRepository(
    private val accountDao: AccountDao,
    private val transactionDao: TransactionDao,
    private val catalogDao: CatalogDao
) {
    val allAccounts: Flow<List<AccountEntity>> = accountDao.getAllAccounts()
    val totalBalance: Flow<BigDecimal?> = accountDao.getTotalBalance()
    val allTransactions: Flow<List<TransactionEntity>> = transactionDao.getAllTransactions()

    val allWhatItems: Flow<List<CatalogWhatEntity>> = catalogDao.getAllWhatItems()
    val allWhereItems: Flow<List<CatalogWhereEntity>> = catalogDao.getAllWhereItems()

    suspend fun incrementWhatUsage(id: Long) {
        catalogDao.incrementWhatUsage(id)
    }

    suspend fun incrementWhereUsage(id: Long) {
        catalogDao.incrementWhereUsage(id)
    }

    suspend fun insertWhat(name: String): Long {
        return catalogDao.insertWhat(CatalogWhatEntity(name = name, usageCount = 1))
    }

    suspend fun insertWhere(name: String, type: String = "магазин"): Long {
        return catalogDao.insertWhere(CatalogWhereEntity(name = name, type = type, usageCount = 1))
    }

    suspend fun deleteWhat(item: CatalogWhatEntity) {
        catalogDao.deleteWhat(item)
    }

    suspend fun deleteWhere(item: CatalogWhereEntity) {
        catalogDao.deleteWhere(item)
    }

    suspend fun getAccountById(accountId: Long): AccountEntity? {
        return accountDao.getAccountById(accountId)
    }

    suspend fun getTransactionsByOperationId(opId: Long): List<TransactionEntity> {
        return transactionDao.getTransactionsByOperationId(opId)
    }

    suspend fun getSumTransactionsByAccountId(accountId: Long): BigDecimal {
        return transactionDao.getSumTransactionsByAccountId(accountId) ?: BigDecimal.ZERO
    }

    suspend fun recalculateAccountBalance(accountId: Long) {
        val account = accountDao.getAccountById(accountId) ?: return
        val sum = transactionDao.getSumTransactionsByAccountId(accountId) ?: BigDecimal.ZERO
        val newCurrent = account.initialBalance.add(sum)
        accountDao.updateCurrentBalance(accountId, newCurrent)
    }

    suspend fun insertAccount(account: AccountEntity): Long {
        val id = accountDao.insertAccount(account)
        recalculateAccountBalance(id)
        return id
    }

    suspend fun updateAccount(account: AccountEntity) {
        accountDao.updateAccount(account)
        recalculateAccountBalance(account.id)
    }

    suspend fun insertTransaction(transaction: TransactionEntity): Long {
        val id = transactionDao.insertTransaction(transaction)
        recalculateAccountBalance(transaction.accountId)
        return id
    }

    suspend fun updateTransaction(transaction: TransactionEntity) {
        transactionDao.updateTransaction(transaction)
        recalculateAccountBalance(transaction.accountId)
    }

    suspend fun updateTransferOperation(
        debitTx: TransactionEntity,
        creditTx: TransactionEntity,
        oldDebitAccountId: Long,
        oldCreditAccountId: Long
    ) {
        transactionDao.updateTransaction(debitTx)
        transactionDao.updateTransaction(creditTx)
        recalculateAccountBalance(debitTx.accountId)
        recalculateAccountBalance(creditTx.accountId)
        if (oldDebitAccountId != debitTx.accountId) {
            recalculateAccountBalance(oldDebitAccountId)
        }
        if (oldCreditAccountId != creditTx.accountId) {
            recalculateAccountBalance(oldCreditAccountId)
        }
    }

    suspend fun deleteTransaction(transaction: TransactionEntity) {
        if (transaction.operationId > 0) {
            val relatedTxs = transactionDao.getTransactionsByOperationId(transaction.operationId)
            transactionDao.deleteTransactionsByOperationId(transaction.operationId)
            for (tx in relatedTxs) {
                recalculateAccountBalance(tx.accountId)
            }
        } else {
            transactionDao.deleteTransaction(transaction)
            recalculateAccountBalance(transaction.accountId)
        }
    }
}
