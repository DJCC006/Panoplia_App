package com.panoplia.platform.blocker

import android.accessibilityservice.AccessibilityServiceInfo
import android.content.Context
import android.content.Intent
import android.view.accessibility.AccessibilityManager
import com.panoplia.core.common.DispatcherProvider
import com.panoplia.core.model.extension.BlockerController
import com.panoplia.core.model.extension.InstalledApp
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.withContext
import java.text.Collator
import java.util.Locale
import javax.inject.Inject

class AndroidBlockerController @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val essentials: EssentialPackages,
    private val dispatchers: DispatcherProvider,
) : BlockerController {

    override fun isServiceEnabled(): Boolean =
        context.getSystemService(AccessibilityManager::class.java)
            .getEnabledAccessibilityServiceList(AccessibilityServiceInfo.FEEDBACK_ALL_MASK)
            .any { it.resolveInfo.serviceInfo.packageName == context.packageName && it.resolveInfo.serviceInfo.name == BlockerAccessibilityService::class.java.name }

    override suspend fun installedApps(): List<InstalledApp> = withContext(dispatchers.io) {
        val excluded = essentials.load()
        val launchable = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        context.packageManager.queryIntentActivities(launchable, 0)
            .distinctBy { it.activityInfo.packageName }
            .filter { it.activityInfo.packageName !in excluded }
            .map { InstalledApp(it.activityInfo.packageName, it.activityInfo.applicationInfo.loadLabel(context.packageManager).toString()) }
            .sortedWith(compareBy(Collator.getInstance(Locale.forLanguageTag("es"))) { it.name })
    }
}
