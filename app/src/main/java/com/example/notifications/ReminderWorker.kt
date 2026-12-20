package com.example.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.DengeApplication
import com.example.MainActivity
import com.example.R
import com.example.domain.BudgetCalculator
import com.example.util.MoneyFormatter
import kotlinx.coroutines.flow.first
import java.util.Calendar
import java.util.concurrent.TimeUnit

class ReminderWorker(
    context: Context,
    params: WorkerParameters,
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val app = applicationContext as? DengeApplication ?: return Result.success()
        val prefs = app.preferencesRepository.preferencesFlow.first()
        if (!prefs.remindersEnabled) return Result.success()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                applicationContext,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return Result.success()
        }

        val transactions = app.repository.transactionsFlow.first()
        val needs = app.repository.needItemsFlow.first()
        val goals = app.repository.savingsGoalsFlow.first()
        val snapshot = BudgetCalculator.calculateBudgetSnapshot(transactions, needs, goals)

        val bodyParts = mutableListOf<String>()
        if (prefs.dailyControlReminder) {
            bodyParts.add("Güncel bakiyen: ${MoneyFormatter.format(snapshot.currentBalanceKurus, prefs.currencyDisplay)}.")
        }
        if (prefs.expenseLogReminder) {
            bodyParts.add("Bugünkü harcamalarını kaydetmeyi unutma.")
        }
        if (prefs.urgentNeedReminder && snapshot.urgentCount > 0) {
            bodyParts.add("${snapshot.urgentCount} acil ihtiyacın (${MoneyFormatter.format(snapshot.urgentTotalKurus, prefs.currencyDisplay)}) bekliyor.")
        }
        if (prefs.savingsGoalReminder && snapshot.activeGoalsCount > 0) {
            bodyParts.add("Birikim hedeflerinde %${snapshot.goalProgressPercent} ilerleme sağladın.")
        }

        if (bodyParts.isEmpty()) return Result.success()

        ReminderScheduler.ensureChannel(applicationContext)
        val launchIntent = Intent(applicationContext, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            applicationContext,
            1001,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val notification = NotificationCompat.Builder(applicationContext, ReminderScheduler.CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("DENGE Günlük Bütçe Hatırlatması")
            .setContentText(bodyParts.first())
            .setStyle(NotificationCompat.BigTextStyle().bigText(bodyParts.joinToString(" ")))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .build()

        runCatching {
            NotificationManagerCompat.from(applicationContext).notify(2026, notification)
        }
        return Result.success()
    }
}

object ReminderScheduler {
    const val CHANNEL_ID = "denge_daily_reminders"
    private const val WORK_NAME = "denge_daily_reminder_work"

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                context.getString(R.string.notification_channel_name),
                NotificationManager.IMPORTANCE_DEFAULT,
            ).apply {
                description = context.getString(R.string.notification_channel_desc)
            }
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            nm.createNotificationChannel(channel)
        }
    }

    fun scheduleDaily(context: Context, hour: Int, minute: Int) {
        ensureChannel(context)
        val now = Calendar.getInstance()
        val target = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour.coerceIn(0, 23))
            set(Calendar.MINUTE, minute.coerceIn(0, 59))
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (timeInMillis <= now.timeInMillis) {
                add(Calendar.DAY_OF_YEAR, 1)
            }
        }
        val initialDelayMs = (target.timeInMillis - now.timeInMillis).coerceAtLeast(60_000L)

        val request = PeriodicWorkRequestBuilder<ReminderWorker>(24, TimeUnit.HOURS)
            .setInitialDelay(initialDelayMs, TimeUnit.MILLISECONDS)
            .build()

        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            WORK_NAME,
            ExistingPeriodicWorkPolicy.UPDATE,
            request,
        )
    }

    fun cancel(context: Context) {
        WorkManager.getInstance(context).cancelUniqueWork(WORK_NAME)
    }
}
