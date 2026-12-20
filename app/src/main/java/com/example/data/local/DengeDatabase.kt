package com.example.data.local

import androidx.room.Dao
import androidx.room.Database
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.RoomDatabase
import androidx.room.TypeConverter
import androidx.room.TypeConverters
import androidx.room.Update
import com.example.data.model.NeedStatus
import com.example.data.model.PriorityLevel
import com.example.data.model.TransactionType
import kotlinx.coroutines.flow.Flow

class DengeTypeConverters {
    @TypeConverter
    fun fromTransactionType(value: TransactionType): String = value.name

    @TypeConverter
    fun toTransactionType(value: String): TransactionType = TransactionType.valueOf(value)

    @TypeConverter
    fun fromPriorityLevel(value: PriorityLevel): String = value.name

    @TypeConverter
    fun toPriorityLevel(value: String): PriorityLevel = PriorityLevel.valueOf(value)

    @TypeConverter
    fun fromNeedStatus(value: NeedStatus): String = value.name

    @TypeConverter
    fun toNeedStatus(value: String): NeedStatus = NeedStatus.valueOf(value)
}

@Dao
interface TransactionDao {
    @Query("SELECT * FROM transactions ORDER BY dateKey DESC, timestampMillis DESC, id DESC")
    fun observeAll(): Flow<List<TransactionEntity>>

    @Query("SELECT * FROM transactions ORDER BY dateKey DESC, timestampMillis DESC, id DESC")
    suspend fun getAllSync(): List<TransactionEntity>

    @Query("SELECT * FROM transactions WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): TransactionEntity?

    @Query("SELECT * FROM transactions WHERE type = 'INITIAL' LIMIT 1")
    suspend fun getInitialTransaction(): TransactionEntity?

    @Query("SELECT * FROM transactions WHERE linkedNeedItemId = :needItemId AND type = 'PURCHASE' LIMIT 1")
    suspend fun getPurchaseForNeedItem(needItemId: Long): TransactionEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: TransactionEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(entities: List<TransactionEntity>)

    @Update
    suspend fun update(entity: TransactionEntity)

    @Delete
    suspend fun delete(entity: TransactionEntity)

    @Query("DELETE FROM transactions")
    suspend fun clearAll()
}

@Dao
interface NeedItemDao {
    @Query("SELECT * FROM need_items ORDER BY status ASC, priority ASC, sortOrder ASC, createdAtMillis DESC")
    fun observeAll(): Flow<List<NeedItemEntity>>

    @Query("SELECT * FROM need_items ORDER BY id ASC")
    suspend fun getAllSync(): List<NeedItemEntity>

    @Query("SELECT * FROM need_items WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): NeedItemEntity?

    @Query("SELECT * FROM need_items WHERE id = :id LIMIT 1")
    fun observeById(id: Long): Flow<NeedItemEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: NeedItemEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(entities: List<NeedItemEntity>)

    @Update
    suspend fun update(entity: NeedItemEntity)

    @Delete
    suspend fun delete(entity: NeedItemEntity)

    @Query("DELETE FROM need_items")
    suspend fun clearAll()
}

@Dao
interface SavingsGoalDao {
    @Query("SELECT * FROM savings_goals ORDER BY isCompleted ASC, createdAtMillis DESC")
    fun observeAllGoals(): Flow<List<SavingsGoalEntity>>

    @Query("SELECT * FROM savings_goals ORDER BY id ASC")
    suspend fun getAllGoalsSync(): List<SavingsGoalEntity>

    @Query("SELECT * FROM savings_goals WHERE id = :id LIMIT 1")
    suspend fun getGoalById(id: Long): SavingsGoalEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertGoal(entity: SavingsGoalEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAllGoals(entities: List<SavingsGoalEntity>)

    @Update
    suspend fun updateGoal(entity: SavingsGoalEntity)

    @Delete
    suspend fun deleteGoal(entity: SavingsGoalEntity)

    @Query("SELECT * FROM savings_history WHERE goalId = :goalId ORDER BY timestampMillis DESC, id DESC")
    fun observeHistoryForGoal(goalId: Long): Flow<List<SavingsHistoryEntity>>

    @Query("SELECT * FROM savings_history ORDER BY timestampMillis DESC, id DESC")
    suspend fun getAllHistorySync(): List<SavingsHistoryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHistory(entity: SavingsHistoryEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAllHistory(entities: List<SavingsHistoryEntity>)

    @Query("DELETE FROM savings_history")
    suspend fun clearAllHistory()

    @Query("DELETE FROM savings_goals")
    suspend fun clearAllGoals()
}

@Database(
    entities = [
        TransactionEntity::class,
        NeedItemEntity::class,
        SavingsGoalEntity::class,
        SavingsHistoryEntity::class,
    ],
    version = 1,
    exportSchema = false,
)
@TypeConverters(DengeTypeConverters::class)
abstract class DengeDatabase : RoomDatabase() {
    abstract fun transactionDao(): TransactionDao
    abstract fun needItemDao(): NeedItemDao
    abstract fun savingsGoalDao(): SavingsGoalDao
}
