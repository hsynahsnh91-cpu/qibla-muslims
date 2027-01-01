package com.agon.app.ui.screens

import android.app.Activity
import android.content.Intent
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.agon.app.R
import com.agon.app.alarm.AdhanService
import com.agon.app.alarm.AlarmScheduler
import com.agon.app.alarm.Notifications
import com.agon.app.data.AccentColor
import com.agon.app.data.MotionLevel
import com.agon.app.data.Settings
import com.agon.app.data.ThemeMode
import com.agon.app.data.ToneType
import com.agon.app.domain.CalculationMethod
import com.agon.app.domain.Prayer
import com.agon.app.ui.components.AppCard
import com.agon.app.ui.components.LiquidSwitch
import com.agon.app.ui.components.LocalFmt
import com.agon.app.ui.components.SectionTitle
import com.agon.app.ui.components.springClick
import com.agon.app.ui.theme.accentShades
import com.agon.app.ui.theme.isDark
import com.agon.app.util.LocaleHelper
import com.agon.app.util.prayerNameRes
import com.agon.app.viewmodel.AppViewModel

private fun methodRes(m: CalculationMethod) = when (m) {
    CalculationMethod.MWL -> R.string.method_mwl
    CalculationMethod.EGYPT -> R.string.method_egypt
    CalculationMethod.MAKKAH -> R.string.method_makkah
    CalculationMethod.KARACHI -> R.string.method_karachi
    CalculationMethod.JORDAN -> R.string.method_jordan
}

private fun accentRes(a: AccentColor) = when (a) {
    AccentColor.BRASS -> R.string.accent_brass
    AccentColor.EMERALD -> R.string.accent_emerald
    AccentColor.TURQUOISE -> R.string.accent_turquoise
    AccentColor.LAPIS -> R.string.accent_lapis
    AccentColor.ROSE -> R.string.accent_rose
    AccentColor.AMETHYST -> R.string.accent_amethyst
}

@Composable
fun SettingsScreen(settings: Settings, vm: AppViewModel, padding: PaddingValues) {
    var citySheet by rememberSaveable { mutableStateOf(false) }
    var arrange by rememberSaveable { mutableStateOf(false) }
    ScreenColumn(padding) {
        item { Text(stringResource(R.string.nav_settings), style = MaterialTheme.typography.headlineMedium) }
        item { LocationCard(settings) { citySheet = true } }
        item { AlertsCard(settings, vm) }
        item { CalculationCard(settings, vm) }
        item { AppearanceCard(settings, vm) }
        item {
            OutlinedButton(onClick = { arrange = true }, Modifier.fillMaxWidth()) { Text(stringResource(R.string.arrange_home)) }
        }
        item { AboutCard() }
    }
    if (citySheet) CitySheet(settings, vm) { citySheet = false }
    if (arrange) ArrangeSheet(settings, vm) { arrange = false }
}

@Composable
private fun LocationCard(settings: Settings, onChoose: () -> Unit) {
    val arabic = LocalConfiguration.current.locales[0].language == "ar"
    AppCard {
        SectionTitle(stringResource(R.string.set_location))
        val name = settings.city.name(arabic)
        Text(
            if (settings.useGps) stringResource(R.string.near_city, name) else "$name · ${settings.city.governorate(arabic)}",
            Modifier.padding(vertical = 8.dp),
        )
        Button(onClick = onChoose) {
            Icon(Icons.Rounded.LocationOn, null)
            Text(stringResource(R.string.choose_city))
        }
    }
}

@Composable
private fun SwitchRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().heightIn(min = 52.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, Modifier.weight(1f))
        LiquidSwitch(checked, onChange, label)
    }
}

@Composable
private fun RadioRow(label: String, selected: Boolean, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 48.dp).selectable(selected, role = Role.RadioButton, onClick = onClick),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(selected, onClick = null)
        Text(label, Modifier.padding(start = 12.dp))
    }
}

@Composable
private fun <T> Chips(title: String, options: List<T>, selected: T, label: @Composable (T) -> String, onSelect: (T) -> Unit) {
    Text(title, Modifier.padding(top = 12.dp), style = MaterialTheme.typography.titleSmall)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        options.forEach { option ->
            FilterChip(selected = option == selected, onClick = { onSelect(option) }, label = { Text(label(option)) })
        }
    }
}

@Composable
private fun Stepper(label: String, value: String, onMinus: () -> Unit, onPlus: () -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(label, Modifier.weight(1f))
        IconButton(onClick = onMinus) { Icon(Icons.Rounded.Remove, "${stringResource(R.string.decrease)} $label") }
        Text(value, textAlign = TextAlign.Center, style = MaterialTheme.typography.titleMedium)
        IconButton(onClick = onPlus) { Icon(Icons.Rounded.Add, "${stringResource(R.string.increase)} $label") }
    }
}

@Composable
private fun AlertsCard(settings: Settings, vm: AppViewModel) {
    val context = LocalContext.current
    val toggle = rememberAlarmToggle(vm)
    val ringing by AdhanService.isRinging.collectAsStateWithLifecycle()
    var notifications by remember { mutableStateOf(Notifications.allowed(context)) }
    var exact by remember { mutableStateOf(AlarmScheduler.canExact(context)) }
    var resumes by remember { mutableIntStateOf(0) }
    LifecycleResumeEffect(settings.alarms) {
        notifications = Notifications.allowed(context)
        exact = AlarmScheduler.canExact(context)
        resumes++
        onPauseOrDispose { }
    }

    val ringtonePicker = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode != Activity.RESULT_OK) return@rememberLauncherForActivityResult
        @Suppress("DEPRECATION")
        val uri: Uri? = result.data?.getParcelableExtra(RingtoneManager.EXTRA_RINGTONE_PICKED_URI)
        if (uri == null) vm.setTone(ToneType.SILENT)
        else {
            val title = runCatching { RingtoneManager.getRingtone(context, uri)?.getTitle(context) }.getOrNull().orEmpty()
            vm.setTone(ToneType.SYSTEM, uri.toString(), title)
        }
    }
    val filePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let(vm::importTone)
    }

    AppCard {
        SectionTitle(stringResource(R.string.set_alerts))
        Prayer.entries.forEach { p ->
            SwitchRow(stringResource(prayerNameRes(p)), p in settings.alarms) { toggle(p, it) }
        }
        if (settings.alarms.isNotEmpty() && !notifications) {
            Text(stringResource(R.string.notif_blocked), color = MaterialTheme.colorScheme.error)
            TextButton(onClick = { openNotificationSettings(context) }) { Text(stringResource(R.string.fix)) }
        }
        if (settings.alarms.isNotEmpty() && !exact) {
            Text(stringResource(R.string.exact_blocked), color = MaterialTheme.colorScheme.error)
            TextButton(onClick = { openExactAlarmSettings(context) }) { Text(stringResource(R.string.fix)) }
        }
        HorizontalDivider(Modifier.padding(vertical = 12.dp))
        Text(stringResource(R.string.tone), style = MaterialTheme.typography.titleSmall)
        val missing = { vm.show(R.string.picker_missing) }
        fun named(base: String, type: ToneType) =
            if (settings.toneType == type && settings.toneName.isNotBlank()) "$base: ${settings.toneName}" else base
        RadioRow(stringResource(R.string.tone_app), settings.toneType == ToneType.APP) { vm.setTone(ToneType.APP) }
        RadioRow(named(stringResource(R.string.tone_system), ToneType.SYSTEM), settings.toneType == ToneType.SYSTEM) {
            val intent = Intent(RingtoneManager.ACTION_RINGTONE_PICKER)
                .putExtra(RingtoneManager.EXTRA_RINGTONE_TYPE, RingtoneManager.TYPE_ALL)
                .putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_DEFAULT, true)
                .putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_SILENT, false)
            if (settings.toneType == ToneType.SYSTEM) {
                intent.putExtra(RingtoneManager.EXTRA_RINGTONE_EXISTING_URI, Uri.parse(settings.toneUri))
            }
            runCatching { ringtonePicker.launch(intent) }.onFailure { missing() }
        }
        RadioRow(named(stringResource(R.string.tone_file), ToneType.FILE), settings.toneType == ToneType.FILE) {
            runCatching { filePicker.launch(arrayOf("audio/*")) }.onFailure { missing() }
        }
        RadioRow(stringResource(R.string.tone_silent), settings.toneType == ToneType.SILENT) { vm.setTone(ToneType.SILENT) }
        Button(
            onClick = {
                if (ringing) context.startService(AdhanService.stopIntent(context))
                else ContextCompat.startForegroundService(context, AdhanService.ringIntent(context, null))
            },
            enabled = ringing || settings.toneType != ToneType.SILENT,
        ) {
            Icon(if (ringing) Icons.Rounded.Stop else Icons.Rounded.PlayArrow, null)
            Text(stringResource(if (ringing) R.string.stop else R.string.tone_test))
        }
        Text(stringResource(R.string.tone_note), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun CalculationCard(settings: Settings, vm: AppViewModel) {
    val fmt = LocalFmt.current
    var expanded by rememberSaveable { mutableStateOf(false) }
    AppCard {
        SectionTitle(stringResource(R.string.set_calc))
        Text(stringResource(R.string.method), Modifier.padding(top = 8.dp), style = MaterialTheme.typography.titleSmall)
        CalculationMethod.entries.forEach {
            RadioRow(stringResource(methodRes(it)), settings.method == it) { vm.setMethod(it) }
        }
        Chips(
            stringResource(R.string.asr_method), listOf(false, true), settings.hanafiAsr,
            { stringResource(if (it) R.string.asr_hanafi else R.string.asr_standard) }, vm::setHanafi,
        )
        TextButton(onClick = { expanded = !expanded }) {
            Text(stringResource(R.string.adjustments))
            Icon(if (expanded) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown, null)
        }
        AnimatedVisibility(expanded) {
            androidx.compose.foundation.layout.Column {
                Text(stringResource(R.string.adjust_hint), style = MaterialTheme.typography.bodySmall)
                Prayer.entries.forEach { p ->
                    val v = settings.adjustments[p] ?: 0
                    val sign = if (v > 0) "+" else if (v < 0) "−" else ""
                    Stepper(
                        stringResource(prayerNameRes(p)),
                        stringResource(R.string.minutes_value, sign + fmt.number(kotlin.math.abs(v))),
                        { vm.setAdjustment(p, v - 1) }, { vm.setAdjustment(p, v + 1) },
                    )
                }
            }
        }
        val h = settings.hijriOffset
        Stepper(
            stringResource(R.string.hijri_offset),
            (if (h > 0) "+" else if (h < 0) "−" else "") + fmt.number(kotlin.math.abs(h)),
            { vm.setHijriOffset(h - 1) }, { vm.setHijriOffset(h + 1) },
        )
    }
}

@Composable
private fun AppearanceCard(settings: Settings, vm: AppViewModel) {
    val context = LocalContext.current
    val dark = isDark(settings.theme)
    var scale by remember(settings.fontScale) { mutableFloatStateOf(settings.fontScale) }
    AppCard {
        SectionTitle(stringResource(R.string.set_look))
        Chips(stringResource(R.string.theme), ThemeMode.entries, settings.theme, {
            stringResource(
                when (it) {
                    ThemeMode.SYSTEM -> R.string.theme_system
                    ThemeMode.LIGHT -> R.string.theme_light
                    ThemeMode.DARK -> R.string.theme_dark
                    ThemeMode.AMOLED -> R.string.theme_amoled
                },
            )
        }, vm::setTheme)

        Text(stringResource(R.string.accent), Modifier.padding(top = 12.dp), style = MaterialTheme.typography.titleSmall)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            AccentColor.entries.forEach { accent ->
                val name = stringResource(accentRes(accent))
                val color = accentShades(accent).let { if (dark) it.second else it.first }
                val selected = settings.accent == accent
                Box(
                    Modifier.size(50.dp)
                        .semantics { contentDescription = name; this.selected = selected }
                        .springClick(role = Role.RadioButton) { vm.setAccent(accent) }
                        .padding(5.dp)
                        .border(2.dp, if (selected) MaterialTheme.colorScheme.onSurface else color, CircleShape)
                        .padding(4.dp).clip(CircleShape).background(color),
                    contentAlignment = Alignment.Center,
                ) { if (selected) Icon(Icons.Rounded.Check, null, tint = MaterialTheme.colorScheme.surface) }
            }
        }

        Text(stringResource(R.string.font_size), Modifier.padding(top = 12.dp), style = MaterialTheme.typography.titleSmall)
        val fontLabel = stringResource(R.string.font_size)
        Slider(
            value = scale, onValueChange = { scale = it }, valueRange = 0.85f..1.3f, steps = 8,
            onValueChangeFinished = { vm.setFontScale(scale) },
            modifier = Modifier.semantics { contentDescription = fontLabel },
        )
        Text(
            stringResource(R.string.font_preview),
            style = MaterialTheme.typography.bodyLarge.let { it.copy(fontSize = it.fontSize * (scale / settings.fontScale)) },
        )

        Chips(stringResource(R.string.motion), MotionLevel.entries, settings.motion, {
            stringResource(
                when (it) {
                    MotionLevel.FULL -> R.string.motion_full
                    MotionLevel.CALM -> R.string.motion_calm
                    MotionLevel.NONE -> R.string.motion_none
                },
            )
        }, vm::setMotion)

        val language = LocaleHelper.language(context)
        Chips(stringResource(R.string.language), listOf("ar", "en", LocaleHelper.SYSTEM), language, {
            when (it) {
                "ar" -> "العربية"
                "en" -> "English"
                else -> stringResource(R.string.lang_system)
            }
        }) {
            if (it != language) {
                LocaleHelper.setLanguage(context, it)
                // Alarm notifications read the same preference, so only the screen must be rebuilt.
                (context as? Activity)?.recreate()
            }
        }
        Spacer(Modifier.height(8.dp))
        SwitchRow(stringResource(R.string.eastern_digits), settings.easternDigits, vm::setEasternDigits)
        SwitchRow(stringResource(R.string.use_24h), settings.use24h, vm::set24h)
    }
}

@Composable
private fun AboutCard() {
    AppCard {
        androidx.compose.foundation.layout.Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Image(painterResource(R.drawable.app_emblem), null, Modifier.size(96.dp).clip(RoundedCornerShape(26.dp)))
            SectionTitle(stringResource(R.string.about), Modifier.padding(vertical = 10.dp))
            listOf(R.string.about_version, R.string.about_dev, R.string.about_dua, R.string.about_help).forEach {
                Text(
                    stringResource(it), Modifier.fillMaxWidth().padding(vertical = 4.dp),
                    style = MaterialTheme.typography.bodyLarge.copy(textDirection = TextDirection.Rtl),
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}
