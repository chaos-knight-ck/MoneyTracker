package com.example.moneytracker.data.dao

import androidx.room.*
import com.example.moneytracker.data.entity.Transaction
import kotlinx.coroutines.flow.Flow

data class DailySummary(
    val dayStart: Long,
    val totalExpense: Double,
    val totalIncome: Double,
    val count: Int
)

data class CategorySummary(
    val categoryName: String,
    val categoryIcon: String,
    val total: Double,
    val count: Int
)

@Dao
interface TransactionDao {
    @Insert
    suspend fun insert(transaction: Transaction): Long

    @Delete
    suspend fun delete(transaction: Transaction)

    @Query("SELECT * FROM transactions WHERE bookId = :bookId ORDER BY date DESC")
    fun getAll(bookId: Long = 1): Flow<List<Transaction>>

    @Query("""
        SELECT * FROM transactions
        WHERE bookId = :bookId AND date >= :start AND date < :end
        ORDER BY date DESC
    """)
    fun getByDateRange(start: Long, end: Long, bookId: Long = 1): Flow<List<Transaction>>

    @Query("""
        SELECT COALESCE(SUM(amount), 0) FROM transactions
        WHERE type = :type AND bookId = :bookId AND date >= :start AND date < :end
    """)
    fun getSumByType(type: Int, start: Long, end: Long, bookId: Long = 1): Flow<Double>

    @Query("""
        SELECT categoryName, categoryIcon, SUM(amount) as total, COUNT(*) as count
        FROM transactions
        WHERE type = :type AND bookId = :bookId AND date >= :start AND date < :end
        GROUP BY categoryName
        ORDER BY total DESC
    """)
    fun getCategorySummary(type: Int, start: Long, end: Long, bookId: Long = 1): Flow<List<CategorySummary>>

    @Query("""
        SELECT COALESCE(SUM(CASE WHEN type = 0 THEN amount ELSE 0 END), 0) as totalExpense,
               COALESCE(SUM(CASE WHEN type = 1 THEN amount ELSE 0 END), 0) as totalIncome
        FROM transactions
        WHERE bookId = :bookId AND date >= :start AND date < :end
    """)
    fun getMonthSummary(start: Long, end: Long, bookId: Long = 1): Flow<MonthSummary>

    @Query("""
        SELECT COALESCE(SUM(amount), 0) FROM transactions
        WHERE type = :type AND bookId = :bookId AND date >= :start AND date < :end
    """)
    suspend fun getSumByTypeSync(type: Int, start: Long, end: Long, bookId: Long = 1): Double

    @Query("""
        SELECT * FROM transactions
        WHERE type = :type AND bookId = :bookId AND date >= :start AND date < :end
        ORDER BY date ASC
    """)
    fun getByTypeAndDateRange(type: Int, start: Long, end: Long, bookId: Long = 1): Flow<List<Transaction>>

    @Query("SELECT * FROM transactions WHERE bookId = :bookId ORDER BY date DESC")
    suspend fun getAllForExport(bookId: Long): List<Transaction>

    @Query("DELETE FROM transactions WHERE bookId = :bookId")
    suspend fun deleteByBook(bookId: Long)

    @Query("DELETE FROM transactions")
    suspend fun deleteAll()
}

data class MonthSummary(
    val totalExpense: Double,
    val totalIncome: Double
)
