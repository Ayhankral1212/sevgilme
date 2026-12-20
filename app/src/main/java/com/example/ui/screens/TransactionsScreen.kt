package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Undo
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.NeedItemEntity
import com.example.data.local.TransactionEntity
import com.example.data.model.CurrencyDisplay
import com.example.data.model.NeedStatus
import com.example.data.model.TransactionType
import com.example.domain.BudgetCalculator
import com.example.ui.components.ConfirmActionDialog
import com.example.ui.components.DengeEmptyState
import com.example.ui.components.PriorityBadge
import com.example.ui.components.categoryIcon
import com.example.ui.components.transactionAccentColor
import com.example.ui.theme.DengeTheme
import com.example.util.DateUtils
import com.example.util.MoneyFormatter

@Composable
fun TransactionsScreen(
    transactions: List<TransactionEntity>,
    needItems: List<NeedItemEntity>,
    currencyDisplay: CurrencyDisplay,
    onTransactionClick: (TransactionEntity) -> Unit,
    onUndoPurchase: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    var selectedFilter by remember { mutableIntStateOf(0) } // 0=All,1=Income,2=Expense,3=Adjust,4=Purchases
    var searchQuery by remember { mutableStateOf("") }
    var showCalendar by remember { mutableStateOf(false) }
    var selectedDateKey by remember { mutableStateOf<String?>(null) }
    var calendarMonth by remember { mutableStateOf(DateUtils.currentMonthPrefix()) }
    var undoTargetItem by remember { mutableStateOf<NeedItemEntity?>(null) }

    undoTargetItem?.let { item ->
        ConfirmActionDialog(
            title = "Satın Almayı Geri Al",
            message = "'${item.name}' satın alma işlemi iptal edilecek, ilgili harcama kaydı silinecek ve ürün tekrar aktif ihtiyaç listene eklenecek.",
            confirmText = "Geri Al",
            onConfirm = {
                undoTargetItem = null
                onUndoPurchase(item.id)
            },
            onDismiss = { undoTargetItem = null },
        )
    }

    val datesWithTx = remember(transactions) { transactions.map { it.dateKey }.toSet() }
    val selectedDaySummary = remember(transactions, selectedDateKey) {
        selectedDateKey?.let { BudgetCalculator.calculateDailySummary(transactions, it) }
    }

    val filteredTransactions = remember(transactions, selectedFilter, searchQuery, selectedDateKey) {
        transactions.filter { tx ->
            val matchDate = selectedDateKey == null || tx.dateKey == selectedDateKey
            val matchType = when (selectedFilter) {
                1 -> tx.type == TransactionType.INCOME || tx.type == TransactionType.INITIAL
                2 -> tx.type == TransactionType.EXPENSE || tx.type == TransactionType.PURCHASE
                3 -> tx.type == TransactionType.ADJUSTMENT
                else -> true
            }
            val matchQuery = if (searchQuery.isBlank()) true else {
                val q = searchQuery.trim().lowercase()
                tx.title.lowercase().contains(q) ||
                    tx.category.lowercase().contains(q) ||
                    tx.note.lowercase().contains(q)
            }
            matchDate && matchType && matchQuery
        }
    }

    val purchasedItems = remember(needItems, searchQuery, selectedDateKey) {
        needItems
            .filter { it.status == NeedStatus.PURCHASED }
            .filter { selectedDateKey == null || it.purchasedDateKey == selectedDateKey }
            .filter {
                if (searchQuery.isBlank()) true
                else it.name.contains(searchQuery, ignoreCase = true) || it.category.contains(searchQuery, ignoreCase = true)
            }
            .sortedByDescending { it.purchasedAtMillis ?: 0L }
    }

    Box(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp)
                .align(Alignment.TopCenter),
        ) {
            // Header
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
            ) {
                Column {
                    Text(
                        text = "İşlemler",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = selectedDateKey?.let { DateUtils.formatDateLong(it) } ?: "${transactions.size} toplam kayıt",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (selectedDateKey != null) {
                        TextButton(onClick = { selectedDateKey = null }) {
                            Text("Tüm Günler")
                        }
                    }
                    IconButton(onClick = { showCalendar = !showCalendar }) {
                        Icon(
                            Icons.Rounded.CalendarMonth,
                            contentDescription = "Takvimi aç",
                            tint = if (showCalendar || selectedDateKey != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
            }

            // Expandable Calendar
            AnimatedVisibility(visible = showCalendar) {
                MonthCalendarCard(
                    monthPrefix = calendarMonth,
                    selectedDateKey = selectedDateKey,
                    datesWithActivity = datesWithTx,
                    onPrevMonth = { calendarMonth = DateUtils.shiftMonthPrefix(calendarMonth, -1) },
                    onNextMonth = { calendarMonth = DateUtils.shiftMonthPrefix(calendarMonth, 1) },
                    onSelectDate = { key ->
                        selectedDateKey = if (selectedDateKey == key) null else key
                    },
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                )
            }

            // Selected Day Summary Card (Opening / In / Out / Net / Closing)
            if (selectedDaySummary != null) {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.padding(14.dp),
                    ) {
                        Text(
                            text = "${DateUtils.formatDateLong(selectedDaySummary.dateKey)} Özeti",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                        )
                        Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                            DayMiniStat("Gün Başı", MoneyFormatter.format(selectedDaySummary.openingBalanceKurus, currencyDisplay))
                            DayMiniStat("Eklenen", MoneyFormatter.format(selectedDaySummary.incomeKurus, currencyDisplay, showPlus = true), DengeTheme.colors.income)
                            DayMiniStat("Harcanan", MoneyFormatter.format(-selectedDaySummary.expenseKurus, currencyDisplay), DengeTheme.colors.expense)
                        }
                        Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                            DayMiniStat("Günlük Net", MoneyFormatter.format(selectedDaySummary.netChangeKurus, currencyDisplay, showPlus = true))
                            DayMiniStat("Gün Sonu Bakiye", MoneyFormatter.format(selectedDaySummary.closingBalanceKurus, currencyDisplay), MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }

            // Filter Chips
            val filters = listOf(
                0 to "Tümü",
                1 to "Gelir",
                2 to "Gider",
                3 to "Düzeltme",
                4 to "Alışveriş Geçmişi",
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp),
            ) {
                filters.forEach { (id, label) ->
                    FilterChip(
                        selected = selectedFilter == id,
                        onClick = { selectedFilter = id },
                        label = { Text(label) },
                    )
                }
            }

            Spacer(Modifier.height(6.dp))

            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("İşlem, kategori veya not ara...") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(18.dp)) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Temizle", modifier = Modifier.size(18.dp))
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
            )

            Spacer(Modifier.height(8.dp))

            if (selectedFilter == 4) {
                if (purchasedItems.isEmpty()) {
                    DengeEmptyState(
                        icon = Icons.Rounded.ReceiptLong,
                        title = "Alışveriş geçmişi boş",
                        subtitle = "İhtiyaç listenden satın aldığın ürünler burada gerçek ödenen fiyatlarıyla listelenir.",
                    )
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        items(purchasedItems, key = { it.id }) { item ->
                            PurchasedItemCard(
                                item = item,
                                currencyDisplay = currencyDisplay,
                                onUndo = { undoTargetItem = item },
                            )
                        }
                    }
                }
            } else {
                if (filteredTransactions.isEmpty()) {
                    DengeEmptyState(
                        icon = Icons.Rounded.ReceiptLong,
                        title = "İşlem kaydı bulunamadı",
                        subtitle = if (selectedDateKey != null) "Bu gün için kayıtlı para hareketi yok." else "Para ekleyerek veya harcama kaydederek geçmişini oluştur.",
                    )
                } else {
                    val grouped = remember(filteredTransactions) {
                        filteredTransactions.groupBy { it.dateKey }
                    }
                    val todayKey = remember { DateUtils.todayKey() }
                    LazyColumn(
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 24.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        grouped.forEach { (dateKey, dayTxs) ->
                            item(key = "header_$dateKey") {
                                val summary = BudgetCalculator.calculateDailySummary(transactions, dateKey)
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 8.dp, bottom = 2.dp, start = 4.dp, end = 4.dp),
                                ) {
                                    Text(
                                        text = DateUtils.formatFriendlyDate(dateKey, todayKey),
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    Text(
                                        text = "Net: ${MoneyFormatter.format(summary.netChangeKurus, currencyDisplay, showPlus = true)} · Son: ${MoneyFormatter.format(summary.closingBalanceKurus, currencyDisplay)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                            items(dayTxs, key = { it.id }) { tx ->
                                TransactionRowCard(
                                    tx = tx,
                                    currencyDisplay = currencyDisplay,
                                    onClick = { onTransactionClick(tx) },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TransactionRowCard(
    tx: TransactionEntity,
    currencyDisplay: CurrencyDisplay,
    onClick: () -> Unit,
) {
    val signed = BudgetCalculator.signedDelta(tx)
    val accent = transactionAccentColor(tx.type, signed)
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.5.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(accent.copy(alpha = 0.12f)),
            ) {
                Icon(
                    imageVector = categoryIcon(tx.category),
                    contentDescription = tx.category,
                    tint = accent,
                    modifier = Modifier.size(20.dp),
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = tx.title,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "${tx.category} · ${tx.type.labelTr}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.width(8.dp))
            Text(
                text = MoneyFormatter.format(signed, currencyDisplay, showPlus = true),
                style = MaterialTheme.typography.titleSmall,
                color = accent,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}

@Composable
private fun PurchasedItemCard(
    item: NeedItemEntity,
    currencyDisplay: CurrencyDisplay,
    onUndo: () -> Unit,
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(item.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    PriorityBadge(priority = item.priority, compact = true)
                }
                Text(
                    text = "${item.category} · ${item.purchasedDateKey?.let { DateUtils.formatDateLong(it) } ?: ""}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                val paid = item.actualPaidKurus ?: item.estimatedPriceKurus
                Text(
                    text = "Gerçek ödenen: ${MoneyFormatter.format(paid, currencyDisplay)}",
                    style = MaterialTheme.typography.labelLarge,
                    color = DengeTheme.colors.expense,
                )
            }
            IconButton(onClick = onUndo) {
                Icon(
                    imageVector = Icons.Rounded.Undo,
                    contentDescription = "Satın almayı geri al",
                    tint = MaterialTheme.colorScheme.primary,
                )
            }
        }
    }
}

@Composable
private fun MonthCalendarCard(
    monthPrefix: String,
    selectedDateKey: String?,
    datesWithActivity: Set<String>,
    onPrevMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onSelectDate: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val daysInMonth = remember(monthPrefix) { DateUtils.daysInMonth(monthPrefix) }
    val firstOffset = remember(monthPrefix) { DateUtils.firstWeekdayOffsetMondayBased(monthPrefix) }
    val dayHeaders = listOf("Pt", "Sa", "Ça", "Pe", "Cu", "Ct", "Pz")

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth(),
            ) {
                IconButton(onClick = onPrevMonth) {
                    Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = "Önceki ay")
                }
                Text(DateUtils.formatMonthYear(monthPrefix), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                IconButton(onClick = onNextMonth) {
                    Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = "Sonraki ay")
                }
            }
            Row(modifier = Modifier.fillMaxWidth()) {
                dayHeaders.forEach { d ->
                    Text(
                        text = d,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
            Spacer(Modifier.height(4.dp))
            val totalCells = ((firstOffset + daysInMonth + 6) / 7) * 7
            for (row in 0 until totalCells / 7) {
                Row(modifier = Modifier.fillMaxWidth()) {
                    for (col in 0 until 7) {
                        val idx = row * 7 + col
                        val dayNum = idx - firstOffset + 1
                        if (dayNum in 1..daysInMonth) {
                            val dateKey = String.format(java.util.Locale.US, "%s-%02d", monthPrefix, dayNum)
                            val isSelected = selectedDateKey == dateKey
                            val hasDot = dateKey in datesWithActivity
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .weight(1f)
                                    .aspectRatio(1.1f)
                                    .clip(CircleShape)
                                    .background(if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent)
                                    .clickable { onSelectDate(dateKey) },
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        text = dayNum.toString(),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface,
                                        fontWeight = if (isSelected || hasDot) FontWeight.Bold else FontWeight.Normal,
                                    )
                                    if (hasDot) {
                                        Box(
                                            modifier = Modifier
                                                .size(4.dp)
                                                .clip(CircleShape)
                                                .background(if (isSelected) Color.White else DengeTheme.colors.income),
                                        )
                                    }
                                }
                            }
                        } else {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DayMiniStat(label: String, value: String, color: Color = MaterialTheme.colorScheme.onSurface) {
    Column {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = color)
    }
}
