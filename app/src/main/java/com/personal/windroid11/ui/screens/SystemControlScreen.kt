package com.personal.windroid11.ui.screens

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.BatteryFull
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.Brightness6
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Computer
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material.icons.filled.WifiTethering
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.personal.windroid11.model.SystemStatus
import com.personal.windroid11.model.WallpaperStyle
import com.personal.windroid11.ui.components.Win11ToggleSwitch
import com.personal.windroid11.ui.components.Win11WindowTitleBar
import com.personal.windroid11.ui.theme.Win11Accent
import com.personal.windroid11.ui.theme.Win11Border
import com.personal.windroid11.ui.theme.Win11CardDark
import com.personal.windroid11.ui.theme.Win11MicaDark

private enum class SettingsSection(val label: String, val icon: ImageVector) {
    SYSTEM("Sistem", Icons.Default.Computer),
    BLUETOOTH("Bluetooth", Icons.Default.Bluetooth),
    NETWORK("Ağ ve internet", Icons.Default.Wifi),
    PERSONALIZE("Kişiselleştirme", Icons.Default.Palette),
    APPS("Uygulamalar", Icons.Default.Apps),
    PRIVACY("Gizlilik", Icons.Default.Security)
}

/**
 * Birebir Windows 11 Ayarlar Penceresi.
 */
@Composable
fun SystemControlScreen(
    status: SystemStatus,
    wallpaperStyle: WallpaperStyle,
    brightness: Float,
    appsCount: Int,
    feedbackMessage: String?,
    onBack: () -> Unit,
    onToggleWifi: () -> Unit,
    onToggleBluetooth: () -> Unit,
    onToggleHotspot: () -> Unit,
    onBrightnessChange: (Float) -> Unit,
    onVolumeChange: (Float) -> Unit,
    onSelectWallpaper: (WallpaperStyle) -> Unit,
    onRequestPermissions: () -> Unit,
    onOpenDefaultLauncherSettings: () -> Unit,
    onOpenSystemSettings: () -> Unit
) {
    var isMaximized by remember { mutableStateOf(false) }
    var activeSection by remember { mutableStateOf(SettingsSection.SYSTEM) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .padding(if (isMaximized) 0.dp else 10.dp)
            .clip(RoundedCornerShape(if (isMaximized) 0.dp else 10.dp))
            .background(Win11MicaDark)
            .border(1.dp, Win11Border, RoundedCornerShape(if (isMaximized) 0.dp else 10.dp))
    ) {
        Win11WindowTitleBar(
            title = "Ayarlar",
            icon = Icons.Default.Settings,
            iconTint = Win11Accent,
            isMaximized = isMaximized,
            onMinimize = onBack,
            onToggleMaximize = { isMaximized = !isMaximized },
            onClose = onBack
        )

        Row(modifier = Modifier.weight(1f)) {
            // Sol Gezinme Paneli (Windows 11 Settings Navigation Pane)
            Column(
                modifier = Modifier
                    .width(126.dp)
                    .fillMaxHeight()
                    .background(Color(0xFF1B1B1D))
                    .padding(horizontal = 6.dp, vertical = 10.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                // Kullanıcı Profili
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(Win11Accent.copy(alpha = 0.25f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("W", color = Win11Accent, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text("WinDroid11", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                        Text("Yerel Hesap", color = Color(0xFFA0A0A0), fontSize = 9.sp, maxLines = 1)
                    }
                }

                HorizontalDivider(color = Win11Border, modifier = Modifier.padding(vertical = 4.dp))

                SettingsSection.entries.forEach { section ->
                    val selected = activeSection == section
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(6.dp))
                            .background(if (selected) Color(0xFF2D2D31) else Color.Transparent)
                            .clickable { activeSection = section }
                            .padding(vertical = 8.dp, horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .width(3.dp)
                                .height(16.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(if (selected) Win11Accent else Color.Transparent)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Icon(
                            imageVector = section.icon,
                            contentDescription = section.label,
                            tint = if (selected) Win11Accent else Color(0xFFD0D0D0),
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = section.label,
                            color = Color.White,
                            fontSize = 11.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                        )
                    }
                }
            }

            // Sağ İçerik Alanı
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .padding(14.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = activeSection.label,
                    color = Color.White,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.SemiBold
                )

                if (!feedbackMessage.isNullOrBlank()) {
                    Text(
                        text = feedbackMessage,
                        color = Win11Accent,
                        fontSize = 11.sp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(6.dp))
                            .background(Win11CardDark)
                            .padding(8.dp)
                    )
                }

                when (activeSection) {
                    SettingsSection.SYSTEM -> {
                        // Cihaz Başlık Kartı (Windows 11 System Hero)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(Win11CardDark)
                                .border(0.5.dp, Win11Border, RoundedCornerShape(8.dp))
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.Computer, contentDescription = null, tint = Win11Accent, modifier = Modifier.size(34.dp))
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = "${Build.MANUFACTURER} ${Build.MODEL}",
                                    color = Color.White,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "WinDroid 11 Personal • Android ${Build.VERSION.RELEASE}",
                                    color = Color(0xFFB0B0B0),
                                    fontSize = 11.sp
                                )
                            }
                        }

                        // Ekran Parlaklığı Kartı
                        Win11SliderCard(
                            title = "Ekran",
                            subtitle = "Parlaklık seviyesi (%${(brightness * 100).toInt()})",
                            icon = Icons.Default.Brightness6,
                            value = brightness,
                            valueRange = 0.1f..1f,
                            onValueChange = onBrightnessChange
                        )

                        // Ses Kartı
                        Win11SliderCard(
                            title = "Ses",
                            subtitle = "Medya çıkış düzeyi (%${(status.volumeRatio * 100).toInt()})",
                            icon = Icons.AutoMirrored.Filled.VolumeUp,
                            value = status.volumeRatio,
                            valueRange = 0f..1f,
                            onValueChange = onVolumeChange
                        )

                        // Güç ve Pil
                        Win11InfoCard(
                            title = "Güç ve pil",
                            subtitle = "Pil düzeyi: %${status.batteryLevel}" + if (status.isCharging) " • Şarj oluyor" else "",
                            icon = if (status.isCharging) Icons.Default.BatteryChargingFull else Icons.Default.BatteryFull,
                            onClick = onOpenSystemSettings
                        )

                        // Hakkında
                        Win11InfoCard(
                            title = "Hakkında",
                            subtitle = "API ${Build.VERSION.SDK_INT} • Android Sistem Ayarları",
                            icon = Icons.Default.Info,
                            onClick = onOpenSystemSettings
                        )
                    }

                    SettingsSection.BLUETOOTH -> {
                        Win11ToggleCard(
                            title = "Bluetooth",
                            subtitle = if (status.isBluetoothEnabled) "Açık ve keşfedilebilir" else "Kapalı",
                            icon = Icons.Default.Bluetooth,
                            checked = status.isBluetoothEnabled,
                            onToggle = onToggleBluetooth
                        )
                        Win11InfoCard(
                            title = "Diğer Bluetooth ayarları",
                            subtitle = "Cihaz eşleştirme ve gelişmiş Bluetooth seçenekleri",
                            icon = Icons.Default.Settings,
                            onClick = onToggleBluetooth
                        )
                    }

                    SettingsSection.NETWORK -> {
                        Win11ToggleCard(
                            title = "Wi-Fi",
                            subtitle = if (status.isWifiEnabled) "Bağlı / Açık" else "Kapalı",
                            icon = Icons.Default.Wifi,
                            checked = status.isWifiEnabled,
                            onToggle = onToggleWifi
                        )
                        Win11ToggleCard(
                            title = "Mobil etkin nokta (Hotspot)",
                            subtitle = if (status.isHotspotEnabled) "Açık" else "Kapalı (Sistem yetkisine bağlı)",
                            icon = Icons.Default.WifiTethering,
                            checked = status.isHotspotEnabled,
                            onToggle = onToggleHotspot
                        )
                        Win11InfoCard(
                            title = "Gelişmiş ağ ayarları",
                            subtitle = "Android kablosuz bağlantı ayarlarını aç",
                            icon = Icons.Default.Settings,
                            onClick = onOpenSystemSettings
                        )
                    }

                    SettingsSection.PERSONALIZE -> {
                        Text(
                            text = "Arka plan temasını seçin",
                            color = Color(0xFFB8B8B8),
                            fontSize = 12.sp
                        )
                        WallpaperStyle.entries.forEach { style ->
                            val isSelected = wallpaperStyle == style
                            val previewColors = when (style) {
                                WallpaperStyle.BLOOM_DARK -> listOf(Color(0xFF040B1A), Color(0xFF0078D4))
                                WallpaperStyle.BLOOM_LIGHT -> listOf(Color(0xFFBDDCFA), Color(0xFF2B88D8))
                                WallpaperStyle.SUNSET_GLASS -> listOf(Color(0xFF3E103F), Color(0xFFFF5733))
                                WallpaperStyle.MINIMAL_SLATE -> listOf(Color(0xFF101318), Color(0xFF3D5A80))
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(Win11CardDark)
                                    .border(
                                        width = if (isSelected) 1.5.dp else 0.5.dp,
                                        color = if (isSelected) Win11Accent else Win11Border,
                                        shape = RoundedCornerShape(8.dp)
                                    )
                                    .clickable { onSelectWallpaper(style) }
                                    .padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier
                                            .size(width = 44.dp, height = 28.dp)
                                            .clip(RoundedCornerShape(4.dp))
                                            .background(Brush.linearGradient(previewColors))
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Text(style.title, color = Color.White, fontSize = 12.sp)
                                }
                                if (isSelected) {
                                    Icon(Icons.Default.CheckCircle, contentDescription = null, tint = Win11Accent, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }

                    SettingsSection.APPS -> {
                        Win11InfoCard(
                            title = "Varsayılan ana ekran uygulaması",
                            subtitle = "WinDroid11 Personal'ı varsayılan launcher yap",
                            icon = Icons.Default.Home,
                            onClick = onOpenDefaultLauncherSettings
                        )
                        Win11InfoCard(
                            title = "Yüklü uygulamalar",
                            subtitle = "Başlat menüsünde $appsCount uygulama algılandı",
                            icon = Icons.Default.Apps,
                            onClick = onOpenSystemSettings
                        )
                    }

                    SettingsSection.PRIVACY -> {
                        Win11InfoCard(
                            title = "Uygulama izinleri",
                            subtitle = "Wi-Fi, Bluetooth ve depolama izinlerini iste",
                            icon = Icons.Default.Security,
                            onClick = onRequestPermissions
                        )
                        Win11InfoCard(
                            title = "Sistem gizlilik ayarları",
                            subtitle = "Android izin yöneticisini aç",
                            icon = Icons.Default.Settings,
                            onClick = onOpenSystemSettings
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun Win11ToggleCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    checked: Boolean,
    onToggle: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(Win11CardDark)
            .border(0.5.dp, Win11Border, RoundedCornerShape(8.dp))
            .clickable(onClick = onToggle)
            .padding(horizontal = 12.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f)
        ) {
            Icon(icon, contentDescription = title, tint = Color.White, modifier = Modifier.size(20.dp))
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text(title, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                Text(subtitle, color = Color(0xFFA8A8A8), fontSize = 11.sp)
            }
        }
        Win11ToggleSwitch(checked = checked, onToggle = onToggle)
    }
}

@Composable
private fun Win11InfoCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(Win11CardDark)
            .border(0.5.dp, Win11Border, RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f)
        ) {
            Icon(icon, contentDescription = title, tint = Color.White, modifier = Modifier.size(20.dp))
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text(title, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                Text(subtitle, color = Color(0xFFA8A8A8), fontSize = 11.sp)
            }
        }
        Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = Color(0xFFA8A8A8),
            modifier = Modifier.size(18.dp)
        )
    }
}

@Composable
private fun Win11SliderCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(Win11CardDark)
            .border(0.5.dp, Win11Border, RoundedCornerShape(8.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, contentDescription = title, tint = Color.White, modifier = Modifier.size(20.dp))
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text(title, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                Text(subtitle, color = Color(0xFFA8A8A8), fontSize = 11.sp)
            }
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = valueRange,
            colors = SliderDefaults.colors(
                thumbColor = Win11Accent,
                activeTrackColor = Win11Accent,
                inactiveTrackColor = Color(0x44FFFFFF)
            )
        )
    }
}
