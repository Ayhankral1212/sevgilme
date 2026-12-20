package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.DengeDatabase
import com.example.data.local.NeedItemEntity
import com.example.data.local.SavingsGoalEntity
import com.example.data.model.NeedStatus
import com.example.data.model.PriorityLevel
import com.example.data.model.TransactionType
import com.example.data.repository.DengeRepository
import com.example.domain.BudgetCalculator
import com.example.domain.PrePurchaseRisk
import com.example.util.DateUtils
import com.example.util.MoneyFormatter
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

/**
 * Verifies all 12 DENGE core financial, Room persistence, priority, pre-purchase,
 * backup/restore, report consistency, and validation requirements.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class DengeBudgetVerificationTest {

    private lateinit var context: Context
    private lateinit var db: DengeDatabase
    private lateinit var repo: DengeRepository

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, DengeDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repo = DengeRepository(db)
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun test01_02_03_initialBalance_income_expense_exactKurus() = runTest {
        // Test 1: Başlangıç bakiyesi 10.000 TL
        assertTrue(repo.setInitialBalance(1_000_000L, "2026-12-01").isSuccess)
        var txs = repo.transactionsFlow.first()
        assertEquals(1_000_000L, BudgetCalculator.calculateBalanceKurus(txs))

        // Test 2: 1.000 TL eklendiğinde 11.000 TL
        assertTrue(repo.addIncome(100_000L, "Harçlık", "Haftalık", "2026-12-02", "").isSuccess)
        txs = repo.transactionsFlow.first()
        assertEquals(1_100_000L, BudgetCalculator.calculateBalanceKurus(txs))

        // Test 3: 500 TL harcandığında 10.500 TL
        assertTrue(repo.addExpense(50_000L, "Yiyecek", "Market", "2026-12-03", "").isSuccess)
        txs = repo.transactionsFlow.first()
        assertEquals(1_050_000L, BudgetCalculator.calculateBalanceKurus(txs))
    }

    @Test
    fun test04_05_addNeed_and_changePriorityLevel() = runTest {
        repo.setInitialBalance(1_000_000L)
        // Test 4: 2.000 TL fiyatlı 1. seviye (acil) ürün eklendiğinde acil maliyet 2.000 TL artmalı
        val id = repo.saveNeedItem(
            NeedItemEntity(
                name = "Kişisel Bakım Seti",
                estimatedPriceKurus = 200_000L,
                priority = PriorityLevel.URGENT,
                category = "Kişisel bakım",
            ),
        ).getOrThrow()

        var snap = BudgetCalculator.calculateBudgetSnapshot(
            repo.transactionsFlow.first(),
            repo.needItemsFlow.first(),
            repo.savingsGoalsFlow.first(),
        )
        assertEquals(200_000L, snap.urgentTotalKurus)
        assertEquals(0L, snap.deferrableTotalKurus)

        // Test 5: 1. seviyeden 3. seviyeye taşındığında maliyetler güncellenmeli
        assertTrue(repo.changeNeedPriority(id, PriorityLevel.DEFERRABLE).isSuccess)
        snap = BudgetCalculator.calculateBudgetSnapshot(
            repo.transactionsFlow.first(),
            repo.needItemsFlow.first(),
            repo.savingsGoalsFlow.first(),
        )
        assertEquals(0L, snap.urgentTotalKurus)
        assertEquals(200_000L, snap.deferrableTotalKurus)
    }

    @Test
    fun test06_needSavings_doesNotDoubleCountBalance() = runTest {
        repo.setInitialBalance(1_000_000L)
        val id = repo.saveNeedItem(
            NeedItemEntity(
                name = "Spor Ayakkabı",
                estimatedPriceKurus = 200_000L,
                priority = PriorityLevel.IMPORTANT,
                category = "Ayakkabı",
            ),
        ).getOrThrow()

        // 2.000 TL ürüne 500 TL birikim -> %25 ilerleme, toplam bakiye hala 10.000 TL!
        assertTrue(repo.updateNeedSavings(id, 50_000L).isSuccess)
        val item = repo.needItemsFlow.first().first { it.id == id }
        assertEquals(25, BudgetCalculator.calculateNeedProgressPercent(item))
        assertEquals(1_000_000L, BudgetCalculator.calculateBalanceKurus(repo.transactionsFlow.first()))

        // Goal savings check too
        val goalId = repo.saveSavingsGoal(
            SavingsGoalEntity(name = "Yeni Telefon", targetAmountKurus = 2_000_000L),
        ).getOrThrow()
        assertTrue(repo.adjustGoalSavings(goalId, 500_000L, "İlk birikim", recordAsExpenseTransfer = false).isSuccess)
        val goal = repo.savingsGoalsFlow.first().first { it.id == goalId }
        assertEquals(25, BudgetCalculator.calculateGoalProgressPercent(goal))
        assertEquals(1_000_000L, BudgetCalculator.calculateBalanceKurus(repo.transactionsFlow.first()))
    }

    @Test
    fun test07_prePurchaseCheck_evaluatesUrgentAndImportantNeeds() = runTest {
        repo.setInitialBalance(500_000L) // 5.000 TL
        repo.saveNeedItem(
            NeedItemEntity(name = "Şampuan", estimatedPriceKurus = 150_000L, priority = PriorityLevel.URGENT, category = "Kişisel bakım"),
        )
        repo.saveNeedItem(
            NeedItemEntity(name = "Pantolon", estimatedPriceKurus = 200_000L, priority = PriorityLevel.IMPORTANT, category = "Giyim"),
        )
        val sweaterId = repo.saveNeedItem(
            NeedItemEntity(name = "Yeni Kazak", estimatedPriceKurus = 180_000L, priority = PriorityLevel.DEFERRABLE, category = "Giyim"),
        ).getOrThrow()

        val items = repo.needItemsFlow.first()
        val sweater = items.first { it.id == sweaterId }
        val analysis = BudgetCalculator.evaluatePrePurchase(sweater, 500_000L, items)
        // Remaining 3.200 TL covers urgent (1.500 TL) but NOT urgent+important (3.500 TL)
        assertEquals(320_000L, analysis.remainingAfterPurchaseKurus)
        assertEquals(150_000L, analysis.otherUrgentCostKurus)
        assertEquals(200_000L, analysis.otherImportantCostKurus)
        assertEquals(PrePurchaseRisk.RISKS_IMPORTANT, analysis.risk)
    }

    @Test
    fun test08_purchase_usesActualPrice_preventsDoubleBuy_andUndoWorks() = runTest {
        repo.setInitialBalance(1_000_000L) // 10.000 TL
        val id = repo.saveNeedItem(
            NeedItemEntity(name = "Kulaklık", estimatedPriceKurus = 200_000L, priority = PriorityLevel.IMPORTANT, category = "Elektronik"),
        ).getOrThrow()

        // Buy 2.000 TL estimated item for actual 1.900 TL
        assertTrue(repo.purchaseNeedItem(id, 190_000L, "2026-12-10", "İndirimde").isSuccess)
        assertEquals(810_000L, BudgetCalculator.calculateBalanceKurus(repo.transactionsFlow.first()))

        val purchased = repo.needItemsFlow.first().first { it.id == id }
        assertEquals(NeedStatus.PURCHASED, purchased.status)
        assertEquals(190_000L, purchased.actualPaidKurus)

        // Prevent double purchase!
        assertFalse(repo.purchaseNeedItem(id, 190_000L, "2026-12-10", "Tekrar").isSuccess)
        assertEquals(810_000L, BudgetCalculator.calculateBalanceKurus(repo.transactionsFlow.first()))

        // Undo purchase safely restores balance & item status
        assertTrue(repo.undoPurchase(id).isSuccess)
        assertEquals(1_000_000L, BudgetCalculator.calculateBalanceKurus(repo.transactionsFlow.first()))
        assertEquals(NeedStatus.ACTIVE, repo.needItemsFlow.first().first { it.id == id }.status)
    }

    @Test
    fun test09_persistenceAcrossDatabaseReopen() = runTest {
        val dbFile = File(context.cacheDir, "denge_persist_test.db")
        if (dbFile.exists()) dbFile.delete()

        val db1 = Room.databaseBuilder(context, DengeDatabase::class.java, dbFile.absolutePath)
            .allowMainThreadQueries()
            .build()
        val repo1 = DengeRepository(db1)
        repo1.setInitialBalance(750_000L, "2026-12-01")
        repo1.addIncome(250_000L, "Maaş", "Prim", "2026-12-05", "")
        repo1.saveNeedItem(NeedItemEntity(name = "Diş Macunu", estimatedPriceKurus = 12_500L, priority = PriorityLevel.URGENT, category = "Kişisel bakım"))
        db1.close()

        val db2 = Room.databaseBuilder(context, DengeDatabase::class.java, dbFile.absolutePath)
            .allowMainThreadQueries()
            .build()
        val repo2 = DengeRepository(db2)
        assertEquals(1_000_000L, BudgetCalculator.calculateBalanceKurus(repo2.transactionsFlow.first()))
        assertEquals(1, repo2.needItemsFlow.first().size)
        db2.close()
        dbFile.delete()
    }

    @Test
    fun test10_backupJson_and_csvExport_roundTrip() = runTest {
        repo.setInitialBalance(500_000L, "2026-12-01")
        repo.addExpense(25_050L, "Yiyecek", "Kahvaltı", "2026-12-02", "Şişli")
        repo.saveNeedItem(NeedItemEntity(name = "Çalışma Lambası", estimatedPriceKurus = 65_000L, priority = PriorityLevel.IMPORTANT, category = "Ev ve yaşam"))
        repo.saveSavingsGoal(SavingsGoalEntity(name = "Tatil", targetAmountKurus = 1_500_000L, savedAmountKurus = 300_000L))

        val json = repo.exportBackupJson()
        val csv = repo.exportTransactionsCsv()
        assertTrue(csv.startsWith('\uFEFF'))
        assertTrue(csv.contains("Kahvaltı"))

        repo.clearAllData()
        assertEquals(0, repo.transactionsFlow.first().size)

        assertTrue(repo.importBackupJson(json).isSuccess)
        assertEquals(474_950L, BudgetCalculator.calculateBalanceKurus(repo.transactionsFlow.first()))
        assertEquals(1, repo.needItemsFlow.first().size)
        assertEquals(1, repo.savingsGoalsFlow.first().size)
    }

    @Test
    fun test11_reportsAndDailySummary_areMathematicallyConsistent() = runTest {
        repo.setInitialBalance(1_000_000L, "2026-12-01")
        repo.addIncome(200_000L, "Ek gelir", "Freelance", "2026-12-05", "")
        repo.addExpense(50_000L, "Yiyecek", "Market", "2026-12-05", "")
        repo.addExpense(30_000L, "Ulaşım", "Kart Dolumu", "2026-12-06", "")

        val txs = repo.transactionsFlow.first()
        val day5 = BudgetCalculator.calculateDailySummary(txs, "2026-12-05")
        assertEquals(1_000_000L, day5.openingBalanceKurus)
        assertEquals(200_000L, day5.incomeKurus)
        assertEquals(50_000L, day5.expenseKurus)
        assertEquals(150_000L, day5.netChangeKurus)
        assertEquals(1_150_000L, day5.closingBalanceKurus)

        val monthKeys = (1..31).map { String.format(java.util.Locale.US, "2026-12-%02d", it) }
        val report = BudgetCalculator.calculateReport(txs, monthKeys, "2026-12")
        assertEquals(200_000L, report.periodIncomeKurus)
        assertEquals(80_000L, report.periodExpenseKurus)
        assertEquals(120_000L, report.periodNetKurus)
        assertEquals("Yiyecek", report.topExpenseCategory)
    }

    @Test
    fun test12_validation_and_manualAdjustmentPreservesHistory() = runTest {
        // Negative / blank validations
        assertTrue(repo.setInitialBalance(-100L).isFailure)
        assertTrue(repo.setInitialBalance(100_000L).isSuccess)
        assertTrue(repo.addIncome(0L, "Diğer", "Sıfır", DateUtils.todayKey(), "").isFailure)
        assertTrue(repo.addIncome(-500L, "Diğer", "Eksi", DateUtils.todayKey(), "").isFailure)
        assertTrue(repo.addExpense(200_000L, "Alışveriş", "Fazla", DateUtils.todayKey(), "").isFailure)
        assertTrue(
            repo.saveNeedItem(
                NeedItemEntity(name = "   ", estimatedPriceKurus = 10_000L, priority = PriorityLevel.URGENT, category = "Diğer"),
            ).isFailure,
        )
        assertTrue(
            repo.saveNeedItem(
                NeedItemEntity(name = "Ürün", estimatedPriceKurus = -500L, priority = PriorityLevel.URGENT, category = "Diğer"),
            ).isFailure,
        )

        // Manual balance adjustment keeps previous record and creates ADJUSTMENT delta
        val delta = repo.adjustBalanceManually(150_000L, "Sayım farkı").getOrThrow()
        assertEquals(50_000L, delta)
        val txs = repo.transactionsFlow.first()
        assertEquals(2, txs.size)
        assertTrue(txs.any { it.type == TransactionType.INITIAL })
        assertTrue(txs.any { it.type == TransactionType.ADJUSTMENT && it.amountKurus == 50_000L })
        assertEquals(150_000L, BudgetCalculator.calculateBalanceKurus(txs))

        // Exact Turkish MoneyFormatter parsing
        assertEquals(1_250_050L, MoneyFormatter.parseToKurus("12.500,50"))
        assertEquals(1_500_000L, MoneyFormatter.parseToKurus("15.000"))
        assertEquals(9995L, MoneyFormatter.parseToKurus("99,95"))
        assertEquals("12.500,00 ₺", MoneyFormatter.format(1_250_000L))
    }
}
