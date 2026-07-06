package com.example.moneytracker.ui.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.moneytracker.data.dao.TransactionDao
import com.example.moneytracker.data.entity.Transaction
import com.example.moneytracker.ui.component.CategoryIcons
import com.example.moneytracker.ui.component.ChartDataPoint
import com.example.moneytracker.ui.component.LineChart
import com.example.moneytracker.ui.theme.*
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun ChartScreen(transactionDao: TransactionDao, bookId: Long = 1) {
    var viewType by remember { mutableIntStateOf(0) }
    var periodIndex by remember { mutableIntStateOf(1) }
    var periodOffset by remember { mutableIntStateOf(0) }
    val periods = listOf("周", "月", "年")

    val (periodStart, periodEnd, periodLabel) = remember(periodIndex, periodOffset) {
        computePeriodRange(periodIndex, periodOffset)
    }

    val totalSum by transactionDao.getSumByType(viewType, periodStart, periodEnd, bookId)
        .collectAsState(initial = 0.0)
    val categorySummary by transactionDao.getCategorySummary(viewType, periodStart, periodEnd, bookId)
        .collectAsState(initial = emptyList())
    val transactions by transactionDao.getByTypeAndDateRange(viewType, periodStart, periodEnd, bookId)
        .collectAsState(initial = emptyList())

    val chartData = remember(transactions, periodIndex, periodStart, periodEnd) {
        buildChartData(transactions, periodIndex, periodStart, periodEnd)
    }

    val periodDays = remember(periodIndex, periodStart, periodEnd) {
        val diff = (periodEnd - periodStart) / (1000 * 60 * 60 * 24)
        diff.toInt().coerceAtLeast(1)
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Header
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(Amber500)
                .statusBarsPadding()
                .padding(top = 8.dp, bottom = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Toggle expense/income
            Row(
                modifier = Modifier
                    .clickable { viewType = if (viewType == 0) 1 else 0 }
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (viewType == 0) "支出 ▼" else "收入 ▼",
                    fontSize = 16.sp,
                    color = White,
                    fontWeight = FontWeight.Medium
                )
            }

            Spacer(Modifier.height(8.dp))

            // Period tabs
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 32.dp),
                horizontalArrangement = Arrangement.spacedBy(0.dp)
            ) {
                periods.forEachIndexed { index, label ->
                    val selected = periodIndex == index
                    Surface(
                        onClick = {
                            periodIndex = index
                            periodOffset = 0
                        },
                        color = if (selected) White else Amber500,
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = label,
                            color = if (selected) MinionBlue else White,
                            fontWeight = FontWeight.Medium,
                            fontSize = 14.sp,
                            modifier = Modifier.padding(vertical = 8.dp),
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp)
        ) {
            // Period navigation
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                IconButton(onClick = { periodOffset-- }) {
                    Icon(
                        Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                        contentDescription = "上一期",
                        tint = TextPrimary
                    )
                }
                Text(
                    text = periodLabel,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.padding(horizontal = 8.dp)
                )
                IconButton(
                    onClick = { periodOffset++ },
                    enabled = periodOffset < 0
                ) {
                    Icon(
                        Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = "下一期",
                        tint = if (periodOffset < 0) TextPrimary else Gray400
                    )
                }
            }

            // Summary
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = CardBg),
                shape = RoundedCornerShape(12.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            "总${if (viewType == 0) "支出" else "收入"}",
                            fontSize = 12.sp,
                            color = TextSecondary
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "¥%.2f".format(totalSum),
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (viewType == 0) ExpenseRed else IncomeGreen
                        )
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("日均", fontSize = 12.sp, color = TextSecondary)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "¥%.2f".format(totalSum / periodDays),
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary
                        )
                    }
                }
            }

            Spacer(Modifier.height(16.dp))

            // Line chart
            Text("趋势图", fontWeight = FontWeight.Bold, fontSize = 16.sp)
            Spacer(Modifier.height(8.dp))

            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = White),
                shape = RoundedCornerShape(12.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
            ) {
                LineChart(
                    dataPoints = chartData,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp, bottom = 8.dp, start = 4.dp, end = 4.dp)
                )
            }

            Spacer(Modifier.height(24.dp))

            // Category ranking
            Text(
                "${if (viewType == 0) "支出" else "收入"}排行榜",
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp
            )
            Spacer(Modifier.height(12.dp))

            if (categorySummary.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text("暂无数据", color = TextHint)
                }
            } else {
                categorySummary.forEachIndexed { index, summary ->
                    val ratio = if (totalSum > 0) (summary.total / totalSum).toFloat() else 0f

                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 3.dp),
                        colors = CardDefaults.cardColors(containerColor = White),
                        shape = RoundedCornerShape(8.dp),
                        elevation = CardDefaults.cardElevation(defaultElevation = 0.5.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // Rank number
                            Text(
                                "${index + 1}",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = when (index) {
                                    0 -> MinionBlue
                                    1 -> MinionBlueLight
                                    2 -> MinionBlueDark
                                    else -> TextSecondary
                                },
                                modifier = Modifier.width(20.dp),
                                textAlign = TextAlign.Center
                            )

                            Spacer(Modifier.width(8.dp))

                            Icon(
                                imageVector = CategoryIcons.get(summary.categoryIcon),
                                contentDescription = null,
                                tint = Gray600,
                                modifier = Modifier.size(24.dp)
                            )

                            Spacer(Modifier.width(8.dp))

                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        summary.categoryName,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Medium
                                    )
                                    Text(
                                        "¥%.2f".format(summary.total),
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = if (viewType == 0) ExpenseRed else IncomeGreen
                                    )
                                }
                                Spacer(Modifier.height(4.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    LinearProgressIndicator(
                                        progress = { ratio },
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(8.dp),
                                        color = MinionBlue,
                                        trackColor = Gray200,
                                        strokeCap = StrokeCap.Round,
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        "%.1f%%".format(ratio * 100),
                                        fontSize = 12.sp,
                                        color = TextSecondary,
                                        modifier = Modifier.width(44.dp),
                                        textAlign = TextAlign.End
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(80.dp))
        }
    }
}

private data class PeriodRange(val start: Long, val end: Long, val label: String)

private fun computePeriodRange(periodIndex: Int, offset: Int): PeriodRange {
    val cal = Calendar.getInstance().apply {
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }

    val dateFormat = SimpleDateFormat("M.d", Locale.getDefault())
    val monthFormat = SimpleDateFormat("yyyy年M月", Locale.getDefault())
    val yearFormat = SimpleDateFormat("yyyy年", Locale.getDefault())

    return when (periodIndex) {
        0 -> { // Week
            cal.firstDayOfWeek = Calendar.MONDAY
            cal.set(Calendar.DAY_OF_WEEK, Calendar.MONDAY)
            cal.add(Calendar.WEEK_OF_YEAR, offset)
            val start = cal.timeInMillis
            val startStr = dateFormat.format(cal.time)
            cal.add(Calendar.DAY_OF_YEAR, 6)
            val endStr = dateFormat.format(cal.time)
            cal.add(Calendar.DAY_OF_YEAR, 1)
            val label = if (offset == 0) "本周 ($startStr-$endStr)" else "$startStr-$endStr"
            PeriodRange(start, cal.timeInMillis, label)
        }
        1 -> { // Month
            cal.set(Calendar.DAY_OF_MONTH, 1)
            cal.add(Calendar.MONTH, offset)
            val start = cal.timeInMillis
            val label = monthFormat.format(cal.time)
            cal.add(Calendar.MONTH, 1)
            PeriodRange(start, cal.timeInMillis, label)
        }
        else -> { // Year
            cal.set(Calendar.DAY_OF_YEAR, 1)
            cal.add(Calendar.YEAR, offset)
            val start = cal.timeInMillis
            val label = yearFormat.format(cal.time)
            cal.add(Calendar.YEAR, 1)
            PeriodRange(start, cal.timeInMillis, label)
        }
    }
}

private fun buildChartData(
    transactions: List<Transaction>,
    periodIndex: Int,
    periodStart: Long,
    periodEnd: Long
): List<ChartDataPoint> {
    return when (periodIndex) {
        0 -> buildWeeklyData(transactions, periodStart)
        1 -> buildMonthlyData(transactions, periodStart, periodEnd)
        else -> buildYearlyData(transactions, periodStart)
    }
}

private fun buildWeeklyData(transactions: List<Transaction>, weekStart: Long): List<ChartDataPoint> {
    val dayLabels = listOf("一", "二", "三", "四", "五", "六", "日")
    val dailyTotals = FloatArray(7)

    val cal = Calendar.getInstance()

    transactions.forEach { tx ->
        cal.timeInMillis = tx.date
        val daysDiff = ((cal.timeInMillis - weekStart) / (1000 * 60 * 60 * 24)).toInt()
        if (daysDiff in 0..6) {
            dailyTotals[daysDiff] += tx.amount.toFloat()
        }
    }

    return dayLabels.mapIndexed { i, label -> ChartDataPoint(label, dailyTotals[i]) }
}

private fun buildMonthlyData(
    transactions: List<Transaction>,
    monthStart: Long,
    monthEnd: Long
): List<ChartDataPoint> {
    val cal = Calendar.getInstance().apply { timeInMillis = monthStart }
    val daysInMonth = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
    val dailyTotals = FloatArray(daysInMonth)

    val txCal = Calendar.getInstance()
    transactions.forEach { tx ->
        txCal.timeInMillis = tx.date
        val day = txCal.get(Calendar.DAY_OF_MONTH) - 1
        if (day in 0 until daysInMonth) {
            dailyTotals[day] += tx.amount.toFloat()
        }
    }

    return (1..daysInMonth).map { day ->
        ChartDataPoint("$day", dailyTotals[day - 1])
    }
}

private fun buildYearlyData(transactions: List<Transaction>, yearStart: Long): List<ChartDataPoint> {
    val monthLabels = (1..12).map { "${it}月" }
    val monthlyTotals = FloatArray(12)

    val cal = Calendar.getInstance()
    transactions.forEach { tx ->
        cal.timeInMillis = tx.date
        val month = cal.get(Calendar.MONTH)
        if (month in 0..11) {
            monthlyTotals[month] += tx.amount.toFloat()
        }
    }

    return monthLabels.mapIndexed { i, label -> ChartDataPoint(label, monthlyTotals[i]) }
}
