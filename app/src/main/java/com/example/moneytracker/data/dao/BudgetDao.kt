package com.example.moneytracker.data.dao

import androidx.room.*
import com.example.moneytracker.data.entity.Budget
import kotlinx.coroutines.flow.Flow

@Dao
interface BudgetDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(budget: Budget): Long

    @Delete
    suspend fun delete(budget: Budget)

    @Query("SELECT * FROM budgets WHERE yearMonth = :yearMonth AND categoryId = 0 LIMIT 1")
    fun getTotalBudget(yearMonth: String): Flow<Budget?>

    @Query("SELECT * FROM budgets WHERE yearMonth = :yearMonth AND categoryId > 0 ORDER BY amount DESC")
    fun getCategoryBudgets(yearMonth: String): Flow<List<Budget>>

    @Query("SELECT * FROM budgets WHERE yearMonth = :yearMonth AND categoryId = :categoryId LIMIT 1")
    suspend fun get(yearMonth: String, categoryId: Long): Budget?

    @Query("DELETE FROM budgets")
    suspend fun deleteAll()
}
