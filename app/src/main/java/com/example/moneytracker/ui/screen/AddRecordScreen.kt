package com.example.moneytracker.ui.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.moneytracker.data.dao.CategoryDao
import com.example.moneytracker.data.dao.TransactionDao
import com.example.moneytracker.data.entity.Category
import com.example.moneytracker.data.entity.Transaction
import com.example.moneytracker.ui.component.CategoryGrid
import com.example.moneytracker.ui.component.NumberKeyboard
import com.example.moneytracker.ui.component.evaluateExpression
import com.example.moneytracker.ui.theme.*
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddRecordScreen(
    categoryDao: CategoryDao,
    transactionDao: TransactionDao,
    bookId: Long = 1,
    onDismiss: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var currentType by remember { mutableIntStateOf(Category.TYPE_EXPENSE) }

    val expenseCategories by categoryDao.getByType(Category.TYPE_EXPENSE)
        .collectAsState(initial = emptyList())
    val incomeCategories by categoryDao.getByType(Category.TYPE_INCOME)
        .collectAsState(initial = emptyList())

    val categories = if (currentType == Category.TYPE_EXPENSE) expenseCategories else incomeCategories

    var selectedCategory by remember { mutableStateOf<Category?>(null) }
    var amountText by remember { mutableStateOf("") }
    var noteText by remember { mutableStateOf("") }
    var selectedDate by remember { mutableLongStateOf(todayStartMillis()) }
    var showDatePicker by remember { mutableStateOf(false) }

    val displayDateFormat = remember { SimpleDateFormat("M月d日", Locale.getDefault()) }

    LaunchedEffect(categories) {
        if (selectedCategory == null && categories.isNotEmpty()) {
            selectedCategory = categories[0]
        }
    }

    LaunchedEffect(currentType) {
        selectedCategory = null
    }

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = selectedDate)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    datePickerState.selectedDateMillis?.let { selectedDate = it }
                    showDatePicker = false
                }) { Text("确定") }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("取消") }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(White)
    ) {
        // Top bar: 支出/收入 tabs + close
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Amber500)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TabText(
                    text = "支出",
                    selected = currentType == Category.TYPE_EXPENSE,
                    onClick = { currentType = Category.TYPE_EXPENSE }
                )
                Spacer(Modifier.width(32.dp))
                TabText(
                    text = "收入",
                    selected = currentType == Category.TYPE_INCOME,
                    onClick = { currentType = Category.TYPE_INCOME }
                )
            }
            IconButton(onClick = onDismiss) {
                Icon(Icons.Filled.Close, "关闭", tint = White)
            }
        }

        // Category grid
        CategoryGrid(
            categories = categories,
            selectedId = selectedCategory?.id,
            onSelect = { selectedCategory = it },
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        )

        // Amount display + date/note
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(White)
                .padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            // Amount display
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (currentType == Category.TYPE_EXPENSE) "¥" else "¥",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (currentType == Category.TYPE_EXPENSE) ExpenseRed else IncomeGreen
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    text = amountText.ifEmpty { "0" },
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary,
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(Modifier.height(4.dp))

            // Date + note row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Date chip
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(16.dp))
                        .background(Gray100)
                        .clickable { showDatePicker = true }
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Filled.CalendarMonth,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                        tint = TextSecondary
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = if (isToday(selectedDate)) "今天" else displayDateFormat.format(Date(selectedDate)),
                        style = MaterialTheme.typography.bodyMedium
                    )
                }

                // Note input
                OutlinedTextField(
                    value = noteText,
                    onValueChange = { noteText = it },
                    placeholder = { Text("添加备注", style = MaterialTheme.typography.bodyMedium) },
                    modifier = Modifier
                        .weight(1f)
                        .height(40.dp),
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyMedium,
                    colors = OutlinedTextFieldDefaults.colors(
                        unfocusedBorderColor = Divider,
                        focusedBorderColor = MinionBlue
                    )
                )
            }
        }

        // Number keyboard
        NumberKeyboard(
            amountText = amountText,
            onAmountChange = { amountText = it },
            onConfirm = {
                val amount = evaluateExpression(amountText)
                val cat = selectedCategory
                if (amount > 0 && cat != null) {
                    val now = Calendar.getInstance()
                    val recordDate = Calendar.getInstance().apply {
                        timeInMillis = selectedDate
                        set(Calendar.HOUR_OF_DAY, now.get(Calendar.HOUR_OF_DAY))
                        set(Calendar.MINUTE, now.get(Calendar.MINUTE))
                        set(Calendar.SECOND, now.get(Calendar.SECOND))
                    }
                    scope.launch {
                        transactionDao.insert(
                            Transaction(
                                amount = amount,
                                type = currentType,
                                categoryId = cat.id,
                                categoryName = cat.name,
                                categoryIcon = cat.icon,
                                bookId = bookId,
                                date = recordDate.timeInMillis,
                                note = noteText.ifBlank { null }
                            )
                        )
                        onDismiss()
                    }
                }
            }
        )
    }
}

@Composable
private fun TabText(text: String, selected: Boolean, onClick: () -> Unit) {
    Text(
        text = text,
        fontSize = 18.sp,
        fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
        color = if (selected) White else White.copy(alpha = 0.6f),
        modifier = Modifier.clickable(onClick = onClick),
        textAlign = TextAlign.Center
    )
}

private fun todayStartMillis(): Long {
    return Calendar.getInstance().apply {
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }.timeInMillis
}

private fun isToday(millis: Long): Boolean {
    val today = Calendar.getInstance()
    val date = Calendar.getInstance().apply { timeInMillis = millis }
    return today.get(Calendar.YEAR) == date.get(Calendar.YEAR) &&
            today.get(Calendar.DAY_OF_YEAR) == date.get(Calendar.DAY_OF_YEAR)
}
