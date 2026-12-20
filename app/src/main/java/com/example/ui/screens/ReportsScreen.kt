package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.NeedItemEntity
import com.example.data.local.TransactionEntity
import com.example.data.model.CurrencyDisplay
import com.example.data.model.NeedStatus
import com.example.data.model.PriorityLevel
import com.example.domain.BudgetCalculator
import com.example.domain.CategoryBreakdown
import com.example.domain.DailyBalancePoint
import com.example.ui.components.DengeEmptyState
import com.example.ui.theme.DengeTheme
import com.example.util.DateUtils
import com.example.util.MoneyFormatter

@Composable
fun ReportsScreen(
    transactions: List<TransactionEntity>,
    needItems: List<NeedItemEntity>,
    currencyDisplay: CurrencyDisplay,
    modifier: Modifier = Modifier,
) {
    var period by remember { mutableIntStateOf(2) } // 0=Daily, 1=Weekly, 2=Monthly
    val todayKey = remember { DateUtils.todayKey() }
    val monthPrefix = remember(todayKey) { todayKey.substring(0, 7) }

    val dateKeys = remember(period, todayKey, monthPrefix) {
        when (period) {
            0 -> listOf(todayKey)
            1 -> DateUtils.lastNDatesEndingAt(todayKey, 7)
            else -> {
                val count = DateUtils.daysInMonth(monthPrefix)
                (1..count).map { d -> String.format(java.util.Locale.US, "%s-%02d", monthPrefix, d) }
            }
        }
    }

    val report = remember(transactions, dateKeys, period, monthPrefix) {
        BudgetCalculator.calculateReport(
            transactions = transactions,
            dateKeys = dateKeys,
            monthPrefixForComparison = if (period == 2) monthPrefix else null,
        )
    }

    val balanceTrendKeys = remember(todayKey) { DateUtils.lastNDatesEndingAt(todayKey, 14) }
    val balanceTrendPoints = remember(transactions, balanceTrendKeys) {
        balanceTrendKeys.map { dk ->
            val s = BudgetCalculator.calculateDailySummary(transactions, dk)
            DailyBalancePoint(dk, s.closingBalanceKurus, s.incomeKurus, s.expenseKurus)
        }
    }

    val activeNeeds = remember(needItems) { needItems.filter { it.status == NeedStatus.ACTIVE } }
    val urgentSum = activeNeeds.filter { it.priority == PriorityLevel.URGENT }.sumOf { it.estimatedPriceKurus }
    val importantSum = activeNeeds.filter { it.priority == PriorityLevel.IMPORTANT }.sumOf { it.estimatedPriceKurus }
    val deferrableSum = activeNeeds.filter { it.priority == PriorityLevel.DEFERRABLE }.sumOf { it.estimatedPriceKurus }
    val totalPlanned = urgentSum + importantSum + deferrableSum

    val weeklyKeys = remember(todayKey) { DateUtils.lastNDatesEndingAt(todayKey, 7) }
    val weeklySeries = remember(transactions, weeklyKeys) {
        weeklyKeys.map { dk ->
            val s = BudgetCalculator.calculateDailySummary(transactions, dk)
            DailyBalancePoint(dk, s.closingBalanceKurus, s.incomeKurus, s.expenseKurus)
        }
    }

    val palette = listOf(
        Color(0xFF2563EB),
        Color(0xFFDC2626),
        Color(0xFFEA580C),
        Color(0xFF059669),
        Color(0xFF7C3AED),
        Color(0xFFD97706),
        Color(0xFF0891B2),
        Color(0xFF64748B),
    )

    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp)
                .align(Alignment.TopCenter),
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text("Harcama Analizi ve Raporlar", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                    Text(
                        text = when (period) {
                            0 -> "Bugün · ${DateUtils.formatDateLong(todayKey)}"
                            1 -> "Son 7 gün"
                            else -> DateUtils.formatMonthYear(monthPrefix)
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("Günlük", "Haftalık", "Aylık").forEachIndexed { idx, label ->
                        FilterChip(
                            selected = period == idx,
                            onClick = { period = idx },
                            label = { Text(label) },
                        )
                    }
                }
            }

            if (transactions.isEmpty() && activeNeeds.isEmpty()) {
                item {
                    DengeEmptyState(
                        icon = Icons.Rounded.BarChart,
                        title = "Henüz analiz verisi yok",
                        subtitle = "Raporlar ve grafikler gerçek işlemlerinden otomatik oluşturulur. Gelir veya harcama eklediğinde burada görünür.",
                    )
                }
            } else {
                // Period KPI grid
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            ReportKpiCard("Gelir", MoneyFormatter.format(report.periodIncomeKurus, currencyDisplay), DengeTheme.colors.income, Modifier.weight(1f))
                            ReportKpiCard("Gider", MoneyFormatter.format(report.periodExpenseKurus, currencyDisplay), DengeTheme.colors.expense, Modifier.weight(1f))
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            ReportKpiCard("Net Değişim", MoneyFormatter.format(report.periodNetKurus, currencyDisplay, showPlus = true), if (report.periodNetKurus >= 0) DengeTheme.colors.income else DengeTheme.colors.expense, Modifier.weight(1f))
                            ReportKpiCard("İşlem Sayısı", "${report.transactionCount} işlem", DengeTheme.colors.info, Modifier.weight(1f))
                        }
                        if (period == 1 && report.topExpenseCategory != null) {
                            Surface(
                                color = DengeTheme.colors.warningBg,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(
                                    text = "Bu hafta en çok harcama yapılan kategori: ${report.topExpenseCategory}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = DengeTheme.colors.warning,
                                    modifier = Modifier.padding(12.dp),
                                )
                            }
                        }
                        if (period == 2) {
                            Card(
                                shape = RoundedCornerShape(18.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(16.dp)) {
                                    Text("Aylık Gelir / Gider ve Geçen Ay Karşılaştırması", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    ComparisonBarRow("Bu Ay Gelir", report.periodIncomeKurus, maxOf(report.periodIncomeKurus, report.periodExpenseKurus, report.previousMonthExpenseKurus, 1L), DengeTheme.colors.income, currencyDisplay)
                                    ComparisonBarRow("Bu Ay Gider", report.periodExpenseKurus, maxOf(report.periodIncomeKurus, report.periodExpenseKurus, report.previousMonthExpenseKurus, 1L), DengeTheme.colors.expense, currencyDisplay)
                                    ComparisonBarRow("Geçen Ay Gider", report.previousMonthExpenseKurus, maxOf(report.periodIncomeKurus, report.periodExpenseKurus, report.previousMonthExpenseKurus, 1L), MaterialTheme.colorScheme.outline, currencyDisplay)
                                    if (report.needPurchaseExpenseKurus > 0L) {
                                        Text(
                                            text = "İhtiyaç ürünlerine yapılan harcama: ${MoneyFormatter.format(report.needPurchaseExpenseKurus, currencyDisplay)}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = DengeTheme.colors.info,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Daily Balance Trend Line Chart (last 14 days)
                item {
                    Card(
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(16.dp)) {
                            Text("Günlük Bakiye Değişimi (Son 14 Gün)", style = MaterialTheme.typography.titleMedium)
                            BalanceLineChart(
                                points = balanceTrendPoints,
                                lineColor = DengeTheme.colors.info,
                                gridColor = MaterialTheme.colorScheme.outlineVariant,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(170.dp),
                            )
                            Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                Text(DateUtils.formatDateShort(balanceTrendKeys.first()), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(DateUtils.formatDateShort(balanceTrendKeys.last()), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }

                // Weekly Expense Bar Chart
                item {
                    Card(
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(16.dp)) {
                            Text("Haftalık Harcama Grafiği", style = MaterialTheme.typography.titleMedium)
                            WeeklyBarChart(
                                points = weeklySeries,
                                barColor = DengeTheme.colors.expense,
                                emptyColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(150.dp),
                            )
                            Row(modifier = Modifier.fillMaxWidth()) {
                                weeklySeries.forEach { p ->
                                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = DateUtils.formatDayOfWeekShort(p.dateKey),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                        Text(
                                            text = if (p.expenseKurus > 0L) MoneyFormatter.formatCompact(p.expenseKurus) else "-",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (p.expenseKurus > 0L) DengeTheme.colors.expense else MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Category Expense Donut Chart
                item {
                    Card(
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.padding(16.dp)) {
                            Text("Kategorilere Göre Harcama Dağılımı", style = MaterialTheme.typography.titleMedium)
                            if (report.categoryBreakdowns.isEmpty()) {
                                Text(
                                    text = "Seçili dönemde harcama kaydı bulunmuyor.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            } else {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(18.dp),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    CategoryDonutChart(
                                        breakdowns = report.categoryBreakdowns,
                                        colors = palette,
                                        modifier = Modifier.size(130.dp),
                                    )
                                    Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.weight(1f)) {
                                        report.categoryBreakdowns.take(6).forEachIndexed { idx, cat ->
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                modifier = Modifier.fillMaxWidth(),
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(10.dp)
                                                        .clip(CircleShape)
                                                        .background(palette[idx % palette.size]),
                                                )
                                                Text(
                                                    text = cat.category,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.weight(1f),
                                                )
                                                Text(
                                                    text = "%${cat.sharePercent.toInt()}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.Bold,
                                                )
                                            }
                                        }
                                    }
                                }
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    report.categoryBreakdowns.forEach { cat ->
                                        Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                            Text(cat.category, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            Text(MoneyFormatter.format(cat.amountKurus, currencyDisplay), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Planned Needs Budget by Priority Level
                item {
                    Card(
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(16.dp)) {
                            Text("İhtiyaç Seviyelerine Göre Planlanan Bütçe", style = MaterialTheme.typography.titleMedium)
                            if (totalPlanned == 0L) {
                                Text(
                                    text = "Bekleyen ihtiyaç ürünü bulunmuyor.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            } else {
                                ComparisonBarRow("1. Seviye · Acil", urgentSum, totalPlanned, DengeTheme.colors.urgent, currencyDisplay)
                                ComparisonBarRow("2. Seviye · Önemli", importantSum, totalPlanned, DengeTheme.colors.important, currencyDisplay)
                                ComparisonBarRow("3. Seviye · Bekleyebilir", deferrableSum, totalPlanned, DengeTheme.colors.deferrable, currencyDisplay)
                                Text(
                                    text = "Toplam Planlanan: ${MoneyFormatter.format(totalPlanned, currencyDisplay)}",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(14.dp)) }
        }
    }
}

@Composable
private fun ReportKpiCard(label: String, value: String, color: Color, modifier: Modifier = Modifier) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = modifier,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.padding(14.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, style = MaterialTheme.typography.titleMedium, color = color, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun ComparisonBarRow(
    label: String,
    value: Long,
    maxValue: Long,
    color: Color,
    currencyDisplay: CurrencyDisplay,
) {
    val ratio = if (maxValue > 0L) (value.toFloat() / maxValue.toFloat()).coerceIn(0f, 1f) else 0f
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
            Text(label, style = MaterialTheme.typography.bodySmall)
            Text(MoneyFormatter.format(value, currencyDisplay), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, color = color)
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(10.dp)
                .clip(RoundedCornerShape(99.dp))
                .background(color.copy(alpha = 0.14f)),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(ratio)
                    .height(10.dp)
                    .clip(RoundedCornerShape(99.dp))
                    .background(color),
            )
        }
    }
}

@Composable
private fun BalanceLineChart(
    points: List<DailyBalancePoint>,
    lineColor: Color,
    gridColor: Color,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        if (points.size < 2) return@Canvas
        val minVal = points.minOf { it.closingBalanceKurus }.toFloat()
        val maxVal = points.maxOf { it.closingBalanceKurus }.toFloat()
        val range = (maxVal - minVal).takeIf { it > 0f } ?: 1f

        val padY = 14.dp.toPx()
        val usableH = size.height - padY * 2
        val stepX = size.width / (points.size - 1).toFloat()

        // Horizontal guide lines
        for (i in 0..2) {
            val y = padY + (usableH * i / 2f)
            drawLine(gridColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 1.dp.toPx())
        }

        val path = Path()
        val fillPath = Path()
        points.forEachIndexed { idx, p ->
            val x = idx * stepX
            val normalized = (p.closingBalanceKurus.toFloat() - minVal) / range
            val y = size.height - padY - normalized * usableH
            if (idx == 0) {
                path.moveTo(x, y)
                fillPath.moveTo(x, size.height)
                fillPath.lineTo(x, y)
            } else {
                path.lineTo(x, y)
                fillPath.lineTo(x, y)
            }
            if (idx == points.lastIndex) {
                fillPath.lineTo(x, size.height)
                fillPath.close()
            }
        }

        drawPath(
            path = fillPath,
            brush = Brush.verticalGradient(listOf(lineColor.copy(alpha = 0.25f), Color.Transparent)),
        )
        drawPath(
            path = path,
            color = lineColor,
            style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
        )

        val last = points.last()
        val lastNorm = (last.closingBalanceKurus.toFloat() - minVal) / range
        val lastY = size.height - padY - lastNorm * usableH
        drawCircle(lineColor, radius = 5.dp.toPx(), center = Offset(size.width, lastY))
    }
}

@Composable
private fun WeeklyBarChart(
    points: List<DailyBalancePoint>,
    barColor: Color,
    emptyColor: Color,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        if (points.isEmpty()) return@Canvas
        val maxExp = points.maxOf { it.expenseKurus }.coerceAtLeast(1L).toFloat()
        val slotW = size.width / points.size.toFloat()
        val barW = slotW * 0.56f
        points.forEachIndexed { idx, p ->
            val left = idx * slotW + (slotW - barW) / 2f
            // Track
            drawRoundRect(
                color = emptyColor,
                topLeft = Offset(left, 0f),
                size = Size(barW, size.height),
                cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx()),
            )
            if (p.expenseKurus > 0L) {
                val h = ((p.expenseKurus.toFloat() / maxExp) * size.height).coerceAtLeast(8.dp.toPx())
                drawRoundRect(
                    color = barColor,
                    topLeft = Offset(left, size.height - h),
                    size = Size(barW, h),
                    cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx()),
                )
            }
        }
    }
}

@Composable
private fun CategoryDonutChart(
    breakdowns: List<CategoryBreakdown>,
    colors: List<Color>,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val total = breakdowns.sumOf { it.amountKurus }.coerceAtLeast(1L).toFloat()
        val strokeW = 22.dp.toPx()
        var startAngle = -90f
        breakdowns.forEachIndexed { idx, cat ->
            val sweep = (cat.amountKurus.toFloat() / total) * 360f
            drawArc(
                color = colors[idx % colors.size],
                startAngle = startAngle,
                sweepAngle = sweep.coerceAtLeast(1f),
                useCenter = false,
                topLeft = Offset(strokeW / 2f, strokeW / 2f),
                size = Size(size.width - strokeW, size.height - strokeW),
                style = Stroke(width = strokeW, cap = StrokeCap.Butt),
            )
            startAngle += sweep
        }
    }
}
