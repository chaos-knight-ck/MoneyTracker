package com.example.moneytracker.ui.screen

import android.content.Intent
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.moneytracker.data.dao.*
import com.example.moneytracker.data.entity.Account
import com.example.moneytracker.data.entity.Book
import com.example.moneytracker.export.CsvManager
import com.example.moneytracker.ui.component.CategoryIcons
import com.example.moneytracker.ui.theme.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class SettingsSubPage { MAIN, BOOKS, ACCOUNTS, ABOUT }

@Composable
fun SettingsScreen(
    bookDao: BookDao,
    accountDao: AccountDao,
    transactionDao: TransactionDao,
    budgetDao: BudgetDao,
    currentBookId: Long,
    onBookSelected: (Long) -> Unit
) {
    var subPage by remember { mutableStateOf(SettingsSubPage.MAIN) }

    when (subPage) {
        SettingsSubPage.MAIN -> SettingsMainPage(
            bookDao = bookDao,
            accountDao = accountDao,
            transactionDao = transactionDao,
            budgetDao = budgetDao,
            currentBookId = currentBookId,
            onNavigate = { subPage = it }
        )
        SettingsSubPage.BOOKS -> BookManagementPage(
            bookDao = bookDao,
            transactionDao = transactionDao,
            currentBookId = currentBookId,
            onBookSelected = onBookSelected,
            onBack = { subPage = SettingsSubPage.MAIN }
        )
        SettingsSubPage.ACCOUNTS -> AccountManagementPage(
            accountDao = accountDao,
            onBack = { subPage = SettingsSubPage.MAIN }
        )
        SettingsSubPage.ABOUT -> AboutPage(
            onBack = { subPage = SettingsSubPage.MAIN }
        )
    }
}

@Composable
private fun SettingsMainPage(
    bookDao: BookDao,
    accountDao: AccountDao,
    transactionDao: TransactionDao,
    budgetDao: BudgetDao,
    currentBookId: Long,
    onNavigate: (SettingsSubPage) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val currentBook by remember(currentBookId) {
        bookDao.getAll()
    }.collectAsState(initial = emptyList())

    val currentBookName = currentBook.find { it.id == currentBookId }?.name ?: "默认账本"

    var showClearDataDialog by remember { mutableStateOf(false) }
    var showExportingToast by remember { mutableStateOf(false) }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        uri?.let {
            scope.launch {
                val transactions = withContext(Dispatchers.IO) {
                    CsvManager.importTransactions(context, it)
                }
                if (transactions.isNotEmpty()) {
                    withContext(Dispatchers.IO) {
                        transactions.forEach { tx ->
                            transactionDao.insert(tx.copy(bookId = currentBookId))
                        }
                    }
                    Toast.makeText(context, "成功导入 ${transactions.size} 条记录", Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(context, "未找到有效数据", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(Amber500)
                .statusBarsPadding()
                .padding(top = 8.dp, bottom = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("设置", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = White)
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
        ) {
            Spacer(Modifier.height(16.dp))

            SettingsSection(title = "数据管理") {
                SettingsItem(
                    icon = Icons.Filled.MenuBook,
                    title = "我的账本",
                    subtitle = currentBookName,
                    onClick = { onNavigate(SettingsSubPage.BOOKS) }
                )
                SettingsItem(
                    icon = Icons.Filled.AccountBalanceWallet,
                    title = "资产管家",
                    onClick = { onNavigate(SettingsSubPage.ACCOUNTS) }
                )
            }

            Spacer(Modifier.height(12.dp))

            SettingsSection(title = "导入导出") {
                SettingsItem(
                    icon = Icons.Filled.Upload,
                    title = "导出数据 (CSV)",
                    onClick = {
                        scope.launch {
                            val transactions = withContext(Dispatchers.IO) {
                                transactionDao.getAllForExport(currentBookId)
                            }
                            if (transactions.isEmpty()) {
                                Toast.makeText(context, "当前账本没有数据", Toast.LENGTH_SHORT).show()
                                return@launch
                            }
                            val intent = withContext(Dispatchers.IO) {
                                CsvManager.exportTransactions(context, transactions)
                            }
                            if (intent != null) {
                                context.startActivity(Intent.createChooser(intent, "导出记账数据"))
                            }
                        }
                    }
                )
                SettingsItem(
                    icon = Icons.Filled.Download,
                    title = "导入数据 (CSV)",
                    onClick = { importLauncher.launch(arrayOf("text/*")) }
                )
            }

            Spacer(Modifier.height(12.dp))

            SettingsSection(title = "其他") {
                SettingsItem(
                    icon = Icons.Filled.DeleteForever,
                    title = "清空所有数据",
                    titleColor = ExpenseRed,
                    onClick = { showClearDataDialog = true }
                )
                SettingsItem(
                    icon = Icons.Filled.Info,
                    title = "关于",
                    onClick = { onNavigate(SettingsSubPage.ABOUT) }
                )
            }

            Spacer(Modifier.height(80.dp))
        }
    }

    if (showClearDataDialog) {
        AlertDialog(
            onDismissRequest = { showClearDataDialog = false },
            title = { Text("清空所有数据") },
            text = { Text("此操作不可恢复！将清空所有交易记录、预算和资产数据。确定要继续吗？") },
            confirmButton = {
                TextButton(onClick = {
                    scope.launch {
                        withContext(Dispatchers.IO) {
                            transactionDao.deleteAll()
                            budgetDao.deleteAll()
                            accountDao.deleteAll()
                        }
                        Toast.makeText(context, "数据已清空", Toast.LENGTH_SHORT).show()
                    }
                    showClearDataDialog = false
                }) {
                    Text("确定清空", color = ExpenseRed)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearDataDialog = false }) {
                    Text("取消")
                }
            }
        )
    }
}

@Composable
private fun SettingsSection(title: String, content: @Composable ColumnScope.() -> Unit) {
    Column(modifier = Modifier.padding(horizontal = 16.dp)) {
        Text(
            title,
            fontSize = 13.sp,
            color = TextSecondary,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.padding(start = 4.dp, bottom = 8.dp)
        )
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = White),
            shape = RoundedCornerShape(12.dp),
            elevation = CardDefaults.cardElevation(defaultElevation = 0.5.dp)
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                content()
            }
        }
    }
}

@Composable
private fun SettingsItem(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String? = null,
    titleColor: androidx.compose.ui.graphics.Color = TextPrimary,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = Gray600, modifier = Modifier.size(24.dp))
        Spacer(Modifier.width(12.dp))
        Text(
            title,
            fontSize = 15.sp,
            color = titleColor,
            modifier = Modifier.weight(1f)
        )
        if (subtitle != null) {
            Text(subtitle, fontSize = 13.sp, color = TextHint)
            Spacer(Modifier.width(4.dp))
        }
        Icon(
            Icons.Filled.ChevronRight,
            contentDescription = null,
            tint = Gray400,
            modifier = Modifier.size(20.dp)
        )
    }
}

// ===== Book Management =====
@Composable
private fun BookManagementPage(
    bookDao: BookDao,
    transactionDao: TransactionDao,
    currentBookId: Long,
    onBookSelected: (Long) -> Unit,
    onBack: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val books by bookDao.getAll().collectAsState(initial = emptyList())
    var showAddDialog by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf<Book?>(null) }

    Column(modifier = Modifier.fillMaxSize()) {
        SubPageHeader(title = "我的账本", onBack = onBack)

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(books, key = { it.id }) { book ->
                val isSelected = book.id == currentBookId
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = if (isSelected) MinionBlue.copy(alpha = 0.1f) else White
                    ),
                    shape = RoundedCornerShape(12.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.5.dp),
                    onClick = { onBookSelected(book.id) }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Filled.MenuBook,
                            contentDescription = null,
                            tint = if (isSelected) MinionBlue else Gray600,
                            modifier = Modifier.size(28.dp)
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                book.name,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Medium,
                                color = if (isSelected) MinionBlue else TextPrimary
                            )
                            if (!book.description.isNullOrBlank()) {
                                Text(book.description, fontSize = 13.sp, color = TextHint)
                            }
                        }
                        if (isSelected) {
                            Icon(
                                Icons.Filled.Check,
                                contentDescription = "当前账本",
                                tint = MinionBlue,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        if (book.id != 1L) {
                            IconButton(
                                onClick = { showDeleteDialog = book },
                                modifier = Modifier.size(36.dp)
                            ) {
                                Icon(
                                    Icons.Filled.Delete,
                                    contentDescription = "删除",
                                    tint = Gray400,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
            }

            item {
                OutlinedButton(
                    onClick = { showAddDialog = true },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("新建账本")
                }
            }
        }
    }

    if (showAddDialog) {
        AddBookDialog(
            onConfirm = { name, desc ->
                scope.launch {
                    bookDao.insert(Book(name = name, description = desc.ifBlank { null }))
                }
                showAddDialog = false
            },
            onDismiss = { showAddDialog = false }
        )
    }

    val bookToDelete = showDeleteDialog
    if (bookToDelete != null) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = null },
            title = { Text("删除账本") },
            text = { Text("删除「${bookToDelete.name}」账本后，该账本下的所有交易记录也将被删除。确定要继续吗？") },
            confirmButton = {
                TextButton(onClick = {
                    scope.launch {
                        withContext(Dispatchers.IO) {
                            transactionDao.deleteByBook(bookToDelete.id)
                            bookDao.delete(bookToDelete)
                        }
                        if (currentBookId == bookToDelete.id) {
                            onBookSelected(1L)
                        }
                    }
                    showDeleteDialog = null
                }) {
                    Text("确定删除", color = ExpenseRed)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = null }) { Text("取消") }
            }
        )
    }
}

@Composable
private fun AddBookDialog(
    onConfirm: (name: String, description: String) -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("新建账本") },
        text = {
            Column {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("账本名称") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("描述（可选）") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = { if (name.isNotBlank()) onConfirm(name.trim(), description.trim()) },
                enabled = name.isNotBlank()
            ) {
                Text("确定", color = MinionBlue)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("取消") }
        }
    )
}

// ===== Account (Asset) Management =====
@Composable
private fun AccountManagementPage(
    accountDao: AccountDao,
    onBack: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val accounts by accountDao.getAll().collectAsState(initial = emptyList())
    val totalBalance by accountDao.getTotalBalance().collectAsState(initial = 0.0)

    var showAddDialog by remember { mutableStateOf(false) }
    var editingAccount by remember { mutableStateOf<Account?>(null) }

    Column(modifier = Modifier.fillMaxSize()) {
        SubPageHeader(title = "资产管家", onBack = onBack)

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MinionBlue),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text("总资产", color = White.copy(alpha = 0.8f), fontSize = 14.sp)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "¥ %.2f".format(totalBalance),
                            color = White,
                            fontSize = 28.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            items(accounts, key = { it.id }) { account ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = White),
                    shape = RoundedCornerShape(12.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.5.dp),
                    onClick = { editingAccount = account }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            CategoryIcons.get(account.icon),
                            contentDescription = null,
                            tint = MinionBlue,
                            modifier = Modifier.size(28.dp)
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                account.name,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                Account.typeLabel(account.type),
                                fontSize = 12.sp,
                                color = TextHint
                            )
                        }
                        Text(
                            "¥ %.2f".format(account.balance),
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (account.balance >= 0) TextPrimary else ExpenseRed
                        )
                    }
                }
            }

            item {
                OutlinedButton(
                    onClick = { showAddDialog = true },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("添加账户")
                }
            }
        }
    }

    if (showAddDialog) {
        AccountEditDialog(
            account = null,
            onConfirm = { name, type, icon, balance ->
                scope.launch {
                    accountDao.insert(
                        Account(
                            name = name,
                            type = type,
                            icon = icon,
                            balance = balance,
                            sortOrder = accounts.size + 1
                        )
                    )
                }
                showAddDialog = false
            },
            onDelete = null,
            onDismiss = { showAddDialog = false }
        )
    }

    val editing = editingAccount
    if (editing != null) {
        AccountEditDialog(
            account = editing,
            onConfirm = { name, type, icon, balance ->
                scope.launch {
                    accountDao.update(editing.copy(name = name, type = type, icon = icon, balance = balance))
                }
                editingAccount = null
            },
            onDelete = {
                scope.launch { accountDao.delete(editing) }
                editingAccount = null
            },
            onDismiss = { editingAccount = null }
        )
    }
}

@Composable
private fun AccountEditDialog(
    account: Account?,
    onConfirm: (name: String, type: String, icon: String, balance: Double) -> Unit,
    onDelete: (() -> Unit)?,
    onDismiss: () -> Unit
) {
    val isNew = account == null
    var name by remember { mutableStateOf(account?.name ?: "") }
    var balanceText by remember {
        mutableStateOf(if (account != null) "%.2f".format(account.balance) else "")
    }

    val accountTypes = listOf(
        Account.TYPE_CASH to "现金",
        Account.TYPE_BANK to "银行卡",
        Account.TYPE_ALIPAY to "支付宝",
        Account.TYPE_WECHAT to "微信",
        Account.TYPE_CREDIT to "信用卡",
        Account.TYPE_OTHER to "其他",
    )
    val typeIcons = mapOf(
        Account.TYPE_CASH to "payments",
        Account.TYPE_BANK to "account_balance",
        Account.TYPE_ALIPAY to "account_balance_wallet",
        Account.TYPE_WECHAT to "chat",
        Account.TYPE_CREDIT to "credit_card",
        Account.TYPE_OTHER to "more_horiz",
    )
    var selectedType by remember { mutableStateOf(account?.type ?: Account.TYPE_CASH) }
    var typeExpanded by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (isNew) "添加账户" else "编辑账户") },
        text = {
            Column {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("账户名称") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(Modifier.height(8.dp))

                Box(modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = accountTypes.find { it.first == selectedType }?.second ?: "",
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("账户类型") },
                        trailingIcon = {
                            Icon(Icons.Filled.ArrowDropDown, contentDescription = null)
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .clickable { typeExpanded = !typeExpanded }
                    )
                    DropdownMenu(
                        expanded = typeExpanded,
                        onDismissRequest = { typeExpanded = false }
                    ) {
                        accountTypes.forEach { (type, label) ->
                            DropdownMenuItem(
                                text = {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            CategoryIcons.get(typeIcons[type] ?: "more_horiz"),
                                            contentDescription = null,
                                            modifier = Modifier.size(20.dp),
                                            tint = Gray600
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        Text(label)
                                    }
                                },
                                onClick = {
                                    selectedType = type
                                    typeExpanded = false
                                }
                            )
                        }
                    }
                }

                Spacer(Modifier.height(8.dp))

                OutlinedTextField(
                    value = balanceText,
                    onValueChange = { newValue ->
                        val filtered = newValue.filter { it.isDigit() || it == '.' || it == '-' }
                        val minusCount = filtered.count { it == '-' }
                        val dotCount = filtered.count { it == '.' }
                        if (minusCount <= 1 && dotCount <= 1) {
                            balanceText = filtered
                        }
                    },
                    label = { Text("余额") },
                    prefix = { Text("¥ ") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                if (onDelete != null) {
                    Spacer(Modifier.height(8.dp))
                    TextButton(
                        onClick = onDelete,
                        colors = ButtonDefaults.textButtonColors(contentColor = ExpenseRed)
                    ) {
                        Text("删除此账户")
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val balance = balanceText.toDoubleOrNull() ?: 0.0
                    if (name.isNotBlank()) {
                        onConfirm(name.trim(), selectedType, typeIcons[selectedType] ?: "more_horiz", balance)
                    }
                },
                enabled = name.isNotBlank()
            ) {
                Text("确定", color = MinionBlue)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("取消") }
        }
    )
}

// ===== About Page =====
@Composable
private fun AboutPage(onBack: () -> Unit) {
    Column(modifier = Modifier.fillMaxSize()) {
        SubPageHeader(title = "关于", onBack = onBack)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                Icons.Filled.AccountBalanceWallet,
                contentDescription = null,
                tint = Amber500,
                modifier = Modifier.size(64.dp)
            )
            Spacer(Modifier.height(16.dp))
            Text(
                "小黄人记账",
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                color = TextPrimary
            )
            Spacer(Modifier.height(4.dp))
            Text("MinionTracker v1.0", fontSize = 14.sp, color = TextSecondary)
            Spacer(Modifier.height(24.dp))
            Text(
                "纯本地记账工具\n无广告 · 无会员 · 无网络\nBa-na-na! 🍌",
                fontSize = 14.sp,
                color = TextHint,
                lineHeight = 22.sp,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )
        }
    }
}

// ===== Common Components =====
@Composable
private fun SubPageHeader(title: String, onBack: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Amber500)
            .statusBarsPadding()
            .padding(horizontal = 4.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = onBack) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回", tint = White)
        }
        Text(
            title,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            color = White,
            modifier = Modifier.weight(1f)
        )
        Spacer(Modifier.width(48.dp))
    }
}
