package com.panoplia.app

import android.app.Application
import com.panoplia.core.common.DispatcherProvider
import com.panoplia.platform.notifications.DailyReminder
import dagger.hilt.android.HiltAndroidApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltAndroidApp
class PanopliaApplication : Application() {
    @Inject lateinit var dailyReminder: DailyReminder
    @Inject lateinit var dispatchers: DispatcherProvider

    override fun onCreate() {
        super.onCreate()
        CoroutineScope(SupervisorJob() + dispatchers.default).launch { dailyReminder.keepInSync() }
    }
}
