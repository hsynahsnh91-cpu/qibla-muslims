package com.agon.app

import android.content.Context
import android.os.Bundle
import android.provider.Settings as SystemSettings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.agon.app.alarm.AdhanService
import com.agon.app.data.MotionLevel
import com.agon.app.data.Settings
import com.agon.app.ui.components.GlassNav
import com.agon.app.ui.components.KhatamBackground
import com.agon.app.ui.components.LocalFmt
import com.agon.app.ui.components.LocalMotion
import com.agon.app.ui.components.NavItem
import com.agon.app.ui.screens.AdhkarScreen
import com.agon.app.ui.screens.HomeScreen
import com.agon.app.ui.screens.QiblaScreen
import com.agon.app.ui.screens.SettingsScreen
import com.agon.app.ui.screens.TimesScreen
import com.agon.app.ui.theme.AgonAppTheme
import com.agon.app.util.Fmt
import com.agon.app.util.LocaleHelper
import com.agon.app.viewmodel.AppViewModel

class MainActivity : ComponentActivity() {
    private val vm: AppViewModel by viewModels()

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(LocaleHelper.wrap(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContent { App(vm) }
    }

    override fun onResume() {
        super.onResume()
        vm.refreshAlarms()
    }
}

@Composable
fun App(vm: AppViewModel) {
    val loaded by vm.settings.collectAsStateWithLifecycle()
    val settings = loaded
    AgonAppTheme(
        mode = settings?.theme ?: com.agon.app.data.ThemeMode.SYSTEM,
        accent = settings?.accent ?: com.agon.app.data.AccentColor.BRASS,
        fontScale = settings?.fontScale ?: 1f,
    ) {
        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            if (settings == null) {
                Box(contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            } else {
                val context = LocalContext.current
                // Honour the phone's "remove animations" accessibility setting.
                var systemStill by remember { mutableStateOf(false) }
                LifecycleResumeEffect(Unit) {
                    systemStill = SystemSettings.Global.getFloat(
                        context.contentResolver, SystemSettings.Global.ANIMATOR_DURATION_SCALE, 1f,
                    ) == 0f
                    onPauseOrDispose { }
                }
                val arabic = LocalConfiguration.current.locales[0].language == "ar"
                CompositionLocalProvider(
                    LocalMotion provides if (systemStill) MotionLevel.NONE else settings.motion,
                    LocalFmt provides Fmt(arabic, settings.easternDigits, settings.use24h),
                ) { MainScaffold(settings, vm) }
            }
        }
    }
}

@Composable
private fun MainScaffold(settings: Settings, vm: AppViewModel) {
    val nav = rememberNavController()
    val entry by nav.currentBackStackEntryAsState()
    val level = LocalMotion.current
    val items = listOf(
        NavItem("home", stringResource(R.string.nav_home), Icons.Rounded.Home),
        NavItem("qibla", stringResource(R.string.nav_qibla), Icons.Rounded.Explore),
        NavItem("times", stringResource(R.string.nav_times), Icons.Rounded.CalendarMonth),
        NavItem("adhkar", stringResource(R.string.nav_adhkar), Icons.Rounded.AutoStories),
        NavItem("settings", stringResource(R.string.nav_settings), Icons.Rounded.Settings),
    )
    val selected = items.indexOfFirst { it.route == entry?.destination?.route }.coerceAtLeast(0)
    fun go(route: String) {
        nav.navigate(route) {
            popUpTo(nav.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    val snackbar = remember { SnackbarHostState() }
    val message by vm.message.collectAsStateWithLifecycle()
    val messageText = message?.let { stringResource(it) }
    LaunchedEffect(messageText) {
        if (messageText != null) {
            snackbar.showSnackbar(messageText)
            vm.messageShown()
        }
    }
    val ringing by AdhanService.isRinging.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val backdrop = rememberGraphicsLayer()

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val rail = maxWidth >= 600.dp
        val insets = WindowInsets.safeDrawing.asPaddingValues()
        val direction = LocalLayoutDirection.current
        val padding = PaddingValues(
            // Side insets matter in landscape (cutouts and the side navigation bar).
            start = insets.calculateStartPadding(direction) + 16.dp,
            end = insets.calculateEndPadding(direction) + 16.dp,
            top = insets.calculateTopPadding() + 12.dp,
            bottom = insets.calculateBottomPadding() + if (rail) 24.dp else 108.dp,
        )
        // Everything recorded into this layer is what the glass blurs.
        Box(
            Modifier.fillMaxSize()
                .drawWithContent {
                    backdrop.record { this@drawWithContent.drawContent() }
                    drawLayer(backdrop)
                }
                .background(MaterialTheme.colorScheme.background),
        ) {
            KhatamBackground(MaterialTheme.colorScheme.primary.copy(alpha = 0.07f), Modifier.fillMaxSize())
            NavHost(
                navController = nav,
                startDestination = "home",
                modifier = Modifier.fillMaxSize().padding(start = if (rail) 112.dp else 0.dp),
                enterTransition = {
                    when (level) {
                        MotionLevel.FULL -> fadeIn(tween(280)) + scaleIn(tween(320), initialScale = 0.96f)
                        MotionLevel.CALM -> fadeIn(tween(200))
                        MotionLevel.NONE -> EnterTransition.None
                    }
                },
                exitTransition = { if (level == MotionLevel.NONE) ExitTransition.None else fadeOut(tween(140)) },
            ) {
                composable("home") { HomeScreen(settings, vm, padding, { go("qibla") }, { go("adhkar") }) }
                composable("qibla") { QiblaScreen(settings, padding) }
                composable("times") { TimesScreen(settings, vm, padding) }
                composable("adhkar") { AdhkarScreen(settings, vm, padding) }
                composable("settings") { SettingsScreen(settings, vm, padding) }
            }
        }

        GlassNav(
            items, selected, { go(items[it].route) }, backdrop, vertical = rail,
            modifier = if (rail) Modifier.align(Alignment.CenterStart)
                .padding(start = insets.calculateStartPadding(direction) + 12.dp, top = insets.calculateTopPadding() + 8.dp, bottom = insets.calculateBottomPadding() + 8.dp)
            else Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(horizontal = 12.dp, vertical = 8.dp),
        )

        AnimatedVisibility(ringing, Modifier.align(Alignment.TopCenter).statusBarsPadding().padding(16.dp)) {
            Surface(shape = MaterialTheme.shapes.extraLarge, color = MaterialTheme.colorScheme.primaryContainer, shadowElevation = 8.dp) {
                Row(Modifier.fillMaxWidth().padding(start = 20.dp, end = 8.dp, top = 4.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(R.string.ringing_now), Modifier.weight(1f))
                    Button(onClick = { context.startService(AdhanService.stopIntent(context)) }) { Text(stringResource(R.string.stop)) }
                }
            }
        }
        SnackbarHost(
            snackbar,
            Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = if (rail) 8.dp else 92.dp),
        ) { Snackbar(it) }
    }
}
