package com.example.tutafins.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Database(entities = [AccountEntity::class], version = 1, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {
    abstract fun accountDao(): AccountDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getDatabase(context: Context, scope: CoroutineScope): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "tutafins_database",
                )
                .addCallback(AppDatabaseCallback(scope))
                .build()
                INSTANCE = instance
                instance
            }
        }

        private class AppDatabaseCallback(
            private val scope: CoroutineScope
        ) : Callback() {
            override fun onCreate(db: SupportSQLiteDatabase) {
                super.onCreate(db)
                INSTANCE?.let { database ->
                    scope.launch(Dispatchers.IO) {
                        populateDatabase(database.accountDao())
                    }
                }
            }

            suspend fun populateDatabase(accountDao: AccountDao) {
                val defaultAccounts = listOf(
                    AccountEntity(
                        name = "Банковская карта",
                        expiryDate = "12/28",
                        number = "*4321",
                        bankName = "Сбербанк",
                        balance = 50000.0,
                        type = "CARD"
                    ),
                    AccountEntity(
                        name = "Кошелек",
                        expiryDate = "-",
                        number = "Наличные",
                        bankName = "Наличные",
                        balance = 15000.0,
                        type = "WALLET"
                    )
                )
                accountDao.insertAll(defaultAccounts)
            }
        }
    }
}
