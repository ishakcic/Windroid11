package com.personal.windroid11.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Android
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Wallpaper
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.personal.windroid11.model.ActiveScreen
import com.personal.windroid11.model.AppInfo
import com.personal.windroid11.ui.theme.Win11Accent
import com.personal.windroid11.ui.theme.Win11Border
import com.personal.windroid11.ui.theme.Win11CardDark
import com.personal.windroid11.ui.theme.Win11MicaDark

/**
 * Birebir Windows 11 Başlat Menüsü (Sol hizalı).
 * Sabitlenenler + Önerilen + Alfabetik A-Z Tümü Listesi + Açılır Güç Menüsü.
 */
@Composable
fun StartMenu(
    apps: List<AppInfo>,
    onLaunchApp: (AppInfo) -> Unit,
    onNavigate: (ActiveScreen) -> Unit,
    onCycleWallpaper: () -> Unit,
    onPowerAction: (Boolean) -> String,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    var searchQuery by remember { mutableStateOf("") }
    var showAllApps by remember { mutableStateOf(false) }
    var showPowerFlyout by remember { mutableStateOf(false) }
    var powerFeedback by remember { mutableStateOf<String?>(null) }

    val filteredApps = remember(apps, searchQuery) {
        if (searchQuery.isBlank()) apps
        else apps.filter { it.label.contains(searchQuery, ignoreCase = true) }
    }

    val groupedApps = remember(filteredApps) {
        filteredApps.groupBy {
            val ch = it.label.firstOrNull()?.uppercaseChar() ?: '#'
            if (ch.isLetter()) ch else '#'
        }.toSortedMap()
    }

    val isListMode = showAllApps || searchQuery.isNotBlank()

    Column(
        modifier = modifier
            .width(360.dp)
            .height(545.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(Win11MicaDark)
            .border(1.dp, Win11Border, RoundedCornerShape(12.dp))
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 18.dp, vertical = 16.dp)
        ) {
            // Windows 11 Arama Kutusu
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = {
                    Text("Uygulamalar, ayarlar ve belgeler için yazın", fontSize = 12.sp)
                },
                leadingIcon = {
                    Icon(Icons.Default.Search, contentDescription = null, tint = Win11Accent, modifier = Modifier.size(18.dp))
                },
                singleLine = true,
                shape = RoundedCornerShape(22.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = Color(0xFF19191B),
                    unfocusedContainerColor = Color(0xFF19191B),
                    focusedBorderColor = Win11Accent,
                    unfocusedBorderColor = Win11Border,
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White
                ),
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(14.dp))

            // Sabitlenenler / Tümü > Başlık Satırı
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = when {
                        searchQuery.isNotBlank() -> "En iyi eşleşme (${filteredApps.size})"
                        showAllApps -> "Tümü"
                        else -> "Sabitlenenler"
                    },
                    color = Color.White,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold
                )

                if (searchQuery.isBlank()) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(5.dp))
                            .background(Win11CardDark)
                            .border(0.5.dp, Win11Border, RoundedCornerShape(5.dp))
                            .clickable { showAllApps = !showAllApps }
                            .padding(horizontal = 8.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (showAllApps) {
                            Icon(
                                imageVector = Icons.Default.ChevronLeft,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(14.dp)
                            )
                            Text("Geri", color = Color.White, fontSize = 11.sp)
                        } else {
                            Text("Tümü", color = Color.White, fontSize = 11.sp)
                            Icon(
                                imageVector = Icons.Default.ChevronRight,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            if (isListMode) {
                // Alfabetik A-Z Tüm Uygulamalar Listesi
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    groupedApps.forEach { (letter, group) ->
                        item(key = "header_$letter") {
                            Text(
                                text = letter.toString(),
                                color = Win11Accent,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                        items(group, key = { it.packageName }) { app ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(6.dp))
                                    .clickable {
                                        onDismiss()
                                        onLaunchApp(app)
                                    }
                                    .padding(horizontal = 8.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (app.icon != null) {
                                    Image(
                                        bitmap = app.icon,
                                        contentDescription = app.label,
                                        modifier = Modifier.size(26.dp)
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Default.Android,
                                        contentDescription = app.label,
                                        tint = Win11Accent,
                                        modifier = Modifier.size(26.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(
                                    text = app.label,
                                    color = Color.White,
                                    fontSize = 13.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            } else {
                // Sabitlenenler 4x3 Izgara
                LazyVerticalGrid(
                    columns = GridCells.Fixed(4),
                    contentPadding = PaddingValues(vertical = 2.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    item {
                        PinnedSystemTile("Dosya Gezgini", Icons.Default.Folder, Color(0xFFFFC83D)) {
                            onDismiss()
                            onNavigate(ActiveScreen.FILE_MANAGER)
                        }
                    }
                    item {
                        PinnedSystemTile("Ayarlar", Icons.Default.Settings, Win11Accent) {
                            onDismiss()
                            onNavigate(ActiveScreen.SYSTEM_CONTROL)
                        }
                    }
                    item {
                        PinnedSystemTile("Duvar Kağıdı", Icons.Default.Wallpaper, Color(0xFFA8DADC)) {
                            onCycleWallpaper()
                        }
                    }
                    items(apps.take(9), key = { it.packageName }) { app ->
                        Column(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .clickable {
                                    onDismiss()
                                    onLaunchApp(app)
                                }
                                .padding(4.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            if (app.icon != null) {
                                Image(
                                    bitmap = app.icon,
                                    contentDescription = app.label,
                                    modifier = Modifier.size(32.dp)
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Default.Android,
                                    contentDescription = app.label,
                                    tint = Win11Accent,
                                    modifier = Modifier.size(32.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = app.label,
                                color = Color.White,
                                fontSize = 10.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Önerilen Bölümü
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Önerilen",
                        color = Color.White,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "Diğer >",
                        color = Color(0xFFB8B8B8),
                        fontSize = 11.sp,
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .clickable { showAllApps = true }
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))

                apps.take(2).forEach { app ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(6.dp))
                            .clickable {
                                onDismiss()
                                onLaunchApp(app)
                            }
                            .padding(horizontal = 6.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (app.icon != null) {
                            Image(
                                bitmap = app.icon,
                                contentDescription = app.label,
                                modifier = Modifier.size(24.dp)
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Default.Android,
                                contentDescription = app.label,
                                tint = Win11Accent,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = app.label,
                                color = Color.White,
                                fontSize = 12.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "Son kullanılanlar",
                                color = Color(0xFFA0A0A0),
                                fontSize = 10.sp
                            )
                        }
                    }
                }
            }

            if (!powerFeedback.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(powerFeedback!!, color = Win11Accent, fontSize = 11.sp)
            }
        }

        HorizontalDivider(color = Win11Border)

        // Alt Profil ve Açılır Güç Menüsü
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFF171719))
                .padding(horizontal = 18.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(Win11Accent.copy(alpha = 0.25f)),
                    contentAlignment = Alignment.Center
                ) {
                    Text("W", color = Win11Accent, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }
                Spacer(modifier = Modifier.width(10.dp))
                Text("WinDroid11", color = Color.White, fontSize = 12.sp)
            }

            Box {
                IconButton(onClick = { showPowerFlyout = true }) {
                    Icon(
                        imageVector = Icons.Default.PowerSettingsNew,
                        contentDescription = "Güç Seçenekleri",
                        tint = Color.White,
                        modifier = Modifier.size(19.dp)
                    )
                }

                DropdownMenu(
                    expanded = showPowerFlyout,
                    onDismissRequest = { showPowerFlyout = false }
                ) {
                    DropdownMenuItem(
                        text = { Text("Masaüstüne Dön / Kilitle") },
                        leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null) },
                        onClick = {
                            showPowerFlyout = false
                            onDismiss()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Bilgisayarı Kapat") },
                        leadingIcon = { Icon(Icons.Default.PowerSettingsNew, contentDescription = null) },
                        onClick = {
                            showPowerFlyout = false
                            powerFeedback = onPowerAction(false)
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Yeniden Başlat") },
                        leadingIcon = { Icon(Icons.Default.RestartAlt, contentDescription = null) },
                        onClick = {
                            showPowerFlyout = false
                            powerFeedback = onPowerAction(true)
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun PinnedSystemTile(
    label: String,
    icon: ImageVector,
    tint: Color,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .clickable(onClick = onClick)
            .padding(4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(32.dp))
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = label,
            color = Color.White,
            fontSize = 10.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
    }
}
