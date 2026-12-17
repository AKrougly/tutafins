package com.example.tutafins.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "catalog_where")
data class CatalogWhereEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val name: String,        // Наименование места ("Санта", "OZON", "Mile")
    val type: String,        // Тип места ("магазин", "маркетплэйс", "стройматериалы", "Internet")
    val usageCount: Int = 0  // Счётчик применения (сортировка DESC)
)
