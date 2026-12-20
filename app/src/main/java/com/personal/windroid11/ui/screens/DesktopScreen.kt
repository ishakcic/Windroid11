package com.personal.windroid11.ui.screens

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Android
import androidx.compose.material.icons.filled.Computer
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Wallpaper
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.personal.windroid11.model.ActiveScreen
import com.personal.windroid11.model.AppInfo
import com.personal.windroid11.ui.theme.Win11Accent
import com.personal.windroid11.ui.theme.Win11Border

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun DesktopScreen(
    apps: List<AppInfo>,
    onLaunchApp: (AppInfo) -> Unit,
    onNavigate: (ActiveScreen) -> Unit,
    onCycleWallpaper: () -> Unit,
    onRefreshApps: () -> Unit,
    onOpenLauncherSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showContextMenu by remember { mutableStateOf(false) }

    val labelStyle = remember {
        TextStyle(
            color = Color.White,
            fontSize = 11.sp,
            shadow = Shadow(
                color = Color.Black.copy(alpha = 0.85f),
                blurRadius = 6f
            )
        )
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
            .combinedClickable(
                onClick = {},
                onLongClick = { showContextMenu = true }
            )
    ) {
        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 84.dp),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            item {
                DesktopShortcutItem(
                    label = "Bu Bilgisayar",
                    icon = Icons.Default.Computer,
                    tint = Color(0xFF60CDFF),
                    labelStyle = labelStyle,
                    onClick = { onNavigate(ActiveScreen.FILE_MANAGER) }
                )
            }
            item {
                DesktopShortcutItem(
                    label = "Belgelerim",
                    icon = Icons.Default.Folder,
                    tint = Color(0xFFFFC83D),
                    labelStyle = labelStyle,
                    onClick = { onNavigate(ActiveScreen.FILE_MANAGER) }
                )
            }
            item {
                DesktopShortcutItem(
                    label = "Geri Dönüşüm",
                    icon = Icons.Default.DeleteOutline,
                    tint = Color(0xFFD0D7DE),
                    labelStyle = labelStyle,
                    onClick = { onNavigate(ActiveScreen.FILE_MANAGER) }
                )
            }
            item {
                DesktopShortcutItem(
                    label = "Ayarlar",
                    icon = Icons.Default.Settings,
                    tint = Color(0xFF9EC5FE),
                    labelStyle = labelStyle,
                    onClick = { onNavigate(ActiveScreen.SYSTEM_CONTROL) }
                )
            }

            items(apps.take(16), key = { it.packageName }) { app ->
                Column(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { onLaunchApp(app) }
                        .padding(6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    if (app.icon != null) {
                        Image(
                            bitmap = app.icon,
                            contentDescription = app.label,
                            modifier = Modifier.size(44.dp)
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Default.Android,
                            contentDescription = app.label,
                            tint = Win11Accent,
                            modifier = Modifier.size(44.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = app.label,
                        style = labelStyle,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }

        Box(
            modifier = Modifier
                .align(Alignment.Center)
                .width(1.dp)
                .height(1.dp)
        ) {
            DropdownMenu(
                expanded = showContextMenu,
                onDismissRequest = { showContextMenu = false }
            ) {
                DropdownMenuItem(
                    text = { Text("Yenile") },
                    leadingIcon = { Icon(Icons.Default.Refresh, contentDescription = null) },
                    onClick = {
                        showContextMenu = false
                        onRefreshApps()
                    }
                )
                DropdownMenuItem(
                    text = { Text("Duvar Kağıdını Değiştir") },
                    leadingIcon = { Icon(Icons.Default.Wallpaper, contentDescription = null) },
                    onClick = {
                        showContextMenu = false
                        onCycleWallpaper()
                    }
                )
                HorizontalDivider()
                DropdownMenuItem(
                    text = { Text("Dosya Gezgini") },
                    leadingIcon = { Icon(Icons.Default.Folder, contentDescription = null) },
                    onClick = {
                        showContextMenu = false
                        onNavigate(ActiveScreen.FILE_MANAGER)
                    }
                )
                DropdownMenuItem(
                    text = { Text("Kişiselleştirme / Ayarlar") },
                    leadingIcon = { Icon(Icons.Default.Settings, contentDescription = null) },
                    onClick = {
                        showContextMenu = false
                        onNavigate(ActiveScreen.SYSTEM_CONTROL)
                    }
                )
                DropdownMenuItem(
                    text = { Text("Varsayılan Launcher Yap") },
                    leadingIcon = { Icon(Icons.Default.Home, contentDescription = null) },
                    onClick = {
                        showContextMenu = false
                        onOpenLauncherSettings()
                    }
                )
            }
        }
    }
}

@Composable
private fun DesktopShortcutItem(
    label: String,
    icon: ImageVector,
    tint: Color,
    labelStyle: TextStyle,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(46.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(Color(0x38000000))
                .border(0.5.dp, Win11Border, RoundedCornerShape(10.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(28.dp))
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = label,
            style = labelStyle,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
    }
}
