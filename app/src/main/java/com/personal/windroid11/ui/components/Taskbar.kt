package com.personal.windroid11.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.personal.windroid11.model.ActiveScreen
import com.personal.windroid11.model.SystemStatus
import com.personal.windroid11.ui.theme.Win11Accent
import com.personal.windroid11.ui.theme.Win11SubtleBorder
import com.personal.windroid11.ui.theme.Win11TaskbarDark

@Composable
fun Taskbar(
    status: SystemStatus,
    isStartMenuOpen: Boolean,
    isQuickSettingsOpen: Boolean,
    activeScreen: ActiveScreen,
    onToggleStartMenu: () -> Unit,
    onOpenSearch: () -> Unit,
    onToggleQuickSettings: () -> Unit,
    onShowDesktop: () -> Unit,
    onNavigate: (ActiveScreen) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(Win11SubtleBorder)
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
                .background(Win11TaskbarDark)
                .padding(start = 8.dp, end = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                TaskbarItem(
                    selected = isStartMenuOpen,
                    isOpenWindow = isStartMenuOpen,
                    onClick = onToggleStartMenu
                ) {
                    Windows11Logo(size = 21.dp)
                }

                TaskbarItem(
                    selected = false,
                    isOpenWindow = false,
                    onClick = onOpenSearch
                ) {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = "Ara",
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }

                TaskbarItem(
                    selected = activeScreen == ActiveScreen.FILE_MANAGER,
                    isOpenWindow = activeScreen == ActiveScreen.FILE_MANAGER,
                    onClick = {
                        onNavigate(
                            if (activeScreen == ActiveScreen.FILE_MANAGER) ActiveScreen.DESKTOP
                            else ActiveScreen.FILE_MANAGER
                        )
                    }
                ) {
                    Icon(
                        imageVector = Icons.Default.Folder,
                        contentDescription = "Dosya Gezgini",
                        tint = Color(0xFFFFC83D),
                        modifier = Modifier.size(22.dp)
                    )
                }

                TaskbarItem(
                    selected = activeScreen == ActiveScreen.SYSTEM_CONTROL,
                    isOpenWindow = activeScreen == ActiveScreen.SYSTEM_CONTROL,
                    onClick = {
                        onNavigate(
                            if (activeScreen == ActiveScreen.SYSTEM_CONTROL) ActiveScreen.DESKTOP
                            else ActiveScreen.SYSTEM_CONTROL
                        )
                    }
                ) {
                    Icon(
                        imageVector = Icons.Default.Settings,
                        contentDescription = "Ayarlar",
                        tint = Color(0xFFB4C5D6),
                        modifier = Modifier.size(21.dp)
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.KeyboardArrowUp,
                    contentDescription = "Gizli Simgeler",
                    tint = Color(0xFFC8C8C8),
                    modifier = Modifier
                        .size(22.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .clickable { onToggleQuickSettings() }
                        .padding(3.dp)
                )

                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(if (isQuickSettingsOpen) Color(0x2EFFFFFF) else Color.Transparent)
                        .clickable { onToggleQuickSettings() }
                        .padding(horizontal = 8.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = if (status.isWifiEnabled) Icons.Default.Wifi else Icons.Default.WifiOff,
                        contentDescription = "Wi-Fi",
                        tint = if (status.isWifiEnabled) Color.White else Color.Gray,
                        modifier = Modifier.size(15.dp)
                    )
                    if (status.isBluetoothEnabled) {
                        Icon(
                            imageVector = Icons.Default.Bluetooth,
                            contentDescription = "Bluetooth",
                            tint = Win11Accent,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                        contentDescription = "Ses",
                        tint = Color.White,
                        modifier = Modifier.size(15.dp)
                    )
                    Icon(
                        imageVector = if (status.isCharging) Icons.Default.BatteryChargingFull else Icons.Default.BatteryFull,
                        contentDescription = "Pil",
                        tint = if (status.batteryLevel <= 20) Color(0xFFFF6B6B) else Color.White,
                        modifier = Modifier.size(15.dp)
                    )
                }

                Column(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .clickable { onToggleQuickSettings() }
                        .padding(horizontal = 6.dp, vertical = 4.dp),
                    horizontalAlignment = Alignment.End
                ) {
                    Text(
                        text = status.timeText,
                        color = Color.White,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        text = status.dateText,
                        color = Color(0xFFD0D0D0),
                        fontSize = 10.sp
                    )
                }

                Box(
                    modifier = Modifier
                        .width(6.dp)
                        .fillMaxHeight()
                        .padding(vertical = 8.dp)
                        .border(width = 0.5.dp, color = Color(0x33FFFFFF))
                        .clickable { onShowDesktop() }
                )
            }
        }
    }
}

@Composable
private fun TaskbarItem(
    selected: Boolean,
    isOpenWindow: Boolean,
    onClick: () -> Unit,
    content: @Composable () -> Unit
) {
    Box(
        modifier = Modifier
            .size(width = 42.dp, height = 42.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(if (selected) Color(0x28FFFFFF) else Color.Transparent)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        content()
        if (isOpenWindow) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 2.dp)
                    .width(if (selected) 16.dp else 6.dp)
                    .height(3.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(Win11Accent)
            )
        }
    }
}
