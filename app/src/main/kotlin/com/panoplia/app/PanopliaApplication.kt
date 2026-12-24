package com.panoplia.app

import android.app.Application
import com.panoplia.core.common.DispatcherProvider
import com.panoplia.domain.monkmode.RecordBlockFreeDays
import com.panoplia.domain.progression.RecordDailyMissions
import com.panoplia.platform.notifications.DailyReminder
import com.panoplia.platform.notifications.EveningReminder
import dagger.hilt.android.HiltAndroidApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltAndroidApp
class PanopliaApplication : Application() {
    @Inject lateinit var dailyReminder: DailyReminder
    @Inject lateinit var eveningReminder: EveningReminder
    @Inject lateinit var dispatchers: DispatcherProvider
    @Inject lateinit var recordDailyMissions: RecordDailyMissions
    @Inject lateinit var recordBlockFreeDays: RecordBlockFreeDays

    override fun onCreate() {
        super.onCreate()
        val scope = CoroutineScope(SupervisorJob() + dispatchers.default)
        scope.launch { dailyReminder.keepInSync() }
        scope.launch { eveningReminder.keepInSync() }
        // Bonus de las tres misiones y XP del Modo Monje (D-047).
        scope.launch { recordDailyMissions.run() }
        // XP a la Coraza por un día sin intentos de abrir lo bloqueado (D-060).
        scope.launch { recordBlockFreeDays.run() }
    }
}
