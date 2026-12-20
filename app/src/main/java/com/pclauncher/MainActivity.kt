package com.pclauncher

import android.app.ActivityOptions
import android.content.BroadcastReceiver
import android.content.Context
import android.content.IntentFilter
import android.content.Intent
import android.graphics.Rect
import android.net.Uri
import android.net.wifi.WifiManager
import android.content.SharedPreferences
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import android.os.Environment
import android.webkit.MimeTypeMap
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.lazy.grid.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.core.graphics.drawable.toBitmap
import kotlinx.coroutines.delay
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val c = androidx.core.view.WindowCompat.getInsetsController(window, window.decorView)
        c.hide(androidx.core.view.WindowInsetsCompat.Type.statusBars())
        c.systemBarsBehavior = androidx.core.view.WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        if (Build.VERSION.SDK_INT >= 28) window.attributes.layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
        setContent { Launcher() }
    }
}

object Th {
    var accent by mutableStateOf(Color(0xFF0078D7))
    var scale by mutableStateOf(1f)
}

val BG = Color(0xFF1F1F1F)
val PANEL = Color(0xFF2B2B2B)
val LINE = Color(0x22FFFFFF)
val GREY = Color(0xFFAAAAAA)
val TR = Locale("tr", "TR")

class App(val label: String, val pkg: String, val icon: ImageBitmap, val intent: Intent)

@Composable
fun T(s: String, sz: Int = 13, c: Color = Color.White, m: Modifier = Modifier, b: Boolean = false, lines: Int = 1) =
    Text(s, color = c, fontSize = sz.sp, modifier = m, fontWeight = if (b) FontWeight.SemiBold else null, maxLines = lines, overflow = TextOverflow.Ellipsis)

@Composable
fun Ico(v: ImageVector, s: Int = 18, c: Color = Color.White, m: Modifier = Modifier) = Icon(v, null, m.size(s.dp), c)

@Composable
fun WinLogo(s: Int = 18, c: Color = Color.White) {
    Canvas(Modifier.size(s.dp)) {
        val g = size.width * 0.07f; val h = (size.width - g) / 2
        drawRect(c, Offset(0f, 0f), Size(h, h)); drawRect(c, Offset(h + g, 0f), Size(h, h))
        drawRect(c, Offset(0f, h + g), Size(h, h)); drawRect(c, Offset(h + g, h + g), Size(h, h))
    }
}

fun loadApps(ctx: Context): List<App> {
    val pm = ctx.packageManager
    val q = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
    return pm.queryIntentActivities(q, 0).map {
        val ai = it.activityInfo
        App(
            it.loadLabel(pm).toString(), ai.packageName, it.loadIcon(pm).toBitmap(96, 96).asImageBitmap(),
            Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER).setClassName(ai.packageName, ai.name)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_MULTIPLE_TASK)
        )
    }.filter { it.pkg != ctx.packageName }.sortedBy { it.label.lowercase(TR) }
}

fun launch(ctx: Context, a: App, n: Int) {
    val dm = ctx.resources.displayMetrics
    val w = (dm.widthPixels * 0.7).toInt(); val h = (dm.heightPixels * 0.72).toInt()
    val l = (dm.widthPixels - w) / 2 + n * 40; val t = 20 + n * 40
    try {
        ctx.startActivity(a.intent, ActivityOptions.makeBasic().setLaunchBounds(Rect(l, t, l + w, t + h)).toBundle())
    } catch (e: Exception) {
        try { ctx.startActivity(a.intent) } catch (_: Exception) {}
    }
}

fun openFile(ctx: Context, f: File) {
    try {
        val uri = FileProvider.getUriForFile(ctx, ctx.packageName + ".fp", f)
        val mime = MimeTypeMap.getSingleton().getMimeTypeFromExtension(f.extension.lowercase()) ?: "*/*"
        ctx.startActivity(Intent(Intent.ACTION_VIEW).setDataAndType(uri, mime).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK))
    } catch (_: Exception) {}
}

fun newItem(dir: File, base: String, folder: Boolean) {
    try {
        dir.mkdirs()
        val ext = if (folder) "" else ".txt"
        var f = File(dir, base + ext); var i = 1
        while (f.exists()) { i++; f = File(dir, "$base ($i)$ext") }
        if (folder) f.mkdir() else f.createNewFile()
    } catch (_: Exception) {}
}

val TITLES = mapOf(
    "files" to Triple(Ic.folder, "Dosya Gezgini", Color(0xFFFFD25A)),
    "settings" to Triple(Ic.settings, "Ayarlar", Color.White),
    "task" to Triple(Ic.chart, "Görev Yöneticisi", Color(0xFF4CC2FF)),
    "photo" to Triple(Ic.photos, "Fotoğraflar", Color(0xFF4CC2FF)),
    "amp" to Triple(Ic.eq, "Winamp", Color(0xFFFFB900)),
    "programs" to Triple(Ic.apps, "Programlar ve Özellikler", Color(0xFF4CC2FF)),
    "setup" to Triple(Ic.download, "Kurulum Sihirbazı", Color.White),
    "notepad" to Triple(Ic.doc, "Not Defteri", Color(0xFF4CC2FF)),
    "calc" to Triple(Ic.calc, "Hesap Makinesi", Color(0xFFB0C4DE)),
    "cmd" to Triple(Ic.terminal, "Komut İstemi", Color(0xFFCCCCCC)),
    "paint" to Triple(Ic.brush, "Paint", Color(0xFFE3008C)),
    "edge" to Triple(Ic.globe, "Microsoft Edge", Color(0xFF2D9CDB)),
    "bin" to Triple(Ic.delete, "Geri Dönüşüm Kutusu", Color(0xFFB8C4CE)),
    "webinst" to Triple(Ic.download, "Uygulama Yükleyici", Color(0xFFF2994A)),
    "web" to Triple(Ic.globe, "Web Uygulaması", Color(0xFF4CC2FF))
)
val WIN_IDS = listOf("files", "settings", "task", "edge", "notepad", "calc", "paint", "cmd", "amp", "programs", "bin", "webinst")
class Entry(val label: String, val app: App?, val id: String?)

fun ld(p: SharedPreferences, k: String): List<String> = (p.getString(k, "") ?: "").split("|").filter { it.isNotEmpty() }
fun sv(p: SharedPreferences, k: String, l: List<String>) { p.edit().putString(k, l.joinToString("|")).apply() }

@Composable
fun Launcher() {
    val ctx = LocalContext.current
    val prefs = remember { ctx.getSharedPreferences("pc", Context.MODE_PRIVATE) }
    var apps by remember { mutableStateOf(loadApps(ctx)) }
    val tbPins = remember { mutableStateListOf<String>().also { it.addAll(ld(prefs, "tb")) } }
    val deskApps = remember { mutableStateListOf<String>().also { it.addAll(ld(prefs, "dk")) } }
    val startPins = remember { mutableStateListOf<String>().also { l -> l.addAll(if (prefs.contains("sp")) ld(prefs, "sp") else apps.take(9).map { it.pkg }) } }
    val wins = remember { mutableStateListOf<String>() }
    val mins = remember { mutableStateListOf<String>() }
    var menu by remember { mutableStateOf(false) }
    var q by remember { mutableStateOf("") }
    var now by remember { mutableStateOf(Date()) }
    var n by remember { mutableStateOf(0) }
    var fly by remember { mutableStateOf<String?>(null) }
    var cpos by remember { mutableStateOf<Offset?>(null) }
    var clvl by remember { mutableStateOf("main") }
    var vsz by remember { mutableStateOf(44) }
    var sort by remember { mutableStateOf(0) }
    var dtick by remember { mutableStateOf(0) }
    var exStart by remember { mutableStateOf<File?>(null) }
    var setPage by remember { mutableStateOf<String?>(null) }
    var setSub by remember { mutableStateOf("Ekran") }
    var photoFile by remember { mutableStateOf<File?>(null) }
    var setupApk by remember { mutableStateOf<File?>(null) }
    var npFile by remember { mutableStateOf<File?>(null) }
    var appMenu by remember { mutableStateOf<Pair<App, String>?>(null) }
    var phase by remember { mutableStateOf("boot") }
    val webApps = remember { mutableStateListOf<String>().also { it.addAll(ld(prefs, "web")) } }
    var webOpen by remember { mutableStateOf<List<String>?>(null) }
    var power by remember { mutableStateOf(false) }
    var selDesk by remember { mutableStateOf<String?>(null) }
    val desk = remember { File(Environment.getExternalStorageDirectory(), "Desktop") }
    val wm = remember { ctx.applicationContext.getSystemService(Context.WIFI_SERVICE) as WifiManager }
    val wifiOn = remember(now) { try { wm.isWifiEnabled } catch (e: Exception) { false } }
    LaunchedEffect(Unit) { while (true) { now = Date(); delay(15000) } }
    LaunchedEffect(Unit) { Root.init() }
    LaunchedEffect(phase) { if (phase == "boot") { delay(2200); phase = "lock" } }
    LaunchedEffect(Unit) { Profile.name = prefs.getString("user_name", "ishak") ?: "ishak"; Profile.device = prefs.getString("device_name", "") ?: "" }
    LaunchedEffect(phase) {
        if (phase == "desk" && prefs.getBoolean("upd_auto", true) && System.currentTimeMillis() - Upd.lastCheck > 6 * 3600_000L) Upd.check(ctx)
    }
    DisposableEffect(Unit) {
        val r = object : BroadcastReceiver() { override fun onReceive(c: Context?, i: Intent?) { apps = loadApps(ctx) } }
        val f = IntentFilter(Intent.ACTION_PACKAGE_ADDED).apply { addAction(Intent.ACTION_PACKAGE_REMOVED); addDataScheme("package") }
        ContextCompat.registerReceiver(ctx, r, f, ContextCompat.RECEIVER_NOT_EXPORTED)
        onDispose { try { ctx.unregisterReceiver(r) } catch (_: Exception) {} }
    }
    val dfiles = remember(dtick, sort) {
        try {
            desk.mkdirs()
            val l = desk.listFiles()?.toList() ?: emptyList()
            when (sort) { 0 -> l.sortedBy { it.name.lowercase() }; 1 -> l.sortedBy { if (it.isDirectory) "" else it.extension }; else -> l.sortedByDescending { it.lastModified() } }
        } catch (e: Exception) { emptyList<File>() }
    }
    val openWin = { id: String -> mins.remove(id); wins.remove(id); wins.add(id); menu = false; q = ""; fly = null; cpos = null; power = false }
    val openAny: (File) -> Unit = { f ->
        when (f.extension.lowercase()) {
            "jpg", "jpeg", "png", "webp", "gif", "bmp" -> { photoFile = f; openWin("photo") }
            "mp3", "wav", "flac", "m4a", "ogg", "aac" -> { Amp.playFile(f); openWin("amp") }
            "apk" -> { setupApk = f; openWin("setup") }
            "txt", "md", "log", "json", "xml", "csv", "ini" -> { npFile = f; openWin("notepad") }
            else -> openFile(ctx, f)
        }
    }
    val base = LocalDensity.current
    CompositionLocalProvider(LocalDensity provides Density(base.density * Th.scale, base.fontScale)) {
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val narrow = maxWidth < 600.dp
            val dens = LocalDensity.current.density
            val mw = constraints.maxWidth.toFloat(); val mh = constraints.maxHeight.toFloat()
            BackHandler(menu || fly != null || cpos != null || appMenu != null || power) { menu = false; fly = null; cpos = null; appMenu = null; power = false }
            if (phase == "desk") Column(Modifier.fillMaxSize()) {
                Box(
                    Modifier.weight(1f).fillMaxWidth().pointerInput(Unit) {
                        detectTapGestures(
                            onTap = { menu = false; fly = null; cpos = null; appMenu = null; power = false; selDesk = null },
                            onLongPress = { p -> cpos = p; clvl = "main"; menu = false; fly = null; selDesk = null }
                        )
                    }
                ) {
                    LazyVerticalGrid(GridCells.Adaptive((vsz + 44).dp), Modifier.fillMaxSize().padding(6.dp)) {
                        item { DeskIcon("Bu Bilgisayar", selDesk == "pc", { selDesk = "pc" }, { exStart = null; openWin("files") }) { PcIcon(vsz) } }
                        item { DeskIcon("Geri Dönüşüm Kutusu", selDesk == "bin", { selDesk = "bin" }, { openWin("bin") }) { BinIcon(vsz) } }
                        item { DeskIcon("UiYükleyici", selDesk == "webinst", { selDesk = "webinst" }, { openWin("webinst") }) { WithArrow { Ico(Ic.download, vsz, Color(0xFFF2994A)) } } }
                        items(webApps.toList()) { e ->
                            val p = e.split("~")
                            if (p.size >= 3 && p[2] == "1") {
                                val nm = Uri.decode(p[0])
                                DeskIcon(nm, selDesk == e, { selDesk = e }, { webOpen = p; openWin("web") }) { WithArrow { Ico(Ic.globe, vsz, Color(0xFF4CC2FF)) } }
                            }
                        }
                        items(deskApps.toList()) { pkg ->
                            val a = apps.firstOrNull { it.pkg == pkg }
                            if (a != null) DeskIcon(a.label, selDesk == pkg, { selDesk = pkg }, { launch(ctx, a, n++ % 5) }) { WithArrow { Image(a.icon, null, Modifier.size(vsz.dp)) } }
                        }
                        items(dfiles) { f ->
                            val (v, c) = fileVec(f)
                            DeskIcon(f.name, selDesk == f.path, { selDesk = f.path }, { if (f.isDirectory) { exStart = f; openWin("files") } else openAny(f) }) {
                                if (f.isDirectory) FolderIcon(vsz) else Ico(v, vsz, c)
                            }
                        }
                    }
                    wins.toList().forEach { id ->
                        key(id, when (id) { "files" -> exStart; "settings" -> "$setPage/$setSub"; "photo" -> photoFile; "setup" -> setupApk; "notepad" -> npFile; "web" -> webOpen; else -> null }) {
                            val (ic, ti, tint) = TITLES[id]!!
                            val title = if (id == "web") Uri.decode(webOpen?.getOrNull(0) ?: "") else ti
                            val ww = when (id) { "amp" -> 400; "setup" -> 620; "webinst" -> 760; "calc" -> 380; "cmd" -> 760; "notepad" -> 720; else -> 900 }
                            val hh = when (id) { "amp" -> 620; "webinst" -> 420; "calc" -> 640; "cmd" -> 440; "notepad" -> 520; else -> 560 }
                            Window(ic, tint, title, wins.lastOrNull() == id, id in mins, narrow, ww, hh,
                                { if (wins.lastOrNull() != id) { wins.remove(id); wins.add(id) } },
                                { mins.add(id) }, { wins.remove(id); mins.remove(id) }) {
                                when (id) {
                                    "files" -> Explorer(exStart, narrow) { openAny(it) }
                                    "settings" -> SettingsApp(apps, narrow, setPage, setSub) { openWin("programs") }
                                    "photo" -> photoFile?.let { PhotoViewer(it) }
                                    "amp" -> Winamp()
                                    "programs" -> Programs(apps, { apps = loadApps(ctx) }, narrow)
                                    "setup" -> setupApk?.let { Installer(it) }
                                    "notepad" -> Notepad(npFile)
                                    "calc" -> Calculator()
                                    "cmd" -> Cmd()
                                    "paint" -> PaintApp()
                                    "bin" -> RecycleBin()
                                    "edge" -> Edge()
                                    "webinst" -> WebInstaller { nm, url, sc ->
                                        webApps.add(Uri.encode(nm) + "~" + Uri.encode(url) + "~" + (if (sc) "1" else "0")); sv(prefs, "web", webApps)
                                    }
                                    "web" -> webOpen?.let { Edge(Uri.decode(it[1]), false) }
                                    else -> TaskMgr(apps, narrow)
                                }
                            }
                        }
                    }
                    if (menu) StartMenu(apps, startPins.toList(), q, narrow, { q = it }, { a -> launch(ctx, a, n++ % 5); menu = false; q = "" }, { a -> appMenu = a to "start" }, openWin) { power = true }
                    fly?.let { k -> Flyout(k, apps, { id -> openWin(id) }) { fly = it } }
                    if (Upd.available && !Upd.dismissed) UpdateToast(
                        { setPage = "Bilgisayar Güncellemesi"; openWin("settings"); Upd.dismissed = true }, { Upd.dismissed = true }
                    )
                    cpos?.let { p ->
                        val cp = Offset(p.x.coerceIn(0f, (mw - 220 * dens).coerceAtLeast(0f)), p.y.coerceIn(0f, (mh - 330 * dens).coerceAtLeast(0f)))
                        DeskMenu(cp, clvl, Clip.file != null, { clvl = it }) { a ->
                            when {
                                a.startsWith("v") -> vsz = a.drop(1).toInt()
                                a.startsWith("s") -> sort = a.drop(1).toInt()
                                a == "ref" -> dtick++
                                a == "paste" -> { desk.mkdirs(); Clip.paste(desk); dtick++ }
                                a == "nf" -> { newItem(desk, "Yeni klasör", true); dtick++ }
                                a == "nt" -> { newItem(desk, "Yeni Metin Belgesi", false); dtick++ }
                                a == "disp" -> { setPage = "Sistem"; setSub = "Ekran"; openWin("settings") }
                                a == "pers" -> { setPage = "Kişiselleştirme"; setSub = "Ekran"; openWin("settings") }
                            }
                            cpos = null
                        }
                    }
                    appMenu?.let { (a, _) ->
                        Box(Modifier.fillMaxSize().clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { appMenu = null })
                        AppMenu(a, a.pkg in startPins, a.pkg in tbPins, a.pkg in deskApps) { act ->
                            when (act) {
                                "sp" -> { if (a.pkg in startPins) startPins.remove(a.pkg) else startPins.add(a.pkg); sv(prefs, "sp", startPins) }
                                "tb" -> { if (a.pkg in tbPins) tbPins.remove(a.pkg) else tbPins.add(a.pkg); sv(prefs, "tb", tbPins) }
                                "dk" -> { if (a.pkg in deskApps) deskApps.remove(a.pkg) else deskApps.add(a.pkg); sv(prefs, "dk", deskApps) }
                                "open" -> launch(ctx, a, n++ % 5)
                                "un" -> uninstall(ctx, a.pkg)
                            }
                            appMenu = null; menu = false
                        }
                    }
                    if (power) {
                        Box(Modifier.fillMaxSize().clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { power = false })
                        Column(Modifier.align(Alignment.BottomStart).padding(start = 50.dp, bottom = 8.dp).width(190.dp).background(Color(0xF2262626)).border(1.dp, LINE)) {
                            listOf("Uyku" to "off", "Kapat" to "off", "Yeniden başlat" to "boot", "Kilitle" to "lock").forEach { (t, ph) ->
                                Box(Modifier.fillMaxWidth().clickable {
                                    power = false; menu = false; fly = null
                                    if (ph != "lock") { wins.clear(); mins.clear() }
                                    phase = ph
                                }.padding(horizontal = 16.dp, vertical = 11.dp)) { T(t, 13) }
                            }
                        }
                    }
                }
                Taskbar(narrow, now, menu, wins, mins, wifiOn, Notifs.items.size, fly,
                    { menu = !menu; fly = null }, { menu = true; fly = null },
                    { id -> if (id in wins && id !in mins && wins.lastOrNull() == id) mins.add(id) else openWin(id) },
                    { k -> fly = if (fly == k) null else k; menu = false },
                    tbPins.mapNotNull { p -> apps.firstOrNull { it.pkg == p } }, { a -> launch(ctx, a, n++ % 5) }, { a -> appMenu = a to "tb" })
            }
            when (phase) {
                "boot" -> BootScreen()
                "lock" -> LockScreen(now) { phase = "login" }
                "login" -> LoginScreen({ phase = "desk" }) { phase = "off" }
                "off" -> Box(Modifier.fillMaxSize().background(Color.Black).clickable { phase = "boot" })
            }
        }
    }
}

@Composable
fun DeskIcon(name: String, sel: Boolean, onSel: () -> Unit, onOpen: () -> Unit, icon: @Composable () -> Unit) {
    Column(
        Modifier.padding(2.dp).background(if (sel) Color(0x553399FF) else Color.Transparent).border(1.dp, if (sel) Color(0x993399FF) else Color.Transparent)
            .clickable { if (sel) onOpen() else onSel() }.padding(4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        icon(); Spacer(Modifier.height(4.dp))
        Text(name, color = Color.White, fontSize = 11.sp, maxLines = 2, overflow = TextOverflow.Ellipsis, style = TextStyle(shadow = Shadow(Color.Black, Offset(1f, 1f), 4f)))
    }
}

@Composable
fun BoxScope.DeskMenu(p: Offset, lvl: String, canPaste: Boolean, onLvl: (String) -> Unit, onAct: (String) -> Unit) {
    val items: List<Pair<String, String>> = when (lvl) {
        "view" -> listOf("Büyük simgeler" to "v56", "Orta boyutlu simgeler" to "v40", "Küçük simgeler" to "v28", "‹  Geri" to "<")
        "sort" -> listOf("Ad" to "s0", "Öğe türü" to "s1", "Değiştirilme tarihi" to "s2", "‹  Geri" to "<")
        "new" -> listOf("Klasör" to "nf", "Metin Belgesi" to "nt", "‹  Geri" to "<")
        else -> listOf("Görünüm   ›" to ">view", "Sırala   ›" to ">sort", "Yenile" to "ref", "Yapıştır" to (if (canPaste) "paste" else "-"), "Yeni   ›" to ">new", "Ekran ayarları" to "disp", "Kişiselleştir" to "pers")
    }
    Column(
        Modifier.offset { IntOffset(p.x.roundToInt(), p.y.roundToInt()) }.width(210.dp).background(Color(0xF2262626)).border(1.dp, LINE).padding(vertical = 4.dp)
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { }
    ) {
        items.forEach { (t, a) ->
            Box(Modifier.fillMaxWidth().clickable(enabled = a != "-") {
                if (a.startsWith(">")) onLvl(a.drop(1)) else if (a == "<") onLvl("main") else onAct(a)
            }.padding(horizontal = 16.dp, vertical = 9.dp)) { T(t, 13, if (a == "-") GREY else Color.White) }
        }
    }
}

@Composable
fun BoxScope.Window(icon: ImageVector, tint: Color, title: String, front: Boolean, hidden: Boolean, narrow: Boolean, w: Int, h: Int,
                    onFocus: () -> Unit, onMin: () -> Unit, onClose: () -> Unit, content: @Composable () -> Unit) {
    var off by remember { mutableStateOf(Offset.Zero) }
    var max by remember { mutableStateOf(narrow) }
    if (hidden) return
    val pos = if (max) Modifier.fillMaxSize() else Modifier.align(Alignment.Center)
        .offset { IntOffset(off.x.roundToInt(), off.y.roundToInt()) }
        .fillMaxWidth(0.9f).widthIn(max = w.dp).fillMaxHeight(0.94f).heightIn(max = h.dp)
    Column(
        pos.clip(RoundedCornerShape(if (max) 0.dp else 12.dp)).background(BG).border(1.dp, if (front) Color(0x55FFFFFF) else LINE, RoundedCornerShape(if (max) 0.dp else 12.dp)).pointerInput(front) {
            awaitPointerEventScope { while (true) { awaitPointerEvent(PointerEventPass.Initial); if (!front) onFocus() } }
        }
    ) {
        Row(
            Modifier.fillMaxWidth().height(32.dp).pointerInput(max) { if (!max) detectDragGestures { c, d -> c.consume(); off += d } }.padding(start = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Ico(icon, 15, tint); Spacer(Modifier.width(8.dp)); T(title, 12, m = Modifier.weight(1f))
            listOf(Ic.min to onMin, Ic.square to { max = !max }, Ic.close to onClose).forEach { (g, f) ->
                Box(Modifier.width(44.dp).fillMaxHeight().clickable { f() }, contentAlignment = Alignment.Center) { Ico(g, 14) }
            }
        }
        Box(Modifier.weight(1f).fillMaxWidth()) { content() }
    }
}

@Composable
fun TbItem(selected: Boolean, w: Dp, onClick: () -> Unit, indicator: Dp = 0.dp, content: @Composable BoxScope.() -> Unit) {
    Box(
        Modifier.padding(horizontal = 1.dp, vertical = 4.dp).width(w).fillMaxHeight().clip(RoundedCornerShape(6.dp))
            .background(if (selected) Color(0x22FFFFFF) else Color.Transparent).clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        content()
        if (indicator > 0.dp) Box(Modifier.align(Alignment.BottomCenter).padding(bottom = 2.dp).width(indicator).height(3.dp).clip(RoundedCornerShape(2.dp)).background(Th.accent))
    }
}

@Composable
fun Taskbar(narrow: Boolean, now: Date, menu: Boolean, wins: List<String>, mins: List<String>, wifiOn: Boolean, nCount: Int, fly: String?,
            onStart: () -> Unit, onSearch: () -> Unit, onPin: (String) -> Unit, onFly: (String) -> Unit,
            tbApps: List<App>, onTbApp: (App) -> Unit, onTbLong: (App) -> Unit) {
    val bw = if (narrow) 38.dp else 46.dp
    Row(Modifier.fillMaxWidth().height(46.dp).background(Color(0xF21B2026)), verticalAlignment = Alignment.CenterVertically) {
        if (!narrow) Box(Modifier.padding(start = 12.dp, end = 4.dp).width(36.dp), contentAlignment = Alignment.Center) { SnapGlyph() }
        Box(Modifier.weight(1f).fillMaxHeight(), contentAlignment = Alignment.Center) {
            Row(Modifier.fillMaxHeight().horizontalScroll(rememberScrollState()), verticalAlignment = Alignment.CenterVertically) {
                TbItem(menu, bw, onStart) { WinLogo(20, Color(0xFF4CC2FF)) }
                if (narrow) TbItem(false, bw, onSearch) { Ico(Ic.search, 20) }
                else Row(
                    Modifier.padding(horizontal = 4.dp, vertical = 6.dp).width(170.dp).fillMaxHeight().clip(RoundedCornerShape(18.dp))
                        .background(Color(0x22FFFFFF)).clickable { onSearch() }.padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) { Ico(Ic.search, 16); Spacer(Modifier.width(8.dp)); T("Ara", 13, m = Modifier.weight(1f)); WeatherGlyph() }
                val fixed = listOf("files", "settings", "task")
                (fixed + wins.filter { it !in fixed }).forEach { id ->
                    val on = id in wins
                    val (v, _, tint) = TITLES[id]!!
                    TbItem(on && id !in mins, bw, { onPin(id) }, if (on) (if (id in mins) 8.dp else 16.dp) else 0.dp) {
                        if (id == "files") FolderIcon(24, true) else Ico(v, 22, tint)
                    }
                }
                tbApps.forEach { a ->
                    Box(Modifier.width(bw).fillMaxHeight().pointerInput(a) { detectTapGestures(onTap = { onTbApp(a) }, onLongPress = { onTbLong(a) }) }, contentAlignment = Alignment.Center) { Image(a.icon, null, Modifier.size(24.dp)) }
                }
            }
        }
        Row(
            Modifier.padding(vertical = 5.dp).clip(RoundedCornerShape(8.dp)).background(if (fly == "qs") Color(0x33FFFFFF) else Color(0x0FFFFFFF))
                .clickable { onFly("qs") }.fillMaxHeight().padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(if (narrow) 8.dp else 12.dp)
        ) {
            if (!narrow) Ico(Ic.up, 16)
            Ico(if (wifiOn) Ic.wifi else Ic.signal, 16); Ico(Ic.vol, 16); Ico(Ic.battery, 16)
        }
        Column(Modifier.clickable { onFly("clock") }.padding(horizontal = 8.dp), horizontalAlignment = Alignment.End) {
            T(SimpleDateFormat("HH:mm", TR).format(now), 12)
            T(SimpleDateFormat("dd.MM.yyyy", TR).format(now), 11)
        }
        Box(Modifier.width(if (narrow) 34.dp else 40.dp).fillMaxHeight().background(if (fly == "notif") Color(0x33FFFFFF) else Color.Transparent).clickable { onFly("notif") }, contentAlignment = Alignment.Center) {
            Ico(Ic.bell, 20)
            if (nCount > 0) Box(Modifier.align(Alignment.TopEnd).padding(top = 6.dp, end = 4.dp).size(14.dp).clip(CircleShape).background(Th.accent), contentAlignment = Alignment.Center) { T("$nCount", 8) }
        }
    }
}

@Composable
fun SearchField(q: String, onQ: (String) -> Unit) {
    Row(Modifier.padding(10.dp).fillMaxWidth().height(36.dp).background(Color(0xFF3A3A3A)).padding(horizontal = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        Ico(Ic.search, 16, GREY); Spacer(Modifier.width(8.dp))
        Box(Modifier.weight(1f)) {
            if (q.isEmpty()) T("Aramak için buraya yazın", 12, GREY)
            BasicTextField(q, onQ, singleLine = true, textStyle = TextStyle(color = Color.White, fontSize = 12.sp), cursorBrush = SolidColor(Color.White))
        }
    }
}

@Composable
fun AppList(entries: List<Entry>, mod: Modifier, onApp: (App) -> Unit, onWin: (String) -> Unit, onLong: (App) -> Unit) {
    val groups = entries.groupBy { val c = it.label.first().uppercaseChar(); if (c.isLetter()) c else '#' }.toSortedMap()
    LazyColumn(mod) {
        groups.forEach { (letter, grp) ->
            item { T(letter.toString(), 13, Color.White, Modifier.padding(start = 14.dp, top = 8.dp, bottom = 4.dp), true) }
            items(grp) { e ->
                val a = e.app
                Row(
                    Modifier.fillMaxWidth().pointerInput(e) { detectTapGestures(onTap = { if (a != null) onApp(a) else onWin(e.id!!) }, onLongPress = { if (a != null) onLong(a) }) }.padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (a != null) Image(a.icon, null, Modifier.size(24.dp))
                    else if (e.id == "files") FolderIcon(24, true)
                    else { val (v, _, tint) = TITLES[e.id]!!; Ico(v, 24, tint) }
                    Spacer(Modifier.width(12.dp)); T(e.label, 13)
                }
            }
        }
    }
}

@Composable
fun Tiles(apps: List<App>, pins: List<String>, mod: Modifier, onOpen: (String) -> Unit, onApp: (App) -> Unit, onLong: (App) -> Unit) {
    Column(mod.padding(horizontal = 10.dp, vertical = 10.dp)) {
        T("Sabitlenmiş", 14, Color.White, Modifier.padding(start = 2.dp, bottom = 8.dp), true)
        LazyVerticalGrid(GridCells.Fixed(3)) {
            items(WIN_IDS) { id ->
                val (v, t, tint) = TITLES[id]!!
                Box(Modifier.padding(2.dp).aspectRatio(1f).background(Th.accent).clickable { onOpen(id) }.padding(8.dp)) {
                    if (id == "files") Box(Modifier.align(Alignment.Center)) { FolderIcon(36, true) } else Ico(v, 34, if (id == "settings") Color.White else tint, Modifier.align(Alignment.Center))
                    T(t, 10, m = Modifier.align(Alignment.BottomStart))
                }
            }
            items(pins.mapNotNull { p -> apps.firstOrNull { it.pkg == p } }) { a ->
                Box(Modifier.padding(2.dp).aspectRatio(1f).background(Th.accent).pointerInput(a) { detectTapGestures(onTap = { onApp(a) }, onLongPress = { onLong(a) }) }.padding(8.dp)) {
                    Image(a.icon, null, Modifier.size(34.dp).align(Alignment.Center)); T(a.label, 10, m = Modifier.align(Alignment.BottomStart))
                }
            }
        }
    }
}

@Composable
fun BoxScope.StartMenu(apps: List<App>, pins: List<String>, q: String, narrow: Boolean, onQ: (String) -> Unit, onApp: (App) -> Unit, onLong: (App) -> Unit, onOpen: (String) -> Unit, onClose: () -> Unit) {
    var tab by remember { mutableStateOf(0) }
    val entries = (apps.map { Entry(it.label, it, null) } + WIN_IDS.map { Entry(TITLES[it]!!.second, null, it) })
        .filter { it.label.contains(q, true) }.sortedBy { it.label.lowercase(TR) }
    Row(
        Modifier.align(Alignment.BottomStart).fillMaxHeight(if (narrow) 0.92f else 0.86f).widthIn(max = 700.dp).fillMaxWidth()
            .background(Color(0xF21F1F1F)).clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { }
    ) {
        Column(Modifier.width(46.dp).fillMaxHeight().background(Color(0x66000000)), verticalArrangement = Arrangement.SpaceBetween) {
            Box(Modifier.size(46.dp), contentAlignment = Alignment.Center) { Ico(Ic.menu, 18) }
            Column {
                listOf(Ic.person to "", Ic.doc to "files", Ic.image to "files", Ic.settings to "settings", Ic.power to "close").forEach { (g, id) ->
                    Box(Modifier.size(46.dp).clickable { if (id == "close") onClose() else if (id.isNotEmpty()) onOpen(id) }, contentAlignment = Alignment.Center) { Ico(g, 18) }
                }
            }
        }
        if (narrow) Column(Modifier.weight(1f).fillMaxHeight()) {
            SearchField(q, onQ)
            if (q.isEmpty()) Row {
                listOf("Uygulamalar", "Kutucuklar").forEachIndexed { i, t ->
                    Box(Modifier.weight(1f).background(if (tab == i) Color(0x22FFFFFF) else Color.Transparent).clickable { tab = i }.padding(10.dp), contentAlignment = Alignment.Center) { T(t, 12) }
                }
            }
            if (tab == 0 || q.isNotEmpty()) AppList(entries, Modifier.weight(1f), onApp, onOpen, onLong) else Tiles(apps, pins, Modifier.weight(1f), onOpen, onApp, onLong)
        } else {
            Column(Modifier.width(260.dp).fillMaxHeight()) { SearchField(q, onQ); AppList(entries, Modifier.weight(1f), onApp, onOpen, onLong) }
            if (q.isEmpty()) Tiles(apps, pins, Modifier.weight(1f), onOpen, onApp, onLong)
        }
    }
}

@Composable
fun BoxScope.AppMenu(a: App, onStart: Boolean, onTb: Boolean, onDesk: Boolean, onAct: (String) -> Unit) {
    Column(
        Modifier.align(Alignment.Center).width(250.dp).background(Color(0xF2262626)).border(1.dp, LINE).padding(vertical = 4.dp)
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { }
    ) {
        Row(Modifier.padding(horizontal = 14.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) { Image(a.icon, null, Modifier.size(26.dp)); Spacer(Modifier.width(10.dp)); T(a.label, 13, b = true) }
        listOf(
            "Aç" to "open",
            (if (onStart) "Başlangıçtan kaldır" else "Başlangıca sabitle") to "sp",
            (if (onTb) "Görev çubuğundan kaldır" else "Görev çubuğuna sabitle") to "tb",
            (if (onDesk) "Masaüstünden kaldır" else "Masaüstüne ekle") to "dk",
            "Kaldır" to "un"
        ).forEach { (t, k) -> Box(Modifier.fillMaxWidth().clickable { onAct(k) }.padding(horizontal = 14.dp, vertical = 10.dp)) { T(t, 13) } }
    }
}
