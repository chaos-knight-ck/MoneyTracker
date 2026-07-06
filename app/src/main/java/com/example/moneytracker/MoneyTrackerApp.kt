package com.example.moneytracker

import android.app.Application
import com.example.moneytracker.data.AppDatabase

class MoneyTrackerApp : Application() {
    val database: AppDatabase by lazy { AppDatabase.getInstance(this) }
}
