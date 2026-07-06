package com.example.moneytracker.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.room.migration.Migration
import com.example.moneytracker.data.dao.AccountDao
import com.example.moneytracker.data.dao.BookDao
import com.example.moneytracker.data.dao.BudgetDao
import com.example.moneytracker.data.dao.CategoryDao
import com.example.moneytracker.data.dao.TransactionDao
import com.example.moneytracker.data.entity.Account
import com.example.moneytracker.data.entity.Book
import com.example.moneytracker.data.entity.Budget
import com.example.moneytracker.data.entity.Category
import com.example.moneytracker.data.entity.Transaction
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Database(
    entities = [Transaction::class, Category::class, Book::class, Budget::class, Account::class],
    version = 3,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun transactionDao(): TransactionDao
    abstract fun categoryDao(): CategoryDao
    abstract fun bookDao(): BookDao
    abstract fun budgetDao(): BudgetDao
    abstract fun accountDao(): AccountDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "money_tracker.db"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
                    .addCallback(object : Callback() {
                        override fun onCreate(db: SupportSQLiteDatabase) {
                            super.onCreate(db)
                            CoroutineScope(Dispatchers.IO).launch {
                                getInstance(context).let { database ->
                                    database.bookDao().insert(Book(name = "默认账本", description = "日常记账"))
                                    database.categoryDao().insertAll(defaultExpenseCategories())
                                    database.categoryDao().insertAll(defaultIncomeCategories())
                                    defaultAccounts().forEach { database.accountDao().insert(it) }
                                }
                            }
                        }
                    })
                    .build()
                    .also { INSTANCE = it }
            }
        }

        private fun defaultExpenseCategories(): List<Category> {
            val items = listOf(
                "餐饮" to "restaurant",
                "购物" to "shopping_bag",
                "日用" to "home",
                "交通" to "directions_car",
                "蔬菜" to "eco",
                "水果" to "nutrition",
                "零食" to "cookie",
                "运动" to "fitness_center",
                "娱乐" to "sports_esports",
                "通讯" to "phone_in_talk",
                "服饰" to "checkroom",
                "美容" to "face_retouching_natural",
                "住房" to "apartment",
                "居家" to "weekend",
                "孩子" to "child_care",
                "长辈" to "elderly",
                "社交" to "groups",
                "旅行" to "flight",
                "烟酒" to "local_bar",
                "数码" to "devices",
                "汽车" to "directions_car_filled",
                "医疗" to "local_hospital",
                "书籍" to "menu_book",
                "学习" to "school",
                "宠物" to "pets",
                "礼金" to "paid",
                "礼物" to "card_giftcard",
                "办公" to "work",
            )
            return items.mapIndexed { index, (name, icon) ->
                Category(name = name, icon = icon, type = Category.TYPE_EXPENSE, sortOrder = index + 1)
            }
        }

        private fun defaultIncomeCategories(): List<Category> {
            val items = listOf(
                "工资" to "paid",
                "兼职" to "schedule",
                "理财" to "trending_up",
                "礼金" to "redeem",
                "其它" to "more_horiz",
            )
            return items.mapIndexed { index, (name, icon) ->
                Category(name = name, icon = icon, type = Category.TYPE_INCOME, sortOrder = index + 1)
            }
        }

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS `budgets` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `categoryId` INTEGER NOT NULL,
                        `categoryName` TEXT NOT NULL,
                        `categoryIcon` TEXT NOT NULL,
                        `amount` REAL NOT NULL,
                        `yearMonth` TEXT NOT NULL
                    )
                """)
                db.execSQL("""
                    CREATE UNIQUE INDEX IF NOT EXISTS `index_budgets_yearMonth_categoryId`
                    ON `budgets` (`yearMonth`, `categoryId`)
                """)
            }
        }

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS `accounts` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `name` TEXT NOT NULL,
                        `type` TEXT NOT NULL,
                        `balance` REAL NOT NULL,
                        `icon` TEXT NOT NULL,
                        `sortOrder` INTEGER NOT NULL
                    )
                """)
                db.execSQL("INSERT INTO `accounts` (`name`, `type`, `balance`, `icon`, `sortOrder`) VALUES ('现金', 'cash', 0.0, 'payments', 1)")
                db.execSQL("INSERT INTO `accounts` (`name`, `type`, `balance`, `icon`, `sortOrder`) VALUES ('银行卡', 'bank', 0.0, 'account_balance', 2)")
                db.execSQL("INSERT INTO `accounts` (`name`, `type`, `balance`, `icon`, `sortOrder`) VALUES ('支付宝', 'alipay', 0.0, 'account_balance_wallet', 3)")
                db.execSQL("INSERT INTO `accounts` (`name`, `type`, `balance`, `icon`, `sortOrder`) VALUES ('微信', 'wechat', 0.0, 'chat', 4)")
            }
        }

        private fun defaultAccounts(): List<Account> = listOf(
            Account(name = "现金", type = Account.TYPE_CASH, icon = "payments", sortOrder = 1),
            Account(name = "银行卡", type = Account.TYPE_BANK, icon = "account_balance", sortOrder = 2),
            Account(name = "支付宝", type = Account.TYPE_ALIPAY, icon = "account_balance_wallet", sortOrder = 3),
            Account(name = "微信", type = Account.TYPE_WECHAT, icon = "chat", sortOrder = 4),
        )
    }
}
