package com.example.moneytracker.data.dao

import androidx.room.*
import com.example.moneytracker.data.entity.Account
import kotlinx.coroutines.flow.Flow

@Dao
interface AccountDao {
    @Insert
    suspend fun insert(account: Account): Long

    @Update
    suspend fun update(account: Account)

    @Delete
    suspend fun delete(account: Account)

    @Query("SELECT * FROM accounts ORDER BY sortOrder, id")
    fun getAll(): Flow<List<Account>>

    @Query("SELECT COALESCE(SUM(balance), 0) FROM accounts")
    fun getTotalBalance(): Flow<Double>

    @Query("DELETE FROM accounts")
    suspend fun deleteAll()
}
