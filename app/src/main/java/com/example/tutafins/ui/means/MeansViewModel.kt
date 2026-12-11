package com.example.tutafins.ui.means

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.asLiveData
import androidx.lifecycle.viewModelScope
import com.example.tutafins.data.db.AccountEntity
import com.example.tutafins.data.repository.AccountRepository
import kotlinx.coroutines.launch

sealed class DepositResult {
    data class Success(val accountName: String, val amount: Double) : DepositResult()
    object InvalidAmount : DepositResult()
    object NoAccountSelected : DepositResult()
}

class MeansViewModel(private val repository: AccountRepository) : ViewModel() {
    val accounts: LiveData<List<AccountEntity>> = repository.allAccounts.asLiveData()
    val totalBalance: LiveData<Double?> = repository.totalBalance.asLiveData()

    private val _selectedAccount = MutableLiveData<AccountEntity?>()
    val selectedAccount: LiveData<AccountEntity?> = _selectedAccount

    private val _selectedIncomeType = MutableLiveData<String>("Зарплата")
    val selectedIncomeType: LiveData<String> = _selectedIncomeType

    private val _depositEvent = MutableLiveData<DepositResult?>()
    val depositEvent: LiveData<DepositResult?> = _depositEvent

    fun selectAccount(account: AccountEntity) {
        _selectedAccount.value = account
    }

    fun selectIncomeType(type: String) {
        _selectedIncomeType.value = type
    }

    fun deposit(amountString: String) {
        val account = _selectedAccount.value
        if (account == null) {
            _depositEvent.value = DepositResult.NoAccountSelected
            return
        }

        val amount = amountString.replace(',', '.').toDoubleOrNull()
        if (amount == null || amount <= 0) {
            _depositEvent.value = DepositResult.InvalidAmount
            return
        }

        viewModelScope.launch {
            repository.deposit(account.id, amount)
            _depositEvent.value = DepositResult.Success(account.name, amount)
        }
    }

    fun clearDepositEvent() {
        _depositEvent.value = null
    }

    fun addAccount(name: String, bankName: String, number: String, expiryDate: String, initialBalance: Double, type: String) {
        viewModelScope.launch {
            val newAccount = AccountEntity(
                name = name,
                bankName = bankName,
                number = number,
                expiryDate = expiryDate,
                balance = initialBalance,
                type = type
            )
            val newId = repository.insertAccount(newAccount)
            // Auto select newly created account
            _selectedAccount.value = newAccount.copy(id = newId)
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
