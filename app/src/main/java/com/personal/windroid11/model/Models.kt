package com.personal.windroid11.model

import androidx.compose.ui.graphics.ImageBitmap
import java.io.File

data class AppInfo(
    val label: String,
    val packageName: String,
    val icon: ImageBitmap?
)

data class FileItem(
    val file: File,
    val name: String,
    val isDirectory: Boolean,
    val sizeBytes: Long,
    val lastModified: Long
)

data class SystemStatus(
    val isWifiEnabled: Boolean = false,
    val wifiSsid: String = "",
    val isBluetoothEnabled: Boolean = false,
    val isHotspotEnabled: Boolean = false,
    val batteryLevel: Int = 100,
    val isCharging: Boolean = false,
    val timeText: String = "",
    val dateText: String = "",
    val volumeRatio: Float = 0.5f
)

enum class ActiveScreen {
    DESKTOP,
    FILE_MANAGER,
    SYSTEM_CONTROL
}

enum class WallpaperStyle(val title: String) {
    BLOOM_DARK("Windows 11 Koyu Bloom"),
    BLOOM_LIGHT("Windows 11 Açık Bloom"),
    SUNSET_GLASS("Gün Batımı"),
    MINIMAL_SLATE("Gece Mica")
}
