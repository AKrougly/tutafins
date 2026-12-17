package com.example.tutafins.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.math.BigDecimal

@Entity(tableName = "accounts")
data class AccountEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val name: String,
    val expiryDate: String,
    val number: String,
    val bankName: String,
    val initialBalance: BigDecimal = BigDecimal.ZERO,
    val initialBalanceDate: String = "",
    val currentBalance: BigDecimal = BigDecimal.ZERO,
    val type: String = "CARD",
    val color: String = "#1E88E5",
    val currency: String = "RUB",
    val isNumberMasked: Boolean = true,
    val isBalanceHidden: Boolean = false
)
