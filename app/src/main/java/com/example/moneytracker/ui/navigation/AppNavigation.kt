package com.example.moneytracker.ui.navigation

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.moneytracker.data.dao.AccountDao
import com.example.moneytracker.data.dao.BookDao
import com.example.moneytracker.data.dao.BudgetDao
import com.example.moneytracker.data.dao.CategoryDao
import com.example.moneytracker.data.dao.TransactionDao
import com.example.moneytracker.ui.screen.*
import com.example.moneytracker.ui.theme.*

sealed class Screen(val route: String, val label: String, val icon: ImageVector) {
    data object Detail : Screen("detail", "明细", Icons.Filled.Receipt)
    data object Chart : Screen("chart", "图表", Icons.Filled.PieChart)
    data object Budget : Screen("budget", "预算", Icons.Filled.AccountBalanceWallet)
    data object Settings : Screen("settings", "设置", Icons.Filled.Settings)
}

val bottomTabs = listOf(Screen.Detail, Screen.Chart, Screen.Budget, Screen.Settings)

@Composable
fun AppNavigation(
    transactionDao: TransactionDao,
    categoryDao: CategoryDao,
    budgetDao: BudgetDao,
    bookDao: BookDao,
    accountDao: AccountDao
) {
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    var showAddRecord by remember { mutableStateOf(false) }
    var currentBookId by remember { mutableLongStateOf(1L) }

    Box(modifier = Modifier.fillMaxSize()) {
        // Main content
        NavHost(
            navController = navController,
            startDestination = Screen.Detail.route,
            modifier = Modifier.fillMaxSize()
        ) {
            composable(Screen.Detail.route) {
                DetailScreen(transactionDao = transactionDao, bookId = currentBookId)
            }
            composable(Screen.Chart.route) {
                ChartScreen(transactionDao = transactionDao, bookId = currentBookId)
            }
            composable(Screen.Budget.route) {
                BudgetScreen(
                    transactionDao = transactionDao,
                    budgetDao = budgetDao,
                    categoryDao = categoryDao,
                    bookId = currentBookId
                )
            }
            composable(Screen.Settings.route) {
                SettingsScreen(
                    bookDao = bookDao,
                    accountDao = accountDao,
                    transactionDao = transactionDao,
                    budgetDao = budgetDao,
                    currentBookId = currentBookId,
                    onBookSelected = { currentBookId = it }
                )
            }
        }

        // Bottom navigation bar
        if (!showAddRecord) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter)
            ) {
                NavigationBar(
                    containerColor = White,
                    tonalElevation = 8.dp
                ) {
                    bottomTabs.forEachIndexed { index, screen ->
                        if (index == 2) {
                            // Spacer for FAB
                            NavigationBarItem(
                                selected = false,
                                onClick = {},
                                icon = { Spacer(Modifier.size(24.dp)) },
                                label = { },
                                enabled = false
                            )
                        }

                        NavigationBarItem(
                            selected = currentRoute == screen.route,
                            onClick = {
                                navController.navigate(screen.route) {
                                    popUpTo(navController.graph.findStartDestination().id) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = {
                                Icon(
                                    screen.icon,
                                    contentDescription = screen.label,
                                    modifier = Modifier.size(24.dp)
                                )
                            },
                            label = { Text(screen.label) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = MinionBlue,
                                selectedTextColor = MinionBlue,
                                unselectedIconColor = Gray400,
                                unselectedTextColor = Gray400,
                                indicatorColor = MinionBlue.copy(alpha = 0.12f)
                            )
                        )
                    }
                }

                // Floating "+" button
                FloatingActionButton(
                    onClick = { showAddRecord = true },
                    containerColor = MinionBlue,
                    contentColor = White,
                    shape = CircleShape,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .offset(y = (-20).dp)
                        .size(56.dp)
                ) {
                    Icon(
                        Icons.Filled.Add,
                        contentDescription = "记账",
                        modifier = Modifier.size(28.dp)
                    )
                }
            }
        }

        // Add record overlay
        AnimatedVisibility(
            visible = showAddRecord,
            enter = slideInVertically(initialOffsetY = { it }),
            exit = slideOutVertically(targetOffsetY = { it })
        ) {
            AddRecordScreen(
                categoryDao = categoryDao,
                transactionDao = transactionDao,
                bookId = currentBookId,
                onDismiss = { showAddRecord = false }
            )
        }
    }
}
