package com.example.ui

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.NeedItemEntity
import com.example.data.local.SavingsGoalEntity
import com.example.data.local.SavingsHistoryEntity
import com.example.data.local.TransactionEntity
import com.example.data.model.CurrencyDisplay
import com.example.data.model.NeedSortOption
import com.example.data.model.PriorityLevel
import com.example.data.model.ThemeMode
import com.example.data.preferences.UserPreferences
import com.example.data.preferences.UserPreferencesRepository
import com.example.data.repository.DengeRepository
import com.example.domain.BudgetCalculator
import com.example.domain.BudgetSnapshot
import com.example.domain.PrePurchaseAnalysis
import com.example.notifications.ReminderScheduler
import com.example.util.DateUtils
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class DengeUiState(
    val isLoading: Boolean = true,
    val transactions: List<TransactionEntity> = emptyList(),
    val needItems: List<NeedItemEntity> = emptyList(),
    val savingsGoals: List<SavingsGoalEntity> = emptyList(),
    val preferences: UserPreferences = UserPreferences(),
    val snapshot: BudgetSnapshot = BudgetCalculator.calculateBudgetSnapshot(emptyList(), emptyList(), emptyList()),
    val needsFilterTab: Int = 0, // 0=All, 1=Urgent, 2=Important, 3=Deferrable, 4=Deferred, 5=Goals
)

sealed interface UiMessage {
    data class Success(val text: String) : UiMessage
    data class Error(val text: String) : UiMessage
}

class DengeViewModel(
    private val repository: DengeRepository,
    private val preferencesRepository: UserPreferencesRepository,
) : ViewModel() {

    private val _needsFilterTab = MutableStateFlow(0)
    val needsFilterTab: StateFlow<Int> = _needsFilterTab.asStateFlow()

    private val _messages = MutableSharedFlow<UiMessage>(extraBufferCapacity = 16)
    val messages: SharedFlow<UiMessage> = _messages.asSharedFlow()

    private val _pendingPrePurchaseItem = MutableStateFlow<NeedItemEntity?>(null)
    val pendingPrePurchaseItem: StateFlow<NeedItemEntity?> = _pendingPrePurchaseItem.asStateFlow()

    val uiState: StateFlow<DengeUiState> = combine(
        repository.transactionsFlow,
        repository.needItemsFlow,
        repository.savingsGoalsFlow,
        preferencesRepository.preferencesFlow,
        _needsFilterTab,
    ) { transactions, needs, goals, prefs, tab ->
        val today = DateUtils.todayKey()
        val snapshot = BudgetCalculator.calculateBudgetSnapshot(
            transactions = transactions,
            needItems = needs,
            savingsGoals = goals,
            todayKey = today,
        )
        DengeUiState(
            isLoading = false,
            transactions = transactions,
            needItems = needs,
            savingsGoals = goals,
            preferences = prefs,
            snapshot = snapshot,
            needsFilterTab = tab,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = DengeUiState(isLoading = true),
    )

    fun setNeedsFilterTab(tab: Int) {
        _needsFilterTab.value = tab
    }

    fun openPrePurchaseCheck(item: NeedItemEntity) {
        _pendingPrePurchaseItem.value = item
    }

    fun closePrePurchaseCheck() {
        _pendingPrePurchaseItem.value = null
    }

    fun evaluatePrePurchase(item: NeedItemEntity, customPriceKurus: Long? = null): PrePurchaseAnalysis {
        val state = uiState.value
        return BudgetCalculator.evaluatePrePurchase(
            item = item,
            currentBalanceKurus = state.snapshot.currentBalanceKurus,
            allNeedItems = state.needItems,
            priceToCheckKurus = customPriceKurus ?: item.estimatedPriceKurus,
        )
    }

    fun observeSavingsHistory(goalId: Long): Flow<List<SavingsHistoryEntity>> =
        repository.observeSavingsHistory(goalId)

    // ---- Onboarding & Balance ----

    fun completeOnboarding(initialBalanceKurus: Long, note: String = "") {
        viewModelScope.launch {
            repository.setInitialBalance(initialBalanceKurus, DateUtils.todayKey(), note.ifBlank { "İlk kurulum bakiyesi" })
                .onSuccess {
                    preferencesRepository.setOnboardingCompleted(true)
                    _messages.tryEmit(UiMessage.Success("Başlangıç bakiyen kaydedildi."))
                }
                .onFailure {
                    _messages.tryEmit(UiMessage.Error(it.message ?: "Başlangıç bakiyesi kaydedilemedi."))
                }
        }
    }

    fun adjustBalanceManually(newBalanceKurus: Long, note: String, dateKey: String) {
        viewModelScope.launch {
            repository.adjustBalanceManually(newBalanceKurus, note, dateKey)
                .onSuccess { delta ->
                    val text = if (delta == 0L) "Bakiye zaten güncel." else "Bakiye düzeltme kaydı oluşturuldu."
                    _messages.tryEmit(UiMessage.Success(text))
                }
                .onFailure {
                    _messages.tryEmit(UiMessage.Error(it.message ?: "Bakiye güncellenemedi."))
                }
        }
    }

    // ---- Transactions ----

    fun addIncome(amountKurus: Long, category: String, title: String, dateKey: String, note: String) {
        viewModelScope.launch {
            repository.addIncome(amountKurus, category, title, dateKey, note)
                .onSuccess { _messages.tryEmit(UiMessage.Success("Gelir başarıyla eklendi.")) }
                .onFailure { _messages.tryEmit(UiMessage.Error(it.message ?: "Gelir eklenemedi.")) }
        }
    }

    fun addExpense(amountKurus: Long, category: String, title: String, dateKey: String, note: String) {
        viewModelScope.launch {
            repository.addExpense(amountKurus, category, title, dateKey, note)
                .onSuccess { _messages.tryEmit(UiMessage.Success("Harcama başarıyla kaydedildi.")) }
                .onFailure { _messages.tryEmit(UiMessage.Error(it.message ?: "Harcama kaydedilemedi.")) }
        }
    }

    fun updateTransaction(tx: TransactionEntity) {
        viewModelScope.launch {
            repository.updateTransaction(tx)
                .onSuccess { _messages.tryEmit(UiMessage.Success("İşlem güncellendi, bakiye yeniden hesaplandı.")) }
                .onFailure { _messages.tryEmit(UiMessage.Error(it.message ?: "İşlem güncellenemedi.")) }
        }
    }

    fun deleteTransaction(tx: TransactionEntity) {
        viewModelScope.launch {
            repository.deleteTransaction(tx)
                .onSuccess { _messages.tryEmit(UiMessage.Success("İşlem silindi ve bakiye güncellendi.")) }
                .onFailure { _messages.tryEmit(UiMessage.Error(it.message ?: "İşlem silinemedi.")) }
        }
    }

    // ---- Need Items ----

    fun saveNeedItem(item: NeedItemEntity) {
        viewModelScope.launch {
            repository.saveNeedItem(item)
                .onSuccess {
                    val msg = if (item.id == 0L) "Ürün listene eklendi." else "Ürün bilgileri güncellendi."
                    _messages.tryEmit(UiMessage.Success(msg))
                }
                .onFailure { _messages.tryEmit(UiMessage.Error(it.message ?: "Ürün kaydedilemedi.")) }
        }
    }

    fun changeNeedPriority(itemId: Long, newPriority: PriorityLevel) {
        viewModelScope.launch {
            repository.changeNeedPriority(itemId, newPriority)
                .onSuccess { _messages.tryEmit(UiMessage.Success("Öncelik '${newPriority.shortTitleTr}' olarak güncellendi.")) }
                .onFailure { _messages.tryEmit(UiMessage.Error(it.message ?: "Öncelik değiştirilemedi.")) }
        }
    }

    fun setNeedDeferred(itemId: Long, deferred: Boolean) {
        viewModelScope.launch {
            repository.setNeedDeferred(itemId, deferred)
                .onSuccess {
                    _messages.tryEmit(
                        UiMessage.Success(if (deferred) "Ürün daha sonra alınmak üzere ertelendi." else "Ürün tekrar aktif listeye alındı."),
                    )
                }
                .onFailure { _messages.tryEmit(UiMessage.Error(it.message ?: "İşlem tamamlanamadı.")) }
        }
    }

    fun updateNeedSavings(itemId: Long, newAllocatedKurus: Long) {
        viewModelScope.launch {
            repository.updateNeedSavings(itemId, newAllocatedKurus)
                .onSuccess { _messages.tryEmit(UiMessage.Success("Ürün birikimi güncellendi.")) }
                .onFailure { _messages.tryEmit(UiMessage.Error(it.message ?: "Birikim güncellenemedi.")) }
        }
    }

    fun deleteNeedItem(item: NeedItemEntity) {
        viewModelScope.launch {
            repository.deleteNeedItem(item)
                .onSuccess { _messages.tryEmit(UiMessage.Success("Ürün silindi.")) }
                .onFailure { _messages.tryEmit(UiMessage.Error(it.message ?: "Ürün silinemedi.")) }
        }
    }

    fun purchaseNeedItem(itemId: Long, actualPriceKurus: Long, dateKey: String, note: String) {
        viewModelScope.launch {
            repository.purchaseNeedItem(itemId, actualPriceKurus, dateKey, note)
                .onSuccess {
                    _pendingPrePurchaseItem.value = null
                    _messages.tryEmit(UiMessage.Success("Satın alma tamamlandı ve gider olarak kaydedildi."))
                }
                .onFailure { _messages.tryEmit(UiMessage.Error(it.message ?: "Satın alma tamamlanamadı.")) }
        }
    }

    fun undoPurchase(itemId: Long) {
        viewModelScope.launch {
            repository.undoPurchase(itemId)
                .onSuccess { _messages.tryEmit(UiMessage.Success("Satın alma geri alındı ve bakiye düzeltildi.")) }
                .onFailure { _messages.tryEmit(UiMessage.Error(it.message ?: "İşlem geri alınamadı.")) }
        }
    }

    // ---- Savings Goals ----

    fun saveSavingsGoal(goal: SavingsGoalEntity) {
        viewModelScope.launch {
            repository.saveSavingsGoal(goal)
                .onSuccess {
                    val msg = if (goal.id == 0L) "Birikim hedefi oluşturuldu." else "Birikim hedefi güncellendi."
                    _messages.tryEmit(UiMessage.Success(msg))
                }
                .onFailure { _messages.tryEmit(UiMessage.Error(it.message ?: "Hedef kaydedilemedi.")) }
        }
    }

    fun adjustGoalSavings(
        goalId: Long,
        deltaKurus: Long,
        note: String,
        recordAsExpenseTransfer: Boolean,
    ) {
        viewModelScope.launch {
            repository.adjustGoalSavings(goalId, deltaKurus, note, recordAsExpenseTransfer)
                .onSuccess { _messages.tryEmit(UiMessage.Success("Birikim hedefi güncellendi.")) }
                .onFailure { _messages.tryEmit(UiMessage.Error(it.message ?: "Birikim güncellenemedi.")) }
        }
    }

    fun toggleGoalCompleted(goalId: Long, completed: Boolean) {
        viewModelScope.launch {
            repository.toggleGoalCompleted(goalId, completed)
                .onSuccess {
                    _messages.tryEmit(
                        UiMessage.Success(if (completed) "Hedef tamamlandı olarak işaretlendi." else "Hedef yeniden aktifleştirildi."),
                    )
                }
                .onFailure { _messages.tryEmit(UiMessage.Error(it.message ?: "Durum güncellenemedi.")) }
        }
    }

    fun deleteSavingsGoal(goal: SavingsGoalEntity) {
        viewModelScope.launch {
            repository.deleteSavingsGoal(goal)
                .onSuccess { _messages.tryEmit(UiMessage.Success("Birikim hedefi silindi.")) }
                .onFailure { _messages.tryEmit(UiMessage.Error(it.message ?: "Hedef silinemedi.")) }
        }
    }

    // ---- Preferences & Reminders ----

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { preferencesRepository.setThemeMode(mode) }
    }

    fun setCurrencyDisplay(display: CurrencyDisplay) {
        viewModelScope.launch { preferencesRepository.setCurrencyDisplay(display) }
    }

    fun setDefaultNeedSort(sort: NeedSortOption) {
        viewModelScope.launch { preferencesRepository.setDefaultNeedSort(sort) }
    }

    fun setRemindersEnabled(context: Context, enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setRemindersEnabled(enabled)
            val prefs = uiState.value.preferences
            if (enabled) {
                ReminderScheduler.scheduleDaily(context, prefs.reminderHour, prefs.reminderMinute)
                _messages.tryEmit(UiMessage.Success("Günlük hatırlatıcılar aktif edildi."))
            } else {
                ReminderScheduler.cancel(context)
                _messages.tryEmit(UiMessage.Success("Hatırlatıcılar kapatıldı."))
            }
        }
    }

    fun setDailyControlReminder(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setDailyControlReminder(enabled) }
    }

    fun setExpenseLogReminder(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setExpenseLogReminder(enabled) }
    }

    fun setUrgentNeedReminder(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setUrgentNeedReminder(enabled) }
    }

    fun setSavingsGoalReminder(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setSavingsGoalReminder(enabled) }
    }

    fun setReminderTime(context: Context, hour: Int, minute: Int) {
        viewModelScope.launch {
            preferencesRepository.setReminderTime(hour, minute)
            if (uiState.value.preferences.remindersEnabled) {
                ReminderScheduler.scheduleDaily(context, hour, minute)
            }
            _messages.tryEmit(UiMessage.Success("Hatırlatma saati ${DateUtils.formatTime(hour, minute)} olarak güncellendi."))
        }
    }

    // ---- Backup & Export ----

    suspend fun createBackupJson(): String = repository.exportBackupJson()

    suspend fun createTransactionsCsv(): String = repository.exportTransactionsCsv()

    fun restoreBackupJson(rawJson: String) {
        viewModelScope.launch {
            repository.importBackupJson(rawJson)
                .onSuccess {
                    preferencesRepository.setOnboardingCompleted(true)
                    _messages.tryEmit(UiMessage.Success("Yedek başarıyla geri yüklendi."))
                }
                .onFailure {
                    _messages.tryEmit(UiMessage.Error(it.message ?: "Yedek dosyası okunamadı veya bozuk."))
                }
        }
    }

    fun clearAllData() {
        viewModelScope.launch {
            repository.clearAllData()
            preferencesRepository.setOnboardingCompleted(false)
            _messages.tryEmit(UiMessage.Success("Tüm veriler temizlendi."))
        }
    }

    class Factory(
        private val repository: DengeRepository,
        private val preferencesRepository: UserPreferencesRepository,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return DengeViewModel(repository, preferencesRepository) as T
        }
    }
}
