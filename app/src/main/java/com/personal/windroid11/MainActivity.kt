package com.personal.windroid11

import android.Manifest
import android.app.Activity
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.wifi.WifiManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.personal.windroid11.model.ActiveScreen
import com.personal.windroid11.model.AppInfo
import com.personal.windroid11.model.WallpaperStyle
import com.personal.windroid11.ui.components.DesktopWallpaper
import com.personal.windroid11.ui.components.QuickSettingsPanel
import com.personal.windroid11.ui.components.StartMenu
import com.personal.windroid11.ui.components.Taskbar
import com.personal.windroid11.ui.screens.DesktopScreen
import com.personal.windroid11.ui.screens.FileManagerScreen
import com.personal.windroid11.ui.screens.SystemControlScreen
import com.personal.windroid11.ui.theme.WinDroid11Theme
import com.personal.windroid11.util.AppRepository
import com.personal.windroid11.util.SystemController
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            WinDroid11Theme {
                WinDroidLauncherRoot()
            }
        }
    }
}

@Composable
private fun WinDroidLauncherRoot() {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val systemController = remember { SystemController(context) }

    var apps by remember { mutableStateOf<List<AppInfo>>(emptyList()) }
    var status by remember { mutableStateOf(systemController.getCurrentStatus()) }
    var activeScreen by remember { mutableStateOf(ActiveScreen.DESKTOP) }
    var isStartMenuOpen by remember { mutableStateOf(false) }
    var isQuickSettingsOpen by remember { mutableStateOf(false) }
    var wallpaperStyle by remember { mutableStateOf(WallpaperStyle.BLOOM_DARK) }
    var brightness by remember { mutableFloatStateOf(0.8f) }
    var feedbackMessage by remember { mutableStateOf<String?>(null) }

    val requiredPermissions = remember {
        buildList {
            add(Manifest.permission.ACCESS_FINE_LOCATION)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                add(Manifest.permission.BLUETOOTH_CONNECT)
                add(Manifest.permission.BLUETOOTH_SCAN)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                add(Manifest.permission.READ_MEDIA_IMAGES)
                add(Manifest.permission.READ_MEDIA_VIDEO)
                add(Manifest.permission.READ_MEDIA_AUDIO)
            } else {
                add(Manifest.permission.READ_EXTERNAL_STORAGE)
                if (Build.VERSION.SDK_INT <= Build.VERSION_CODES.Q) {
                    add(Manifest.permission.WRITE_EXTERNAL_STORAGE)
                }
            }
        }.toTypedArray()
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        val deniedCount = result.values.count { !it }
        feedbackMessage = if (deniedCount == 0) {
            "Tüm gerekli izinler onaylandı."
        } else {
            "$deniedCount izin reddedildi; bazı sistem/dosya özellikleri kısıtlanabilir."
        }
    }

    LaunchedEffect(Unit) {
        permissionLauncher.launch(requiredPermissions)
        apps = AppRepository.loadInstalledApps(context)
    }

    LaunchedEffect(Unit) {
        while (true) {
            status = systemController.getCurrentStatus()
            delay(5_000L)
        }
    }

    DisposableEffect(context) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(c: Context?, intent: Intent?) {
                status = systemController.getCurrentStatus()
            }
        }
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_BATTERY_CHANGED)
            addAction(WifiManager.WIFI_STATE_CHANGED_ACTION)
            addAction(android.bluetooth.BluetoothAdapter.ACTION_STATE_CHANGED)
        }
        context.registerReceiver(receiver, filter)
        onDispose {
            try {
                context.unregisterReceiver(receiver)
            } catch (_: Exception) {
            }
        }
    }

    BackHandler(enabled = isStartMenuOpen || isQuickSettingsOpen || activeScreen != ActiveScreen.DESKTOP) {
        when {
            isStartMenuOpen -> isStartMenuOpen = false
            isQuickSettingsOpen -> isQuickSettingsOpen = false
            activeScreen != ActiveScreen.DESKTOP -> activeScreen = ActiveScreen.DESKTOP
        }
    }

    fun cycleWallpaper() {
        val values = WallpaperStyle.entries
        wallpaperStyle = values[(wallpaperStyle.ordinal + 1) % values.size]
    }

    fun updateWindowBrightness(value: Float) {
        brightness = value
        val activity = context as? Activity ?: return
        val lp = activity.window.attributes
        lp.screenBrightness = value
        activity.window.attributes = lp
    }

    Box(modifier = Modifier.fillMaxSize()) {
        DesktopWallpaper(style = wallpaperStyle)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
        ) {
            Box(modifier = Modifier.weight(1f)) {
                when (activeScreen) {
                    ActiveScreen.DESKTOP -> DesktopScreen(
                        apps = apps,
                        onLaunchApp = { app ->
                            AppRepository.launchApp(context, app.packageName)
                        },
                        onNavigate = { target ->
                            isStartMenuOpen = false
                            isQuickSettingsOpen = false
                            activeScreen = target
                        },
                        onCycleWallpaper = ::cycleWallpaper,
                        onRefreshApps = {
                            coroutineScope.launch {
                                apps = AppRepository.loadInstalledApps(context)
                            }
                        },
                        onOpenLauncherSettings = { systemController.openDefaultLauncherSettings() }
                    )

                    ActiveScreen.FILE_MANAGER -> FileManagerScreen(
                        onBackToDesktop = { activeScreen = ActiveScreen.DESKTOP },
                        onRequestStoragePermissions = { permissionLauncher.launch(requiredPermissions) }
                    )

                    ActiveScreen.SYSTEM_CONTROL -> SystemControlScreen(
                        status = status,
                        wallpaperStyle = wallpaperStyle,
                        brightness = brightness,
                        appsCount = apps.size,
                        feedbackMessage = feedbackMessage,
                        onBack = { activeScreen = ActiveScreen.DESKTOP },
                        onToggleWifi = {
                            feedbackMessage = systemController.toggleWifi()
                            status = systemController.getCurrentStatus()
                        },
                        onToggleBluetooth = {
                            feedbackMessage = systemController.toggleBluetooth()
                            status = systemController.getCurrentStatus()
                        },
                        onToggleHotspot = {
                            feedbackMessage = systemController.toggleHotspot()
                            status = systemController.getCurrentStatus()
                        },
                        onBrightnessChange = ::updateWindowBrightness,
                        onVolumeChange = { vol ->
                            systemController.setMediaVolume(vol)
                            status = systemController.getCurrentStatus()
                        },
                        onSelectWallpaper = { wallpaperStyle = it },
                        onRequestPermissions = { permissionLauncher.launch(requiredPermissions) },
                        onOpenDefaultLauncherSettings = { systemController.openDefaultLauncherSettings() },
                        onOpenSystemSettings = { systemController.openSystemSettings() }
                    )
                }

                if (isStartMenuOpen || isQuickSettingsOpen) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .clickable(
                                indication = null,
                                interactionSource = remember { MutableInteractionSource() }
                            ) {
                                isStartMenuOpen = false
                                isQuickSettingsOpen = false
                            }
                    )
                }

                androidx.compose.animation.AnimatedVisibility(
                    visible = isStartMenuOpen,
                    enter = slideInHorizontally(initialOffsetX = { -it / 2 }) + fadeIn(),
                    exit = slideOutHorizontally(targetOffsetX = { -it / 2 }) + fadeOut(),
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(start = 8.dp, bottom = 8.dp)
                ) {
                    StartMenu(
                        apps = apps,
                        onLaunchApp = { app ->
                            AppRepository.launchApp(context, app.packageName)
                        },
                        onNavigate = { target -> activeScreen = target },
                        onCycleWallpaper = ::cycleWallpaper,
                        onPowerAction = { reboot -> systemController.attemptPowerAction(reboot) },
                        onDismiss = { isStartMenuOpen = false }
                    )
                }

                androidx.compose.animation.AnimatedVisibility(
                    visible = isQuickSettingsOpen,
                    enter = slideInVertically(initialOffsetY = { it / 2 }) + fadeIn(),
                    exit = slideOutVertically(targetOffsetY = { it / 2 }) + fadeOut(),
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(end = 8.dp, bottom = 8.dp)
                ) {
                    QuickSettingsPanel(
                        status = status,
                        brightness = brightness,
                        feedbackMessage = feedbackMessage,
                        onToggleWifi = {
                            feedbackMessage = systemController.toggleWifi()
                            status = systemController.getCurrentStatus()
                        },
                        onToggleBluetooth = {
                            feedbackMessage = systemController.toggleBluetooth()
                            status = systemController.getCurrentStatus()
                        },
                        onToggleHotspot = {
                            feedbackMessage = systemController.toggleHotspot()
                            status = systemController.getCurrentStatus()
                        },
                        onCycleWallpaper = ::cycleWallpaper,
                        onBrightnessChange = ::updateWindowBrightness,
                        onVolumeChange = { vol ->
                            systemController.setMediaVolume(vol)
                            status = systemController.getCurrentStatus()
                        },
                        onOpenSystemControl = {
                            isQuickSettingsOpen = false
                            activeScreen = ActiveScreen.SYSTEM_CONTROL
                        }
                    )
                }
            }

            Taskbar(
                status = status,
                isStartMenuOpen = isStartMenuOpen,
                isQuickSettingsOpen = isQuickSettingsOpen,
                activeScreen = activeScreen,
                onToggleStartMenu = {
                    isQuickSettingsOpen = false
                    isStartMenuOpen = !isStartMenuOpen
                },
                onOpenSearch = {
                    isQuickSettingsOpen = false
                    isStartMenuOpen = true
                },
                onToggleQuickSettings = {
                    isStartMenuOpen = false
                    isQuickSettingsOpen = !isQuickSettingsOpen
                },
                onShowDesktop = {
                    isStartMenuOpen = false
                    isQuickSettingsOpen = false
                    activeScreen = ActiveScreen.DESKTOP
                },
                onNavigate = { target ->
                    isStartMenuOpen = false
                    isQuickSettingsOpen = false
                    activeScreen = target
                }
            )
        }
    }
}
