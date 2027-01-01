package com.agon.app.ui.screens

import android.Manifest
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings as SystemSettings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.agon.app.R
import com.agon.app.alarm.AlarmScheduler
import com.agon.app.alarm.Notifications
import com.agon.app.data.LocationProvider
import com.agon.app.domain.Prayer
import com.agon.app.viewmodel.AppViewModel
import kotlinx.coroutines.delay

/** Centered, width-limited scrolling column shared by all screens (phones and tablets). */
@Composable
fun ScreenColumn(padding: PaddingValues, maxWidth: Int = 720, content: LazyListScope.() -> Unit) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            Modifier.widthIn(max = maxWidth.dp).fillMaxWidth(),
            contentPadding = padding,
            verticalArrangement = Arrangement.spacedBy(14.dp),
            content = content,
        )
    }
}

/** Current time, ticking every second only while the screen is visible. */
@Composable
fun rememberNow(): State<Long> {
    val owner = LocalLifecycleOwner.current
    return produceState(System.currentTimeMillis(), owner) {
        owner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) {
                value = System.currentTimeMillis()
                delay(1000 - value % 1000)
            }
        }
    }
}

fun Context.openSafely(intent: Intent): Boolean = runCatching { startActivity(intent) }.isSuccess

fun openExactAlarmSettings(context: Context) {
    if (Build.VERSION.SDK_INT >= 31) {
        context.openSafely(Intent(SystemSettings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:${context.packageName}")))
    }
}

fun openNotificationSettings(context: Context) {
    val intent = if (Build.VERSION.SDK_INT >= 26) {
        Intent(SystemSettings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(SystemSettings.EXTRA_APP_PACKAGE, context.packageName)
    } else {
        Intent(SystemSettings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${context.packageName}"))
    }
    context.openSafely(intent)
}

@Composable
private fun Explain(title: Int, body: Int, confirm: Int, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(title)) },
        text = { Text(stringResource(body)) },
        confirmButton = { TextButton(onClick = onConfirm) { Text(stringResource(confirm)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.later)) } },
    )
}

/** Returns an action that toggles a prayer alert, asking for permissions (with the reason) when first needed. */
@Composable
fun rememberAlarmToggle(vm: AppViewModel): (Prayer, Boolean) -> Unit {
    val context = LocalContext.current
    var step by rememberSaveable { mutableStateOf(0) } // 1 = notifications, 2 = exact alarms

    fun checkExact() {
        step = if (AlarmScheduler.canExact(context)) 0 else 2
    }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) checkExact() else step = 0
    }
    when (step) {
        1 -> Explain(R.string.notif_why_title, R.string.notif_why, R.string.continue_label, {
            step = 0
            if (Build.VERSION.SDK_INT >= 33) launcher.launch(Manifest.permission.POST_NOTIFICATIONS)
            else openNotificationSettings(context)
        }, { step = 0 })
        2 -> Explain(R.string.exact_why_title, R.string.exact_why, R.string.open_settings, {
            step = 0
            openExactAlarmSettings(context)
        }, { step = 0 })
    }
    return { prayer, on ->
        vm.setAlarm(prayer, on)
        if (on) {
            if (!Notifications.allowed(context)) step = 1 else checkExact()
        }
    }
}

/** Returns an action that reads the location, explaining why before the system permission prompt. */
@Composable
fun rememberLocate(vm: AppViewModel): () -> Unit {
    val context = LocalContext.current
    var explain by rememberSaveable { mutableStateOf(false) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { result ->
        if (result.values.any { it }) vm.locate() else vm.show(R.string.location_denied)
    }
    if (explain) Explain(R.string.location_why_title, R.string.location_why, R.string.continue_label, {
        explain = false
        launcher.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
    }, { explain = false })
    return remember(vm) { { if (LocationProvider.hasPermission(context)) vm.locate() else explain = true } }
}
