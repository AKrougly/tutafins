package com.example.tutafins.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.math.BigDecimal

@Entity(tableName = "transactions")
data class TransactionEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val operationId: Long = 0,
    val operationType: String = "DEPOSIT",
    val accountId: Long,
    val date: String,
    val title: String,
    val description: String = "",
    val amount: BigDecimal = BigDecimal.ZERO,
    val currency: String = "RUB"
)
