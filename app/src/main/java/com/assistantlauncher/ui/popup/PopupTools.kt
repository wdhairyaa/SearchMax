package com.assistantlauncher.ui.popup

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.assistantlauncher.data.LandscapeSide
import com.assistantlauncher.ui.theme.ExpressiveType
import com.assistantlauncher.ui.theme.googleSansFlex
import java.math.BigDecimal
import java.math.RoundingMode
import java.text.DecimalFormat
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.Month
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.time.temporal.ChronoUnit
import java.time.temporal.WeekFields
import java.util.Locale

/**
 * Built-in standard Calculator tool that morphs directly inside the SearchMax floating popup.
 * Uses Android ClipboardManager directly (zero deprecation warnings, 100% offline).
 */
@Composable
fun CalculatorToolView(
    hapticsEnabled: Boolean,
    onBack: () -> Unit,
    onCopied: () -> Unit,
    isLandscape: Boolean = false,
    landscapeSide: LandscapeSide = LandscapeSide.LEFT
) {
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current

    var expression by remember { mutableStateOf("") }
    var evaluatedFinal by remember { mutableStateOf(false) }
    var history by remember { mutableStateOf(listOf<Pair<String, String>>()) }

    val livePreview = remember(expression) {
        if (expression.isBlank()) ""
        else MathEvaluator.evaluateOrNull(expression)?.let { formatNumber(it) } ?: ""
    }

    val digitStyle = googleSansFlex(
        size = if (isLandscape) 19.sp else 20.sp,
        lineHeight = if (isLandscape) 22.sp else 24.sp,
        weight = 600,
        width = 102f,
        roundness = 90f,
        opticalSize = 20f
    )
    val displayExprStyle = googleSansFlex(
        size = if (isLandscape) 32.sp else 34.sp,
        lineHeight = if (isLandscape) 36.sp else 38.sp,
        weight = 520,
        width = 94f,
        roundness = 100f,
        opticalSize = 36f
    )
    val previewStyle = googleSansFlex(
        size = if (isLandscape) 16.sp else 18.sp,
        lineHeight = if (isLandscape) 20.sp else 22.sp,
        weight = 520,
        width = 100f,
        roundness = 80f,
        opticalSize = 18f
    )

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

    val headerBlock: @Composable (Modifier) -> Unit = { mod ->
        Row(
            modifier = mod.fillMaxWidth(),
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
                    modifier = Modifier.size(if (isLandscape) 36.dp else 38.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back",
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(18.dp)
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
    }

    val displayBlock: @Composable (Modifier) -> Unit = { mod ->
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            modifier = mod.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(if (isLandscape) Modifier.fillMaxHeight() else Modifier)
                    .padding(horizontal = 16.dp, vertical = if (isLandscape) 14.dp else 14.dp),
                horizontalAlignment = Alignment.End,
                verticalArrangement = if (isLandscape) Arrangement.SpaceBetween else Arrangement.Bottom
            ) {
                if (isLandscape) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.End,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (history.isNotEmpty()) {
                            history.takeLast(3).forEach { (histExpr, histResult) ->
                                Text(
                                    text = "$histExpr = $histResult",
                                    style = ExpressiveType.Body,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    textAlign = TextAlign.End,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable {
                                            tapKey {
                                                expression = histResult
                                                evaluatedFinal = false
                                            }
                                        }
                                        .padding(horizontal = 4.dp, vertical = 2.dp)
                                )
                            }
                        } else {
                            Text(
                                text = "History",
                                style = ExpressiveType.SectionLabel,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
                            )
                        }
                    }
                }
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.End
                ) {
                    Text(
                        text = expression.ifEmpty { "0" },
                        style = displayExprStyle,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = if (isLandscape) 3 else 2,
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
        }
    }

    val rows = listOf(
        listOf("AC", "( )", "%", "÷"),
        listOf("7", "8", "9", "×"),
        listOf("4", "5", "6", "−"),
        listOf("1", "2", "3", "+"),
        listOf("0", ".", "DEL", "=")
    )

    val keypadBlock: @Composable (Modifier) -> Unit = { mod ->
        val keyGap = if (isLandscape) 6.dp else 6.dp
        Column(
            modifier = mod.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(keyGap)
        ) {
            rows.forEach { rowKeys ->
                val rowMod = if (isLandscape) {
                    Modifier.fillMaxWidth().weight(1f)
                } else {
                    Modifier.fillMaxWidth()
                }
                Row(
                    modifier = rowMod,
                    horizontalArrangement = Arrangement.spacedBy(keyGap)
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
                        val btnMod = if (isLandscape) {
                            Modifier.weight(1f).fillMaxHeight()
                        } else {
                            Modifier.weight(1f).height(50.dp)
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
                                                val formatted = formatNumber(result)
                                                if (expression.isNotBlank() && expression != formatted) {
                                                    history = (history + (expression to formatted)).takeLast(4)
                                                }
                                                expression = formatted
                                                evaluatedFinal = true
                                            }
                                        }
                                        else -> appendToken(key)
                                    }
                                }
                            },
                            shape = RoundedCornerShape(if (isLandscape) 20.dp else 22.dp),
                            color = bg,
                            modifier = btnMod
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                if (key == "DEL") {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.Backspace,
                                        contentDescription = "Backspace",
                                        tint = fg,
                                        modifier = Modifier.size(if (isLandscape) 19.dp else 20.dp)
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

    if (isLandscape) {
        val controlsPane: @Composable (Modifier) -> Unit = { mod ->
            Column(
                modifier = mod.fillMaxHeight(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                headerBlock(Modifier)
                displayBlock(Modifier.weight(1f))
            }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight()
                .padding(horizontal = 14.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (landscapeSide == LandscapeSide.LEFT) {
                keypadBlock(Modifier.weight(1.22f).fillMaxHeight())
                controlsPane(Modifier.weight(0.95f))
            } else {
                controlsPane(Modifier.weight(0.95f))
                keypadBlock(Modifier.weight(1.22f).fillMaxHeight())
            }
        }
    } else {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 14.dp)
        ) {
            headerBlock(Modifier.padding(start = 12.dp, end = 14.dp, top = 14.dp, bottom = 6.dp))
            displayBlock(Modifier.padding(horizontal = 14.dp, vertical = 6.dp))
            Spacer(modifier = Modifier.height(6.dp))
            keypadBlock(Modifier.padding(horizontal = 14.dp))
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

/**
 * Built-in offline Month-view Calendar tool that morphs directly inside the SearchMax floating popup.
 * Requires zero calendar permissions and opens the system Calendar app on the selected date if tapped.
 */
@Composable
fun CalendarToolView(
    hapticsEnabled: Boolean,
    onBack: () -> Unit,
    onOpenSystemCalendar: (Long) -> Unit,
    isLandscape: Boolean = false,
    landscapeSide: LandscapeSide = LandscapeSide.LEFT,
    startWeekOnSunday: Boolean = true
) {
    val haptics = LocalHapticFeedback.current
    val today = remember { LocalDate.now() }
    val locale = remember { Locale.getDefault() }
    val firstDayOfWeek = if (startWeekOnSunday) DayOfWeek.SUNDAY else DayOfWeek.MONDAY

    var displayedMonth by remember { mutableStateOf(YearMonth.from(today)) }
    var selectedDate by remember { mutableStateOf(today) }
    var showMonthYearPicker by remember { mutableStateOf(false) }

    val weekdayHeaders = remember(firstDayOfWeek, locale) {
        (0 until 7).map { offset ->
            val day = firstDayOfWeek.plus(offset.toLong())
            day.getDisplayName(TextStyle.NARROW, locale)
        }
    }

    val monthTitleFormatter = remember(locale) {
        DateTimeFormatter.ofPattern("MMMM yyyy", locale)
    }
    val selectedDateFormatter = remember(locale) {
        DateTimeFormatter.ofPattern("EEE, d MMM yyyy", locale)
    }
    val monthNames = remember(locale) {
        Month.entries.map { it.getDisplayName(TextStyle.FULL, locale) }
    }
    val years = remember { (1950..2100).toList() }

    val dayNumStyle = googleSansFlex(size = if (isLandscape) 13.sp else 14.sp, lineHeight = 16.sp, weight = 540, width = 100f, roundness = 80f, opticalSize = 14f)
    val dayNumBoldStyle = googleSansFlex(size = if (isLandscape) 13.sp else 14.sp, lineHeight = 16.sp, weight = 700, width = 102f, roundness = 100f, opticalSize = 14f)
    val monthHeaderStyle = googleSansFlex(size = if (isLandscape) 14.sp else 16.sp, lineHeight = 18.sp, weight = 620, width = 100f, roundness = 80f, opticalSize = 16f)

    fun tapHaptic() {
        if (hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
    }

    val isCurrentMonth = displayedMonth == YearMonth.from(today)
    val isTodaySelected = selectedDate == today
    val chevronRotation by animateFloatAsState(
        targetValue = if (showMonthYearPicker) 180f else 0f,
        animationSpec = tween(180),
        label = "calPickerChevron"
    )

    val relativeLabel = remember(selectedDate, today) {
        val diff = ChronoUnit.DAYS.between(today, selectedDate)
        when (diff) {
            0L -> "Today"
            1L -> "Tomorrow"
            -1L -> "Yesterday"
            in 2L..3650L -> "In $diff days"
            else -> "${-diff} days ago"
        }
    }

    val headerBlock: @Composable (Modifier) -> Unit = { mod ->
        Row(
            modifier = mod.fillMaxWidth(),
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
                    modifier = Modifier.size(if (isLandscape) 34.dp else 38.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back",
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                Text(
                    text = "Calendar",
                    style = ExpressiveType.PopupHeader,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            Surface(
                onClick = {
                    tapHaptic()
                    displayedMonth = YearMonth.from(today)
                    selectedDate = today
                    showMonthYearPicker = false
                },
                shape = CircleShape,
                color = if (!isCurrentMonth || !isTodaySelected) {
                    MaterialTheme.colorScheme.primaryContainer
                } else {
                    MaterialTheme.colorScheme.surfaceContainerHigh
                }
            ) {
                Text(
                    text = "Today",
                    style = ExpressiveType.ModeChip,
                    color = if (!isCurrentMonth || !isTodaySelected) {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    modifier = Modifier.padding(horizontal = 13.dp, vertical = 7.dp)
                )
            }
        }
    }

    val monthSwitcherBlock: @Composable (Modifier) -> Unit = { mod ->
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            modifier = mod.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = if (isLandscape) 8.dp else 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Surface(
                    onClick = {
                        tapHaptic()
                        showMonthYearPicker = false
                        displayedMonth = displayedMonth.minusMonths(1)
                    },
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceContainerHighest,
                    modifier = Modifier.size(if (isLandscape) 36.dp else 34.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.ChevronLeft,
                            contentDescription = "Previous month",
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(if (isLandscape) 20.dp else 18.dp)
                        )
                    }
                }

                Surface(
                    onClick = {
                        tapHaptic()
                        showMonthYearPicker = !showMonthYearPicker
                    },
                    shape = CircleShape,
                    color = if (showMonthYearPicker) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerHighest
                    }
                ) {
                    Row(
                        modifier = Modifier.padding(
                            start = if (isLandscape) 16.dp else 12.dp,
                            end = if (isLandscape) 10.dp else 6.dp,
                            top = if (isLandscape) 8.dp else 5.dp,
                            bottom = if (isLandscape) 8.dp else 5.dp
                        ),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        AnimatedContent(
                            targetState = displayedMonth,
                            transitionSpec = {
                                val forward = targetState.isAfter(initialState)
                                (slideInHorizontally(tween(180)) { w -> if (forward) w / 4 else -w / 4 } + fadeIn(tween(150))) togetherWith
                                    (slideOutHorizontally(tween(140)) { w -> if (forward) -w / 4 else w / 4 } + fadeOut(tween(110)))
                            },
                            label = "calMonthTitle"
                        ) { ym ->
                            Text(
                                text = ym.format(monthTitleFormatter),
                                style = monthHeaderStyle,
                                color = if (showMonthYearPicker) {
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                },
                                textAlign = TextAlign.Center,
                                maxLines = 1
                            )
                        }
                        Icon(
                            imageVector = Icons.Rounded.KeyboardArrowDown,
                            contentDescription = "Pick month and year",
                            tint = if (showMonthYearPicker) {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            modifier = Modifier
                                .size(if (isLandscape) 19.dp else 17.dp)
                                .rotate(chevronRotation)
                        )
                    }
                }

                Surface(
                    onClick = {
                        tapHaptic()
                        showMonthYearPicker = false
                        displayedMonth = displayedMonth.plusMonths(1)
                    },
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceContainerHighest,
                    modifier = Modifier.size(if (isLandscape) 36.dp else 34.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.ChevronRight,
                            contentDescription = "Next month",
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(if (isLandscape) 20.dp else 18.dp)
                        )
                    }
                }
            }
        }
    }

    val pickerOrGridBlock: @Composable (Modifier) -> Unit = { mod ->
        val pickerHeight = if (isLandscape) 170.dp else 220.dp
        val cellHeight = if (isLandscape) 32.dp else 38.dp
        val circleSize = if (isLandscape) 29.dp else 34.dp
        val rowGap = if (isLandscape) 2.dp else 4.dp

        AnimatedContent(
            targetState = showMonthYearPicker,
            transitionSpec = {
                fadeIn(tween(180)) togetherWith fadeOut(tween(130))
            },
            label = "calPickerSwitch",
            modifier = mod.fillMaxWidth()
        ) { pickerOpen ->
            if (pickerOpen) {
                var pendingMonth by remember(displayedMonth) { mutableIntStateOf(displayedMonth.monthValue) }
                var pendingYear by remember(displayedMonth) { mutableIntStateOf(displayedMonth.year) }
                val monthListState = rememberLazyListState()
                val yearListState = rememberLazyListState()

                LaunchedEffect(Unit) {
                    val mIdx = (pendingMonth - 2).coerceAtLeast(0)
                    val yIdx = (years.indexOf(pendingYear) - 2).coerceAtLeast(0)
                    monthListState.scrollToItem(mIdx)
                    yearListState.scrollToItem(yIdx)
                }

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(pickerHeight),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            modifier = Modifier
                                .weight(1.35f)
                                .height(pickerHeight)
                        ) {
                            LazyColumn(
                                state = monthListState,
                                contentPadding = PaddingValues(6.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                items(monthNames.size) { idx ->
                                    val monthNum = idx + 1
                                    val selected = monthNum == pendingMonth
                                    Surface(
                                        onClick = {
                                            tapHaptic()
                                            pendingMonth = monthNum
                                        },
                                        shape = RoundedCornerShape(14.dp),
                                        color = if (selected) MaterialTheme.colorScheme.primary
                                        else androidx.compose.ui.graphics.Color.Transparent,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = monthNames[idx],
                                            style = if (selected) dayNumBoldStyle else dayNumStyle,
                                            color = if (selected) MaterialTheme.colorScheme.onPrimary
                                            else MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                                        )
                                    }
                                }
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            modifier = Modifier
                                .weight(1f)
                                .height(pickerHeight)
                        ) {
                            LazyColumn(
                                state = yearListState,
                                contentPadding = PaddingValues(6.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                items(years, key = { it }) { yr ->
                                    val selected = yr == pendingYear
                                    Surface(
                                        onClick = {
                                            tapHaptic()
                                            pendingYear = yr
                                        },
                                        shape = RoundedCornerShape(14.dp),
                                        color = if (selected) MaterialTheme.colorScheme.primary
                                        else androidx.compose.ui.graphics.Color.Transparent,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = yr.toString(),
                                            style = if (selected) dayNumBoldStyle else dayNumStyle,
                                            color = if (selected) MaterialTheme.colorScheme.onPrimary
                                            else MaterialTheme.colorScheme.onSurface,
                                            textAlign = TextAlign.Center,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            onClick = {
                                tapHaptic()
                                showMonthYearPicker = false
                            },
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier.padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "Cancel",
                                    style = ExpressiveType.Cta,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                        Surface(
                            onClick = {
                                tapHaptic()
                                displayedMonth = YearMonth.of(pendingYear, pendingMonth)
                                showMonthYearPicker = false
                            },
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier.padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "Apply",
                                    style = ExpressiveType.Cta,
                                    color = MaterialTheme.colorScheme.onPrimary
                                )
                            }
                        }
                    }
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(if (isLandscape) Modifier.fillMaxHeight() else Modifier)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = if (isLandscape) 4.dp else 6.dp)
                    ) {
                        weekdayHeaders.forEach { label ->
                            Text(
                                text = label,
                                style = ExpressiveType.ModeChip,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    // Dynamic 4, 5, or 6 week rows (never shows an extra row belonging entirely to the next month)
                    AnimatedContent(
                        targetState = displayedMonth,
                        transitionSpec = {
                            val forward = targetState.isAfter(initialState)
                            (slideInHorizontally(tween(200)) { w -> if (forward) w / 6 else -w / 6 } + fadeIn(tween(160))) togetherWith
                                (slideOutHorizontally(tween(140)) { w -> if (forward) -w / 6 else w / 6 } + fadeOut(tween(110)))
                        },
                        label = "calMonthGrid",
                        modifier = if (isLandscape) Modifier.fillMaxWidth().weight(1f) else Modifier.fillMaxWidth()
                    ) { ym ->
                        val leadingDays = remember(ym, firstDayOfWeek) {
                            (ym.atDay(1).dayOfWeek.value - firstDayOfWeek.value + 7) % 7
                        }
                        val gridStart = remember(ym, leadingDays) {
                            ym.atDay(1).minusDays(leadingDays.toLong())
                        }
                        val weekCount = remember(ym, leadingDays) {
                            ((leadingDays + ym.lengthOfMonth()) + 6) / 7
                        }

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .then(if (isLandscape) Modifier.fillMaxHeight() else Modifier),
                            verticalArrangement = Arrangement.spacedBy(rowGap)
                        ) {
                            for (week in 0 until weekCount) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .then(if (isLandscape) Modifier.weight(1f) else Modifier),
                                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    for (col in 0 until 7) {
                                        val date = gridStart.plusDays((week * 7 + col).toLong())
                                        val inMonth = date.month == ym.month && date.year == ym.year
                                        val isToday = date == today
                                        val isSelected = date == selectedDate
                                        val isWeekend = date.dayOfWeek == DayOfWeek.SATURDAY || date.dayOfWeek == DayOfWeek.SUNDAY

                                        val cellBg = when {
                                            isToday -> MaterialTheme.colorScheme.primary
                                            isSelected -> MaterialTheme.colorScheme.primaryContainer
                                            else -> androidx.compose.ui.graphics.Color.Transparent
                                        }
                                        val cellFg = when {
                                            isToday -> MaterialTheme.colorScheme.onPrimary
                                            isSelected -> MaterialTheme.colorScheme.onPrimaryContainer
                                            !inMonth -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.34f)
                                            isWeekend -> MaterialTheme.colorScheme.primary
                                            else -> MaterialTheme.colorScheme.onSurface
                                        }
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .then(if (isLandscape) Modifier.fillMaxHeight() else Modifier.height(cellHeight))
                                                .clip(CircleShape)
                                                .clickable {
                                                    tapHaptic()
                                                    selectedDate = date
                                                    if (!inMonth) displayedMonth = YearMonth.from(date)
                                                },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Surface(
                                                shape = CircleShape,
                                                color = cellBg,
                                                border = if (isSelected && !isToday) {
                                                    BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f))
                                                } else null,
                                                modifier = Modifier.size(if (isLandscape) 34.dp else circleSize)
                                            ) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    Text(
                                                        text = date.dayOfMonth.toString(),
                                                        style = if (isToday || isSelected) dayNumBoldStyle else dayNumStyle,
                                                        color = cellFg,
                                                        textAlign = TextAlign.Center
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    val footerBlock: @Composable (Modifier) -> Unit = { mod ->
        Surface(
            shape = RoundedCornerShape(if (isLandscape) 24.dp else 20.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            modifier = mod.fillMaxWidth()
        ) {
            if (isLandscape) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .fillMaxHeight()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = relativeLabel.uppercase(),
                            style = ExpressiveType.SectionLabel,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = selectedDate.format(selectedDateFormatter),
                            style = ExpressiveType.PopupHeader,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Surface(
                        onClick = {
                            tapHaptic()
                            val millis = selectedDate
                                .atStartOfDay(ZoneId.systemDefault())
                                .toInstant()
                                .toEpochMilli()
                            onOpenSystemCalendar(millis)
                        },
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.align(Alignment.End)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "Open Calendar",
                                style = ExpressiveType.ModeChip,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                                contentDescription = "Open Calendar app",
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }
                }
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = selectedDate.format(selectedDateFormatter),
                            style = ExpressiveType.CardTitle,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = relativeLabel,
                            style = ExpressiveType.ModeChip,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Surface(
                        onClick = {
                            tapHaptic()
                            val millis = selectedDate
                                .atStartOfDay(ZoneId.systemDefault())
                                .toInstant()
                                .toEpochMilli()
                            onOpenSystemCalendar(millis)
                        },
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Text(
                                text = "Open",
                                style = ExpressiveType.ModeChip,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                                contentDescription = "Open Calendar app",
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                }
            }
        }
    }

    if (isLandscape) {
        val controlsPane: @Composable (Modifier) -> Unit = { mod ->
            Column(
                modifier = mod.fillMaxHeight(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                headerBlock(Modifier)
                monthSwitcherBlock(Modifier)
                footerBlock(Modifier.weight(1f))
            }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight()
                .padding(horizontal = 14.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (landscapeSide == LandscapeSide.LEFT) {
                pickerOrGridBlock(Modifier.weight(1.18f).fillMaxHeight())
                controlsPane(Modifier.weight(1f))
            } else {
                controlsPane(Modifier.weight(1f))
                pickerOrGridBlock(Modifier.weight(1.18f).fillMaxHeight())
            }
        }
    } else {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 14.dp)
        ) {
            headerBlock(Modifier.padding(start = 12.dp, end = 14.dp, top = 14.dp, bottom = 6.dp))
            monthSwitcherBlock(Modifier.padding(horizontal = 14.dp, vertical = 4.dp))
            pickerOrGridBlock(Modifier.padding(horizontal = 14.dp, vertical = 2.dp))
            Spacer(modifier = Modifier.height(8.dp))
            footerBlock(Modifier.padding(horizontal = 14.dp))
        }
    }
}

