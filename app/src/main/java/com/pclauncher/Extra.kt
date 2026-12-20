package com.pclauncher

import android.content.Context
import android.content.Intent
import android.graphics.BitmapFactory
import android.media.AudioManager
import android.media.MediaPlayer
import android.media.audiofx.Equalizer
import android.media.audiofx.Visualizer
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.Settings
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.SliderDefaults
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.*
import androidx.core.content.FileProvider
import androidx.core.graphics.drawable.toBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import kotlin.math.hypot
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.random.Random

/* ---------- Pano (kopyala / kes / yapıştır) ---------- */
object Clip {
    var file by mutableStateOf<File?>(null)
    var cut = false
    fun paste(dir: File) {
        val f = file ?: return
        try {
            if (f.isDirectory && dir.path.startsWith(f.path)) return
            var t = File(dir, f.name); var i = 1
            while (t.exists()) { i++; t = File(dir, f.nameWithoutExtension + " - Kopya" + (if (i > 2) " ($i)" else "") + (if (f.extension.isEmpty()) "" else "." + f.extension)) }
            if (cut) { if (!f.renameTo(t)) { f.copyRecursively(t); f.deleteRecursively() }; file = null } else f.copyRecursively(t)
        } catch (_: Exception) {}
    }
}

/* ---------- Winamp ---------- */
object Amp {
    var mp: MediaPlayer? = null
    val tracks = mutableStateListOf<File>()
    var cur by mutableStateOf(-1)
    var playing by mutableStateOf(false)
    var shuffle by mutableStateOf(false)
    var repeat by mutableStateOf(false)
    var pos by mutableStateOf(0)
    var dur by mutableStateOf(0)
    var scanning by mutableStateOf(false)
    var vis: Visualizer? = null
    var eq: Equalizer? = null
    var spectrum by mutableStateOf(List(20) { 0f })
    var eqOn by mutableStateOf(false)
    val eqLevels = mutableStateListOf(0f, 0f, 0f, 0f, 0f)
    fun bands(fft: ByteArray): List<Float> {
        val n = fft.size / 2
        return List(20) { i ->
            val a = n.toFloat().pow(i / 20f).toInt().coerceAtLeast(1)
            val b = n.toFloat().pow((i + 1) / 20f).toInt().coerceAtLeast(a + 1).coerceAtMost(n)
            var sum = 0f; var c = 0
            for (k in a until b) { sum += hypot(fft[2 * k].toFloat(), fft[2 * k + 1].toFloat()); c++ }
            if (c == 0) 0f else (sum / c / 80f).coerceIn(0f, 1f)
        }
    }
    fun applyEq(e: Equalizer?) {
        try {
            val e2 = e ?: return
            e2.setEnabled(eqOn)
            val r = e2.bandLevelRange
            for (b in 0 until minOf(e2.numberOfBands.toInt(), 5)) e2.setBandLevel(b.toShort(), (eqLevels[b] * r[1]).toInt().toShort())
        } catch (_: Exception) {}
    }
    fun attach(sess: Int) {
        try { vis?.release() } catch (_: Exception) {}
        vis = try {
            Visualizer(sess).also { v ->
                v.setCaptureSize(Visualizer.getCaptureSizeRange()[1].coerceAtMost(1024))
                v.setDataCaptureListener(object : Visualizer.OnDataCaptureListener {
                    override fun onWaveFormDataCapture(vz: Visualizer?, w: ByteArray?, r: Int) {}
                    override fun onFftDataCapture(vz: Visualizer?, f: ByteArray?, r: Int) { if (f != null) spectrum = bands(f) }
                }, Visualizer.getMaxCaptureRate() / 2, false, true)
                v.setEnabled(true)
            }
        } catch (e: Exception) { null }
        try { eq?.release() } catch (_: Exception) {}
        eq = try { Equalizer(0, sess).also { applyEq(it) } } catch (e: Exception) { null }
    }
    fun add(f: File) { if (f !in tracks) tracks.add(f) }
    fun play(i: Int) {
        if (i !in tracks.indices) return
        try {
            mp?.release()
            val p = MediaPlayer()
            p.setDataSource(tracks[i].path); p.prepare(); p.start()
            p.setOnCompletionListener { next(true) }
            mp = p; cur = i; playing = true; dur = p.duration; pos = 0; attach(p.audioSessionId)
        } catch (e: Exception) { playing = false }
    }
    fun playFile(f: File) { add(f); play(tracks.indexOf(f)) }
    fun toggle() {
        val p = mp
        if (p == null) { if (tracks.isNotEmpty()) play(if (cur >= 0) cur else 0); return }
        if (p.isPlaying) { p.pause(); playing = false } else { p.start(); playing = true }
    }
    fun stop() { try { mp?.stop(); mp?.release() } catch (_: Exception) {}; try { vis?.release(); eq?.release() } catch (_: Exception) {}; vis = null; eq = null; mp = null; playing = false; pos = 0 }
    fun next(auto: Boolean = false) {
        if (tracks.isEmpty()) return
        val n = if (shuffle) tracks.indices.random() else if (cur + 1 < tracks.size) cur + 1 else if (repeat || !auto) 0 else -1
        if (n >= 0) play(n) else stop()
    }
    fun prev() { if (tracks.isEmpty()) return; play(if (cur > 0) cur - 1 else tracks.size - 1) }
    fun seek(ms: Int) { try { mp?.seekTo(ms) } catch (_: Exception) {} }
    suspend fun scan(root: File) {
        scanning = true
        val found = withContext(Dispatchers.IO) {
            val ext = setOf("mp3", "wav", "flac", "m4a", "ogg", "aac")
            try {
                root.walkTopDown().maxDepth(6).onEnter { !it.name.startsWith(".") && it.name != "Android" }
                    .filter { it.isFile && it.extension.lowercase() in ext }.take(1500).toList()
            } catch (e: Exception) { emptyList<File>() }
        }
        found.forEach { add(it) }
        scanning = false
    }
}

fun mmss(ms: Int) = "%02d:%02d".format(ms / 60000, ms / 1000 % 60)
val LCD = Color(0xFF00E000)

@Composable
fun Winamp() {
    val ctx = LocalContext.current
    val am = ctx.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    val max = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
    var vol by remember { mutableStateOf(am.getStreamVolume(AudioManager.STREAM_MUSIC).toFloat()) }
    var bars by remember { mutableStateOf(List(20) { 0.05f }) }
    var rescan by remember { mutableStateOf(0) }
    LaunchedEffect(rescan) { if (Amp.tracks.isEmpty() || rescan > 0) Amp.scan(Environment.getExternalStorageDirectory()) }
    LaunchedEffect(Amp.playing) { while (Amp.playing) { Amp.pos = try { Amp.mp?.currentPosition ?: 0 } catch (e: Exception) { 0 }; delay(300) } }
    var showEq by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { while (true) { bars = if (Amp.vis != null && Amp.playing) Amp.spectrum else List(20) { if (Amp.playing) Random.nextFloat() * (1f - it * 0.02f) else 0.04f }; delay(90) } }
    val title = Amp.tracks.getOrNull(Amp.cur)?.nameWithoutExtension
    Column(Modifier.fillMaxSize().background(Color(0xFF2B2B3B))) {
        Box(Modifier.fillMaxWidth().background(Brush.horizontalGradient(listOf(Color(0xFF5A5A7A), Color(0xFF2A2A3A)))).padding(horizontal = 10.dp, vertical = 4.dp)) { T("W I N A M P", 11, Color(0xFFFFB900), b = true) }
        Row(Modifier.fillMaxWidth().padding(8.dp).background(Color.Black).padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.width(96.dp)) {
                Text(mmss(Amp.pos), color = LCD, fontSize = 28.sp, fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace)
                T(if (Amp.playing) "▶ ÇALIYOR" else "■ DURDU", 9, LCD)
            }
            Canvas(Modifier.weight(1f).height(44.dp)) {
                val w = size.width / bars.size
                bars.forEachIndexed { i, b ->
                    val h = size.height * b
                    drawRect(if (b > 0.75f) Color(0xFFFF4040) else if (b > 0.45f) Color(0xFFE0E000) else LCD, Offset(i * w + 1f, size.height - h), Size(w - 2f, h))
                }
            }
        }
        T(if (title != null) "${Amp.cur + 1}. $title  (${mmss(Amp.dur)})" else "Winamp — müzik seçin", 12, LCD, Modifier.padding(horizontal = 12.dp))
        Slider(if (Amp.dur > 0) Amp.pos.toFloat() / Amp.dur else 0f, { Amp.pos = (it * Amp.dur).toInt(); Amp.seek(Amp.pos) }, Modifier.fillMaxWidth().padding(horizontal = 8.dp),
            colors = SliderDefaults.colors(thumbColor = Color(0xFFFFB900), activeTrackColor = LCD))
        Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            listOf(Ic.skipPrev to { Amp.prev() }, (if (Amp.playing) Ic.pause else Ic.play) to { Amp.toggle() }, Ic.stop to { Amp.stop() }, Ic.skipNext to { Amp.next() }).forEach { (v, f) ->
                Box(Modifier.padding(2.dp).size(38.dp).background(Color(0xFF3F3F55)).border(1.dp, Color(0xFF6A6A88)).clickable { f() }, contentAlignment = Alignment.Center) { Ico(v, 20) }
            }
            Spacer(Modifier.width(6.dp))
            Box(Modifier.size(34.dp).background(if (Amp.shuffle) LCD else Color(0xFF3F3F55)).clickable { Amp.shuffle = !Amp.shuffle }, contentAlignment = Alignment.Center) { Ico(Ic.shuffle, 16, if (Amp.shuffle) Color.Black else Color.White) }
            Spacer(Modifier.width(4.dp))
            Box(Modifier.size(34.dp).background(if (Amp.repeat) LCD else Color(0xFF3F3F55)).clickable { Amp.repeat = !Amp.repeat }, contentAlignment = Alignment.Center) { Ico(Ic.repeat, 16, if (Amp.repeat) Color.Black else Color.White) }
            Slider(vol, { vol = it; am.setStreamVolume(AudioManager.STREAM_MUSIC, it.roundToInt(), 0) }, Modifier.weight(1f).padding(start = 6.dp), valueRange = 0f..max.toFloat(),
                colors = SliderDefaults.colors(thumbColor = Color(0xFFFFB900), activeTrackColor = LCD))
        }
        if (showEq) Column(Modifier.fillMaxWidth().background(Color(0xFF1E1E2C)).padding(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.background(if (Amp.eqOn) LCD else Color(0xFF3F3F55)).clickable { Amp.eqOn = !Amp.eqOn; Amp.applyEq(Amp.eq) }.padding(horizontal = 10.dp, vertical = 4.dp)) { T("EQ AÇIK", 11, if (Amp.eqOn) Color.Black else Color.White) }
                if (ctx.checkSelfPermission(android.Manifest.permission.RECORD_AUDIO) != android.content.pm.PackageManager.PERMISSION_GRANTED)
                    Box(Modifier.padding(start = 8.dp).clickable { req(ctx, android.Manifest.permission.RECORD_AUDIO) }.padding(6.dp)) { T("Gerçek spektrum için mikrofon izni ver", 10, Color(0xFFFFB900), lines = 2) }
            }
            Row(Modifier.fillMaxWidth()) {
                for (b in 0 until 5) Slider(Amp.eqLevels[b], { Amp.eqLevels[b] = it; Amp.applyEq(Amp.eq) }, Modifier.weight(1f), valueRange = -1f..1f,
                    colors = SliderDefaults.colors(thumbColor = Color(0xFFFFB900), activeTrackColor = LCD))
            }
            T("60 Hz   230 Hz   910 Hz   3,6 kHz   14 kHz", 9, GREY)
        }
        Row(Modifier.fillMaxWidth().background(Color(0xFF3A3A50)).padding(horizontal = 10.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            T("ÇALMA LİSTESİ (${Amp.tracks.size})", 11, Color(0xFFFFB900), Modifier.weight(1f), true)
            Box(Modifier.clickable { showEq = !showEq }.padding(6.dp)) { T("EQ", 11, LCD) }
            Box(Modifier.clickable { rescan++ }.padding(6.dp)) { T("Müzik ara", 11, LCD) }
        }
        Box(Modifier.weight(1f).fillMaxWidth().background(Color.Black)) {
            if (Amp.tracks.isEmpty()) T(if (Amp.scanning) "Müzikler aranıyor…" else "Müzik bulunamadı. Dosya Gezgini'nden bir müzik dosyası açın.", 12, LCD, Modifier.padding(12.dp), lines = 3)
            LazyColumn {
                items(Amp.tracks.size) { i ->
                    val f = Amp.tracks[i]
                    Row(Modifier.fillMaxWidth().clickable { Amp.play(i) }.padding(horizontal = 10.dp, vertical = 5.dp)) {
                        T("${i + 1}.", 12, if (i == Amp.cur) Color.White else LCD, Modifier.width(34.dp))
                        T(f.nameWithoutExtension, 12, if (i == Amp.cur) Color.White else LCD)
                    }
                }
            }
        }
    }
}

/* ---------- Fotoğraflar (Windows resim görüntüleyici) ---------- */
val IMG = setOf("jpg", "jpeg", "png", "webp", "gif", "bmp")

fun decode(f: File): ImageBitmap? = try {
    val o = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeFile(f.path, o)
    var s = 1
    while (o.outWidth / s > 2400 || o.outHeight / s > 2400) s *= 2
    val bm = BitmapFactory.decodeFile(f.path, BitmapFactory.Options().apply { inSampleSize = s })
    val deg = try {
        when (android.media.ExifInterface(f.path).getAttributeInt(android.media.ExifInterface.TAG_ORIENTATION, 1)) { 6 -> 90f; 3 -> 180f; 8 -> 270f; else -> 0f }
    } catch (e: Exception) { 0f }
    if (bm != null && deg != 0f) android.graphics.Bitmap.createBitmap(bm, 0, 0, bm.width, bm.height, android.graphics.Matrix().apply { postRotate(deg) }, true).asImageBitmap()
    else bm?.asImageBitmap()
} catch (e: Throwable) { null }

@Composable
fun PhotoViewer(f0: File) {
    val list = remember(f0) { f0.parentFile?.listFiles()?.filter { it.isFile && it.extension.lowercase() in IMG }?.sortedBy { it.name.lowercase() } ?: listOf(f0) }
    var idx by remember(f0) { mutableStateOf(list.indexOf(f0).coerceAtLeast(0)) }
    var zoom by remember { mutableStateOf(1f) }
    var rot by remember { mutableStateOf(0f) }
    var off by remember { mutableStateOf(Offset.Zero) }
    var show by remember { mutableStateOf(false) }
    val f = list.getOrElse(idx) { f0 }
    val bmp by produceState<ImageBitmap?>(null, f) { value = withContext(Dispatchers.IO) { decode(f) } }
    fun nav(d: Int) { idx = (idx + d + list.size) % list.size; zoom = 1f; rot = 0f; off = Offset.Zero }
    LaunchedEffect(show, idx) { if (show) { delay(3000); nav(1) } }
    Column(Modifier.fillMaxSize().background(Color.Black)) {
        T("${f.name}   (${idx + 1}/${list.size})", 12, GREY, Modifier.padding(8.dp))
        Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
            val b = bmp
            if (b == null) T("Yükleniyor…", 13, GREY) else Image(
                b, null,
                Modifier.fillMaxSize().graphicsLayer(scaleX = zoom, scaleY = zoom, rotationZ = rot, translationX = off.x, translationY = off.y)
                    .pointerInput(Unit) { detectTransformGestures { _, pan, z, _ -> zoom = (zoom * z).coerceIn(0.5f, 8f); off += pan } }
            )
        }
        Row(Modifier.fillMaxWidth().background(Color(0xFF1A1A1A)).horizontalScroll(rememberScrollState()).padding(4.dp), horizontalArrangement = Arrangement.Center) {
            Btn(Ic.back) { nav(-1) }; Btn(Ic.fwd) { nav(1) }; Btn(Ic.rotate) { rot += 90f }
            Btn(Ic.zoomIn) { zoom = (zoom * 1.25f).coerceAtMost(8f) }; Btn(Ic.zoomOut) { zoom = (zoom / 1.25f).coerceAtLeast(0.5f) }
            Btn(Ic.refresh) { zoom = 1f; rot = 0f; off = Offset.Zero }
            Box(Modifier.size(30.dp).background(if (show) Th.accent else Color.Transparent).clickable { show = !show }, contentAlignment = Alignment.Center) { Ico(Ic.slideshow, 16) }
        }
    }
}

/* ---------- Programlar ve Özellikler ---------- */
fun uninstall(ctx: Context, pkg: String) {
    try { ctx.startActivity(Intent(Intent.ACTION_DELETE, Uri.parse("package:$pkg")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) } catch (_: Exception) {}
}

@Composable
fun Programs(apps: List<App>, onReload: () -> Unit, narrow: Boolean) {
    val ctx = LocalContext.current
    val pm = ctx.packageManager
    var sel by remember { mutableStateOf<App?>(null) }
    var conf by remember { mutableStateOf<App?>(null) }
    val scope = rememberCoroutineScope()
    val info = remember(apps) { apps.associate { a -> a.pkg to try { pm.getPackageInfo(a.pkg, 0) } catch (e: Exception) { null } } }
    Column(Modifier.fillMaxSize()) {
        T("Denetim Masası › Programlar › Programlar ve Özellikler", 11, GREY, Modifier.padding(10.dp))
        T("Bir programı kaldırın veya değiştirin", 16, Color.White, Modifier.padding(horizontal = 10.dp))
        T("Bir programı kaldırmak için listeden seçin ve Kaldır'a tıklayın.", 11, GREY, Modifier.padding(horizontal = 10.dp, vertical = 4.dp), lines = 2)
        Row(Modifier.fillMaxWidth().background(PANEL)) {
            TxtBtn("Kaldır", sel != null) { val s = sel; if (s != null) { if (Root.has == true) conf = s else uninstall(ctx, s.pkg) } }
            TxtBtn("Yenile") { onReload() }
        }
        conf?.let { c ->
            Row(Modifier.fillMaxWidth().background(Color(0xFF3A3000)).padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                T("“${c.label}” kaldırılsın mı?", 12, Color(0xFFFFB900), Modifier.weight(1f))
                TxtBtn("Evet") { scope.launch { Root.su("pm uninstall " + c.pkg); onReload(); sel = null }; conf = null }
                TxtBtn("Hayır") { conf = null }
            }
        }
        Row(Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 6.dp)) {
            T("Ad", 11, GREY, Modifier.weight(1f))
            if (!narrow) { T("Yüklenme tarihi", 11, GREY, Modifier.width(100.dp)); T("Sürüm", 11, GREY, Modifier.width(80.dp)) }
            T("Boyut", 11, GREY, Modifier.width(64.dp))
        }
        LazyColumn(Modifier.weight(1f)) {
            items(apps) { a ->
                val pi = info[a.pkg]
                Row(
                    Modifier.fillMaxWidth().background(if (sel == a) Th.accent.copy(alpha = 0.35f) else Color.Transparent).clickable { sel = a }.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) { Image(a.icon, null, Modifier.size(20.dp)); Spacer(Modifier.width(8.dp)); T(a.label, 12) }
                    if (!narrow) {
                        T(pi?.let { SimpleDateFormat("dd.MM.yyyy", TR).format(Date(it.firstInstallTime)) } ?: "", 11, GREY, Modifier.width(100.dp))
                        T(pi?.versionName ?: "", 11, GREY, Modifier.width(80.dp))
                    }
                    T(pi?.applicationInfo?.sourceDir?.let { sz(File(it).length()) } ?: "", 11, GREY, Modifier.width(64.dp))
                }
            }
        }
        T("${apps.size} program yüklü", 11, GREY, Modifier.padding(8.dp))
    }
}

/* ---------- Kurulum sihirbazı ---------- */
fun doInstall(ctx: Context, apk: File) {
    try {
        if (Build.VERSION.SDK_INT >= 26 && !ctx.packageManager.canRequestPackageInstalls()) {
            ctx.startActivity(Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:" + ctx.packageName)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); return
        }
        val uri = FileProvider.getUriForFile(ctx, ctx.packageName + ".fp", apk)
        ctx.startActivity(Intent(Intent.ACTION_VIEW).setDataAndType(uri, "application/vnd.android.package-archive").addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK))
    } catch (_: Exception) {}
}

@Composable
fun Installer(apk: File) {
    val ctx = LocalContext.current
    val pm = ctx.packageManager
    val pi = remember(apk) { try { pm.getPackageArchiveInfo(apk.path, 0)?.also { it.applicationInfo?.sourceDir = apk.path; it.applicationInfo?.publicSourceDir = apk.path } } catch (e: Exception) { null } }
    val name = remember(pi) { pi?.applicationInfo?.let { pm.getApplicationLabel(it).toString() } ?: apk.nameWithoutExtension }
    val icon = remember(pi) { try { pi?.applicationInfo?.let { pm.getApplicationIcon(it).toBitmap(96, 96).asImageBitmap() } } catch (e: Exception) { null } }
    var step by remember { mutableStateOf(0) }
    var agree by remember { mutableStateOf(false) }
    var prog by remember { mutableStateOf(0f) }
    var rmsg by remember { mutableStateOf("") }
    var rok by remember { mutableStateOf(false) }
    LaunchedEffect(step) {
        if (step == 3) {
            if (Root.has == true) {
                var done = false; var res = ""
                launch { res = Root.su("pm install -r -d " + shq(apk.path) + " 2>&1"); done = true }
                while (!done) { delay(80); if (prog < 0.9f) prog += 0.01f }
                prog = 1f; rmsg = res.trim(); rok = res.contains("Success"); step = 4
            } else { while (prog < 1f) { delay(60); prog += 0.03f }; step = 4; doInstall(ctx, apk) }
        }
    }
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.weight(1f).fillMaxWidth()) {
            Column(Modifier.width(120.dp).fillMaxHeight().background(Brush.verticalGradient(listOf(Color(0xFF0063B1), Color(0xFF002A52)))).padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                if (icon != null) Image(icon, null, Modifier.size(56.dp)) else Ico(Ic.download, 48)
                Spacer(Modifier.height(10.dp)); T("Kurulum", 13, Color.White, b = true)
            }
            Column(Modifier.weight(1f).padding(16.dp).verticalScroll(rememberScrollState())) {
                when (step) {
                    0 -> {
                        T("$name Kurulum Sihirbazına Hoş Geldiniz", 16, lines = 3); Spacer(Modifier.height(10.dp))
                        T("Bu sihirbaz $name programını bilgisayarınıza kuracaktır. Devam etmek için İleri'ye tıklayın.", 12, GREY, lines = 4); Spacer(Modifier.height(12.dp))
                        T("Sürüm: ${pi?.versionName ?: "bilinmiyor"}", 12); T("Paket: ${pi?.packageName ?: apk.name}", 12, lines = 2); T("Boyut: ${sz(apk.length())}", 12)
                    }
                    1 -> {
                        T("Lisans Sözleşmesi", 16); Spacer(Modifier.height(8.dp))
                        Box(Modifier.fillMaxWidth().height(120.dp).background(Color(0xFF181818)).border(1.dp, LINE).padding(8.dp)) { T("Bu yazılım olduğu gibi sunulmaktadır. Kurulumdan doğan her türlü sorumluluk kullanıcıya aittir. Yazılımı yalnızca güvendiğiniz kaynaklardan kurun.", 11, GREY, lines = 8) }
                        Spacer(Modifier.height(8.dp))
                        Row(Modifier.clickable { agree = !agree }, verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.size(18.dp).border(1.dp, Color.White).background(if (agree) Th.accent else Color.Transparent), contentAlignment = Alignment.Center) { if (agree) Ico(Ic.check, 14) }
                            Spacer(Modifier.width(8.dp)); T("Sözleşmeyi kabul ediyorum", 12)
                        }
                    }
                    2 -> {
                        T("Kurulum Türü", 16); Spacer(Modifier.height(10.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) { Box(Modifier.size(14.dp).background(Th.accent)); Spacer(Modifier.width(8.dp)); T("Tam kurulum (önerilen)", 12) }
                        Spacer(Modifier.height(6.dp)); T("Hedef: Dahili depolama", 11, GREY); T("Kur'a tıklayarak kuruluma başlayın.", 11, GREY)
                    }
                    3 -> {
                        T("Kuruluyor…", 16); Spacer(Modifier.height(10.dp)); Bar(prog, 260.dp); Spacer(Modifier.height(6.dp))
                        T("%${(prog * 100).toInt().coerceAtMost(100)}  Dosyalar hazırlanıyor", 11, GREY)
                    }
                    else -> {
                        if (Root.has == true) {
                            T(if (rok) "Kurulum Tamamlandı" else "Kurulum Başarısız", 16); Spacer(Modifier.height(10.dp))
                            T(if (rok) "$name başarıyla kuruldu." else rmsg, 12, GREY, lines = 6)
                        } else {
                            T("Kurulum Tamamlanıyor", 16); Spacer(Modifier.height(10.dp))
                            T("Sistem yükleyicisi açıldı. Kurulumu orada onaylayın. Bilinmeyen kaynaklara izin istenirse izni verip tekrar deneyin.", 12, GREY, lines = 5)
                            Spacer(Modifier.height(10.dp)); TxtBtn("Tekrar dene") { doInstall(ctx, apk) }
                        }
                    }
                }
            }
        }
        Row(Modifier.fillMaxWidth().background(PANEL).padding(8.dp), horizontalArrangement = Arrangement.End) {
            TxtBtn("< Geri", step in 1..2) { step-- }
            TxtBtn(if (step == 2) "Kur" else "İleri >", step == 0 || (step == 1 && agree) || step == 2) { step++ }
            TxtBtn("İptal", step < 3) { step = 0; agree = false }
        }
    }
}
