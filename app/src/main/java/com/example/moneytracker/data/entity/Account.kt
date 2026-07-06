package com.example.moneytracker.data.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "accounts")
data class Account(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val type: String,
    val balance: Double = 0.0,
    val icon: String,
    val sortOrder: Int = 0
) {
    companion object {
        const val TYPE_CASH = "cash"
        const val TYPE_BANK = "bank"
        const val TYPE_ALIPAY = "alipay"
        const val TYPE_WECHAT = "wechat"
        const val TYPE_CREDIT = "credit"
        const val TYPE_OTHER = "other"

        fun typeLabel(type: String): String = when (type) {
            TYPE_CASH -> "现金"
            TYPE_BANK -> "银行卡"
            TYPE_ALIPAY -> "支付宝"
            TYPE_WECHAT -> "微信"
            TYPE_CREDIT -> "信用卡"
            else -> "其他"
        }
    }
}
