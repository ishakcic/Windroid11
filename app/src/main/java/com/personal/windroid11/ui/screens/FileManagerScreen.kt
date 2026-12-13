package com.personal.windroid11.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.personal.windroid11.model.FileItem
import com.personal.windroid11.ui.components.Win11WindowTitleBar
import com.personal.windroid11.ui.theme.Win11Accent
import com.personal.windroid11.ui.theme.Win11Border
import com.personal.windroid11.ui.theme.Win11CardDark
import com.personal.windroid11.ui.theme.Win11MicaDark
import com.personal.windroid11.util.FileManagerHelper
import java.io.File

@Composable
fun FileManagerScreen(
    onBackToDesktop: () -> Unit,
    onRequestStoragePermissions: () -> Unit
) {
    val context = LocalContext.current
    val rootDir = remember { FileManagerHelper.getRootDirectory() }
    var currentDir by remember { mutableStateOf(rootDir) }
    var files by remember { mutableStateOf<List<FileItem>>(emptyList()) }
    var clipboardFile by remember { mutableStateOf<File?>(null) }
    var statusMessage by remember { mutableStateOf<String?>(null) }
    var showNewFolderDialog by remember { mutableStateOf(false) }
    var newFolderName by remember { mutableStateOf("") }
    var isMaximized by remember { mutableStateOf(false) }

    fun refresh() {
        files = FileManagerHelper.listFiles(currentDir)
    }

    LaunchedEffect(currentDir) {
        refresh()
    }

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
            title = "Dosya Gezgini",
            icon = Icons.Default.Folder,
            iconTint = Color(0xFFFFC83D),
            isMaximized = isMaximized,
            onMinimize = onBackToDesktop,
            onToggleMaximize = { isMaximized = !isMaximized },
            onClose = onBackToDesktop
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFF252528))
                .padding(horizontal = 6.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = {
                    val parent = currentDir.parentFile
                    if (currentDir.absolutePath != rootDir.absolutePath && parent != null) {
                        currentDir = parent
                    } else {
                        onBackToDesktop()
                    }
                }) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Yukarı", tint = Color.White)
                }
                IconButton(onClick = { currentDir = rootDir }) {
                    Icon(Icons.Default.Home, contentDescription = "Bu Bilgisayar", tint = Win11Accent)
                }
                IconButton(onClick = { refresh() }) {
                    Icon(Icons.Default.Refresh, contentDescription = "Yenile", tint = Color.LightGray)
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                if (clipboardFile != null) {
                    IconButton(onClick = {
                        val src = clipboardFile ?: return@IconButton
                        val ok = FileManagerHelper.copyFileOrFolder(src, currentDir)
                        statusMessage = if (ok) "'${src.name}' yapıştırıldı." else "Kopyalama başarısız."
                        clipboardFile = null
                        refresh()
                    }) {
                        Icon(Icons.Default.ContentPaste, contentDescription = "Yapıştır", tint = Color(0xFF80ED99))
                    }
                }
                IconButton(onClick = { showNewFolderDialog = true }) {
                    Icon(Icons.Default.CreateNewFolder, contentDescription = "Yeni Klasör", tint = Color(0xFFFFC83D))
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 10.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            QuickAccessChip("Dahili", Icons.Default.Home) { currentDir = rootDir }
            QuickAccessChip("İndirilenler", Icons.Default.Download) {
                currentDir = FileManagerHelper.getQuickAccessDir("downloads")
            }
            QuickAccessChip("Belgeler", Icons.Default.Description) {
                currentDir = FileManagerHelper.getQuickAccessDir("documents")
            }
            QuickAccessChip("Resimler", Icons.Default.Image) {
                currentDir = FileManagerHelper.getQuickAccessDir("pictures")
            }
            QuickAccessChip("Müzik", Icons.Default.MusicNote) {
                currentDir = FileManagerHelper.getQuickAccessDir("music")
            }
        }

        Text(
            text = "Bu Bilgisayar > ${currentDir.absolutePath}",
            color = Color(0xFFD0D0D0),
            fontSize = 11.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 4.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(Color(0xFF1A1A1C))
                .border(0.5.dp, Win11Border, RoundedCornerShape(6.dp))
                .padding(horizontal = 10.dp, vertical = 6.dp)
        )

        if (!statusMessage.isNullOrBlank()) {
            Text(
                text = statusMessage!!,
                color = Win11Accent,
                fontSize = 12.sp,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 2.dp)
            )
        }

        HorizontalDivider(color = Win11Border, modifier = Modifier.padding(top = 4.dp))

        if (files.isEmpty()) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("Bu klasör boş veya depolama izni gerekiyor.", color = Color.LightGray, fontSize = 13.sp)
                Spacer(modifier = Modifier.height(8.dp))
                TextButton(onClick = {
                    onRequestStoragePermissions()
                    refresh()
                }) {
                    Text("Depolama İzinlerini Kontrol Et")
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                items(files, key = { it.file.absolutePath }) { item ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(Win11CardDark)
                            .clickable {
                                if (item.isDirectory) {
                                    currentDir = item.file
                                } else {
                                    val opened = FileManagerHelper.openFile(context, item.file)
                                    if (!opened) {
                                        statusMessage = "Bu dosya türünü açacak uygulama bulunamadı."
                                    }
                                }
                            }
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = if (item.isDirectory) Icons.Default.Folder else Icons.Default.Description,
                                contentDescription = null,
                                tint = if (item.isDirectory) Color(0xFFFFC83D) else Win11Accent
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = item.name,
                                    color = Color.White,
                                    fontSize = 13.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = if (item.isDirectory) "Dosya klasörü" else FileManagerHelper.formatSize(item.sizeBytes),
                                    color = Color(0xFFA0A0A0),
                                    fontSize = 11.sp
                                )
                            }
                        }

                        Row {
                            IconButton(onClick = {
                                clipboardFile = item.file
                                statusMessage = "'${item.name}' kopyalamak için panoya alındı."
                            }) {
                                Icon(
                                    imageVector = Icons.Default.ContentCopy,
                                    contentDescription = "Kopyala",
                                    tint = Color.LightGray,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            IconButton(onClick = {
                                val deleted = FileManagerHelper.deleteFileOrFolder(item.file)
                                statusMessage = if (deleted) "'${item.name}' silindi." else "Silme işlemi başarısız."
                                refresh()
                            }) {
                                Icon(
                                    imageVector = Icons.Default.Delete,
                                    contentDescription = "Sil",
                                    tint = Color(0xFFFF6B6B),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showNewFolderDialog) {
        AlertDialog(
            onDismissRequest = { showNewFolderDialog = false },
            title = { Text("Yeni Klasör Oluştur") },
            text = {
                OutlinedTextField(
                    value = newFolderName,
                    onValueChange = { newFolderName = it },
                    placeholder = { Text("Klasör adı") },
                    singleLine = true
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    val created = FileManagerHelper.createFolder(currentDir, newFolderName)
                    statusMessage = if (created) "Klasör oluşturuldu." else "Klasör oluşturulamadı."
                    newFolderName = ""
                    showNewFolderDialog = false
                    refresh()
                }) {
                    Text("Oluştur")
                }
            },
            dismissButton = {
                TextButton(onClick = { showNewFolderDialog = false }) {
                    Text("İptal")
                }
            }
        )
    }
}

@Composable
private fun QuickAccessChip(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(Win11CardDark)
            .border(0.5.dp, Win11Border, RoundedCornerShape(6.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = label, tint = Win11Accent, modifier = Modifier.size(14.dp))
        Spacer(modifier = Modifier.width(6.dp))
        Text(label, color = Color.White, fontSize = 11.sp)
    }
}
