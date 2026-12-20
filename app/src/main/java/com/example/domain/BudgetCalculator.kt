package com.example.domain

import com.example.data.local.NeedItemEntity
import com.example.data.local.SavingsGoalEntity
import com.example.data.local.TransactionEntity
import com.example.data.model.NeedStatus
import com.example.data.model.PriorityLevel
import com.example.data.model.TransactionType
import com.example.util.DateUtils

enum class AffordabilityTone {
    POSITIVE,
    INFO,
    WARNING,
    CRITICAL,
}

enum class PrePurchaseRisk {
    SAFE,
    RISKS_IMPORTANT,
    RISKS_URGENT,
    INSUFFICIENT_BALANCE,
}

data class DailySummary(
    val dateKey: String,
    val openingBalanceKurus: Long,
    val incomeKurus: Long,
    val expenseKurus: Long,
    val netChangeKurus: Long,
    val closingBalanceKurus: Long,
    val transactionCount: Int,
)

data class CategoryBreakdown(
    val category: String,
    val amountKurus: Long,
    val sharePercent: Float,
)

data class DailyBalancePoint(
    val dateKey: String,
    val closingBalanceKurus: Long,
    val incomeKurus: Long,
    val expenseKurus: Long,
)

data class RecommendationItem(
    val item: NeedItemEntity,
    val canAfford: Boolean,
    val balanceAfterKurus: Long,
    val shortfallKurus: Long,
)

data class BudgetSnapshot(
    val currentBalanceKurus: Long,
    val hasInitialBalance: Boolean,
    val initialBalanceKurus: Long,
    val todayIncomeKurus: Long,
    val todayExpenseKurus: Long,
    val todayNetChangeKurus: Long,
    val monthIncomeKurus: Long,
    val monthExpenseKurus: Long,
    val monthNetChangeKurus: Long,
    val urgentCount: Int,
    val urgentTotalKurus: Long,
    val importantCount: Int,
    val importantTotalKurus: Long,
    val deferrableCount: Int,
    val deferrableTotalKurus: Long,
    val deferredCount: Int,
    val totalPendingNeedsCostKurus: Long,
    val totalAllocatedOnNeedsKurus: Long,
    val totalGoalTargetKurus: Long,
    val totalGoalSavedKurus: Long,
    val goalProgressPercent: Int,
    val activeGoalsCount: Int,
    val affordabilityHeadline: String,
    val affordabilityMessage: String,
    val affordabilityTone: AffordabilityTone,
    val recommendations: List<RecommendationItem>,
)

data class PrePurchaseAnalysis(
    val item: NeedItemEntity,
    val currentBalanceKurus: Long,
    val remainingAfterPurchaseKurus: Long,
    val otherUrgentCostKurus: Long,
    val otherImportantCostKurus: Long,
    val risk: PrePurchaseRisk,
    val headline: String,
    val explanation: String,
)

data class ReportSummary(
    val periodIncomeKurus: Long,
    val periodExpenseKurus: Long,
    val periodNetKurus: Long,
    val transactionCount: Int,
    val needPurchaseExpenseKurus: Long,
    val topExpenseCategory: String?,
    val previousMonthExpenseKurus: Long,
    val previousMonthIncomeKurus: Long,
    val categoryBreakdowns: List<CategoryBreakdown>,
    val dailySeries: List<DailyBalancePoint>,
)

object BudgetCalculator {

    /**
     * Single source of truth for balance.
     * INITIAL + INCOME + ADJUSTMENT(signed) - EXPENSE - PURCHASE
     */
    fun calculateBalanceKurus(transactions: List<TransactionEntity>): Long {
        var balance = 0L
        for (tx in transactions) {
            balance += signedDelta(tx)
        }
        return balance
    }

    fun signedDelta(tx: TransactionEntity): Long = when (tx.type) {
        TransactionType.INITIAL -> tx.amountKurus
        TransactionType.INCOME -> tx.amountKurus
        TransactionType.ADJUSTMENT -> tx.amountKurus // already signed
        TransactionType.EXPENSE -> -tx.amountKurus
        TransactionType.PURCHASE -> -tx.amountKurus
    }

    fun calculateDailySummary(
        transactions: List<TransactionEntity>,
        targetDateKey: String,
    ): DailySummary {
        var opening = 0L
        var income = 0L
        var expense = 0L
        var count = 0

        for (tx in transactions) {
            when {
                tx.dateKey < targetDateKey -> opening += signedDelta(tx)
                tx.dateKey == targetDateKey -> {
                    count++
                    val delta = signedDelta(tx)
                    if (delta >= 0L) {
                        income += delta
                    } else {
                        expense += -delta
                    }
                }
            }
        }
        val net = income - expense
        return DailySummary(
            dateKey = targetDateKey,
            openingBalanceKurus = opening,
            incomeKurus = income,
            expenseKurus = expense,
            netChangeKurus = net,
            closingBalanceKurus = opening + net,
            transactionCount = count,
        )
    }

    fun calculateBudgetSnapshot(
        transactions: List<TransactionEntity>,
        needItems: List<NeedItemEntity>,
        savingsGoals: List<SavingsGoalEntity>,
        todayKey: String = DateUtils.todayKey(),
        monthPrefix: String = todayKey.substring(0, 7),
    ): BudgetSnapshot {
        val currentBalance = calculateBalanceKurus(transactions)
        val initialTx = transactions.firstOrNull { it.type == TransactionType.INITIAL }

        var todayIncome = 0L
        var todayExpense = 0L
        var monthIncome = 0L
        var monthExpense = 0L

        for (tx in transactions) {
            val delta = signedDelta(tx)
            if (tx.dateKey == todayKey) {
                if (delta >= 0L) todayIncome += delta else todayExpense += -delta
            }
            if (tx.dateKey.startsWith(monthPrefix)) {
                if (tx.type != TransactionType.INITIAL) {
                    if (delta >= 0L) monthIncome += delta else monthExpense += -delta
                }
            }
        }

        val activeNeeds = needItems.filter { it.status == NeedStatus.ACTIVE }
        val deferredCount = needItems.count { it.status == NeedStatus.DEFERRED }
        val urgentItems = activeNeeds.filter { it.priority == PriorityLevel.URGENT }
        val importantItems = activeNeeds.filter { it.priority == PriorityLevel.IMPORTANT }
        val deferrableItems = activeNeeds.filter { it.priority == PriorityLevel.DEFERRABLE }

        val urgentTotal = urgentItems.sumOf { it.estimatedPriceKurus }
        val importantTotal = importantItems.sumOf { it.estimatedPriceKurus }
        val deferrableTotal = deferrableItems.sumOf { it.estimatedPriceKurus }
        val totalPending = urgentTotal + importantTotal + deferrableTotal
        val totalAllocated = activeNeeds.sumOf { it.allocatedSavingsKurus }

        val activeGoals = savingsGoals.filter { !it.isCompleted }
        val totalGoalTarget = savingsGoals.sumOf { it.targetAmountKurus }
        val totalGoalSaved = savingsGoals.sumOf { it.savedAmountKurus.coerceAtMost(it.targetAmountKurus) }
        val goalProgressPercent = if (totalGoalTarget > 0L) {
            ((totalGoalSaved * 100L) / totalGoalTarget).toInt().coerceIn(0, 100)
        } else {
            0
        }

        val (headline, message, tone) = when {
            activeNeeds.isEmpty() && currentBalance > 0L -> Triple(
                "Bütçen şu anda dengeli",
                "Bekleyen bir ihtiyaç kaydın yok. Mevcut paranı birikim hedeflerine yönlendirebilirsin.",
                AffordabilityTone.POSITIVE,
            )
            activeNeeds.isEmpty() -> Triple(
                "Bütçe takibine hazırsın",
                "İhtiyaçlarını önem sırasına göre ekleyerek akıllı bütçe analizini başlat.",
                AffordabilityTone.INFO,
            )
            currentBalance >= totalPending -> Triple(
                "Bütün ihtiyaçlarını karşılayabilirsin",
                "Mevcut bakiyen tüm bekleyen ihtiyaçlarının toplamına yetiyor. Alışverişlerini yine de öncelik sırasına göre planla.",
                AffordabilityTone.POSITIVE,
            )
            urgentTotal > 0L && currentBalance < urgentTotal -> Triple(
                "Acil ihtiyaçların için paran yetersiz",
                "Acil seviyedeki ihtiyaçlar için ${com.example.util.MoneyFormatter.format(urgentTotal - currentBalance)} daha gerekiyor. Öncelikli olmayan harcamaları ertele.",
                AffordabilityTone.CRITICAL,
            )
            currentBalance >= urgentTotal + importantTotal && deferrableTotal > 0L -> Triple(
                "Yalnızca öncelikli ihtiyaçlarını karşılayabilirsin",
                "Acil ve önemli ihtiyaçların güvende; ancak bekleyebilir ürünler için henüz yeterli bütçen bulunmuyor.",
                AffordabilityTone.INFO,
            )
            else -> Triple(
                "Öncelikli ihtiyaçlarını karşılamadan alışveriş yapma",
                "Acil ihtiyaçların için yeterli paran var. Önemli ve bekleyebilir ihtiyaçlar için daha fazla birikim yapman gerekiyor.",
                AffordabilityTone.WARNING,
            )
        }

        // Priority-ordered affordability recommendations
        val orderedActive = activeNeeds.sortedWith(
            compareBy<NeedItemEntity>({ it.priority.levelNumber }, { it.sortOrder }, { it.targetDateKey ?: "9999-12-31" }, { it.createdAtMillis }),
        )
        var simulatedRemaining = currentBalance
        val recommendations = orderedActive.map { item ->
            val canAfford = simulatedRemaining >= item.estimatedPriceKurus
            val after = simulatedRemaining - item.estimatedPriceKurus
            val shortfall = if (canAfford) 0L else item.estimatedPriceKurus - simulatedRemaining.coerceAtLeast(0L)
            if (canAfford) {
                simulatedRemaining = after
            }
            RecommendationItem(
                item = item,
                canAfford = canAfford,
                balanceAfterKurus = if (canAfford) after else simulatedRemaining,
                shortfallKurus = shortfall,
            )
        }

        return BudgetSnapshot(
            currentBalanceKurus = currentBalance,
            hasInitialBalance = initialTx != null,
            initialBalanceKurus = initialTx?.amountKurus ?: 0L,
            todayIncomeKurus = todayIncome,
            todayExpenseKurus = todayExpense,
            todayNetChangeKurus = todayIncome - todayExpense,
            monthIncomeKurus = monthIncome,
            monthExpenseKurus = monthExpense,
            monthNetChangeKurus = monthIncome - monthExpense,
            urgentCount = urgentItems.size,
            urgentTotalKurus = urgentTotal,
            importantCount = importantItems.size,
            importantTotalKurus = importantTotal,
            deferrableCount = deferrableItems.size,
            deferrableTotalKurus = deferrableTotal,
            deferredCount = deferredCount,
            totalPendingNeedsCostKurus = totalPending,
            totalAllocatedOnNeedsKurus = totalAllocated,
            totalGoalTargetKurus = totalGoalTarget,
            totalGoalSavedKurus = totalGoalSaved,
            goalProgressPercent = goalProgressPercent,
            activeGoalsCount = activeGoals.size,
            affordabilityHeadline = headline,
            affordabilityMessage = message,
            affordabilityTone = tone,
            recommendations = recommendations,
        )
    }

    /**
     * Smart pre-purchase evaluation before user confirms buying a need item.
     */
    fun evaluatePrePurchase(
        item: NeedItemEntity,
        currentBalanceKurus: Long,
        allNeedItems: List<NeedItemEntity>,
        priceToCheckKurus: Long = item.estimatedPriceKurus,
    ): PrePurchaseAnalysis {
        val otherActive = allNeedItems.filter { it.status == NeedStatus.ACTIVE && it.id != item.id }
        val otherUrgent = otherActive.filter { it.priority == PriorityLevel.URGENT }.sumOf { it.estimatedPriceKurus }
        val otherImportant = otherActive.filter { it.priority == PriorityLevel.IMPORTANT }.sumOf { it.estimatedPriceKurus }
        val remaining = currentBalanceKurus - priceToCheckKurus

        val (risk, headline, explanation) = when {
            remaining < 0L -> Triple(
                PrePurchaseRisk.INSUFFICIENT_BALANCE,
                "Bakiyen bu alışveriş için yetersiz",
                "Mevcut bakiyen bu ürünü karşılamıyor. Önce gelir eklemeli veya birikim yapmalısın.",
            )
            item.priority == PriorityLevel.URGENT && remaining < otherUrgent -> Triple(
                PrePurchaseRisk.RISKS_URGENT,
                "Diğer acil ihtiyaçları planla",
                "Bu ürün acil ihtiyacın. Ancak alındıktan sonra kalan bakiye diğer bekleyen acil ihtiyaçların toplamının altında kalıyor.",
            )
            item.priority == PriorityLevel.IMPORTANT && remaining < otherUrgent -> Triple(
                PrePurchaseRisk.RISKS_URGENT,
                "Acil ihtiyaçların riske girebilir",
                "Bu önemli bir ihtiyaç ancak satın aldığında 1. seviye acil ihtiyaçlarını karşılamak için yeterli paran kalmıyor. Öncelikle acil ürünleri alman önerilir.",
            )
            item.priority == PriorityLevel.DEFERRABLE && remaining < otherUrgent -> Triple(
                PrePurchaseRisk.RISKS_URGENT,
                "Öncelikli acil ihtiyaçların korunamıyor!",
                "Bu ürün bekleyebilir. Satın alırsan kalan paran acil ihtiyaçlarını karşılamaya yetmeyecek. Alışverişi ertelemen bütçen için çok daha güvenli.",
            )
            item.priority == PriorityLevel.DEFERRABLE && remaining < (otherUrgent + otherImportant) -> Triple(
                PrePurchaseRisk.RISKS_IMPORTANT,
                "Üst öncelikli ihtiyaçlar tamamlanmadı",
                "Bu ürün bekleyebilir. Öncelikli (acil ve önemli) ihtiyaçların henüz tamamen karşılanmadığı için alışverişini ertelemen bütçen açısından daha uygun olabilir.",
            )
            else -> Triple(
                PrePurchaseRisk.SAFE,
                "Bütçen bu alışverişe uygun",
                "Bu ürünü satın aldığında daha yüksek öncelikli bekleyen ihtiyaçlarını karşılamak için yeterli bakiyen kalıyor.",
            )
        }

        return PrePurchaseAnalysis(
            item = item,
            currentBalanceKurus = currentBalanceKurus,
            remainingAfterPurchaseKurus = remaining,
            otherUrgentCostKurus = otherUrgent,
            otherImportantCostKurus = otherImportant,
            risk = risk,
            headline = headline,
            explanation = explanation,
        )
    }

    fun calculateReport(
        transactions: List<TransactionEntity>,
        dateKeys: List<String>,
        monthPrefixForComparison: String? = null,
    ): ReportSummary {
        val dateSet = dateKeys.toSet()
        val periodTx = transactions.filter { it.dateKey in dateSet }

        var income = 0L
        var expense = 0L
        var needPurchaseExpense = 0L
        val categoryTotals = mutableMapOf<String, Long>()

        for (tx in periodTx) {
            if (tx.type == TransactionType.INITIAL) continue
            val delta = signedDelta(tx)
            if (delta >= 0L) {
                income += delta
            } else {
                val absExp = -delta
                expense += absExp
                if (tx.type == TransactionType.PURCHASE) {
                    needPurchaseExpense += absExp
                }
                val cat = tx.category.ifBlank { "Diğer" }
                categoryTotals[cat] = (categoryTotals[cat] ?: 0L) + absExp
            }
        }

        val sortedCats = categoryTotals.entries
            .sortedByDescending { it.value }
            .map { (cat, amt) ->
                val share = if (expense > 0L) (amt.toFloat() / expense.toFloat()) * 100f else 0f
                CategoryBreakdown(cat, amt, share)
            }

        // Daily series
        val series = dateKeys.sorted().map { dk ->
            val summary = calculateDailySummary(transactions, dk)
            DailyBalancePoint(
                dateKey = dk,
                closingBalanceKurus = summary.closingBalanceKurus,
                incomeKurus = summary.incomeKurus,
                expenseKurus = summary.expenseKurus,
            )
        }

        // Previous month comparison
        var prevIncome = 0L
        var prevExpense = 0L
        if (monthPrefixForComparison != null) {
            val prevPrefix = DateUtils.shiftMonthPrefix(monthPrefixForComparison, -1)
            for (tx in transactions) {
                if (tx.dateKey.startsWith(prevPrefix) && tx.type != TransactionType.INITIAL) {
                    val delta = signedDelta(tx)
                    if (delta >= 0L) prevIncome += delta else prevExpense += -delta
                }
            }
        }

        return ReportSummary(
            periodIncomeKurus = income,
            periodExpenseKurus = expense,
            periodNetKurus = income - expense,
            transactionCount = periodTx.size,
            needPurchaseExpenseKurus = needPurchaseExpense,
            topExpenseCategory = sortedCats.firstOrNull()?.category,
            previousMonthExpenseKurus = prevExpense,
            previousMonthIncomeKurus = prevIncome,
            categoryBreakdowns = sortedCats,
            dailySeries = series,
        )
    }

    fun calculateNeedProgressPercent(item: NeedItemEntity): Int {
        if (item.estimatedPriceKurus <= 0L) return 0
        return ((item.allocatedSavingsKurus * 100L) / item.estimatedPriceKurus).toInt().coerceIn(0, 100)
    }

    fun calculateGoalProgressPercent(goal: SavingsGoalEntity): Int {
        if (goal.targetAmountKurus <= 0L) return 0
        return ((goal.savedAmountKurus * 100L) / goal.targetAmountKurus).toInt().coerceIn(0, 100)
    }
}
