package com.panoplia.feature.monkmode

import android.content.Context
import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.panoplia.core.ui.component.ScreenHeader
import com.panoplia.core.ui.component.formatTime
import java.time.LocalTime
import com.panoplia.core.ui.component.PrimaryButton
import com.panoplia.core.ui.theme.PanopliaSpacing
import com.panoplia.core.ui.component.IconBadge
import com.panoplia.core.ui.icon.PanopliaIcons

/** Aparece sobre una app bloqueada por horario. */
@Composable
internal fun BlockedRoute(packageName: String, until: LocalTime, onOpenPanoplia: () -> Unit) {
    val context = LocalContext.current
    val appName = remember(packageName) { context.appName(packageName) }
    BackHandler { context.goHome() }
    Column(
        modifier = Modifier.fillMaxSize().padding(horizontal = PanopliaSpacing.ScreenHorizontal, vertical = 24.dp),
        verticalArrangement = Arrangement.spacedBy(PanopliaSpacing.BetweenCards, androidx.compose.ui.Alignment.CenterVertically),
    ) {
        IconBadge(PanopliaIcons.Lock, size = 64.dp, accent = true)
        ScreenHeader(
            title = stringResource(R.string.monkmode_blocked_title, appName),
            subtitle = stringResource(R.string.monkmode_blocked_until, formatTime(until)),
            accentSubtitle = true,
        )
        PrimaryButton(stringResource(R.string.monkmode_blocked_leave), onClick = { context.goHome() }, modifier = Modifier.fillMaxWidth())
        TextButton(onClick = onOpenPanoplia, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.monkmode_blocked_open)) }
    }
}

private fun Context.appName(packageName: String): String =
    runCatching { packageManager.getApplicationLabel(packageManager.getApplicationInfo(packageName, 0)).toString() }.getOrDefault(packageName)

private fun Context.goHome() =
    startActivity(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
