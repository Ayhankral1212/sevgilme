package com.example

import android.app.Application
import androidx.room.Room
import com.example.data.local.DengeDatabase
import com.example.data.preferences.UserPreferencesRepository
import com.example.data.repository.DengeRepository
import com.example.notifications.ReminderScheduler

class DengeApplication : Application() {
    lateinit var database: DengeDatabase
        private set

    lateinit var repository: DengeRepository
        private set

    lateinit var preferencesRepository: UserPreferencesRepository
        private set

    override fun onCreate() {
        super.onCreate()
        database = Room.databaseBuilder(
            applicationContext,
            DengeDatabase::class.java,
            "denge_budget.db",
        ).build()
        repository = DengeRepository(database)
        preferencesRepository = UserPreferencesRepository(applicationContext)
        ReminderScheduler.ensureChannel(this)
    }
}
