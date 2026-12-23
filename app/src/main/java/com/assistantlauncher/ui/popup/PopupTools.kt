package com.assistantlauncher.ui.popup

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.assistantlauncher.ui.theme.ExpressiveType
import com.assistantlauncher.ui.theme.googleSansFlex
import java.math.BigDecimal
import java.math.RoundingMode
import java.text.DecimalFormat

/**
 * Built-in standard Calculator tool that morphs directly inside the SearchMax floating popup.
 * Uses Android ClipboardManager directly (zero deprecation warnings, 100% offline).
 */
@Composable
fun CalculatorToolView(
    hapticsEnabled: Boolean,
    onBack: () -> Unit,
    onCopied: () -> Unit
) {
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current

    var expression by remember { mutableStateOf("") }
    var evaluatedFinal by remember { mutableStateOf(false) }

    val livePreview = remember(expression) {
        if (expression.isBlank()) ""
        else MathEvaluator.evaluateOrNull(expression)?.let { formatNumber(it) } ?: ""
    }

    val digitStyle = googleSansFlex(size = 20.sp, lineHeight = 24.sp, weight = 600, width = 102f, roundness = 90f, opticalSize = 20f)
    val displayExprStyle = googleSansFlex(size = 34.sp, lineHeight = 38.sp, weight = 520, width = 94f, roundness = 100f, opticalSize = 36f)
    val previewStyle = googleSansFlex(size = 18.sp, lineHeight = 22.sp, weight = 520, width = 100f, roundness = 80f, opticalSize = 18f)

    fun tapKey(action: () -> Unit) {
        if (hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        action()
    }

    fun appendToken(token: String) {
        val isOp = token in setOf("+", "−", "×", "÷", "%")
        if (evaluatedFinal && !isOp) {
            expression = token
        } else {
            expression += token
        }
        evaluatedFinal = false
    }

    fun toggleParen() {
        val openCount = expression.count { it == '(' }
        val closeCount = expression.count { it == ')' }
        val last = expression.lastOrNull()
        val needsOpen = openCount == closeCount || last == null || last in setOf('(', '+', '−', '×', '÷')
        if (evaluatedFinal) {
            expression = "("
            evaluatedFinal = false
        } else {
            expression += if (needsOpen) "(" else ")"
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 14.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, end = 14.dp, top = 14.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    onClick = onBack,
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier.size(38.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back",
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
                Text(
                    text = "Calculator",
                    style = ExpressiveType.PopupHeader,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            Surface(
                onClick = {
                    val toCopy = if (livePreview.isNotBlank()) livePreview else expression
                    if (toCopy.isNotBlank()) {
                        tapKey {
                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                            cm?.setPrimaryClip(ClipData.newPlainText("Calculator result", toCopy))
                            onCopied()
                        }
                    }
                },
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ContentCopy,
                        contentDescription = "Copy result",
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = "Copy",
                        style = ExpressiveType.ModeChip,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }
        }

        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 6.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 14.dp),
                horizontalAlignment = Alignment.End
            ) {
                Text(
                    text = expression.ifEmpty { "0" },
                    style = displayExprStyle,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    textAlign = TextAlign.End,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(4.dp))
                androidx.compose.animation.AnimatedContent(
                    targetState = if (expression.isNotBlank() && !evaluatedFinal && livePreview.isNotBlank()) "= $livePreview" else " ",
                    transitionSpec = {
                        androidx.compose.animation.fadeIn(androidx.compose.animation.core.tween(110)) togetherWith
                            androidx.compose.animation.fadeOut(androidx.compose.animation.core.tween(80))
                    },
                    label = "calcPreview"
                ) { text ->
                    Text(
                        text = text,
                        style = previewStyle,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        textAlign = TextAlign.End
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        val rows = listOf(
            listOf("AC", "( )", "%", "÷"),
            listOf("7", "8", "9", "×"),
            listOf("4", "5", "6", "−"),
            listOf("1", "2", "3", "+"),
            listOf("0", ".", "DEL", "=")
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            rows.forEach { rowKeys ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    rowKeys.forEach { key ->
                        val bg = when (key) {
                            "AC" -> MaterialTheme.colorScheme.tertiaryContainer
                            "=" -> MaterialTheme.colorScheme.primary
                            "( )", "%", "÷", "×", "−", "+" -> MaterialTheme.colorScheme.secondaryContainer
                            else -> MaterialTheme.colorScheme.surfaceContainerHigh
                        }
                        val fg = when (key) {
                            "AC" -> MaterialTheme.colorScheme.onTertiaryContainer
                            "=" -> MaterialTheme.colorScheme.onPrimary
                            "( )", "%", "÷", "×", "−", "+" -> MaterialTheme.colorScheme.onSecondaryContainer
                            else -> MaterialTheme.colorScheme.onSurface
                        }
                        Surface(
                            onClick = {
                                tapKey {
                                    when (key) {
                                        "AC" -> {
                                            expression = ""
                                            evaluatedFinal = false
                                        }
                                        "( )" -> toggleParen()
                                        "DEL" -> {
                                            if (expression.isNotEmpty()) {
                                                expression = expression.dropLast(1)
                                            }
                                            evaluatedFinal = false
                                        }
                                        "=" -> {
                                            val result = MathEvaluator.evaluateOrNull(expression)
                                            if (result != null) {
                                                expression = formatNumber(result)
                                                evaluatedFinal = true
                                            }
                                        }
                                        else -> appendToken(key)
                                    }
                                }
                            },
                            shape = RoundedCornerShape(22.dp),
                            color = bg,
                            modifier = Modifier
                                .weight(1f)
                                .height(50.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                if (key == "DEL") {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.Backspace,
                                        contentDescription = "Backspace",
                                        tint = fg,
                                        modifier = Modifier.size(20.dp)
                                    )
                                } else {
                                    Text(text = key, style = digitStyle, color = fg)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun formatNumber(value: Double): String {
    if (value.isNaN() || value.isInfinite()) return "Error"
    return runCatching {
        val bd = BigDecimal.valueOf(value).setScale(10, RoundingMode.HALF_UP).stripTrailingZeros()
        if (bd.abs() >= BigDecimal("1E12") || (bd.abs() > BigDecimal.ZERO && bd.abs() < BigDecimal("1E-7"))) {
            DecimalFormat("0.#####E0").format(bd)
        } else {
            bd.toPlainString()
        }
    }.getOrDefault(value.toString())
}

private object MathEvaluator {
    fun evaluateOrNull(raw: String): Double? {
        val expr = raw
            .replace("×", "*")
            .replace("÷", "/")
            .replace("−", "-")
            .replace(" ", "")
        if (expr.isEmpty()) return null
        return runCatching {
            val parser = Parser(expr)
            val result = parser.parseExpression()
            if (parser.pos != expr.length) return null
            if (result.isNaN() || result.isInfinite()) null else result
        }.getOrNull()
    }

    private class Parser(private val s: String) {
        var pos = 0

        private fun peek(): Char? = if (pos < s.length) s[pos] else null

        fun parseExpression(): Double {
            var value = parseTerm()
            while (true) {
                when (peek()) {
                    '+' -> { pos++; value += parseTerm() }
                    '-' -> { pos++; value -= parseTerm() }
                    else -> return value
                }
            }
        }

        private fun parseTerm(): Double {
            var value = parseUnary()
            while (true) {
                when (peek()) {
                    '*' -> { pos++; value *= parseUnary() }
                    '/' -> {
                        pos++
                        val divisor = parseUnary()
                        value = if (divisor == 0.0) Double.NaN else value / divisor
                    }
                    else -> return value
                }
            }
        }

        private fun parseUnary(): Double = when (peek()) {
            '+' -> { pos++; parseUnary() }
            '-' -> { pos++; -parseUnary() }
            else -> parsePostfix()
        }

        private fun parsePostfix(): Double {
            var value = parsePrimary()
            while (peek() == '%') {
                pos++
                value /= 100.0
            }
            return value
        }

        private fun parsePrimary(): Double {
            if (peek() == '(') {
                pos++
                val inner = parseExpression()
                if (peek() == ')') pos++
                return inner
            }
            val start = pos
            while (peek()?.let { it.isDigit() || it == '.' } == true) {
                pos++
            }
            if (start == pos) error("Expected number at $pos")
            return s.substring(start, pos).toDouble()
        }
    }
}
