package com.agon.app.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsNone
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconToggleButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.agon.app.R
import com.agon.app.data.Adhkar
import com.agon.app.data.DhikrCategory
import com.agon.app.data.HomeSection
import com.agon.app.data.MotionLevel
import com.agon.app.data.Settings
import com.agon.app.domain.DayTimes
import com.agon.app.domain.Prayer
import com.agon.app.domain.PrayerCalculator
import com.agon.app.domain.Qibla
import com.agon.app.ui.components.AppCard
import com.agon.app.ui.components.LocalFmt
import com.agon.app.ui.components.LocalMotion
import com.agon.app.ui.components.RollingText
import com.agon.app.ui.components.SectionTitle
import com.agon.app.ui.components.khatam
import com.agon.app.ui.components.motionSpec
import com.agon.app.ui.components.springClick
import com.agon.app.util.SyriaTime
import com.agon.app.util.hijriOf
import com.agon.app.util.prayerNameRes
import com.agon.app.viewmodel.AppViewModel
import java.time.LocalDate
import kotlin.math.cos
import kotlin.math.sin

fun dayTimes(settings: Settings, date: LocalDate): DayTimes = PrayerCalculator.compute(
    date.year, date.monthValue, date.dayOfMonth, settings.latitude, settings.longitude, settings.params,
)

data class NextPrayer(val prayer: Prayer, val at: Long, val minutes: Int)

fun nextPrayer(today: DayTimes, tomorrow: DayTimes, date: LocalDate, now: Long): NextPrayer {
    val prayers = Prayer.entries.filter { it != Prayer.SUNRISE }
    return prayers.map { NextPrayer(it, SyriaTime.epoch(date, today[it]), today[it]) }.firstOrNull { it.at > now }
        ?: NextPrayer(Prayer.FAJR, SyriaTime.epoch(date.plusDays(1), tomorrow[Prayer.FAJR]), tomorrow[Prayer.FAJR])
}

@Composable
fun HomeScreen(
    settings: Settings,
    vm: AppViewModel,
    padding: PaddingValues,
    onOpenQibla: () -> Unit,
    onOpenAdhkar: () -> Unit,
) {
    val now by rememberNow()
    val local = SyriaTime.now(now)
    val date = local.toLocalDate()
    val minute = local.hour * 60 + local.minute
    val today = remember(settings.latitude, settings.longitude, settings.params, date) { dayTimes(settings, date) }
    val tomorrow = remember(settings.latitude, settings.longitude, settings.params, date) { dayTimes(settings, date.plusDays(1)) }
    val next = nextPrayer(today, tomorrow, date, now)
    val toggle = rememberAlarmToggle(vm)
    var citySheet by rememberSaveable { mutableStateOf(false) }
    var arrange by rememberSaveable { mutableStateOf(false) }

    val header: @Composable () -> Unit = { HomeHeader(settings, date) { citySheet = true } }
    val hero: @Composable () -> Unit = { SkyHero(settings, today, next, now) }
    val section: @Composable (HomeSection) -> Unit = { s ->
        when (s) {
            HomeSection.TIMES -> TimesCard(today, next.prayer, settings.alarms, toggle)
            HomeSection.ADHKAR -> HomeAdhkar(settings, vm, today, minute, date, onOpenAdhkar)
            HomeSection.QIBLA -> QiblaTeaser(settings, onOpenQibla)
        }
    }
    val footer: @Composable () -> Unit = {
        TextButton(onClick = { arrange = true }, Modifier.fillMaxWidth()) { Text(stringResource(R.string.arrange_home)) }
    }

    BoxWithConstraints(Modifier.fillMaxSize()) {
        if (maxWidth >= 720.dp) {
            // Tablet: sky and times on one side, the remaining sections on the other.
            ScreenColumn(padding, maxWidth = 1100) {
                item { header() }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                            hero()
                            settings.homeOrder.filterIndexed { i, _ -> i % 2 == 1 }.forEach { section(it) }
                        }
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                            settings.homeOrder.filterIndexed { i, _ -> i % 2 == 0 }.forEach { section(it) }
                        }
                    }
                }
                item { footer() }
            }
        } else {
            ScreenColumn(padding) {
                item { header() }
                item { hero() }
                settings.homeOrder.forEach { s -> item(key = s.name) { Box(Modifier.animateItem()) { section(s) } } }
                item { footer() }
            }
        }
    }
    if (citySheet) CitySheet(settings, vm) { citySheet = false }
    if (arrange) ArrangeSheet(settings, vm) { arrange = false }
}

@Composable
private fun HomeHeader(settings: Settings, date: LocalDate, onCity: () -> Unit) {
    val fmt = LocalFmt.current
    val arabic = LocalConfiguration.current.locales[0].language == "ar"
    val hijri = hijriOf(date, settings.hijriOffset)
    val months = stringArrayResource(R.array.hijri_months)
    Column {
        Text(stringResource(R.string.full_name), style = MaterialTheme.typography.headlineSmall)
        Text(
            "${fmt.number(hijri.day)} ${months[hijri.month]} ${fmt.number(hijri.year)}  ·  ${fmt.date(date)}",
            color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium,
        )
        Surface(
            shape = CircleShape, color = MaterialTheme.colorScheme.primaryContainer,
            modifier = Modifier.padding(top = 10.dp).springClick(onClickLabel = stringResource(R.string.choose_city), onClick = onCity),
        ) {
            Row(Modifier.padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.LocationOn, null, Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                val name = settings.city.name(arabic)
                Text(if (settings.useGps) stringResource(R.string.near_city, name) else name, style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

private fun skyColors(minute: Int, t: DayTimes): List<Color> = when {
    minute < t[Prayer.FAJR] -> listOf(Color(0xFF050A1C), Color(0xFF18204A))
    minute < t[Prayer.SUNRISE] -> listOf(Color(0xFF1B2257), Color(0xFF8A4D6E))
    minute < t[Prayer.ASR] -> listOf(Color(0xFF0E4C7A), Color(0xFF15797F))
    minute < t[Prayer.MAGHRIB] -> listOf(Color(0xFF24537A), Color(0xFF9A6232))
    minute < t[Prayer.ISHA] -> listOf(Color(0xFF312059), Color(0xFFA34A45))
    else -> listOf(Color(0xFF070D24), Color(0xFF1E2C58))
}

@Composable
private fun SkyHero(settings: Settings, today: DayTimes, next: NextPrayer, now: Long) {
    val fmt = LocalFmt.current
    val local = SyriaTime.now(now)
    val minute = local.hour * 60 + local.minute
    val name = stringResource(prayerNameRes(next.prayer))
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(34.dp))
            .background(Brush.verticalGradient(skyColors(minute, today)))
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(stringResource(R.string.next_prayer), color = Color.White.copy(alpha = 0.8f), style = MaterialTheme.typography.labelLarge)
        val level = LocalMotion.current
        AnimatedContent(
            targetState = name,
            transitionSpec = {
                if (level == MotionLevel.FULL) (slideInVertically { it / 2 } + fadeIn()) togetherWith fadeOut()
                else fadeIn() togetherWith fadeOut()
            },
            label = "prayer",
        ) { Text(it, color = Color.White, style = MaterialTheme.typography.displayMedium) }
        Text(fmt.time(next.minutes), color = Color(0xFFFFE3A6), style = MaterialTheme.typography.titleLarge)
        Spacer(Modifier.height(8.dp))
        RollingText(fmt.countdown(next.at - now), MaterialTheme.typography.displaySmall, Color.White)
        Text(stringResource(R.string.remaining), color = Color.White.copy(alpha = 0.75f), style = MaterialTheme.typography.labelMedium)
        SunArc(settings, today, now, Modifier.fillMaxWidth().height(130.dp).padding(top = 10.dp))
    }
}

/** The real path of the sun today, with a mark for every prayer and the sun's position now. */
@Composable
private fun SunArc(settings: Settings, today: DayTimes, now: Long, modifier: Modifier) {
    val date = SyriaTime.now(now).toLocalDate()
    val start = today[Prayer.FAJR] - 45
    val end = today[Prayer.ISHA] + 45
    fun altitude(epoch: Long) = PrayerCalculator.sunHorizontal(epoch, settings.latitude, settings.longitude).first
    val samples = remember(date, settings.latitude, settings.longitude, start, end) {
        (0..60).map { i -> altitude(SyriaTime.epoch(date, start + (end - start) * i / 60)) }
    }
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    Canvas(modifier.clearAndSetSemantics { }) {
        val max = samples.max()
        val min = samples.min()
        fun x(minute: Float): Float {
            val f = ((minute - start) / (end - start)).coerceIn(0f, 1f)
            val inset = 10.dp.toPx()
            val px = inset + f * (size.width - 2 * inset)
            return if (rtl) size.width - px else px
        }
        fun y(alt: Double) = (size.height - 10.dp.toPx()) - ((alt - min) / (max - min)).toFloat() * (size.height - 24.dp.toPx())
        val horizon = y(0.0)
        drawLine(Color.White.copy(alpha = 0.35f), Offset(0f, horizon), Offset(size.width, horizon), 1.dp.toPx(),
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f)))
        val path = Path()
        samples.forEachIndexed { i, alt ->
            val px = x(start + (end - start) * i / 60f)
            if (i == 0) path.moveTo(px, y(alt)) else path.lineTo(px, y(alt))
        }
        drawPath(path, Color.White.copy(alpha = 0.7f), style = Stroke(2.dp.toPx(), cap = StrokeCap.Round))
        Prayer.entries.forEach { p ->
            val point = Offset(x(today[p].toFloat()), y(altitude(SyriaTime.epoch(date, today[p]))))
            khatam(point, 6.dp.toPx(), Color(0xFFFFD98A), filled = true)
        }
        val local = SyriaTime.now(now)
        val minute = local.hour * 60 + local.minute
        if (minute in start..end) {
            val sun = Offset(x(minute.toFloat()), y(altitude(now)))
            drawCircle(Color(0x55FFE9B0), 14.dp.toPx(), sun)
            drawCircle(Color(0xFFFFF3CF), 7.dp.toPx(), sun)
        }
    }
}

@Composable
fun TimesCard(
    times: DayTimes,
    highlight: Prayer?,
    alarms: Set<Prayer>,
    onToggle: (Prayer, Boolean) -> Unit,
    title: String = stringResource(R.string.today_times),
) {
    val fmt = LocalFmt.current
    AppCard {
        SectionTitle(title)
        Spacer(Modifier.height(8.dp))
        Prayer.entries.forEach { p ->
            val name = stringResource(prayerNameRes(p))
            val on = p in alarms
            val active = p == highlight
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp))
                    .background(if (active) MaterialTheme.colorScheme.primaryContainer else Color.Transparent)
                    .padding(start = 14.dp, end = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(name, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                Text(fmt.time(times[p]), style = MaterialTheme.typography.titleMedium)
                val description = stringResource(if (on) R.string.alert_on else R.string.alert_off, name)
                IconToggleButton(checked = on, onCheckedChange = { onToggle(p, it) }) {
                    Icon(
                        if (on) Icons.Rounded.NotificationsActive else Icons.Rounded.NotificationsNone, description,
                        tint = if (on) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                    )
                }
            }
        }
    }
}

@Composable
private fun HomeAdhkar(settings: Settings, vm: AppViewModel, t: DayTimes, minute: Int, date: LocalDate, onAll: () -> Unit) {
    val category = when {
        minute < t[Prayer.FAJR] -> DhikrCategory.SLEEP
        minute < t[Prayer.DHUHR] -> DhikrCategory.MORNING
        minute < t[Prayer.ASR] -> DhikrCategory.AFTER_PRAYER
        minute < t[Prayer.ISHA] -> DhikrCategory.EVENING
        else -> DhikrCategory.SLEEP
    }
    val list = Adhkar.of(category)
    val day = date.toString()
    val counts = if (settings.dhikrDay == day) settings.dhikrCounts else emptyMap()
    var index by remember(category) {
        mutableIntStateOf(list.indexOfFirst { (counts[it.id] ?: 0) < it.repeat }.coerceAtLeast(0))
    }
    val dhikr = list[index.coerceIn(0, list.lastIndex)]
    val count = counts[dhikr.id] ?: 0
    val level = LocalMotion.current
    val fmt = LocalFmt.current
    AppCard(if (level == MotionLevel.NONE) Modifier else Modifier.animateContentSize(motionSpec(level, bouncy = false))) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            SectionTitle(stringResource(categoryRes(category)), Modifier.weight(1f))
            TextButton(onClick = onAll) { Text(stringResource(R.string.all_adhkar)) }
        }
        AnimatedContent(
            targetState = dhikr,
            transitionSpec = {
                if (level == MotionLevel.FULL) (fadeIn() + slideInVertically { it / 6 }) togetherWith fadeOut()
                else fadeIn(motionSpec(level, false)) togetherWith fadeOut(motionSpec(level, false))
            },
            label = "dhikr",
        ) { DhikrText(it, Modifier.padding(vertical = 8.dp)) }
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            IconButton(onClick = { index-- }, enabled = index > 0) {
                Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, stringResource(R.string.previous))
            }
            CounterButton(count, dhikr.repeat, {
                vm.setDhikrCount(day, dhikr.id, count + 1)
                if (count + 1 >= dhikr.repeat && index < list.lastIndex) index++
            })
            IconButton(onClick = { index++ }, enabled = index < list.lastIndex) {
                Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, stringResource(R.string.next))
            }
        }
        Text(
            stringResource(R.string.counted, fmt.number(index + 1), fmt.number(list.size)),
            Modifier.fillMaxWidth(), textAlign = TextAlign.Center,
            style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun QiblaTeaser(settings: Settings, onOpen: () -> Unit) {
    val fmt = LocalFmt.current
    val bearing = Qibla.bearing(settings.latitude, settings.longitude)
    val angle by animateFloatAsState(bearing.toFloat(), motionSpec(LocalMotion.current), label = "needle")
    val primary = MaterialTheme.colorScheme.primary
    val outline = MaterialTheme.colorScheme.outlineVariant
    AppCard(Modifier.springClick(onClickLabel = stringResource(R.string.qibla_title), onClick = onOpen)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Canvas(Modifier.size(76.dp)) {
                val r = size.minDimension / 2
                khatam(center, r, outline, strokeWidth = 2.dp.toPx())
                val a = Math.toRadians(angle - 90.0)
                val tip = Offset(center.x + r * 0.7f * cos(a).toFloat(), center.y + r * 0.7f * sin(a).toFloat())
                drawLine(primary, center, tip, 4.dp.toPx(), StrokeCap.Round)
                drawRect(primary, tip - Offset(5.dp.toPx(), 5.dp.toPx()), Size(10.dp.toPx(), 10.dp.toPx()))
                drawCircle(primary, 4.dp.toPx(), center)
            }
            Column(Modifier.padding(start = 16.dp).weight(1f)) {
                Text(stringResource(R.string.qibla_title), style = MaterialTheme.typography.titleLarge)
                Text(stringResource(R.string.qibla_bearing, fmt.number(Math.round(bearing).toInt())))
                Text(
                    stringResource(R.string.distance_km, fmt.number(Math.round(Qibla.distanceKm(settings.latitude, settings.longitude)).toInt())),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null)
        }
    }
}
