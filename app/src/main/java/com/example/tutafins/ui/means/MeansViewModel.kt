package com.example.tutafins.ui.means

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.asLiveData
import androidx.lifecycle.viewModelScope
import com.example.tutafins.data.db.AccountEntity
import com.example.tutafins.data.db.CatalogWhatEntity
import com.example.tutafins.data.db.CatalogWhereEntity
import com.example.tutafins.data.db.TransactionEntity
import com.example.tutafins.data.repository.AccountRepository
import kotlinx.coroutines.launch
import java.math.BigDecimal
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

sealed class DepositResult {
    data class Success(val accountName: String, val amount: BigDecimal) : DepositResult()
    object InvalidAmount : DepositResult()
    object NoAccountSelected : DepositResult()
}

sealed class TransferResult {
    data class Success(val fromName: String, val toName: String, val amount: BigDecimal) : TransferResult()
    object InvalidAmount : TransferResult()
    object SameAccount : TransferResult()
    object InsufficientBalance : TransferResult()
}

class MeansViewModel(private val repository: AccountRepository) : ViewModel() {
    val accounts: LiveData<List<AccountEntity>> = repository.allAccounts.asLiveData()
    val totalBalance: LiveData<BigDecimal?> = repository.totalBalance.asLiveData()
    val transactions: LiveData<List<TransactionEntity>> = repository.allTransactions.asLiveData()

    val whatCatalog: LiveData<List<CatalogWhatEntity>> = repository.allWhatItems.asLiveData()
    val whereCatalog: LiveData<List<CatalogWhereEntity>> = repository.allWhereItems.asLiveData()

    private val _selectedAccount = MutableLiveData<AccountEntity?>()
    val selectedAccount: LiveData<AccountEntity?> = _selectedAccount

    private val _selectedIncomeType = MutableLiveData<String>("Зарплата")
    val selectedIncomeType: LiveData<String> = _selectedIncomeType

    private val _depositEvent = MutableLiveData<DepositResult?>()
    val depositEvent: LiveData<DepositResult?> = _depositEvent

    private val _transferEvent = MutableLiveData<TransferResult?>()
    val transferEvent: LiveData<TransferResult?> = _transferEvent

    private val _isAllTransactionsShown = MutableLiveData<Boolean>(true)
    val isAllTransactionsShown: LiveData<Boolean> = _isAllTransactionsShown

    fun setAllTransactionsShown(showAll: Boolean) {
        _isAllTransactionsShown.value = showAll
    }

    fun selectAccount(account: AccountEntity) {
        _selectedAccount.value = account
    }

    fun selectIncomeType(type: String) {
        _selectedIncomeType.value = type
    }

    private fun getCurrentFormattedDate(): String {
        val sdf = SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.getDefault())
        return sdf.format(Date())
    }

    private fun parseBigDecimal(amountString: String): BigDecimal? {
        val clean = amountString.replace(',', '.').trim()
        return try {
            val bd = BigDecimal(clean)
            if (bd > BigDecimal.ZERO) bd else null
        } catch (_: Exception) {
            null
        }
    }

    suspend fun getTransactionsByOperationId(opId: Long): List<TransactionEntity> {
        return repository.getTransactionsByOperationId(opId)
    }

    fun depositAccount(
        account: AccountEntity,
        amountString: String,
        incomeType: String,
        description: String,
        existingTransaction: TransactionEntity? = null
    ) {
        val amount = parseBigDecimal(amountString)
        if (amount == null) {
            _depositEvent.value = DepositResult.InvalidAmount
            return
        }

        viewModelScope.launch {
            val positiveAmount = amount.abs()
            if (existingTransaction != null) {
                val updated = existingTransaction.copy(
                    accountId = account.id,
                    title = incomeType,
                    description = description.ifBlank { "Пополнение счета" },
                    amount = positiveAmount,
                    currency = account.currency
                )
                repository.updateTransaction(updated)
                _depositEvent.value = DepositResult.Success(account.name, positiveAmount)
            } else {
                val opId = System.currentTimeMillis()
                val transaction = TransactionEntity(
                    operationId = opId,
                    operationType = "DEPOSIT",
                    accountId = account.id,
                    date = getCurrentFormattedDate(),
                    title = incomeType,
                    description = description.ifBlank { "Пополнение счета" },
                    amount = positiveAmount,
                    currency = account.currency
                )
                repository.insertTransaction(transaction)
                _depositEvent.value = DepositResult.Success(account.name, positiveAmount)
            }
        }
    }

    fun expenseAccount(
        account: AccountEntity,
        amountString: String,
        title: String,
        description: String,
        existingTransaction: TransactionEntity? = null
    ) {
        val amount = parseBigDecimal(amountString)
        if (amount == null) {
            _depositEvent.value = DepositResult.InvalidAmount
            return
        }

        val absAmount = amount.abs()

        viewModelScope.launch {
            if (existingTransaction != null) {
                val updated = existingTransaction.copy(
                    accountId = account.id,
                    title = title,
                    description = description,
                    amount = absAmount.negate(),
                    currency = account.currency
                )
                repository.updateTransaction(updated)
                _depositEvent.value = DepositResult.Success(account.name, absAmount)
            } else {
                if (account.currentBalance < absAmount) {
                    _transferEvent.value = TransferResult.InsufficientBalance
                    return@launch
                }
                val opId = System.currentTimeMillis()
                val transaction = TransactionEntity(
                    operationId = opId,
                    operationType = "EXPENSE",
                    accountId = account.id,
                    date = getCurrentFormattedDate(),
                    title = title,
                    description = description,
                    amount = absAmount.negate(),
                    currency = account.currency
                )
                repository.insertTransaction(transaction)
                _depositEvent.value = DepositResult.Success(account.name, absAmount)
            }
        }
    }

    fun recordPayment(
        account: AccountEntity,
        amountString: String,
        selectedWhat: CatalogWhatEntity?,
        customWhat: String,
        selectedWhere: CatalogWhereEntity?,
        customWhere: String,
        description: String,
        existingTransaction: TransactionEntity? = null
    ) {
        viewModelScope.launch {
            val whatName = if (customWhat.isNotBlank()) {
                repository.insertWhat(customWhat.trim())
                customWhat.trim()
            } else if (selectedWhat != null) {
                repository.incrementWhatUsage(selectedWhat.id)
                selectedWhat.name
            } else {
                "Покупка"
            }

            val whereName = if (customWhere.isNotBlank()) {
                repository.insertWhere(customWhere.trim(), "магазин")
                "${customWhere.trim()} (магазин)"
            } else if (selectedWhere != null) {
                repository.incrementWhereUsage(selectedWhere.id)
                "${selectedWhere.name} (${selectedWhere.type})"
            } else {
                ""
            }

            val title = if (whereName.isNotBlank()) "$whatName — $whereName" else whatName
            expenseAccount(account, amountString, title, description, existingTransaction)
        }
    }

    fun addWhatItem(name: String) {
        if (name.isBlank()) return
        viewModelScope.launch {
            repository.insertWhat(name.trim())
        }
    }

    fun addWhereItem(name: String, type: String) {
        if (name.isBlank()) return
        viewModelScope.launch {
            repository.insertWhere(name.trim(), type.ifBlank { "магазин" }.trim())
        }
    }

    fun deleteWhatItem(item: CatalogWhatEntity) {
        viewModelScope.launch {
            repository.deleteWhat(item)
        }
    }

    fun deleteWhereItem(item: CatalogWhereEntity) {
        viewModelScope.launch {
            repository.deleteWhere(item)
        }
    }

    fun transferBetweenAccounts(
        fromAccount: AccountEntity,
        toAccount: AccountEntity,
        amountString: String,
        description: String,
        existingDebitTx: TransactionEntity? = null,
        existingCreditTx: TransactionEntity? = null
    ) {
        if (fromAccount.id == toAccount.id) {
            _transferEvent.value = TransferResult.SameAccount
            return
        }

        val amount = parseBigDecimal(amountString)
        if (amount == null) {
            _transferEvent.value = TransferResult.InvalidAmount
            return
        }

        val absAmount = amount.abs()

        viewModelScope.launch {
            if (existingDebitTx != null && existingCreditTx != null) {
                val oldFromId = existingDebitTx.accountId
                val oldToId = existingCreditTx.accountId

                val updatedDebit = existingDebitTx.copy(
                    accountId = fromAccount.id,
                    title = "Перевод на: ${toAccount.name}",
                    description = description.ifBlank { "Перевод средств" },
                    amount = absAmount.negate(),
                    currency = fromAccount.currency
                )
                val updatedCredit = existingCreditTx.copy(
                    accountId = toAccount.id,
                    title = "Перевод от: ${fromAccount.name}",
                    description = description.ifBlank { "Перевод средств" },
                    amount = absAmount,
                    currency = toAccount.currency
                )
                repository.updateTransferOperation(updatedDebit, updatedCredit, oldFromId, oldToId)
                _transferEvent.value = TransferResult.Success(fromAccount.name, toAccount.name, absAmount)
            } else {
                if (fromAccount.currentBalance < absAmount) {
                    _transferEvent.value = TransferResult.InsufficientBalance
                    return@launch
                }
                val dateStr = getCurrentFormattedDate()
                val opId = System.currentTimeMillis()

                val debitTx = TransactionEntity(
                    operationId = opId,
                    operationType = "TRANSFER",
                    accountId = fromAccount.id,
                    date = dateStr,
                    title = "Перевод на: ${toAccount.name}",
                    description = description.ifBlank { "Перевод средств" },
                    amount = absAmount.negate(),
                    currency = fromAccount.currency
                )
                val creditTx = TransactionEntity(
                    operationId = opId,
                    operationType = "TRANSFER",
                    accountId = toAccount.id,
                    date = dateStr,
                    title = "Перевод от: ${fromAccount.name}",
                    description = description.ifBlank { "Перевод средств" },
                    amount = absAmount,
                    currency = toAccount.currency
                )

                repository.insertTransaction(debitTx)
                repository.insertTransaction(creditTx)

                _transferEvent.value = TransferResult.Success(fromAccount.name, toAccount.name, absAmount)
            }
        }
    }

    fun updateTransaction(transaction: TransactionEntity) {
        viewModelScope.launch {
            repository.updateTransaction(transaction)
        }
    }

    fun deleteTransaction(transaction: TransactionEntity) {
        viewModelScope.launch {
            repository.deleteTransaction(transaction)
        }
    }

    fun clearDepositEvent() {
        _depositEvent.value = null
    }

    fun clearTransferEvent() {
        _transferEvent.value = null
    }

    fun addAccount(
        name: String,
        bankName: String,
        number: String,
        expiryDate: String,
        initialBalance: BigDecimal,
        initialBalanceDate: String,
        currentBalance: BigDecimal,
        type: String,
        color: String = "#1E88E5",
        currency: String = "RUB",
        isNumberMasked: Boolean = true,
        isBalanceHidden: Boolean = false
    ) {
        viewModelScope.launch {
            val newAccount = AccountEntity(
                name = name,
                bankName = bankName,
                number = number,
                expiryDate = expiryDate,
                initialBalance = initialBalance,
                initialBalanceDate = initialBalanceDate.ifBlank { getCurrentFormattedDate().split(" ")[0] },
                currentBalance = currentBalance,
                type = type,
                color = color,
                currency = currency,
                isNumberMasked = isNumberMasked,
                isBalanceHidden = isBalanceHidden
            )
            val newId = repository.insertAccount(newAccount)
            _selectedAccount.value = newAccount.copy(id = newId)
        }
    }

    fun updateAccountAndAdjustBalance(
        account: AccountEntity,
        newInitialBalance: BigDecimal,
        newInitialBalanceDate: String,
        newCurrentBalance: BigDecimal
    ) {
        viewModelScope.launch {
            val updated = account.copy(
                initialBalance = newInitialBalance,
                initialBalanceDate = newInitialBalanceDate
            )
            repository.updateAccount(updated)

            val sumTransactions = repository.getSumTransactionsByAccountId(account.id)
            val recalculatedCurrent = newInitialBalance.add(sumTransactions)
            val diff = newCurrentBalance.subtract(recalculatedCurrent)

            if (diff.abs() >= BigDecimal("0.01")) {
                val dateStr = getCurrentFormattedDate()
                val opId = System.currentTimeMillis()
                val tx = TransactionEntity(
                    operationId = opId,
                    operationType = "ADJUSTMENT",
                    accountId = account.id,
                    date = dateStr,
                    title = "Корректировка",
                    description = "Корректировка баланса",
                    amount = diff,
                    currency = account.currency
                )
                repository.insertTransaction(tx)
            } else {
                repository.recalculateAccountBalance(account.id)
            }
            _selectedAccount.value = repository.getAccountById(account.id) ?: updated
        }
    }
}

class MeansViewModelFactory(private val repository: AccountRepository) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(MeansViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return MeansViewModel(repository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
