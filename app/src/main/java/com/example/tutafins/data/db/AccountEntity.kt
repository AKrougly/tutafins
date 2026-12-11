package com.example.tutafins.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "accounts")
data class AccountEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val name: String,           // Наименование (например, "Карта Сбербанк", "Основной кошелек")
    val expiryDate: String,     // Срок действия (например, "12/28")
    val number: String,         // Номер (например, "*4321")
    val bankName: String,       // Наименование банка (например, "Сбербанк", "Наличные")
    val balance: Double = 0.0,  // Баланс
    val type: String = "CARD",  // Тип: "CARD" или "WALLET"
    val color: String = "#1E88E5" // Цвет фона карты (HEX)
)

