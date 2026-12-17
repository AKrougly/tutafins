package com.example.tutafins.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.math.BigDecimal

@Database(
    entities = [AccountEntity::class, TransactionEntity::class, CatalogWhatEntity::class, CatalogWhereEntity::class],
    version = 8,
    exportSchema = false
)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun accountDao(): AccountDao
    abstract fun transactionDao(): TransactionDao
    abstract fun catalogDao(): CatalogDao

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
                .fallbackToDestructiveMigration(true)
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
                        populateDatabase(database.accountDao(), database.transactionDao(), database.catalogDao())
                    }
                }
            }

            suspend fun populateDatabase(accountDao: AccountDao, transactionDao: TransactionDao, catalogDao: CatalogDao) {
                val defaultAccounts = listOf(
                    AccountEntity(
                        name = "Банковская карта",
                        expiryDate = "12/28",
                        number = "4276123456784321",
                        bankName = "Сбербанк",
                        initialBalance = BigDecimal.ZERO,
                        initialBalanceDate = "15.05.2025",
                        currentBalance = BigDecimal("50000.00"),
                        type = "CARD",
                        color = "#1E88E5",
                        currency = "RUB",
                        isNumberMasked = true,
                        isBalanceHidden = false
                    ),
                    AccountEntity(
                        name = "Кошелек",
                        expiryDate = "-",
                        number = "Наличные",
                        bankName = "Наличные",
                        initialBalance = BigDecimal.ZERO,
                        initialBalanceDate = "15.05.2025",
                        currentBalance = BigDecimal("15000.00"),
                        type = "WALLET",
                        color = "#4CAF50",
                        currency = "RUB",
                        isNumberMasked = false,
                        isBalanceHidden = false
                    )
                )
                accountDao.insertAll(defaultAccounts)

                val defaultTransactions = listOf(
                    TransactionEntity(
                        operationId = 1001L,
                        operationType = "DEPOSIT",
                        accountId = 1,
                        date = "15.05.2025 10:00",
                        title = "Зарплата",
                        description = "Зачисление зарплаты",
                        amount = BigDecimal("50000.00"),
                        currency = "RUB"
                    ),
                    TransactionEntity(
                        operationId = 1002L,
                        operationType = "DEPOSIT",
                        accountId = 2,
                        date = "15.05.2025 11:15",
                        title = "Пополнение кошелька",
                        description = "Внесение наличных",
                        amount = BigDecimal("15000.00"),
                        currency = "RUB"
                    )
                )
                transactionDao.insertAll(defaultTransactions)

                val defaultWhatList = listOf(
                    CatalogWhatEntity(name = "Продукты", usageCount = 10),
                    CatalogWhatEntity(name = "Одежда", usageCount = 8),
                    CatalogWhatEntity(name = "Обувь", usageCount = 6),
                    CatalogWhatEntity(name = "Лекарства", usageCount = 5),
                    CatalogWhatEntity(name = "Корм", usageCount = 4),
                    CatalogWhatEntity(name = "Электроника", usageCount = 3),
                    CatalogWhatEntity(name = "Бытовая химия", usageCount = 2),
                    CatalogWhatEntity(name = "Стройматериалы", usageCount = 1)
                )
                catalogDao.insertAllWhat(defaultWhatList)

                val defaultWhereList = listOf(
                    CatalogWhereEntity(name = "Санта", type = "магазин", usageCount = 10),
                    CatalogWhereEntity(name = "Простор", type = "магазин", usageCount = 9),
                    CatalogWhereEntity(name = "Соседи", type = "магазин", usageCount = 8),
                    CatalogWhereEntity(name = "Несвижский", type = "магазин", usageCount = 7),
                    CatalogWhereEntity(name = "Сновский", type = "магазин", usageCount = 6),
                    CatalogWhereEntity(name = "OZON", type = "маркетплэйс", usageCount = 5),
                    CatalogWhereEntity(name = "WB", type = "маркетплэйс", usageCount = 4),
                    CatalogWhereEntity(name = "Mile", type = "стройматериалы", usageCount = 3),
                    CatalogWhereEntity(name = "Сделай сам", type = "стройматериалы", usageCount = 2),
                    CatalogWhereEntity(name = "Zoobazar", type = "магазин", usageCount = 1),
                    CatalogWhereEntity(name = "Aliexpress", type = "Internet", usageCount = 1)
                )
                catalogDao.insertAllWhere(defaultWhereList)
            }
        }
    }
}
