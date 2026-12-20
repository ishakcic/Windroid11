package com.personal.windroid11.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.BatteryFull
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.Brightness6
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Wallpaper
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material.icons.filled.WifiTethering
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.personal.windroid11.model.SystemStatus
import com.personal.windroid11.ui.theme.Win11Accent
import com.personal.windroid11.ui.theme.Win11Border
import com.personal.windroid11.ui.theme.Win11MicaDark
import com.personal.windroid11.ui.theme.Win11TileDark

@Composable
fun QuickSettingsPanel(
    status: SystemStatus,
    brightness: Float,
    feedbackMessage: String?,
    onToggleWifi: () -> Unit,
    onToggleBluetooth: () -> Unit,
    onToggleHotspot: () -> Unit,
    onCycleWallpaper: () -> Unit,
    onBrightnessChange: (Float) -> Unit,
    onVolumeChange: (Float) -> Unit,
    onOpenSystemControl: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .width(332.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(Win11MicaDark)
            .border(1.dp, Win11Border, RoundedCornerShape(12.dp))
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ActionCenterTile(
                    title = "Wi-Fi",
                    active = status.isWifiEnabled,
                    icon = Icons.Default.Wifi,
                    onClick = onToggleWifi,
                    modifier = Modifier.weight(1f)
                )
                ActionCenterTile(
                    title = "Bluetooth",
                    active = status.isBluetoothEnabled,
                    icon = Icons.Default.Bluetooth,
                    onClick = onToggleBluetooth,
                    modifier = Modifier.weight(1f)
                )
                ActionCenterTile(
                    title = "Hotspot",
                    active = status.isHotspotEnabled,
                    icon = Icons.Default.WifiTethering,
                    onClick = onToggleHotspot,
                    modifier = Modifier.weight(1f)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ActionCenterTile(
                    title = "Tema Değiştir",
                    active = false,
                    icon = Icons.Default.Wallpaper,
                    onClick = onCycleWallpaper,
                    modifier = Modifier.weight(1f)
                )
                ActionCenterTile(
                    title = "Ayarlar",
                    active = false,
                    icon = Icons.Default.Settings,
                    onClick = onOpenSystemControl,
                    modifier = Modifier.weight(1f)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.Brightness6,
                    contentDescription = "Parlaklık",
                    tint = Color.White,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Slider(
                    value = brightness,
                    onValueChange = onBrightnessChange,
                    valueRange = 0.1f..1f,
                    colors = SliderDefaults.colors(
                        thumbColor = Win11Accent,
                        activeTrackColor = Win11Accent,
                        inactiveTrackColor = Color(0x44FFFFFF)
                    ),
                    modifier = Modifier.weight(1f)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                    contentDescription = "Ses",
                    tint = Color.White,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Slider(
                    value = status.volumeRatio,
                    onValueChange = onVolumeChange,
                    valueRange = 0f..1f,
                    colors = SliderDefaults.colors(
                        thumbColor = Win11Accent,
                        activeTrackColor = Win11Accent,
                        inactiveTrackColor = Color(0x44FFFFFF)
                    ),
                    modifier = Modifier.weight(1f)
                )
            }

            if (!feedbackMessage.isNullOrBlank()) {
                Text(
                    text = feedbackMessage,
                    color = Win11Accent,
                    fontSize = 11.sp
                )
            }
        }

        HorizontalDivider(color = Win11Border)

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFF18181A))
                .padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = if (status.isCharging) Icons.Default.BatteryChargingFull else Icons.Default.BatteryFull,
                    contentDescription = "Pil",
                    tint = if (status.batteryLevel <= 20) Color(0xFFFF6B6B) else Color.White,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "%${status.batteryLevel}" + if (status.isCharging) " (Şarj oluyor)" else "",
                    color = Color.White,
                    fontSize = 12.sp
                )
            }

            Icon(
                imageVector = Icons.Default.Settings,
                contentDescription = "Sistem Ayarları",
                tint = Color.White,
                modifier = Modifier
                    .size(18.dp)
                    .clickable(onClick = onOpenSystemControl)
            )
        }
    }
}

@Composable
private fun ActionCenterTile(
    title: String,
    active: Boolean,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .height(68.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(if (active) Win11Accent else Win11TileDark)
            .border(1.dp, Win11Border, RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(8.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            imageVector = icon,
            contentDescription = title,
            tint = if (active) Color.Black else Color.White,
            modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.height(5.dp))
        Text(
            text = title,
            color = if (active) Color.Black else Color.White,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1
        )
    }
}
