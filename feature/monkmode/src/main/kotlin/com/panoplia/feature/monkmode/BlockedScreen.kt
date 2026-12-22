package com.panoplia.feature.monkmode

import android.content.Context
import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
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

/** Aparece sobre una app bloqueada por horario. */
@Composable
internal fun BlockedRoute(packageName: String, until: LocalTime, onOpenPanoplia: () -> Unit) {
    val context = LocalContext.current
    val appName = remember(packageName) { context.appName(packageName) }
    BackHandler { context.goHome() }
    Column(
        modifier = Modifier.fillMaxSize().padding(horizontal = 20.dp, vertical = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp, androidx.compose.ui.Alignment.CenterVertically),
    ) {
        ScreenHeader(
            title = stringResource(R.string.monkmode_blocked_title, appName),
            subtitle = stringResource(R.string.monkmode_blocked_until, formatTime(until)),
        )
        Button(onClick = { context.goHome() }, modifier = Modifier.fillMaxWidth().height(52.dp)) { Text(stringResource(R.string.monkmode_blocked_leave)) }
        TextButton(onClick = onOpenPanoplia, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.monkmode_blocked_open)) }
    }
}

private fun Context.appName(packageName: String): String =
    runCatching { packageManager.getApplicationLabel(packageManager.getApplicationInfo(packageName, 0)).toString() }.getOrDefault(packageName)

private fun Context.goHome() =
    startActivity(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
