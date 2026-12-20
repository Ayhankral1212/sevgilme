package com.example.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.data.model.NeedStatus
import com.example.data.model.PriorityLevel
import com.example.data.model.TransactionType

@Entity(
    tableName = "transactions",
    indices = [
        Index("dateKey"),
        Index("type"),
        Index("linkedNeedItemId"),
    ],
)
data class TransactionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val type: TransactionType,
    /**
     * Stored strictly in kuruş (1 TL = 100 kuruş).
     * Positive for INITIAL, INCOME, EXPENSE, PURCHASE.
     * Signed delta (can be negative or positive) for ADJUSTMENT.
     */
    val amountKurus: Long,
    val category: String,
    val title: String,
    val note: String = "",
    val timestampMillis: Long,
    /** Local date key in YYYY-MM-DD format for exact day/month aggregation */
    val dateKey: String,
    val linkedNeedItemId: Long? = null,
    val createdAtMillis: Long = System.currentTimeMillis(),
)

@Entity(
    tableName = "need_items",
    indices = [
        Index("priority"),
        Index("status"),
    ],
)
data class NeedItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val estimatedPriceKurus: Long,
    val priority: PriorityLevel,
    val category: String,
    /**
     * Allocated savings earmarked for this item.
     * IMPORTANT: Already inside user's total balance; NEVER added to balance!
     */
    val allocatedSavingsKurus: Long = 0L,
    val description: String = "",
    val targetDateKey: String? = null,
    val imageUri: String? = null,
    val note: String = "",
    val status: NeedStatus = NeedStatus.ACTIVE,
    val sortOrder: Int = 0,
    val actualPaidKurus: Long? = null,
    val purchasedAtMillis: Long? = null,
    val purchasedDateKey: String? = null,
    val purchasedTransactionId: Long? = null,
    val createdAtMillis: Long = System.currentTimeMillis(),
)

@Entity(tableName = "savings_goals")
data class SavingsGoalEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val targetAmountKurus: Long,
    /**
     * Saved amount tracked for goal progress.
     * IMPORTANT: Already inside total balance; NEVER added to balance!
     */
    val savedAmountKurus: Long = 0L,
    val targetDateKey: String? = null,
    val note: String = "",
    val isCompleted: Boolean = false,
    val createdAtMillis: Long = System.currentTimeMillis(),
)

@Entity(
    tableName = "savings_history",
    foreignKeys = [
        ForeignKey(
            entity = SavingsGoalEntity::class,
            parentColumns = ["id"],
            childColumns = ["goalId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("goalId")],
)
data class SavingsHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val goalId: Long,
    val deltaKurus: Long,
    val note: String = "",
    val timestampMillis: Long = System.currentTimeMillis(),
    val dateKey: String,
)
