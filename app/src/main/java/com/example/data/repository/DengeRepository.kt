package com.example.data.repository

import androidx.room.withTransaction
import com.example.data.backup.BackupManager
import com.example.data.backup.BackupPayload
import com.example.data.local.DengeDatabase
import com.example.data.local.NeedItemEntity
import com.example.data.local.SavingsGoalEntity
import com.example.data.local.SavingsHistoryEntity
import com.example.data.local.TransactionEntity
import com.example.data.model.NeedStatus
import com.example.data.model.PriorityLevel
import com.example.data.model.TransactionType
import com.example.domain.BudgetCalculator
import com.example.util.DateUtils
import kotlinx.coroutines.flow.Flow

class DengeRepository(private val db: DengeDatabase) {
    private val txDao = db.transactionDao()
    private val needDao = db.needItemDao()
    private val goalDao = db.savingsGoalDao()

    val transactionsFlow: Flow<List<TransactionEntity>> = txDao.observeAll()
    val needItemsFlow: Flow<List<NeedItemEntity>> = needDao.observeAll()
    val savingsGoalsFlow: Flow<List<SavingsGoalEntity>> = goalDao.observeAllGoals()

    fun observeSavingsHistory(goalId: Long): Flow<List<SavingsHistoryEntity>> =
        goalDao.observeHistoryForGoal(goalId)

    suspend fun setInitialBalance(
        amountKurus: Long,
        dateKey: String = DateUtils.todayKey(),
        note: String = "İlk kurulum bakiyesi",
    ): Result<Unit> = runCatching {
        require(amountKurus >= 0L) { "Başlangıç bakiyesi negatif olamaz." }
        require(DateUtils.isValidDateKey(dateKey)) { "Geçersiz tarih." }
        db.withTransaction {
            val existing = txDao.getInitialTransaction()
            if (existing == null) {
                txDao.insert(
                    TransactionEntity(
                        type = TransactionType.INITIAL,
                        amountKurus = amountKurus,
                        category = "Başlangıç",
                        title = "Başlangıç Bakiyesi",
                        note = note.trim(),
                        timestampMillis = DateUtils.dateKeyToMillis(dateKey, preserveCurrentTime = true),
                        dateKey = dateKey,
                    ),
                )
            } else {
                val all = txDao.getAllSync()
                val currentBalance = BudgetCalculator.calculateBalanceKurus(all)
                val delta = amountKurus - currentBalance
                if (delta != 0L) {
                    txDao.insert(
                        TransactionEntity(
                            type = TransactionType.ADJUSTMENT,
                            amountKurus = delta,
                            category = "Bakiye Düzeltme",
                            title = "Başlangıç Bakiyesi Güncellemesi",
                            note = note.trim(),
                            timestampMillis = System.currentTimeMillis(),
                            dateKey = DateUtils.todayKey(),
                        ),
                    )
                }
            }
        }
    }

    /**
     * Manual balance update WITHOUT deleting previous records.
     * Creates a signed ADJUSTMENT transaction equal to (newBalance - currentBalance).
     */
    suspend fun adjustBalanceManually(
        newBalanceKurus: Long,
        note: String,
        dateKey: String = DateUtils.todayKey(),
    ): Result<Long> = runCatching {
        require(newBalanceKurus >= 0L) { "Bakiye sıfırdan küçük olamaz." }
        require(DateUtils.isValidDateKey(dateKey)) { "Geçersiz tarih." }
        db.withTransaction {
            val current = BudgetCalculator.calculateBalanceKurus(txDao.getAllSync())
            val delta = newBalanceKurus - current
            if (delta == 0L) {
                return@withTransaction 0L
            }
            txDao.insert(
                TransactionEntity(
                    type = TransactionType.ADJUSTMENT,
                    amountKurus = delta,
                    category = "Bakiye Düzeltme",
                    title = if (delta > 0) "Elle Bakiye Artışı" else "Elle Bakiye Düzeltmesi",
                    note = note.trim(),
                    timestampMillis = DateUtils.dateKeyToMillis(dateKey, preserveCurrentTime = true),
                    dateKey = dateKey,
                ),
            )
            delta
        }
    }

    suspend fun addIncome(
        amountKurus: Long,
        category: String,
        title: String,
        dateKey: String,
        note: String,
    ): Result<Long> = runCatching {
        require(amountKurus > 0L) { "Gelir tutarı sıfırdan büyük olmalıdır." }
        require(DateUtils.isValidDateKey(dateKey)) { "Geçersiz tarih seçildi." }
        val resolvedTitle = title.trim().ifBlank { "$category geliri" }
        txDao.insert(
            TransactionEntity(
                type = TransactionType.INCOME,
                amountKurus = amountKurus,
                category = category.ifBlank { "Diğer" },
                title = resolvedTitle,
                note = note.trim(),
                timestampMillis = DateUtils.dateKeyToMillis(dateKey, preserveCurrentTime = true),
                dateKey = dateKey,
            ),
        )
    }

    suspend fun addExpense(
        amountKurus: Long,
        category: String,
        title: String,
        dateKey: String,
        note: String,
    ): Result<Long> = runCatching {
        require(amountKurus > 0L) { "Harcama tutarı sıfırdan büyük olmalıdır." }
        require(DateUtils.isValidDateKey(dateKey)) { "Geçersiz tarih seçildi." }
        val resolvedTitle = title.trim().ifBlank { "$category harcaması" }
        db.withTransaction {
            val balance = BudgetCalculator.calculateBalanceKurus(txDao.getAllSync())
            require(amountKurus <= balance) {
                "Yetersiz bakiye! Mevcut bakiyen bu harcama için yeterli değil."
            }
            txDao.insert(
                TransactionEntity(
                    type = TransactionType.EXPENSE,
                    amountKurus = amountKurus,
                    category = category.ifBlank { "Diğer" },
                    title = resolvedTitle,
                    note = note.trim(),
                    timestampMillis = DateUtils.dateKeyToMillis(dateKey, preserveCurrentTime = true),
                    dateKey = dateKey,
                ),
            )
        }
    }

    suspend fun updateTransaction(updated: TransactionEntity): Result<Unit> = runCatching {
        require(DateUtils.isValidDateKey(updated.dateKey)) { "Geçersiz tarih seçildi." }
        if (updated.type != TransactionType.ADJUSTMENT && updated.type != TransactionType.INITIAL) {
            require(updated.amountKurus > 0L) { "Tutar sıfırdan büyük olmalıdır." }
        }
        if (updated.type == TransactionType.INITIAL) {
            require(updated.amountKurus >= 0L) { "Başlangıç bakiyesi negatif olamaz." }
        }
        db.withTransaction {
            val existing = txDao.getById(updated.id) ?: error("İşlem bulunamadı.")
            txDao.update(updated.copy(title = updated.title.trim().ifBlank { existing.title }))
            // Keep linked purchased need item's actualPaidKurus & date in sync
            if (updated.type == TransactionType.PURCHASE && updated.linkedNeedItemId != null) {
                val linkedItem = needDao.getById(updated.linkedNeedItemId)
                if (linkedItem != null) {
                    needDao.update(
                        linkedItem.copy(
                            actualPaidKurus = updated.amountKurus,
                            purchasedDateKey = updated.dateKey,
                        ),
                    )
                }
            }
        }
    }

    suspend fun deleteTransaction(tx: TransactionEntity): Result<Unit> = runCatching {
        db.withTransaction {
            txDao.delete(tx)
            // If this transaction was a need purchase, revert the item cleanly so data stays consistent
            if (tx.type == TransactionType.PURCHASE && tx.linkedNeedItemId != null) {
                val linkedItem = needDao.getById(tx.linkedNeedItemId)
                if (linkedItem != null && linkedItem.status == NeedStatus.PURCHASED) {
                    needDao.update(
                        linkedItem.copy(
                            status = NeedStatus.ACTIVE,
                            actualPaidKurus = null,
                            purchasedAtMillis = null,
                            purchasedDateKey = null,
                            purchasedTransactionId = null,
                        ),
                    )
                }
            }
        }
    }

    // ---- Need Items ----

    suspend fun saveNeedItem(item: NeedItemEntity): Result<Long> = runCatching {
        require(item.name.trim().isNotEmpty()) { "Ürün adı boş bırakılamaz." }
        require(item.estimatedPriceKurus > 0L) { "Tahmini fiyat sıfırdan büyük olmalıdır." }
        require(item.allocatedSavingsKurus >= 0L) { "Ayrılan birikim negatif olamaz." }
        if (item.targetDateKey != null) {
            require(DateUtils.isValidDateKey(item.targetDateKey)) { "Geçersiz hedef tarih." }
        }
        val clean = item.copy(
            name = item.name.trim(),
            description = item.description.trim(),
            note = item.note.trim(),
            allocatedSavingsKurus = item.allocatedSavingsKurus.coerceAtMost(item.estimatedPriceKurus),
        )
        if (clean.id == 0L) needDao.insert(clean) else {
            needDao.update(clean)
            clean.id
        }
    }

    suspend fun changeNeedPriority(itemId: Long, newPriority: PriorityLevel): Result<Unit> = runCatching {
        val item = needDao.getById(itemId) ?: error("Ürün bulunamadı.")
        needDao.update(item.copy(priority = newPriority))
    }

    suspend fun setNeedDeferred(itemId: Long, deferred: Boolean): Result<Unit> = runCatching {
        val item = needDao.getById(itemId) ?: error("Ürün bulunamadı.")
        if (item.status == NeedStatus.PURCHASED) return@runCatching
        needDao.update(item.copy(status = if (deferred) NeedStatus.DEFERRED else NeedStatus.ACTIVE))
    }

    suspend fun updateNeedSavings(itemId: Long, newAllocatedKurus: Long): Result<Unit> = runCatching {
        val item = needDao.getById(itemId) ?: error("Ürün bulunamadı.")
        require(newAllocatedKurus >= 0L) { "Birikim tutarı negatif olamaz." }
        val capped = newAllocatedKurus.coerceAtMost(item.estimatedPriceKurus)
        needDao.update(item.copy(allocatedSavingsKurus = capped))
    }

    suspend fun deleteNeedItem(item: NeedItemEntity): Result<Unit> = runCatching {
        needDao.delete(item)
    }

    /**
     * Atomic purchase transaction: prevents double purchase, validates balance,
     * creates PURCHASE expense with REAL paid amount, updates item status.
     */
    suspend fun purchaseNeedItem(
        itemId: Long,
        actualPriceKurus: Long,
        dateKey: String = DateUtils.todayKey(),
        note: String = "",
    ): Result<Unit> = runCatching {
        require(actualPriceKurus > 0L) { "Gerçek satın alma tutarı sıfırdan büyük olmalıdır." }
        require(DateUtils.isValidDateKey(dateKey)) { "Geçersiz satın alma tarihi." }

        db.withTransaction {
            val item = needDao.getById(itemId) ?: error("Ürün bulunamadı.")
            check(item.status != NeedStatus.PURCHASED) { "Bu ürün zaten satın alınmış." }
            check(txDao.getPurchaseForNeedItem(itemId) == null) { "Bu ürün için zaten satın alma kaydı mevcut." }

            val currentBalance = BudgetCalculator.calculateBalanceKurus(txDao.getAllSync())
            require(actualPriceKurus <= currentBalance) {
                "Yetersiz bakiye! Mevcut bakiyen bu ürünün tutarını karşılamıyor."
            }

            val txId = txDao.insert(
                TransactionEntity(
                    type = TransactionType.PURCHASE,
                    amountKurus = actualPriceKurus,
                    category = item.category,
                    title = item.name,
                    note = note.trim().ifBlank { "${item.priority.titleTr} satın alımı" },
                    timestampMillis = DateUtils.dateKeyToMillis(dateKey, preserveCurrentTime = true),
                    dateKey = dateKey,
                    linkedNeedItemId = item.id,
                ),
            )

            needDao.update(
                item.copy(
                    status = NeedStatus.PURCHASED,
                    actualPaidKurus = actualPriceKurus,
                    purchasedAtMillis = DateUtils.dateKeyToMillis(dateKey, preserveCurrentTime = true),
                    purchasedDateKey = dateKey,
                    purchasedTransactionId = txId,
                ),
            )
        }
    }

    /**
     * Safely reverses a completed purchase and deletes the linked expense transaction.
     */
    suspend fun undoPurchase(itemId: Long): Result<Unit> = runCatching {
        db.withTransaction {
            val item = needDao.getById(itemId) ?: error("Ürün bulunamadı.")
            val linkedTx = item.purchasedTransactionId?.let { txDao.getById(it) }
                ?: txDao.getPurchaseForNeedItem(itemId)
            if (linkedTx != null) {
                txDao.delete(linkedTx)
            }
            needDao.update(
                item.copy(
                    status = NeedStatus.ACTIVE,
                    actualPaidKurus = null,
                    purchasedAtMillis = null,
                    purchasedDateKey = null,
                    purchasedTransactionId = null,
                ),
            )
        }
    }

    // ---- Savings Goals ----

    suspend fun saveSavingsGoal(goal: SavingsGoalEntity): Result<Long> = runCatching {
        require(goal.name.trim().isNotEmpty()) { "Hedef adı boş bırakılamaz." }
        require(goal.targetAmountKurus > 0L) { "Hedef tutarı sıfırdan büyük olmalıdır." }
        require(goal.savedAmountKurus >= 0L) { "Biriken tutar negatif olamaz." }
        val clean = goal.copy(
            name = goal.name.trim(),
            note = goal.note.trim(),
            isCompleted = goal.isCompleted || goal.savedAmountKurus >= goal.targetAmountKurus,
        )
        if (clean.id == 0L) goalDao.insertGoal(clean) else {
            goalDao.updateGoal(clean)
            clean.id
        }
    }

    suspend fun adjustGoalSavings(
        goalId: Long,
        deltaKurus: Long,
        note: String,
        recordAsExpenseTransfer: Boolean = false,
    ): Result<Unit> = runCatching {
        require(deltaKurus != 0L) { "Değişim tutarı sıfır olamaz." }
        db.withTransaction {
            val goal = goalDao.getGoalById(goalId) ?: error("Birikim hedefi bulunamadı.")
            val newAmount = goal.savedAmountKurus + deltaKurus
            require(newAmount >= 0L) { "Birikim miktarı sıfırın altına düşemez." }

            if (recordAsExpenseTransfer && deltaKurus > 0L) {
                val balance = BudgetCalculator.calculateBalanceKurus(txDao.getAllSync())
                require(deltaKurus <= balance) { "Ayrı hesaba aktarım için bakiyen yetersiz." }
                txDao.insert(
                    TransactionEntity(
                        type = TransactionType.EXPENSE,
                        amountKurus = deltaKurus,
                        category = "Diğer",
                        title = "Birikim Aktarımı: ${goal.name}",
                        note = note.trim().ifBlank { "Ayrı birikim hesabına aktarıldı" },
                        timestampMillis = System.currentTimeMillis(),
                        dateKey = DateUtils.todayKey(),
                    ),
                )
            }

            goalDao.updateGoal(
                goal.copy(
                    savedAmountKurus = newAmount,
                    isCompleted = newAmount >= goal.targetAmountKurus,
                ),
            )
            goalDao.insertHistory(
                SavingsHistoryEntity(
                    goalId = goal.id,
                    deltaKurus = deltaKurus,
                    note = note.trim().ifBlank {
                        if (deltaKurus > 0) "Birikim eklendi" else "Birikim azaltıldı"
                    },
                    timestampMillis = System.currentTimeMillis(),
                    dateKey = DateUtils.todayKey(),
                ),
            )
        }
    }

    suspend fun toggleGoalCompleted(goalId: Long, completed: Boolean): Result<Unit> = runCatching {
        val goal = goalDao.getGoalById(goalId) ?: error("Birikim hedefi bulunamadı.")
        goalDao.updateGoal(goal.copy(isCompleted = completed))
    }

    suspend fun deleteSavingsGoal(goal: SavingsGoalEntity): Result<Unit> = runCatching {
        goalDao.deleteGoal(goal)
    }

    // ---- Backup & Export ----

    suspend fun exportBackupJson(): String {
        val payload = BackupPayload(
            transactions = txDao.getAllSync(),
            needItems = needDao.getAllSync(),
            savingsGoals = goalDao.getAllGoalsSync(),
            savingsHistory = goalDao.getAllHistorySync(),
        )
        return BackupManager.serializeToJson(payload)
    }

    suspend fun importBackupJson(rawJson: String): Result<Unit> = runCatching {
        val payload = BackupManager.parseFromJson(rawJson).getOrThrow()
        db.withTransaction {
            goalDao.clearAllHistory()
            goalDao.clearAllGoals()
            needDao.clearAll()
            txDao.clearAll()
            txDao.insertAll(payload.transactions)
            needDao.insertAll(payload.needItems)
            goalDao.insertAllGoals(payload.savingsGoals)
            goalDao.insertAllHistory(payload.savingsHistory)
        }
    }

    suspend fun exportTransactionsCsv(): String {
        return BackupManager.transactionsToCsv(txDao.getAllSync())
    }

    suspend fun clearAllData() {
        db.withTransaction {
            goalDao.clearAllHistory()
            goalDao.clearAllGoals()
            needDao.clearAll()
            txDao.clearAll()
        }
    }
}
