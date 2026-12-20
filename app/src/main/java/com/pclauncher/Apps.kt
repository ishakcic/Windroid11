package com.pclauncher

import android.app.ActivityManager
import android.app.AppOpsManager
import android.app.usage.UsageStats
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.BatteryManager
import android.os.Build
import android.os.Environment
import android.os.Process
import android.os.StatFs
import android.provider.Settings
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.lazy.grid.*
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.runtime.*
import android.media.AudioManager
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import kotlinx.coroutines.launch
import androidx.compose.ui.*
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.*
import kotlinx.coroutines.delay
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import kotlin.math.roundToInt

val COLORS = listOf(
    0xFFFFB900, 0xFFFF8C00, 0xFFF7630C, 0xFFCA5010, 0xFFDA3B01, 0xFFEF6950, 0xFFD13438, 0xFFFF4343,
    0xFFE74856, 0xFFE81123, 0xFFEA005E, 0xFFC30052, 0xFFE3008C, 0xFFBF0077, 0xFFC239B3, 0xFF9A0089,
    0xFF0078D7, 0xFF0063B1, 0xFF8E8CD8, 0xFF6B69D6, 0xFF8764B8, 0xFF744DA9, 0xFFB146C2, 0xFF881798
).map { Color(it) }

fun sz(b: Long): String = when {
    b >= (1L shl 30) -> "%.1f GB".format(b / 1073741824.0)
    b >= (1L shl 20) -> "%.1f MB".format(b / 1048576.0)
    b >= 1024 -> "${b / 1024} KB"
    else -> "$b B"
}

@Composable
fun Btn(v: ImageVector, on: Boolean = true, onClick: () -> Unit) {
    Box(Modifier.size(30.dp).clickable(enabled = on) { onClick() }, contentAlignment = Alignment.Center) { Ico(v, 16, if (on) Color.White else Color(0x55FFFFFF)) }
}

@Composable
fun TxtBtn(t: String, on: Boolean = true, onClick: () -> Unit) {
    Box(Modifier.clickable(enabled = on) { onClick() }.padding(horizontal = 10.dp, vertical = 8.dp)) { T(t, 12, if (on) Color.White else Color(0x55FFFFFF)) }
}

@Composable
fun Chip(t: String, on: Boolean, onClick: () -> Unit) {
    Box(Modifier.background(if (on) Th.accent else Color(0xFF383838)).clickable { onClick() }.padding(horizontal = 14.dp, vertical = 8.dp)) { T(t, 13) }
}

@Composable
fun Bar(frac: Float, w: Dp = 220.dp, c: Color = Th.accent) {
    Box(Modifier.width(w).height(14.dp).background(Color(0xFF3A3A3A))) { Box(Modifier.fillMaxWidth(frac.coerceIn(0f, 1f)).fillMaxHeight().background(c)) }
}

fun fileVec(f: File): Pair<ImageVector, Color> = if (f.isDirectory) Ic.folder to Color(0xFFFFD25A) else when (f.extension.lowercase()) {
    "jpg", "jpeg", "png", "webp", "gif" -> Ic.image to Color(0xFF6CC24A)
    "mp4", "mkv", "avi", "3gp" -> Ic.movie to Color(0xFFB146C2)
    "mp3", "wav", "flac", "m4a", "ogg" -> Ic.music to Color(0xFFE8764A)
    "pdf" -> Ic.pdf to Color(0xFFE74856)
    "apk" -> Ic.android to Color(0xFF6CC24A)
    "zip", "rar", "7z" -> Ic.zip to Color(0xFFFFB900)
    else -> Ic.doc to Color(0xFFB0C4DE)
}

class Q(val v: ImageVector, val n: String, val c: Color, val f: File?)

/* ---------------- Dosya Gezgini ---------------- */
@Composable
fun Explorer(start: File?, narrow: Boolean, onOpen: (File) -> Unit) {
    val ctx = LocalContext.current
    val root = Environment.getExternalStorageDirectory()
    var path by remember { mutableStateOf(start) }
    val back = remember { mutableStateListOf<File?>() }
    val fwd = remember { mutableStateListOf<File?>() }
    var sel by remember { mutableStateOf<File?>(null) }
    var tick by remember { mutableStateOf(0) }
    var del by remember { mutableStateOf(false) }
    var find by remember { mutableStateOf("") }
    var ren by remember { mutableStateOf(false) }
    var renTxt by remember { mutableStateOf("") }
    var side by remember { mutableStateOf(!narrow) }
    val ok = remember(tick) { Build.VERSION.SDK_INT < 30 || Environment.isExternalStorageManager() }
    if (!ok) {
        Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
            T("Dosya Gezgini için tüm dosyalara erişim izni gerekli.", 14, lines = 3)
            Spacer(Modifier.height(12.dp))
            Box(Modifier.background(Th.accent).clickable {
                try { ctx.startActivity(Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION, Uri.parse("package:" + ctx.packageName)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) } catch (_: Exception) {}
            }.padding(horizontal = 18.dp, vertical = 10.dp)) { T("Erişime izin ver", 13) }
            Spacer(Modifier.height(8.dp))
            TxtBtn("İzin verdim, yenile") { tick++ }
        }
        return
    }
    fun go(p: File?) { if (p != path) { back.add(path); fwd.clear(); path = p; sel = null; find = ""; del = false } }
    val quick = listOf(
        Q(Ic.download, "İndirilenler", Color(0xFF1FB58F), File(root, "Download")), Q(Ic.doc, "Belgeler", Color(0xFF8DA2BD), File(root, "Documents")),
        Q(Ic.image, "Resimler", Color(0xFF2D8BE0), File(root, "Pictures")), Q(Ic.music, "Müzik", Color(0xFFE9774B), File(root, "Music")),
        Q(Ic.movie, "Videolar", Color(0xFF8A5CE0), File(root, "Movies"))
    )
    val files = remember(path, tick, find) {
        path?.listFiles()?.filter { find.isEmpty() || it.name.contains(find, true) }
            ?.sortedWith(compareBy({ !it.isDirectory }, { it.name.lowercase() })) ?: emptyList()
    }
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().background(PANEL).padding(6.dp), horizontalArrangement = Arrangement.spacedBy(2.dp), verticalAlignment = Alignment.CenterVertically) {
            if (narrow) Btn(Ic.menu) { side = !side }
            Btn(Ic.back, back.isNotEmpty()) { fwd.add(path); path = back.removeAt(back.lastIndex); sel = null }
            Btn(Ic.fwd, fwd.isNotEmpty()) { back.add(path); path = fwd.removeAt(fwd.lastIndex); sel = null }
            Btn(Ic.up, path != null) { val p = path; go(if (p == null || p == root || p.parentFile == null) null else p.parentFile) }
            Btn(Ic.refresh) { tick++ }
            val rel = path?.path?.removePrefix(root.path)?.replace("/", " › ") ?: ""
            Box(Modifier.weight(1f).height(30.dp).background(BG).border(1.dp, LINE).padding(horizontal = 8.dp), contentAlignment = Alignment.CenterStart) {
                T(if (path == null) "🖥  ›  Ana Sayfa" else "🖥  ›  Dahili (C:)$rel", 13)
            }
            Box(Modifier.width(if (narrow) 80.dp else 150.dp).height(30.dp).background(BG).border(1.dp, LINE).padding(horizontal = 8.dp), contentAlignment = Alignment.CenterStart) {
                if (find.isEmpty()) T("Ara", 12, GREY)
                BasicTextField(find, { find = it }, singleLine = true, textStyle = TextStyle(color = Color.White, fontSize = 12.sp), cursorBrush = SolidColor(Color.White))
            }
        }
        Row(Modifier.fillMaxWidth().background(Color(0xFF252525)).horizontalScroll(rememberScrollState()), verticalAlignment = Alignment.CenterVertically) {
            TxtBtn("Kopyala", sel != null) { Clip.file = sel; Clip.cut = false }
            TxtBtn("Kes", sel != null) { Clip.file = sel; Clip.cut = true }
            TxtBtn("Yapıştır", path != null && Clip.file != null) { Clip.paste(path!!); tick++ }
            TxtBtn("Yeniden adlandır", sel != null) { renTxt = sel?.name ?: ""; ren = true }
            TxtBtn("Yeni klasör", path != null) { newItem(path!!, "Yeni klasör", true); tick++ }
            TxtBtn("Sil", sel != null) { del = true }
            TxtBtn("Yenile") { tick++ }
            val s = sel
            if (del && s != null) {
                T("  “${s.name}” Geri Dönüşüm Kutusu'na taşınsın mı?", 12, Color(0xFFFFB900))
                TxtBtn("Evet") { Bin.put(s); sel = null; del = false; tick++ }
                TxtBtn("Hayır") { del = false }
            }
            if (ren && s != null) {
                Box(Modifier.width(160.dp).height(30.dp).background(BG).border(1.dp, LINE).padding(horizontal = 8.dp), contentAlignment = Alignment.CenterStart) {
                    BasicTextField(renTxt, { renTxt = it }, singleLine = true, textStyle = TextStyle(color = Color.White, fontSize = 12.sp), cursorBrush = SolidColor(Color.White))
                }
                TxtBtn("Tamam") { if (renTxt.isNotBlank()) s.renameTo(File(s.parentFile, renTxt)); ren = false; sel = null; tick++ }
                TxtBtn("İptal") { ren = false }
            }
        }
        Row(Modifier.weight(1f).fillMaxWidth()) {
            if (side) Column(Modifier.width(if (narrow) 130.dp else 160.dp).fillMaxHeight().verticalScroll(rememberScrollState()).padding(6.dp)) {
                quick.forEach { q ->
                    Row(Modifier.fillMaxWidth().background(if (path == q.f) Color(0x22FFFFFF) else Color.Transparent).clickable { go(q.f); if (narrow) side = false }.padding(horizontal = 8.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        TypedFolder(q.v, q.c, 20); Spacer(Modifier.width(10.dp)); T(q.n, 12)
                    }
                }
                Box(Modifier.padding(vertical = 6.dp).fillMaxWidth().height(1.dp).background(LINE))
                Row(Modifier.fillMaxWidth().background(if (path == null) Color(0x22FFFFFF) else Color.Transparent).clickable { go(null); if (narrow) side = false }.padding(horizontal = 8.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) { PcIcon(18); Spacer(Modifier.width(10.dp)); T("Bu Bilgisayar", 12) }
                Row(Modifier.fillMaxWidth().clickable { go(root); if (narrow) side = false }.padding(start = 26.dp, top = 8.dp, bottom = 8.dp, end = 8.dp), verticalAlignment = Alignment.CenterVertically) { Ico(Ic.storage, 16, GREY); Spacer(Modifier.width(10.dp)); T("Dahili (C:)", 12) }
            }
            Box(Modifier.weight(1f).fillMaxHeight().border(1.dp, LINE)) {
                val p = path
                if (p == null) {
                    val st = StatFs(root.path)
                    LazyVerticalGrid(GridCells.Adaptive(140.dp), contentPadding = PaddingValues(12.dp)) {
                        item(span = { GridItemSpan(maxLineSpan) }) { T("Klasörler (${quick.size})", 13, GREY, Modifier.padding(bottom = 8.dp)) }
                        items(quick) { q ->
                            Row(Modifier.clickable { go(q.f) }.padding(8.dp), verticalAlignment = Alignment.CenterVertically) { TypedFolder(q.v, q.c, 38); Spacer(Modifier.width(10.dp)); T(q.n, 13) }
                        }
                        item(span = { GridItemSpan(maxLineSpan) }) { T("Cihazlar ve sürücüler", 13, GREY, Modifier.padding(top = 18.dp, bottom = 8.dp)) }
                        item(span = { GridItemSpan(maxLineSpan) }) {
                            Row(Modifier.clickable { go(root) }.padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                Ico(Ic.storage, 34, Color(0xFFB0B7BF)); Spacer(Modifier.width(12.dp))
                                Column {
                                    T("Dahili (C:)", 13); Spacer(Modifier.height(4.dp))
                                    Bar(1f - st.availableBytes.toFloat() / st.totalBytes)
                                    T("${sz(st.availableBytes)} boş ${sz(st.totalBytes)}", 11, GREY)
                                }
                            }
                        }
                    }
                } else Column(Modifier.fillMaxSize()) {
                    Row(Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 6.dp)) {
                        T("Ad", 11, GREY, Modifier.weight(1f))
                        if (!narrow) { T("Değiştirme tarihi", 11, GREY, Modifier.width(120.dp)); T("Tür", 11, GREY, Modifier.width(90.dp)) }
                        T("Boyut", 11, GREY, Modifier.width(64.dp))
                    }
                    if (files.isEmpty()) T("Bu klasör boş.", 12, GREY, Modifier.padding(16.dp))
                    LazyColumn(Modifier.weight(1f)) {
                        items(files) { f ->
                            val (v, c) = fileVec(f)
                            Row(
                                Modifier.fillMaxWidth().background(if (sel == f) Th.accent.copy(alpha = 0.35f) else Color.Transparent)
                                    .clickable { if (sel == f) { if (f.isDirectory) go(f) else onOpen(f) } else { sel = f; del = false } }.padding(horizontal = 10.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) { Ico(v, 18, c); Spacer(Modifier.width(8.dp)); T(f.name, 12) }
                                if (!narrow) {
                                    T(SimpleDateFormat("dd.MM.yyyy HH:mm", TR).format(Date(f.lastModified())), 11, GREY, Modifier.width(120.dp))
                                    T(if (f.isDirectory) "Dosya klasörü" else f.extension.uppercase() + " Dosyası", 11, GREY, Modifier.width(90.dp))
                                }
                                T(if (f.isDirectory) "" else sz(f.length()), 11, GREY, Modifier.width(64.dp))
                            }
                        }
                    }
                    T("${files.size} öğe" + if (sel != null) "   |   1 öğe seçildi" else "", 11, GREY, Modifier.padding(8.dp))
                }
            }
        }
    }
}

/* ---------------- Ayarlar (Windows 11) ---------------- */
object Profile {
    var name by mutableStateOf("ishak")
    var device by mutableStateOf("")
}

val NAV = listOf(
    Triple(Ic.pc, "Sistem", Color(0xFF4CC2FF)), Triple(Ic.bt, "Bluetooth ve cihazlar", Color(0xFF2D9CDB)),
    Triple(Ic.brush, "Kişiselleştirme", Color(0xFFE8764A)), Triple(Ic.apps, "Uygulamalar", Color(0xFF8FA2B2)),
    Triple(Ic.person, "Hesaplar", Color(0xFF2EC4A6)), Triple(Ic.clock, "Saat ve dil", Color(0xFF4CC2FF)),
    Triple(Ic.lock, "Gizlilik ve güvenlik", Color(0xFFB0B7BF)), Triple(Ic.update, "Bilgisayar Güncellemesi", Color(0xFF2D9CDB))
)

@Composable
fun SRow(ic: ImageVector, title: String, desc: String?, tint: Color = Color.White, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(bottom = 4.dp).clip(RoundedCornerShape(8.dp)).background(Color(0xFF262B2D)).clickable { onClick() }.padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Ico(ic, 22, tint); Spacer(Modifier.width(16.dp))
        Column(Modifier.weight(1f)) { T(title, 14); if (desc != null) T(desc, 12, GREY, lines = 2) }
        Ico(Ic.chevR, 20, GREY)
    }
}

@Composable
fun SettingsApp(apps: List<App>, narrow: Boolean, startPage: String?, startSub: String, onPrograms: () -> Unit) {
    val ctx = LocalContext.current
    val prefs = remember { ctx.getSharedPreferences("pc", Context.MODE_PRIVATE) }
    var page by remember { mutableStateOf(startPage ?: "Sistem") }
    var sub by remember { mutableStateOf(if (startPage == "Sistem") startSub else "") }
    var renaming by remember { mutableStateOf(false) }
    var rn by remember { mutableStateOf("") }
    val root = Environment.getExternalStorageDirectory()
    fun open(a: String) { try { ctx.startActivity(Intent(a).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) } catch (_: Exception) {} }
    Column(Modifier.fillMaxSize().padding(horizontal = if (narrow) 10.dp else 16.dp)) {
        Box(Modifier.fillMaxWidth().padding(vertical = 6.dp), contentAlignment = Alignment.Center) {
            Row(
                Modifier.fillMaxWidth(0.8f).widthIn(max = 520.dp).height(36.dp).clip(RoundedCornerShape(18.dp)).background(Color(0xFF2B3234)).padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) { Ico(Ic.search, 16, GREY); Spacer(Modifier.width(10.dp)); T("Bir ayar bulun", 13, GREY) }
        }
        Row(Modifier.weight(1f)) {
            if (!narrow) Column(Modifier.width(230.dp).fillMaxHeight().verticalScroll(rememberScrollState()).padding(end = 10.dp)) {
                Row(Modifier.padding(vertical = 8.dp, horizontal = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(46.dp).clip(CircleShape).background(Color(0xFFE6E6E6)), contentAlignment = Alignment.Center) { Ico(Ic.person, 30, Color(0xFF555555)) }
                    Spacer(Modifier.width(12.dp))
                    Column { T(Profile.name, 15); T("Yerel Hesap", 11, GREY) }
                }
                NAV.forEach { (ic, name, tint) ->
                    Row(
                        Modifier.fillMaxWidth().padding(vertical = 1.dp).clip(RoundedCornerShape(6.dp)).background(if (page == name) Color(0xFF2B3234) else Color.Transparent)
                            .clickable { page = name; sub = "" }.padding(horizontal = 8.dp, vertical = 11.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(Modifier.width(3.dp).height(18.dp).clip(RoundedCornerShape(2.dp)).background(if (page == name) Th.accent else Color.Transparent))
                        Spacer(Modifier.width(8.dp)); Ico(ic, 20, tint); Spacer(Modifier.width(12.dp)); T(name, 13, m = Modifier.weight(1f))
                        if (name == "Bilgisayar Güncellemesi" && Upd.available) Box(Modifier.size(8.dp).clip(CircleShape).background(Th.accent))
                    }
                }
            }
            Column(Modifier.weight(1f).fillMaxHeight().verticalScroll(rememberScrollState())) {
                if (narrow) Row(Modifier.horizontalScroll(rememberScrollState()).padding(bottom = 8.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    NAV.forEach { (_, name, _) -> Chip(name, page == name) { page = name; sub = "" } }
                }
                if (sub.isEmpty()) T(page, 28, m = Modifier.padding(vertical = 8.dp))
                else Row(Modifier.padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    T(page, 24, GREY, Modifier.clickable { sub = "" }); T("  ›  ", 24, GREY); T(sub, 24)
                }
                when (page) {
                    "Sistem" -> if (sub.isEmpty()) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(bottom = 14.dp)) {
                            Box(
                                Modifier.size(150.dp, 94.dp).clip(RoundedCornerShape(12.dp)).background(Color.Black).padding(5.dp).clip(RoundedCornerShape(8.dp))
                                    .background(Brush.linearGradient(listOf(Color(0xFF8FD0FF), Color(0xFF0A55C9))))
                            )
                            Spacer(Modifier.width(18.dp))
                            Column {
                                T(Profile.device.ifBlank { "Bu Bilgisayar" }, 24)
                                T("Telefon - " + Build.MANUFACTURER.replaceFirstChar { it.uppercase() }, 14)
                                if (!renaming) T("Yeniden adlandır", 14, Th.accent, Modifier.clickable { rn = Profile.device; renaming = true })
                            }
                        }
                        if (renaming) Row(Modifier.padding(bottom = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                            Field(rn, "Cihaz adı", Modifier.weight(1f)) { rn = it }
                            TxtBtn("Tamam") { Profile.device = rn.trim(); prefs.edit().putString("device_name", Profile.device).apply(); renaming = false }
                        }
                        SRow(Ic.pc, "Ekran", "Monitörler, çözünürlük, ölçeklendirme") { sub = "Ekran" }
                        SRow(Ic.vol, "Ses", "Ses seviyeleri, çıkış, giriş, ses cihazları") { sub = "Ses" }
                        SRow(Ic.storage, "Depolama", "Depolama alanı, sürücüler, yapılandırma kuralları") { sub = "Depolama" }
                        SRow(Ic.taskView, "Çoklu görev", "Pencereleri yakala, masaüstleri, görevler arası geçiş") { sub = "Çoklu görev" }
                        SRow(Ic.info, "Hakkında", "Cihaz özellikleri, sürüm bilgisi") { sub = "Hakkında" }
                    } else when (sub) {
                        "Ekran" -> {
                            T("Ölçek ve düzen", 15); Spacer(Modifier.height(4.dp))
                            T("Metin, uygulama ve diğer öğelerin boyutunu değiştirin", 12, GREY, lines = 2); Spacer(Modifier.height(10.dp))
                            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf(0.75f, 0.8f, 0.85f, 0.9f, 1f, 1.25f).forEach { s -> Chip("%${(s * 100).roundToInt()}", Th.scale == s) { Th.scale = s } }
                            }
                            Spacer(Modifier.height(6.dp)); T("Önerilen: %100", 11, GREY)
                        }
                        "Ses" -> {
                            val am = ctx.getSystemService(Context.AUDIO_SERVICE) as AudioManager
                            val max = remember { am.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1) }
                            var v by remember { mutableStateOf(am.getStreamVolume(AudioManager.STREAM_MUSIC).toFloat()) }
                            T("Ana ses düzeyi", 15); Spacer(Modifier.height(8.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Ico(Ic.vol, 22)
                                Slider(v, { v = it; am.setStreamVolume(AudioManager.STREAM_MUSIC, it.roundToInt(), 0) }, Modifier.weight(1f).padding(horizontal = 10.dp), valueRange = 0f..max.toFloat(),
                                    colors = SliderDefaults.colors(thumbColor = Th.accent, activeTrackColor = Th.accent))
                                T("${(v / max * 100).roundToInt()}", 14, m = Modifier.width(32.dp))
                            }
                        }
                        "Depolama" -> {
                            val st = StatFs(root.path)
                            T("Dahili (C:)", 15); Spacer(Modifier.height(8.dp)); Bar(1f - st.availableBytes.toFloat() / st.totalBytes, 320.dp)
                            Spacer(Modifier.height(4.dp)); T("${sz(st.availableBytes)} boş ${sz(st.totalBytes)}", 12, GREY, lines = 2)
                        }
                        "Çoklu görev" -> {
                            T("Pencereleri yakala", 15); Spacer(Modifier.height(4.dp))
                            T("Bir pencerenin başlığını ekranın üstüne, sol/sağ kenarına sürükleyip bırakın.", 12, GREY, lines = 3)
                        }
                        else -> {
                            val am = ctx.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
                            val mi = ActivityManager.MemoryInfo().also { am.getMemoryInfo(it) }
                            T("Cihaz özellikleri", 15); Spacer(Modifier.height(10.dp))
                            listOf(
                                "Cihaz adı" to Build.MODEL, "Üretici" to Build.MANUFACTURER, "Android" to Build.VERSION.RELEASE + " (SDK " + Build.VERSION.SDK_INT + ")",
                                "Yüklü RAM" to sz(mi.totalMem), "İşlemci mimarisi" to Build.SUPPORTED_ABIS.first(), "Root erişimi" to (if (Root.has == true) "Var" else "Yok"),
                                "Uygulama sürümü" to "${BuildConfig.VERSION_NAME} (derleme ${BuildConfig.VERSION_CODE})"
                            ).forEach { (k, v) -> Row(Modifier.padding(vertical = 4.dp)) { T(k, 12, GREY, Modifier.width(130.dp)); T(v, 12, lines = 2) } }
                        }
                    }
                    "Bluetooth ve cihazlar" -> {
                        SRow(Ic.bt, "Bluetooth", "Bluetooth ayarlarını aç") { open(Settings.ACTION_BLUETOOTH_SETTINGS) }
                        SRow(Ic.devices, "Cihazlar", "Bağlı cihazlar ve eşleşmeler") { open(Settings.ACTION_BLUETOOTH_SETTINGS) }
                    }
                    "Kişiselleştirme" -> {
                        SRow(Ic.image, "Arka plan", "Duvar kağıdını değiştir") { open(Intent.ACTION_SET_WALLPAPER) }
                        Spacer(Modifier.height(8.dp)); T("Vurgu rengi", 15); Spacer(Modifier.height(8.dp))
                        LazyVerticalGrid(GridCells.Fixed(8), Modifier.widthIn(max = 360.dp).fillMaxWidth().height(130.dp)) {
                            items(COLORS) { c -> Box(Modifier.padding(2.dp).height(38.dp).background(c).border(if (c == Th.accent) 2.dp else 0.dp, Color.White).clickable { Th.accent = c }) }
                        }
                    }
                    "Uygulamalar" -> {
                        SRow(Ic.apps, "Programlar ve Özellikler", "Kaldır, ayrıntıları gör") { onPrograms() }
                        Spacer(Modifier.height(8.dp)); T("Yüklü uygulamalar (${apps.size})", 15); Spacer(Modifier.height(6.dp))
                        apps.forEach { a -> Row(Modifier.padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) { Image(a.icon, null, Modifier.size(26.dp)); Spacer(Modifier.width(12.dp)); Column { T(a.label, 13); T(a.pkg, 10, GREY) } } }
                    }
                    "Hesaplar" -> {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(bottom = 12.dp)) {
                            Box(Modifier.size(56.dp).clip(CircleShape).background(Color(0xFFE6E6E6)), contentAlignment = Alignment.Center) { Ico(Ic.person, 36, Color(0xFF555555)) }
                            Spacer(Modifier.width(14.dp)); Column { T(Profile.name, 18); T("Yerel Hesap", 12, GREY) }
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Field(Profile.name, "Hesap adı", Modifier.weight(1f)) { Profile.name = it }
                            TxtBtn("Kaydet") { prefs.edit().putString("user_name", Profile.name.trim()).apply() }
                        }
                        Spacer(Modifier.height(8.dp))
                        SRow(Ic.person, "Hesaplar ve eşitleme", "Android hesaplarını yönet") { open(Settings.ACTION_SYNC_SETTINGS) }
                    }
                    "Saat ve dil" -> {
                        SRow(Ic.clock, "Tarih ve saat", "Saat dilimi, otomatik saat") { open(Settings.ACTION_DATE_SETTINGS) }
                        SRow(Ic.globe, "Dil ve bölge", "Görüntüleme dili") { open(Settings.ACTION_LOCALE_SETTINGS) }
                    }
                    "Gizlilik ve güvenlik" -> {
                        SRow(Ic.lock, "Gizlilik", "İzinler ve veri") { open(Settings.ACTION_PRIVACY_SETTINGS) }
                        SRow(Ic.access, "Güvenlik", "Ekran kilidi ve cihaz güvenliği") { open(Settings.ACTION_SECURITY_SETTINGS) }
                    }
                    else -> UpdatePage()
                }
            }
        }
    }
}

@Composable
fun UpdatePage() {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val prefs = remember { Upd.prefs(ctx) }
    var repoIn by remember { mutableStateOf(prefs.getString("upd_repo", "") ?: "") }
    var tokIn by remember { mutableStateOf(prefs.getString("upd_token", "") ?: "") }
    var auto by remember { mutableStateOf(prefs.getBoolean("upd_auto", true)) }
    var edit by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { if (Upd.lastCheck == 0L) Upd.check(ctx) }
    Column {
        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).background(Color(0xFF262B2D)).padding(18.dp), verticalAlignment = Alignment.CenterVertically) {
            Ico(Ic.update, 40, Th.accent); Spacer(Modifier.width(16.dp))
            Column {
                T(Upd.status.ifBlank { "Güncellemeleri denetleyin" }, 17, lines = 3)
                T("Sürüm ${BuildConfig.VERSION_NAME} (derleme ${BuildConfig.VERSION_CODE})", 12, GREY)
                if (Upd.lastCheck > 0) T("Son denetim: " + SimpleDateFormat("dd.MM.yyyy HH:mm", TR).format(Date(Upd.lastCheck)), 12, GREY)
            }
        }
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.clip(RoundedCornerShape(6.dp)).background(if (Upd.checking || Upd.downloading) Color(0xFF3A3A3A) else Th.accent)
                    .clickable(enabled = !Upd.checking && !Upd.downloading) {
                        scope.launch {
                            if (Upd.available) { val f = Upd.download(ctx); if (f != null) Upd.install(ctx, f) } else Upd.check(ctx)
                        }
                    }.padding(horizontal = 18.dp, vertical = 10.dp)
            ) { T(if (Upd.available) "İndir ve yükle (${Upd.latestName})" else "Güncellemeleri denetle", 13, Color.Black) }
        }
        if (Upd.downloading) { Spacer(Modifier.height(10.dp)); Bar(Upd.progress, 300.dp); T("%${(Upd.progress * 100).toInt()}", 11, GREY) }
        if (Upd.available && Upd.notes.isNotBlank()) {
            Spacer(Modifier.height(12.dp)); T("Sürüm notları", 14); Spacer(Modifier.height(4.dp)); T(Upd.notes, 12, GREY, lines = 8)
        }
        Spacer(Modifier.height(16.dp))
        Row(Modifier.clickable { auto = !auto; prefs.edit().putBoolean("upd_auto", auto).apply() }, verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(20.dp).clip(RoundedCornerShape(4.dp)).background(if (auto) Th.accent else Color(0xFF3A4245)), contentAlignment = Alignment.Center) { if (auto) Ico(Ic.check, 14, Color.Black) }
            Spacer(Modifier.width(8.dp)); T("Her açılışta otomatik denetle", 13)
        }
        Spacer(Modifier.height(12.dp))
        T("Kaynak: " + Upd.repo(ctx).ifBlank { "tanımlı değil" }, 12, GREY, lines = 2)
        TxtBtn(if (edit) "Kapat" else "Kaynağı değiştir") { edit = !edit }
        if (edit) Column {
            Field(repoIn, "kullanıcı/depo (örn. ali/PCLauncher)", Modifier.fillMaxWidth()) { repoIn = it }
            Spacer(Modifier.height(6.dp))
            Field(tokIn, "Özel depo için erişim anahtarı (isteğe bağlı)", Modifier.fillMaxWidth()) { tokIn = it }
            TxtBtn("Kaydet") { prefs.edit().putString("upd_repo", repoIn.trim()).putString("upd_token", tokIn.trim()).apply(); scope.launch { Upd.check(ctx) } }
        }
    }
}

/* ---------------- Görev Yöneticisi ---------------- */
fun heat(f: Float) = Color(0.2f + 0.45f * f, 0.2f + 0.25f * f, 0.07f)

@Composable
fun Graph(h: List<Float>, c: Color, mod: Modifier) {
    Canvas(mod.background(Color(0xFF181818)).border(1.dp, c)) {
        for (i in 1..3) drawLine(Color(0x22FFFFFF), Offset(0f, size.height * i / 4), Offset(size.width, size.height * i / 4))
        if (h.size > 1) {
            val line = Path(); val fill = Path()
            h.forEachIndexed { i, v ->
                val x = size.width * i / 59f; val y = size.height * (1f - v)
                if (i == 0) { line.moveTo(x, y); fill.moveTo(x, size.height); fill.lineTo(x, y) } else { line.lineTo(x, y); fill.lineTo(x, y) }
            }
            fill.lineTo(size.width * (h.size - 1) / 59f, size.height); fill.close()
            drawPath(fill, c.copy(alpha = 0.25f)); drawPath(line, c, style = Stroke(2.5f))
        }
    }
}

@Composable
fun TaskMgrBasic(apps: List<App>, narrow: Boolean) {
    val ctx = LocalContext.current
    var tab by remember { mutableStateOf(0) }
    var perf by remember { mutableStateOf("Bellek") }
    var rev by remember { mutableStateOf(0) }
    var sel by remember { mutableStateOf<String?>(null) }
    var run by remember { mutableStateOf(false) }
    var runQ by remember { mutableStateOf("") }
    val hist = remember { mutableStateListOf<Float>() }
    val am = ctx.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
    val mi = remember { ActivityManager.MemoryInfo() }
    LaunchedEffect(Unit) { while (true) { am.getMemoryInfo(mi); hist.add(1f - mi.availMem.toFloat() / mi.totalMem); if (hist.size > 60) hist.removeAt(0); delay(1000) } }
    val st = StatFs(Environment.getExternalStorageDirectory().path)
    val bm = ctx.getSystemService(Context.BATTERY_SERVICE) as BatteryManager
    val lvl = bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)
    val memPct = ((hist.lastOrNull() ?: 0f) * 100).roundToInt()
    val diskPct = ((1f - st.availableBytes.toFloat() / st.totalBytes) * 100).roundToInt()
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().background(PANEL)) {
            TxtBtn("Dosya") { run = !run }; TxtBtn("Seçenekler") { }; TxtBtn("Görünüm") { rev++ }
        }
        if (run) Row(Modifier.fillMaxWidth().background(Color(0xFF252525)).padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
            T("Yeni görev:", 12); Spacer(Modifier.width(8.dp))
            Box(Modifier.weight(1f).height(30.dp).background(BG).border(1.dp, LINE).padding(horizontal = 8.dp), contentAlignment = Alignment.CenterStart) {
                if (runQ.isEmpty()) T("Uygulama adı", 12, GREY)
                BasicTextField(runQ, { runQ = it }, singleLine = true, textStyle = TextStyle(color = Color.White, fontSize = 12.sp), cursorBrush = SolidColor(Color.White))
            }
            TxtBtn("Çalıştır") { apps.firstOrNull { it.label.contains(runQ, true) || it.pkg == runQ }?.let { launch(ctx, it, 0) }; run = false; runQ = "" }
        }
        Row(Modifier.fillMaxWidth().background(PANEL).horizontalScroll(rememberScrollState())) {
            listOf("İşlemler", "Performans", "Uygulama geçmişi").forEachIndexed { i, t ->
                Box(Modifier.background(if (tab == i) BG else Color.Transparent).clickable { tab = i }.padding(horizontal = 16.dp, vertical = 9.dp)) { T(t, 12) }
            }
        }
        if (tab != 1) {
            val aops = ctx.getSystemService(Context.APP_OPS_SERVICE) as AppOpsManager
            val granted = aops.checkOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), ctx.packageName) == AppOpsManager.MODE_ALLOWED
            if (!granted) {
                Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
                    T("Son kullanılan uygulamaları listelemek için kullanım erişimi gerekli.", 13, lines = 3)
                    Spacer(Modifier.height(10.dp))
                    Box(Modifier.background(Th.accent).clickable { go(ctx, Settings.ACTION_USAGE_ACCESS_SETTINGS) }.padding(horizontal = 18.dp, vertical = 10.dp)) { T("Kullanım erişimi ver", 13) }
                    TxtBtn("Yenile") { rev++ }
                }
            } else {
                val byPkg = remember { apps.associateBy { it.pkg } }
                val now = System.currentTimeMillis()
                val list = remember(rev, tab) {
                    (ctx.getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager)
                        .queryUsageStats(UsageStatsManager.INTERVAL_DAILY, now - 86400000L, now)
                        .filter { it.totalTimeInForeground > 0 && byPkg.containsKey(it.packageName) }
                        .let { l -> if (tab == 0) l.sortedByDescending { it.lastTimeUsed } else l.sortedByDescending { it.totalTimeInForeground } }
                }
                val maxT = (list.maxOfOrNull { it.totalTimeInForeground } ?: 1L).coerceAtLeast(1L)
                Row(Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 6.dp)) {
                    T("Ad", 11, GREY, Modifier.weight(1f))
                    if (!narrow) T("Durum", 11, GREY, Modifier.width(80.dp))
                    T("Son kullanım", 11, GREY, Modifier.width(80.dp)); T("Etkin süre", 11, GREY, Modifier.width(70.dp))
                }
                Box(Modifier.weight(1f).fillMaxWidth()) {
                    LazyColumn {
                        item { T("Uygulamalar (${list.size})", 12, Th.accent, Modifier.padding(horizontal = 10.dp, vertical = 6.dp), true) }
                        items(list) { u ->
                            val a = byPkg[u.packageName]!!
                            Row(
                                Modifier.fillMaxWidth().background(if (sel == u.packageName) Th.accent.copy(alpha = 0.35f) else Color.Transparent).clickable { sel = u.packageName }.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) { Image(a.icon, null, Modifier.size(20.dp)); Spacer(Modifier.width(8.dp)); T(a.label, 12) }
                                if (!narrow) T("Çalışıyor", 11, GREY, Modifier.width(80.dp))
                                T(SimpleDateFormat("HH:mm", TR).format(Date(u.lastTimeUsed)), 11, GREY, Modifier.width(80.dp))
                                Box(Modifier.width(70.dp).background(heat(u.totalTimeInForeground.toFloat() / maxT)).padding(vertical = 4.dp, horizontal = 6.dp)) { T("${u.totalTimeInForeground / 60000} dk", 11) }
                            }
                        }
                    }
                }
                if (tab == 0) Row(Modifier.fillMaxWidth().background(PANEL).padding(8.dp), horizontalArrangement = Arrangement.End) {
                    val s = sel
                    Box(Modifier.background(if (s != null) Color(0xFF4A4A4A) else Color(0xFF333333)).clickable(enabled = s != null) { s?.let { am.killBackgroundProcesses(it) }; sel = null; rev++ }.padding(horizontal = 16.dp, vertical = 8.dp)) { T("Görevi sonlandır", 12, if (s != null) Color.White else GREY) }
                }
            }
        } else Row(Modifier.weight(1f).fillMaxWidth()) {
            Column(Modifier.width(if (narrow) 110.dp else 170.dp).fillMaxHeight().verticalScroll(rememberScrollState()).padding(6.dp)) {
                listOf(Triple("Bellek", "%$memPct", Color(0xFFAA46BE)), Triple("Depolama", "%$diskPct", Color(0xFF4CA6FF)), Triple("Pil", "%$lvl", Color(0xFF4DBA5E))).forEach { (n, v, c) ->
                    Column(Modifier.fillMaxWidth().background(if (perf == n) Color(0x22FFFFFF) else Color.Transparent).clickable { perf = n }.padding(8.dp)) {
                        T(n, 12); T(v, 11, GREY)
                        if (n == "Bellek") Graph(hist, c, Modifier.fillMaxWidth().height(28.dp).padding(top = 4.dp)) else Box(Modifier.padding(top = 4.dp)) { Bar(if (n == "Pil") lvl / 100f else diskPct / 100f, if (narrow) 80.dp else 130.dp, c) }
                    }
                }
                T("CPU bilgisi Android 8+ sürümünde uygulamalara kapalıdır.", 10, GREY, Modifier.padding(8.dp), lines = 4)
            }
            Column(Modifier.weight(1f).padding(14.dp).verticalScroll(rememberScrollState())) {
                when (perf) {
                    "Bellek" -> {
                        Row { T("Bellek", 20, m = Modifier.weight(1f)); T(sz(mi.totalMem), 12, GREY) }
                        T("Bellek kullanımı", 11, GREY, Modifier.padding(vertical = 4.dp))
                        Graph(hist, Color(0xFFAA46BE), Modifier.fillMaxWidth().height(170.dp))
                        Row(Modifier.fillMaxWidth().padding(vertical = 3.dp)) { T("60 saniye", 10, GREY, Modifier.weight(1f)); T("0", 10, GREY) }
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                            Column { T("Kullanımda", 11, GREY); T(sz((mi.totalMem * (hist.lastOrNull() ?: 0f)).toLong()), 16) }
                            Column { T("Kullanılabilir", 11, GREY); T(sz(mi.availMem), 16) }
                            Column { T("Toplam", 11, GREY); T(sz(mi.totalMem), 16) }
                        }
                    }
                    "Depolama" -> {
                        T("Depolama", 20); T("Dahili depolama", 11, GREY, Modifier.padding(vertical = 4.dp)); Bar(diskPct / 100f, 320.dp, Color(0xFF4CA6FF)); Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                            Column { T("Kullanımda", 11, GREY); T(sz(st.totalBytes - st.availableBytes), 16) }
                            Column { T("Boş", 11, GREY); T(sz(st.availableBytes), 16) }
                            Column { T("Toplam", 11, GREY); T(sz(st.totalBytes), 16) }
                        }
                    }
                    else -> {
                        T("Pil", 20); T(if (bm.isCharging) "Şarj oluyor" else "Pil ile çalışıyor", 11, GREY, Modifier.padding(vertical = 4.dp)); Bar(lvl / 100f, 320.dp, Color(0xFF4DBA5E)); Spacer(Modifier.height(10.dp))
                        T("%$lvl", 28)
                    }
                }
            }
        }
    }
}
