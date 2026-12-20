package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.automirrored.rounded.ArrowForwardIos
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.TrendingDown
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.NeedItemEntity
import com.example.data.model.CurrencyDisplay
import com.example.data.model.PriorityLevel
import com.example.domain.AffordabilityTone
import com.example.domain.BudgetSnapshot
import com.example.ui.components.PriorityBadge
import com.example.ui.components.priorityBgColor
import com.example.ui.components.priorityColor
import com.example.ui.components.priorityIcon
import com.example.ui.theme.DengeTheme
import com.example.ui.theme.HeroEmerald
import com.example.ui.theme.HeroGlass
import com.example.ui.theme.HeroTextMuted
import com.example.util.DateUtils
import com.example.util.MoneyFormatter

@Composable
fun HomeScreen(
    snapshot: BudgetSnapshot,
    currencyDisplay: CurrencyDisplay,
    onAddIncome: () -> Unit,
    onAddExpense: () -> Unit,
    onAdjustBalance: () -> Unit,
    onOpenPriorityList: (PriorityLevel) -> Unit,
    onOpenGoalsTab: () -> Unit,
    onOpenPrePurchase: (NeedItemEntity) -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp)
                .align(Alignment.TopCenter),
        ) {
            // Header
            item {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp),
                ) {
                    Column {
                        Text(
                            text = "DENGE",
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onBackground,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = DateUtils.formatDateLong(DateUtils.todayKey()),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                        shape = RoundedCornerShape(999.dp),
                        modifier = Modifier.clickable(onClick = onAdjustBalance),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        ) {
                            Icon(
                                Icons.Rounded.Edit,
                                contentDescription = "Bakiyeyi güncelle",
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = "Bakiye Güncelle",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                            )
                        }
                    }
                }
            }

            // Hero Balance Card
            item {
                HeroBalanceCard(
                    snapshot = snapshot,
                    currencyDisplay = currencyDisplay,
                    onAddIncome = onAddIncome,
                    onAddExpense = onAddExpense,
                    onAdjustBalance = onAdjustBalance,
                )
            }

            // Smart Budget Status Banner
            item {
                SmartBudgetStatusCard(snapshot = snapshot)
            }

            // Today & Month Summary Grid
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Bütçe Özeti",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.padding(horizontal = 4.dp),
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        SummaryStatCard(
                            label = "Bugünkü Gelir",
                            value = MoneyFormatter.format(snapshot.todayIncomeKurus, currencyDisplay, showPlus = true),
                            accent = DengeTheme.colors.income,
                            icon = Icons.Rounded.TrendingUp,
                            modifier = Modifier.weight(1f),
                        )
                        SummaryStatCard(
                            label = "Bugünkü Harcama",
                            value = MoneyFormatter.format(-snapshot.todayExpenseKurus, currencyDisplay),
                            accent = DengeTheme.colors.expense,
                            icon = Icons.Rounded.TrendingDown,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        SummaryStatCard(
                            label = "Bu Ayki Gelir",
                            value = MoneyFormatter.format(snapshot.monthIncomeKurus, currencyDisplay),
                            accent = DengeTheme.colors.income,
                            icon = Icons.Rounded.TrendingUp,
                            modifier = Modifier.weight(1f),
                        )
                        SummaryStatCard(
                            label = "Bu Ayki Gider",
                            value = MoneyFormatter.format(snapshot.monthExpenseKurus, currencyDisplay),
                            accent = DengeTheme.colors.expense,
                            icon = Icons.Rounded.TrendingDown,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        SummaryStatCard(
                            label = "Bekleyen İhtiyaçlar",
                            value = MoneyFormatter.format(snapshot.totalPendingNeedsCostKurus, currencyDisplay),
                            accent = DengeTheme.colors.info,
                            icon = Icons.Rounded.ShoppingBag,
                            modifier = Modifier.weight(1f),
                        )
                        SummaryStatCard(
                            label = "Acil İhtiyaç Toplamı",
                            value = MoneyFormatter.format(snapshot.urgentTotalKurus, currencyDisplay),
                            accent = DengeTheme.colors.urgent,
                            icon = Icons.Rounded.WarningAmber,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }

            // 3 Priority Level Cards
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "İhtiyaç Öncelik Özeti",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.padding(horizontal = 4.dp),
                    )
                    PrioritySummaryCard(
                        priority = PriorityLevel.URGENT,
                        count = snapshot.urgentCount,
                        totalKurus = snapshot.urgentTotalKurus,
                        currencyDisplay = currencyDisplay,
                        onClick = { onOpenPriorityList(PriorityLevel.URGENT) },
                        modifier = Modifier.testTag("home_priority_urgent_card"),
                    )
                    PrioritySummaryCard(
                        priority = PriorityLevel.IMPORTANT,
                        count = snapshot.importantCount,
                        totalKurus = snapshot.importantTotalKurus,
                        currencyDisplay = currencyDisplay,
                        onClick = { onOpenPriorityList(PriorityLevel.IMPORTANT) },
                        modifier = Modifier.testTag("home_priority_important_card"),
                    )
                    PrioritySummaryCard(
                        priority = PriorityLevel.DEFERRABLE,
                        count = snapshot.deferrableCount,
                        totalKurus = snapshot.deferrableTotalKurus,
                        currencyDisplay = currencyDisplay,
                        onClick = { onOpenPriorityList(PriorityLevel.DEFERRABLE) },
                        modifier = Modifier.testTag("home_priority_deferrable_card"),
                    )
                }
            }

            // Savings Goals Progress Card
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onOpenGoalsTab),
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.padding(16.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .background(DengeTheme.colors.incomeBg),
                                ) {
                                    Icon(
                                        Icons.Rounded.Savings,
                                        contentDescription = null,
                                        tint = DengeTheme.colors.income,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                                Column {
                                    Text("Birikim Hedeflerim", style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        text = if (snapshot.totalGoalTargetKurus > 0L) {
                                            "${snapshot.activeGoalsCount} aktif hedef · %${snapshot.goalProgressPercent} tamamlandı"
                                        } else {
                                            "Henüz birikim hedefi eklenmedi"
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                            Icon(
                                Icons.AutoMirrored.Rounded.ArrowForwardIos,
                                contentDescription = "Hedeflere git",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                        if (snapshot.totalGoalTargetKurus > 0L) {
                            LinearProgressIndicator(
                                progress = { snapshot.goalProgressPercent / 100f },
                                color = DengeTheme.colors.income,
                                trackColor = DengeTheme.colors.incomeBg,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(99.dp)),
                            )
                            Row(
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(
                                    text = "Biriken: ${MoneyFormatter.format(snapshot.totalGoalSavedKurus, currencyDisplay)}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = DengeTheme.colors.income,
                                )
                                Text(
                                    text = "Hedef: ${MoneyFormatter.format(snapshot.totalGoalTargetKurus, currencyDisplay)}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }

            // Priority Purchase Recommendations
            if (snapshot.recommendations.isNotEmpty()) {
                item {
                    Card(
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.padding(16.dp),
                        ) {
                            Text(
                                text = "Öncelikli Satın Alma Önerileri",
                                style = MaterialTheme.typography.titleMedium,
                            )
                            Text(
                                text = "Mevcut bakiyen acil → önemli → bekleyebilir sırasına göre değerlendirildi:",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            snapshot.recommendations.take(5).forEach { rec ->
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(MaterialTheme.colorScheme.surfaceContainerLow)
                                        .clickable { onOpenPrePurchase(rec.item) }
                                        .padding(12.dp),
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        ) {
                                            Text(
                                                text = rec.item.name,
                                                style = MaterialTheme.typography.titleSmall,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f, fill = false),
                                            )
                                            PriorityBadge(priority = rec.item.priority, compact = true)
                                        }
                                        Spacer(Modifier.height(2.dp))
                                        Text(
                                            text = if (rec.canAfford) {
                                                "Şu an karşılanabilir · Kalan: ${MoneyFormatter.format(rec.balanceAfterKurus, currencyDisplay)}"
                                            } else {
                                                "${MoneyFormatter.format(rec.shortfallKurus, currencyDisplay)} daha birikim gerekli"
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = if (rec.canAfford) DengeTheme.colors.income else DengeTheme.colors.warning,
                                        )
                                    }
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = MoneyFormatter.format(rec.item.estimatedPriceKurus, currencyDisplay),
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(12.dp)) }
        }
    }
}

@Composable
private fun HeroBalanceCard(
    snapshot: BudgetSnapshot,
    currencyDisplay: CurrencyDisplay,
    onAddIncome: () -> Unit,
    onAddExpense: () -> Unit,
    onAdjustBalance: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(26.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(DengeTheme.colors.heroStart, DengeTheme.colors.heroEnd),
                ),
            ),
    ) {
        // Subtle geometric balance arc watermark
        Canvas(modifier = Modifier.matchParentSize()) {
            drawCircle(
                color = Color.White.copy(alpha = 0.05f),
                radius = size.height * 0.85f,
                center = Offset(size.width * 0.92f, size.height * 0.15f),
                style = Stroke(width = 36f),
            )
            drawCircle(
                color = HeroEmerald.copy(alpha = 0.09f),
                radius = size.height * 0.45f,
                center = Offset(size.width * 0.12f, size.height * 0.95f),
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(22.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = "MEVCUT TOPLAM PARAM",
                    style = MaterialTheme.typography.labelMedium,
                    color = HeroTextMuted,
                    fontWeight = FontWeight.SemiBold,
                )
                IconButton(
                    onClick = onAdjustBalance,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Edit,
                        contentDescription = "Bakiyeyi elle düzenle",
                        tint = HeroTextMuted,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }

            Text(
                text = MoneyFormatter.format(snapshot.currentBalanceKurus, currencyDisplay),
                style = MaterialTheme.typography.displayLarge,
                color = Color.White,
                modifier = Modifier.testTag("home_total_balance"),
            )

            Spacer(Modifier.height(10.dp))

            // Today's Net Change Pill
            Surface(
                color = HeroGlass,
                shape = RoundedCornerShape(999.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(
                                if (snapshot.todayNetChangeKurus >= 0L) HeroEmerald else Color(0xFFF87171),
                            ),
                    )
                    Text(
                        text = "Bugünkü Net: ${MoneyFormatter.format(snapshot.todayNetChangeKurus, currencyDisplay, showPlus = true)}",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White,
                    )
                }
            }

            Spacer(Modifier.height(18.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Button(
                    onClick = onAddIncome,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = HeroEmerald,
                        contentColor = Color(0xFF042F21),
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("home_add_income_button"),
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Para Ekle", style = MaterialTheme.typography.labelLarge)
                }
                Button(
                    onClick = onAddExpense,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color.White.copy(alpha = 0.16f),
                        contentColor = Color.White,
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("home_add_expense_button"),
                ) {
                    Icon(Icons.Rounded.Remove, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Harcama Yap", style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

@Composable
private fun SmartBudgetStatusCard(snapshot: BudgetSnapshot) {
    val (bg, fg, icon) = when (snapshot.affordabilityTone) {
        AffordabilityTone.POSITIVE -> Triple(DengeTheme.colors.incomeBg, DengeTheme.colors.income, Icons.Rounded.CheckCircle)
        AffordabilityTone.INFO -> Triple(DengeTheme.colors.infoBg, DengeTheme.colors.info, Icons.Rounded.Info)
        AffordabilityTone.WARNING -> Triple(DengeTheme.colors.warningBg, DengeTheme.colors.warning, Icons.Rounded.WarningAmber)
        AffordabilityTone.CRITICAL -> Triple(DengeTheme.colors.expenseBg, DengeTheme.colors.expense, Icons.Rounded.ErrorOutline)
    }

    Surface(
        color = bg,
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("home_smart_status_card"),
    ) {
        Row(
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.padding(14.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = fg,
                modifier = Modifier
                    .padding(top = 2.dp)
                    .size(22.dp),
            )
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = snapshot.affordabilityHeadline,
                    style = MaterialTheme.typography.titleSmall,
                    color = fg,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = snapshot.affordabilityMessage,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f),
                )
            }
        }
    }
}

@Composable
private fun SummaryStatCard(
    label: String,
    value: String,
    accent: Color,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    modifier: Modifier = Modifier,
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = modifier,
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.padding(14.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun PrioritySummaryCard(
    priority: PriorityLevel,
    count: Int,
    totalKurus: Long,
    currencyDisplay: CurrencyDisplay,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val fg = priorityColor(priority)
    val bg = priorityBgColor(priority)
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = modifier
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
                    .size(42.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(bg),
            ) {
                Icon(
                    imageVector = priorityIcon(priority),
                    contentDescription = null,
                    tint = fg,
                    modifier = Modifier.size(22.dp),
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = priority.titleTr,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = "$count bekleyen ürün",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = MoneyFormatter.format(totalKurus, currencyDisplay),
                    style = MaterialTheme.typography.titleSmall,
                    color = fg,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = "Listeyi aç",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
