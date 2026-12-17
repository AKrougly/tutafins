package com.example.tutafins.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "catalog_what")
data class CatalogWhatEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val name: String,        // Наименование товара/категории ("Продукты", "Одежда")
    val usageCount: Int = 0  // Счётчик применения (сортировка DESC)
)
