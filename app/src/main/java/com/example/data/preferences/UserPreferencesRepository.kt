package com.example.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.CurrencyDisplay
import com.example.data.model.NeedSortOption
import com.example.data.model.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dengeDataStore: DataStore<Preferences> by preferencesDataStore(name = "denge_preferences")

data class UserPreferences(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val currencyDisplay: CurrencyDisplay = CurrencyDisplay.SYMBOL_AFTER,
    val defaultNeedSort: NeedSortOption = NeedSortOption.PRIORITY,
    val remindersEnabled: Boolean = false,
    val dailyControlReminder: Boolean = true,
    val expenseLogReminder: Boolean = true,
    val urgentNeedReminder: Boolean = true,
    val savingsGoalReminder: Boolean = false,
    val reminderHour: Int = 20,
    val reminderMinute: Int = 0,
    val onboardingCompleted: Boolean = false,
)

class UserPreferencesRepository(private val context: Context) {

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val CURRENCY_DISPLAY = stringPreferencesKey("currency_display")
        val DEFAULT_NEED_SORT = stringPreferencesKey("default_need_sort")
        val REMINDERS_ENABLED = booleanPreferencesKey("reminders_enabled")
        val DAILY_CONTROL_REMINDER = booleanPreferencesKey("daily_control_reminder")
        val EXPENSE_LOG_REMINDER = booleanPreferencesKey("expense_log_reminder")
        val URGENT_NEED_REMINDER = booleanPreferencesKey("urgent_need_reminder")
        val SAVINGS_GOAL_REMINDER = booleanPreferencesKey("savings_goal_reminder")
        val REMINDER_HOUR = intPreferencesKey("reminder_hour")
        val REMINDER_MINUTE = intPreferencesKey("reminder_minute")
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
    }

    val preferencesFlow: Flow<UserPreferences> = context.dengeDataStore.data.map { prefs ->
        UserPreferences(
            themeMode = prefs[Keys.THEME_MODE]?.let { runCatching { ThemeMode.valueOf(it) }.getOrNull() }
                ?: ThemeMode.SYSTEM,
            currencyDisplay = prefs[Keys.CURRENCY_DISPLAY]?.let { runCatching { CurrencyDisplay.valueOf(it) }.getOrNull() }
                ?: CurrencyDisplay.SYMBOL_AFTER,
            defaultNeedSort = prefs[Keys.DEFAULT_NEED_SORT]?.let { runCatching { NeedSortOption.valueOf(it) }.getOrNull() }
                ?: NeedSortOption.PRIORITY,
            remindersEnabled = prefs[Keys.REMINDERS_ENABLED] ?: false,
            dailyControlReminder = prefs[Keys.DAILY_CONTROL_REMINDER] ?: true,
            expenseLogReminder = prefs[Keys.EXPENSE_LOG_REMINDER] ?: true,
            urgentNeedReminder = prefs[Keys.URGENT_NEED_REMINDER] ?: true,
            savingsGoalReminder = prefs[Keys.SAVINGS_GOAL_REMINDER] ?: false,
            reminderHour = prefs[Keys.REMINDER_HOUR] ?: 20,
            reminderMinute = prefs[Keys.REMINDER_MINUTE] ?: 0,
            onboardingCompleted = prefs[Keys.ONBOARDING_COMPLETED] ?: false,
        )
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.dengeDataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setCurrencyDisplay(display: CurrencyDisplay) {
        context.dengeDataStore.edit { it[Keys.CURRENCY_DISPLAY] = display.name }
    }

    suspend fun setDefaultNeedSort(sort: NeedSortOption) {
        context.dengeDataStore.edit { it[Keys.DEFAULT_NEED_SORT] = sort.name }
    }

    suspend fun setRemindersEnabled(enabled: Boolean) {
        context.dengeDataStore.edit { it[Keys.REMINDERS_ENABLED] = enabled }
    }

    suspend fun setDailyControlReminder(enabled: Boolean) {
        context.dengeDataStore.edit { it[Keys.DAILY_CONTROL_REMINDER] = enabled }
    }

    suspend fun setExpenseLogReminder(enabled: Boolean) {
        context.dengeDataStore.edit { it[Keys.EXPENSE_LOG_REMINDER] = enabled }
    }

    suspend fun setUrgentNeedReminder(enabled: Boolean) {
        context.dengeDataStore.edit { it[Keys.URGENT_NEED_REMINDER] = enabled }
    }

    suspend fun setSavingsGoalReminder(enabled: Boolean) {
        context.dengeDataStore.edit { it[Keys.SAVINGS_GOAL_REMINDER] = enabled }
    }

    suspend fun setReminderTime(hour: Int, minute: Int) {
        context.dengeDataStore.edit {
            it[Keys.REMINDER_HOUR] = hour.coerceIn(0, 23)
            it[Keys.REMINDER_MINUTE] = minute.coerceIn(0, 59)
        }
    }

    suspend fun setOnboardingCompleted(completed: Boolean) {
        context.dengeDataStore.edit { it[Keys.ONBOARDING_COMPLETED] = completed }
    }
}
