package com.example.moneytracker.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Backspace
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.moneytracker.ui.theme.*

@Composable
fun NumberKeyboard(
    amountText: String,
    onAmountChange: (String) -> Unit,
    onConfirm: () -> Unit,
    modifier: Modifier = Modifier
) {
    val keys = listOf(
        listOf("7", "8", "9", "DEL"),
        listOf("4", "5", "6", "+"),
        listOf("1", "2", "3", "-"),
        listOf(".", "0", "", "OK"),
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(Gray100)
            .padding(4.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        keys.forEach { row ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                row.forEach { key ->
                    if (key.isEmpty()) {
                        Spacer(Modifier.weight(1f))
                    } else {
                        KeyButton(
                            key = key,
                            modifier = Modifier.weight(1f),
                            isHighlight = key == "OK",
                            onClick = {
                                when (key) {
                                    "DEL" -> {
                                        if (amountText.isNotEmpty()) {
                                            onAmountChange(amountText.dropLast(1))
                                        }
                                    }
                                    "OK" -> onConfirm()
                                    "+" -> {
                                        val current = amountText.toDoubleOrNull()
                                        if (current != null && !amountText.endsWith("+") && !amountText.endsWith("-")) {
                                            onAmountChange("$amountText+")
                                        }
                                    }
                                    "-" -> {
                                        val current = amountText.toDoubleOrNull()
                                        if (current != null && !amountText.endsWith("+") && !amountText.endsWith("-")) {
                                            onAmountChange("$amountText-")
                                        }
                                    }
                                    "." -> {
                                        val lastSegment = amountText.split("+", "-").lastOrNull() ?: ""
                                        if (!lastSegment.contains(".") && lastSegment.length < 8) {
                                            onAmountChange(if (amountText.isEmpty() || amountText.endsWith("+") || amountText.endsWith("-")) "${amountText}0." else "$amountText.")
                                        }
                                    }
                                    else -> {
                                        val lastSegment = amountText.split("+", "-").lastOrNull() ?: ""
                                        val decimalIdx = lastSegment.indexOf(".")
                                        if (decimalIdx >= 0 && lastSegment.length - decimalIdx > 2) return@KeyButton
                                        if (lastSegment.length >= 8) return@KeyButton
                                        onAmountChange(amountText + key)
                                    }
                                }
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun KeyButton(
    key: String,
    modifier: Modifier = Modifier,
    isHighlight: Boolean = false,
    onClick: () -> Unit
) {
    Box(
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(if (isHighlight) MinionBlue else White)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        when (key) {
            "DEL" -> Icon(
                Icons.Filled.Backspace,
                contentDescription = "删除",
                tint = TextPrimary,
                modifier = Modifier.size(22.dp)
            )
            "OK" -> Text(
                "确定",
                color = White,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold
            )
            else -> Text(
                key,
                color = TextPrimary,
                fontSize = 20.sp,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

fun evaluateExpression(expr: String): Double {
    if (expr.isBlank()) return 0.0
    val cleaned = expr.trimEnd('+', '-')
    if (cleaned.isBlank()) return 0.0

    var result = 0.0
    var currentNum = ""
    var currentOp = '+'

    for (ch in "$cleaned+") {
        if (ch == '+' || ch == '-') {
            val num = currentNum.toDoubleOrNull() ?: 0.0
            result = if (currentOp == '+') result + num else result - num
            currentOp = ch
            currentNum = ""
        } else {
            currentNum += ch
        }
    }
    return result
}
