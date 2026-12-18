package com.example.tutafins.data.db

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface CatalogDao {
    @Query("SELECT * FROM catalog_what ORDER BY usageCount DESC, id ASC")
    fun getAllWhatItems(): Flow<List<CatalogWhatEntity>>

    @Query("SELECT * FROM catalog_where ORDER BY usageCount DESC, id ASC")
    fun getAllWhereItems(): Flow<List<CatalogWhereEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWhat(item: CatalogWhatEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWhere(item: CatalogWhereEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAllWhat(items: List<CatalogWhatEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAllWhere(items: List<CatalogWhereEntity>)

    @Query("UPDATE catalog_what SET usageCount = usageCount + 1 WHERE id = :id")
    suspend fun incrementWhatUsage(id: Long)

    @Query("UPDATE catalog_where SET usageCount = usageCount + 1 WHERE id = :id")
    suspend fun incrementWhereUsage(id: Long)

    @Delete
    suspend fun deleteWhat(item: CatalogWhatEntity)

    @Delete
    suspend fun deleteWhere(item: CatalogWhereEntity)
}
