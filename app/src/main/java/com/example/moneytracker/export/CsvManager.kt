package com.example.moneytracker.export

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import com.example.moneytracker.data.entity.Transaction
import java.io.BufferedReader
import java.io.File
import java.io.InputStreamReader
import java.text.SimpleDateFormat
import java.util.*

object CsvManager {
    private val dateFormat = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault())

    fun exportTransactions(context: Context, transactions: List<Transaction>): Intent? {
        val exportDir = File(context.cacheDir, "exports")
        exportDir.mkdirs()

        val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
        val file = File(exportDir, "MinionTracker_$timestamp.csv")

        file.bufferedWriter().use { writer ->
            writer.write("日期,类型,分类,金额,备注")
            writer.newLine()
            for (tx in transactions) {
                val date = dateFormat.format(Date(tx.date))
                val type = if (tx.type == Transaction.TYPE_EXPENSE) "支出" else "收入"
                val note = tx.note?.replace(",", "，")?.replace("\n", " ") ?: ""
                writer.write("$date,$type,${tx.categoryName},%.2f,$note".format(tx.amount))
                writer.newLine()
            }
        }

        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        return Intent(Intent.ACTION_SEND).apply {
            this.type = "text/csv"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "小黄人记账数据导出")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }

    fun importTransactions(context: Context, uri: Uri): List<Transaction> {
        val results = mutableListOf<Transaction>()
        context.contentResolver.openInputStream(uri)?.use { stream ->
            BufferedReader(InputStreamReader(stream)).use { reader ->
                val header = reader.readLine() ?: return results
                reader.forEachLine { line ->
                    if (line.isBlank()) return@forEachLine
                    val parts = line.split(",", limit = 5)
                    if (parts.size < 4) return@forEachLine
                    try {
                        val date = dateFormat.parse(parts[0].trim())?.time ?: return@forEachLine
                        val type = if (parts[1].trim() == "收入") Transaction.TYPE_INCOME else Transaction.TYPE_EXPENSE
                        val categoryName = parts[2].trim()
                        val amount = parts[3].trim().toDoubleOrNull() ?: return@forEachLine
                        val note = if (parts.size > 4) parts[4].trim().ifBlank { null } else null

                        results.add(
                            Transaction(
                                amount = amount,
                                type = type,
                                categoryId = 0,
                                categoryName = categoryName,
                                categoryIcon = "more_horiz",
                                date = date,
                                note = note
                            )
                        )
                    } catch (_: Exception) { }
                }
            }
        }
        return results
    }
}
