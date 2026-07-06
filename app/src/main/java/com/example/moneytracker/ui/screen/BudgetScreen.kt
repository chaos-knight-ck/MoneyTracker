package com.example.moneytracker.ui.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.moneytracker.data.dao.BudgetDao
import com.example.moneytracker.data.dao.TransactionDao
import com.example.moneytracker.data.dao.CategoryDao
import com.example.moneytracker.data.entity.Budget
import com.example.moneytracker.data.entity.Category
import com.example.moneytracker.ui.component.CategoryIcons
import com.example.moneytracker.ui.theme.*
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*
import kotlin.math.abs

@Composable
fun BudgetScreen(
    transactionDao: TransactionDao,
    budgetDao: BudgetDao,
    categoryDao: CategoryDao,
    bookId: Long = 1
) {
    var monthOffset by remember { mutableIntStateOf(0) }

    val yearMonth = remember(monthOffset) {
        val cal = Calendar.getInstance()
        cal.add(Calendar.MONTH, monthOffset)
        SimpleDateFormat("yyyy-MM", Locale.getDefault()).format(cal.time)
    }

    val monthLabel = remember(monthOffset) {
        val cal = Calendar.getInstance()
        cal.add(Calendar.MONTH, monthOffset)
        SimpleDateFormat("yyyy年M月", Locale.getDefault()).format(cal.time)
    }

    val (monthStart, monthEnd) = remember(monthOffset) {
        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            set(Calendar.DAY_OF_MONTH, 1)
            add(Calendar.MONTH, monthOffset)
        }
        val start = cal.timeInMillis
        cal.add(Calendar.MONTH, 1)
        Pair(start, cal.timeInMillis)
    }

    val totalBudget by budgetDao.getTotalBudget(yearMonth).collectAsState(initial = null)
    val categoryBudgets by budgetDao.getCategoryBudgets(yearMonth).collectAsState(initial = emptyList())
    val totalExpense by transactionDao.getSumByType(0, monthStart, monthEnd, bookId).collectAsState(initial = 0.0)
    val categorySummary by transactionDao.getCategorySummary(0, monthStart, monthEnd, bookId).collectAsState(initial = emptyList())
    val expenseCategories by categoryDao.getByType(Category.TYPE_EXPENSE).collectAsState(initial = emptyList())

    var showTotalBudgetDialog by remember { mutableStateOf(false) }
    var showAddCategoryDialog by remember { mutableStateOf(false) }
    var editingCategoryBudget by remember { mutableStateOf<Budget?>(null) }

    val scope = rememberCoroutineScope()

    Column(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(Amber500)
                .statusBarsPadding()
                .padding(top = 8.dp, bottom = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                "预算",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = White
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp)
        ) {
            // Month navigation
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                IconButton(onClick = { monthOffset-- }) {
                    Icon(
                        Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                        contentDescription = "上月",
                        tint = TextPrimary
                    )
                }
                Text(
                    text = monthLabel,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.padding(horizontal = 8.dp)
                )
                IconButton(
                    onClick = { monthOffset++ },
                    enabled = monthOffset < 0
                ) {
                    Icon(
                        Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = "下月",
                        tint = if (monthOffset < 0) TextPrimary else Gray400
                    )
                }
            }

            // Total budget card
            val budget = totalBudget
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = White),
                shape = RoundedCornerShape(12.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp)
                ) {
                    if (budget == null) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 16.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("尚未设置月度预算", color = TextHint, fontSize = 14.sp)
                                Spacer(Modifier.height(12.dp))
                                Button(
                                    onClick = { showTotalBudgetDialog = true },
                                    colors = ButtonDefaults.buttonColors(containerColor = MinionBlue)
                                ) {
                                    Text("设置预算")
                                }
                            }
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("月度预算", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                            TextButton(onClick = { showTotalBudgetDialog = true }) {
                                Text("编辑", color = MinionBlue)
                            }
                        }

                        Spacer(Modifier.height(8.dp))

                        val remaining = budget.amount - totalExpense
                        val isOverBudget = remaining < 0
                        val ratio = if (budget.amount > 0) (totalExpense / budget.amount).toFloat() else 0f

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("预算", fontSize = 12.sp, color = TextSecondary)
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    "¥%.2f".format(budget.amount),
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("已花费", fontSize = 12.sp, color = TextSecondary)
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    "¥%.2f".format(totalExpense),
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isOverBudget) ExpenseRed else TextPrimary
                                )
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    if (isOverBudget) "超支" else "剩余",
                                    fontSize = 12.sp,
                                    color = TextSecondary
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    "¥%.2f".format(abs(remaining)),
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isOverBudget) ExpenseRed else IncomeGreen
                                )
                            }
                        }

                        Spacer(Modifier.height(12.dp))

                        LinearProgressIndicator(
                            progress = { ratio.coerceIn(0f, 1f) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(12.dp),
                            color = if (isOverBudget) ExpenseRed else MinionBlue,
                            trackColor = Gray200,
                            strokeCap = StrokeCap.Round,
                        )

                        Spacer(Modifier.height(4.dp))

                        Text(
                            "%.1f%%".format(ratio * 100),
                            fontSize = 12.sp,
                            color = if (isOverBudget) ExpenseRed else TextSecondary,
                            modifier = Modifier.fillMaxWidth(),
                            textAlign = TextAlign.End
                        )

                        if (isOverBudget) {
                            Spacer(Modifier.height(8.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(
                                        ExpenseRed.copy(alpha = 0.1f),
                                        RoundedCornerShape(8.dp)
                                    )
                                    .padding(horizontal = 12.dp, vertical = 8.dp)
                            ) {
                                Icon(
                                    Icons.Filled.Warning,
                                    contentDescription = null,
                                    tint = ExpenseRed,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    "已超支 ¥%.2f，请注意控制开支".format(abs(remaining)),
                                    color = ExpenseRed,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(24.dp))

            // Category budgets
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("分类预算", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                TextButton(onClick = { showAddCategoryDialog = true }) {
                    Text("+ 添加", color = MinionBlue, fontWeight = FontWeight.Medium)
                }
            }

            Spacer(Modifier.height(8.dp))

            if (categoryBudgets.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text("暂无分类预算，点击右上角添加", color = TextHint, fontSize = 14.sp)
                }
            } else {
                val categorySpentMap = categorySummary.associate { it.categoryName to it.total }

                categoryBudgets.forEach { catBudget ->
                    val spent = categorySpentMap[catBudget.categoryName] ?: 0.0
                    val catRemaining = catBudget.amount - spent
                    val isOver = catRemaining < 0
                    val catRatio = if (catBudget.amount > 0) (spent / catBudget.amount).toFloat() else 0f

                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        colors = CardDefaults.cardColors(containerColor = White),
                        shape = RoundedCornerShape(8.dp),
                        elevation = CardDefaults.cardElevation(defaultElevation = 0.5.dp),
                        onClick = { editingCategoryBudget = catBudget }
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = CategoryIcons.get(catBudget.categoryIcon),
                                    contentDescription = null,
                                    tint = Gray600,
                                    modifier = Modifier.size(24.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    catBudget.categoryName,
                                    fontWeight = FontWeight.Medium,
                                    fontSize = 14.sp,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    "¥%.2f / ¥%.2f".format(spent, catBudget.amount),
                                    fontSize = 13.sp,
                                    color = if (isOver) ExpenseRed else TextSecondary
                                )
                            }

                            Spacer(Modifier.height(8.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                LinearProgressIndicator(
                                    progress = { catRatio.coerceIn(0f, 1f) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(8.dp),
                                    color = if (isOver) ExpenseRed else MinionBlue,
                                    trackColor = Gray200,
                                    strokeCap = StrokeCap.Round,
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    if (isOver) "超支¥%.0f".format(abs(catRemaining))
                                    else "剩余¥%.0f".format(catRemaining),
                                    fontSize = 11.sp,
                                    color = if (isOver) ExpenseRed else TextSecondary,
                                    modifier = Modifier.width(72.dp),
                                    textAlign = TextAlign.End
                                )
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(80.dp))
        }
    }

    // Total budget dialog
    if (showTotalBudgetDialog) {
        BudgetAmountDialog(
            title = "设置月度预算",
            initialAmount = totalBudget?.amount ?: 0.0,
            onConfirm = { amount ->
                scope.launch {
                    val existing = budgetDao.get(yearMonth, 0)
                    budgetDao.insert(
                        Budget(
                            id = existing?.id ?: 0,
                            amount = amount,
                            yearMonth = yearMonth
                        )
                    )
                }
                showTotalBudgetDialog = false
            },
            onDismiss = { showTotalBudgetDialog = false }
        )
    }

    // Add category budget dialog
    if (showAddCategoryDialog) {
        CategoryBudgetAddDialog(
            categories = expenseCategories,
            existingCategoryIds = categoryBudgets.map { it.categoryId }.toSet(),
            onConfirm = { category, amount ->
                scope.launch {
                    budgetDao.insert(
                        Budget(
                            categoryId = category.id,
                            categoryName = category.name,
                            categoryIcon = category.icon,
                            amount = amount,
                            yearMonth = yearMonth
                        )
                    )
                }
                showAddCategoryDialog = false
            },
            onDismiss = { showAddCategoryDialog = false }
        )
    }

    // Edit category budget dialog
    val editing = editingCategoryBudget
    if (editing != null) {
        CategoryBudgetEditDialog(
            budget = editing,
            onConfirm = { amount ->
                scope.launch {
                    budgetDao.insert(editing.copy(amount = amount))
                }
                editingCategoryBudget = null
            },
            onDelete = {
                scope.launch {
                    budgetDao.delete(editing)
                }
                editingCategoryBudget = null
            },
            onDismiss = { editingCategoryBudget = null }
        )
    }
}

@Composable
private fun BudgetAmountDialog(
    title: String,
    initialAmount: Double,
    onConfirm: (Double) -> Unit,
    onDismiss: () -> Unit
) {
    var amountText by remember {
        mutableStateOf(if (initialAmount > 0) "%.2f".format(initialAmount) else "")
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            OutlinedTextField(
                value = amountText,
                onValueChange = { newValue ->
                    val filtered = newValue.filter { it.isDigit() || it == '.' }
                    if (filtered.count { it == '.' } <= 1) {
                        amountText = filtered
                    }
                },
                label = { Text("金额") },
                prefix = { Text("¥ ") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val amount = amountText.toDoubleOrNull()
                    if (amount != null && amount > 0) onConfirm(amount)
                },
                enabled = amountText.toDoubleOrNull()?.let { it > 0 } == true
            ) {
                Text("确定", color = MinionBlue)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("取消") }
        }
    )
}

@Composable
private fun CategoryBudgetAddDialog(
    categories: List<Category>,
    existingCategoryIds: Set<Long>,
    onConfirm: (Category, Double) -> Unit,
    onDismiss: () -> Unit
) {
    var selectedCategory by remember { mutableStateOf<Category?>(null) }
    var amountText by remember { mutableStateOf("") }
    var expanded by remember { mutableStateOf(false) }

    val availableCategories = categories.filter { it.id !in existingCategoryIds }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("添加分类预算") },
        text = {
            Column {
                Box(modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = selectedCategory?.name ?: "",
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("选择分类") },
                        trailingIcon = {
                            Icon(Icons.Filled.ArrowDropDown, contentDescription = null)
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .clickable { expanded = !expanded }
                    )
                    DropdownMenu(
                        expanded = expanded,
                        onDismissRequest = { expanded = false }
                    ) {
                        availableCategories.forEach { category ->
                            DropdownMenuItem(
                                text = {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            CategoryIcons.get(category.icon),
                                            contentDescription = null,
                                            modifier = Modifier.size(20.dp),
                                            tint = Gray600
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        Text(category.name)
                                    }
                                },
                                onClick = {
                                    selectedCategory = category
                                    expanded = false
                                }
                            )
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))

                OutlinedTextField(
                    value = amountText,
                    onValueChange = { newValue ->
                        val filtered = newValue.filter { it.isDigit() || it == '.' }
                        if (filtered.count { it == '.' } <= 1) {
                            amountText = filtered
                        }
                    },
                    label = { Text("预算金额") },
                    prefix = { Text("¥ ") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val amount = amountText.toDoubleOrNull()
                    val cat = selectedCategory
                    if (cat != null && amount != null && amount > 0) onConfirm(cat, amount)
                },
                enabled = selectedCategory != null && amountText.toDoubleOrNull()?.let { it > 0 } == true
            ) {
                Text("确定", color = MinionBlue)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("取消") }
        }
    )
}

@Composable
private fun CategoryBudgetEditDialog(
    budget: Budget,
    onConfirm: (Double) -> Unit,
    onDelete: () -> Unit,
    onDismiss: () -> Unit
) {
    var amountText by remember { mutableStateOf("%.2f".format(budget.amount)) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("编辑分类预算") },
        text = {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        CategoryIcons.get(budget.categoryIcon),
                        contentDescription = null,
                        tint = Gray600,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(budget.categoryName, fontWeight = FontWeight.Medium)
                }

                Spacer(Modifier.height(12.dp))

                OutlinedTextField(
                    value = amountText,
                    onValueChange = { newValue ->
                        val filtered = newValue.filter { it.isDigit() || it == '.' }
                        if (filtered.count { it == '.' } <= 1) {
                            amountText = filtered
                        }
                    },
                    label = { Text("预算金额") },
                    prefix = { Text("¥ ") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(Modifier.height(8.dp))

                TextButton(
                    onClick = onDelete,
                    colors = ButtonDefaults.textButtonColors(contentColor = ExpenseRed)
                ) {
                    Text("删除此分类预算")
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val amount = amountText.toDoubleOrNull()
                    if (amount != null && amount > 0) onConfirm(amount)
                },
                enabled = amountText.toDoubleOrNull()?.let { it > 0 } == true
            ) {
                Text("确定", color = MinionBlue)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("取消") }
        }
    )
}
