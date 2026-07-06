package com.example.moneytracker.ui.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.moneytracker.data.dao.TransactionDao
import com.example.moneytracker.data.entity.Transaction
import com.example.moneytracker.ui.component.CategoryIcons
import com.example.moneytracker.ui.theme.*
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun DetailScreen(transactionDao: TransactionDao, bookId: Long = 1) {
    val scope = rememberCoroutineScope()

    var currentYear by remember { mutableIntStateOf(Calendar.getInstance().get(Calendar.YEAR)) }
    var currentMonth by remember { mutableIntStateOf(Calendar.getInstance().get(Calendar.MONTH)) }

    val (monthStart, monthEnd) = remember(currentYear, currentMonth) {
        val cal = Calendar.getInstance().apply {
            set(currentYear, currentMonth, 1, 0, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val start = cal.timeInMillis
        cal.add(Calendar.MONTH, 1)
        val end = cal.timeInMillis
        start to end
    }

    val transactions by transactionDao.getByDateRange(monthStart, monthEnd, bookId)
        .collectAsState(initial = emptyList())
    val monthSummary by transactionDao.getMonthSummary(monthStart, monthEnd, bookId)
        .collectAsState(initial = null)

    val dayFormat = remember { SimpleDateFormat("MM-dd", Locale.getDefault()) }
    val timeFormat = remember { SimpleDateFormat("HH:mm", Locale.getDefault()) }
    val dayOfWeekFormat = remember { SimpleDateFormat("EEEE", Locale.CHINESE) }

    val groupedByDay = remember(transactions) {
        transactions.groupBy { tx ->
            Calendar.getInstance().apply {
                timeInMillis = tx.date
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }.timeInMillis
        }.toSortedMap(compareByDescending { it })
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Top header with month selector
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(Amber500)
                .padding(top = 12.dp, bottom = 16.dp)
        ) {
            // Month selector
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                IconButton(onClick = {
                    if (currentMonth == 0) {
                        currentMonth = 11; currentYear--
                    } else currentMonth--
                }) {
                    Icon(Icons.Filled.ChevronLeft, "上月", tint = White)
                }

                Text(
                    text = "${currentYear}年${currentMonth + 1}月",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = White
                )

                IconButton(onClick = {
                    if (currentMonth == 11) {
                        currentMonth = 0; currentYear++
                    } else currentMonth++
                }) {
                    Icon(Icons.Filled.ChevronRight, "下月", tint = White)
                }
            }

            // Income / Expense summary
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 32.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("收入", color = White.copy(alpha = 0.8f), fontSize = 13.sp)
                    Text(
                        "%.2f".format(monthSummary?.totalIncome ?: 0.0),
                        color = White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp
                    )
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("支出", color = White.copy(alpha = 0.8f), fontSize = 13.sp)
                    Text(
                        "%.2f".format(monthSummary?.totalExpense ?: 0.0),
                        color = White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp
                    )
                }
            }
        }

        // Transaction list grouped by day
        if (transactions.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp),
                contentAlignment = Alignment.Center
            ) {
                Text("暂无数据", color = TextHint, fontSize = 16.sp)
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 80.dp)
            ) {
                groupedByDay.forEach { (dayMillis, dayTransactions) ->
                    val dayExpense = dayTransactions.filter { it.type == Transaction.TYPE_EXPENSE }.sumOf { it.amount }
                    val dayIncome = dayTransactions.filter { it.type == Transaction.TYPE_INCOME }.sumOf { it.amount }

                    item(key = "header_$dayMillis") {
                        DayHeader(
                            date = dayFormat.format(Date(dayMillis)),
                            dayOfWeek = dayOfWeekFormat.format(Date(dayMillis)),
                            expense = dayExpense,
                            income = dayIncome
                        )
                    }

                    items(dayTransactions, key = { it.id }) { tx ->
                        TransactionItem(
                            transaction = tx,
                            timeFormat = timeFormat,
                            onDelete = { scope.launch { transactionDao.delete(tx) } }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DayHeader(date: String, dayOfWeek: String, expense: Double, income: Double) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Gray100)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "$date $dayOfWeek",
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            color = TextPrimary
        )
        Spacer(Modifier.weight(1f))
        if (expense > 0) {
            Text(
                "支出 %.2f".format(expense),
                style = MaterialTheme.typography.labelMedium,
                color = TextSecondary
            )
        }
        if (income > 0) {
            Spacer(Modifier.width(12.dp))
            Text(
                "收入 %.2f".format(income),
                style = MaterialTheme.typography.labelMedium,
                color = TextSecondary
            )
        }
    }
}

@Composable
private fun TransactionItem(
    transaction: Transaction,
    timeFormat: SimpleDateFormat,
    onDelete: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(White)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = CategoryIcons.get(transaction.categoryIcon),
            contentDescription = null,
            tint = Gray600,
            modifier = Modifier.size(28.dp)
        )

        Spacer(Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                transaction.categoryName,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium
            )
            if (!transaction.note.isNullOrBlank()) {
                Text(
                    transaction.note,
                    style = MaterialTheme.typography.labelMedium,
                    color = TextHint
                )
            }
        }

        Text(
            text = if (transaction.type == Transaction.TYPE_EXPENSE)
                "-%.2f".format(transaction.amount)
            else
                "+%.2f".format(transaction.amount),
            fontSize = 16.sp,
            fontWeight = FontWeight.Medium,
            color = if (transaction.type == Transaction.TYPE_EXPENSE) ExpenseRed else IncomeGreen
        )

        IconButton(onClick = onDelete, modifier = Modifier.size(32.dp)) {
            Icon(
                Icons.Filled.Delete,
                contentDescription = "删除",
                tint = Gray400,
                modifier = Modifier.size(18.dp)
            )
        }
    }

    HorizontalDivider(color = Divider, thickness = 0.5.dp, modifier = Modifier.padding(start = 56.dp))
}
