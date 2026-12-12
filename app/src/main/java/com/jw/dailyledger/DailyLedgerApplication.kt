package com.jw.dailyledger

import android.app.Application
import com.jw.dailyledger.data.DataStoreSettingsStore
import com.jw.dailyledger.data.LedgerDatabase
import com.jw.dailyledger.data.LedgerStore
import com.jw.dailyledger.data.RoomLedgerStore
import com.jw.dailyledger.data.SettingsStore
import java.time.Clock

class DailyLedgerApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}

class AppContainer(application: Application) {
    private val clock: Clock = Clock.systemDefaultZone()
    private val database = LedgerDatabase.create(application)

    val ledgerStore: LedgerStore = RoomLedgerStore(database.saleDao(), clock)
    val settingsStore: SettingsStore = DataStoreSettingsStore(application)
    val appClock: Clock = clock
}
