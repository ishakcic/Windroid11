package com.pclauncher

import android.net.Uri
import android.os.Build
import android.os.Environment
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.*
import androidx.compose.ui.viewinterop.AndroidView
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.net.Inet4Address
import java.net.NetworkInterface
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/* ---------------- Not Defteri ---------------- */
@Composable
fun NpBtn(t: String, onClick: () -> Unit) { Box(Modifier.clickable { onClick() }.padding(horizontal = 12.dp, vertical = 8.dp)) { T(t, 12, Color.Black) } }

@Composable
fun Notepad(start: File?) {
    val docs = remember { File(Environment.getExternalStorageDirectory(), "Documents") }
    var file by remember { mutableStateOf(start) }
    var text by remember { mutableStateOf(try { start?.readText() ?: "" } catch (e: Exception) { "" }) }
    var msg by remember { mutableStateOf("") }
    var list by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxSize().background(Color.White)) {
        Row(Modifier.fillMaxWidth().background(Color(0xFFF0F0F0)).horizontalScroll(rememberScrollState())) {
            NpBtn("Yeni") { file = null; text = ""; msg = "" }
            NpBtn("Aç") { list = !list }
            NpBtn("Kaydet") {
                try {
                    docs.mkdirs()
                    var f = file
                    if (f == null) { var t = File(docs, "Başlıksız.txt"); var i = 1; while (t.exists()) { i++; t = File(docs, "Başlıksız ($i).txt") }; f = t }
                    f.writeText(text); file = f; msg = "Kaydedildi"
                } catch (e: Exception) { msg = "Kaydedilemedi" }
            }
        }
        if (list) LazyColumn(Modifier.heightIn(max = 160.dp).fillMaxWidth().background(Color(0xFFEAEAEA))) {
            items(docs.listFiles()?.filter { it.isFile && it.extension.lowercase() in setOf("txt", "md", "log") } ?: emptyList()) { f ->
                Box(Modifier.fillMaxWidth().clickable { file = f; text = try { f.readText() } catch (e: Exception) { "" }; list = false }.padding(8.dp)) { T(f.name, 12, Color.Black) }
            }
        }
        BasicTextField(text, { text = it }, Modifier.weight(1f).fillMaxWidth().padding(8.dp), textStyle = TextStyle(color = Color.Black, fontSize = 14.sp, fontFamily = FontFamily.Monospace))
        T((file?.name ?: "Başlıksız") + "   |   ${text.length} karakter   " + msg, 11, Color.Gray, Modifier.background(Color(0xFFF0F0F0)).fillMaxWidth().padding(6.dp))
    }
}

/* ---------------- Hesap Makinesi ---------------- */
@Composable
fun Calculator() {
    var cur by remember { mutableStateOf("0") }
    var acc by remember { mutableStateOf<Double?>(null) }
    var op by remember { mutableStateOf<String?>(null) }
    var fresh by remember { mutableStateOf(true) }
    var hist by remember { mutableStateOf("") }
    fun fmt(d: Double): String = if (d.isNaN() || d.isInfinite()) "Tanımsız" else String.format(Locale.US, "%.10f", d).trimEnd('0').trimEnd('.').replace('.', ',')
    fun v(): Double = cur.replace(',', '.').toDoubleOrNull() ?: 0.0
    fun calc(a: Double, b: Double, o: String): Double = when (o) { "+" -> a + b; "−" -> a - b; "×" -> a * b; else -> if (b == 0.0) Double.NaN else a / b }
    fun press(k: String) {
        when (k) {
            in listOf("0", "1", "2", "3", "4", "5", "6", "7", "8", "9") -> { cur = if (fresh || cur == "0") k else cur + k; fresh = false }
            "," -> { if (fresh) cur = "0"; if (!cur.contains(',')) cur += ","; fresh = false }
            "CE" -> { cur = "0"; fresh = true }
            "C" -> { cur = "0"; acc = null; op = null; hist = ""; fresh = true }
            "⌫" -> { cur = if (cur.length > 1) cur.dropLast(1) else "0" }
            "±" -> { cur = fmt(-v()) }
            "1/x" -> { cur = fmt(1.0 / v()); fresh = true }
            "x²" -> { cur = fmt(v() * v()); fresh = true }
            "√x" -> { cur = fmt(Math.sqrt(v())); fresh = true }
            "%" -> { cur = fmt((acc ?: 0.0) * v() / 100.0); fresh = true }
            "=" -> {
                val o = op; val a = acc
                if (o != null && a != null) { val b = v(); hist = fmt(a) + " " + o + " " + fmt(b) + " ="; cur = fmt(calc(a, b, o)); acc = null; op = null; fresh = true }
            }
            else -> {
                val o = op; val a = acc
                if (o != null && a != null && !fresh) { val r = calc(a, v(), o); acc = r; cur = fmt(r) } else acc = v()
                op = k; fresh = true; hist = fmt(acc ?: 0.0) + " " + k
            }
        }
    }
    val keys = listOf(listOf("%", "CE", "C", "⌫"), listOf("1/x", "x²", "√x", "÷"), listOf("7", "8", "9", "×"), listOf("4", "5", "6", "−"), listOf("1", "2", "3", "+"), listOf("±", "0", ",", "="))
    Column(Modifier.fillMaxSize().background(Color(0xFF202020))) {
        T("Standart", 14, Color.White, Modifier.padding(12.dp), true)
        Box(Modifier.fillMaxWidth().padding(horizontal = 12.dp), contentAlignment = Alignment.CenterEnd) { T(hist, 12, GREY) }
        Box(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp), contentAlignment = Alignment.CenterEnd) { T(cur, if (cur.length > 12) 26 else 40) }
        Column(Modifier.weight(1f).padding(2.dp)) {
            keys.forEach { row ->
                Row(Modifier.weight(1f).fillMaxWidth()) {
                    row.forEach { k ->
                        val digit = k.length == 1 && (k[0].isDigit() || k == ",")
                        Box(
                            Modifier.weight(1f).fillMaxHeight().padding(1.dp).background(if (k == "=") Th.accent else if (digit && k != ",") Color(0xFF3B3B3B) else Color(0xFF323232)).clickable { press(k) },
                            contentAlignment = Alignment.Center
                        ) { T(k, 18) }
                    }
                }
            }
        }
    }
}

/* ---------------- Komut İstemi ---------------- */
@Composable
fun Cmd() {
    val root = Environment.getExternalStorageDirectory()
    val lines = remember { mutableStateListOf("Microsoft Windows [Sürüm 10.0.19045.2006]", "(c) Microsoft Corporation. Tüm hakları saklıdır.", "") }
    var cwd by remember { mutableStateOf(root) }
    var inp by remember { mutableStateOf("") }
    val scope = rememberCoroutineScope()
    val ls = rememberLazyListState()
    fun path(f: File): String = "C:" + f.path.removePrefix(root.path).replace('/', '\\').ifEmpty { "\\" }
    LaunchedEffect(lines.size) { if (lines.isNotEmpty()) ls.scrollToItem(lines.size - 1) }
    fun resolve(a: String): File {
        val t = a.trim().trim('"')
        return if (t.startsWith("C:", true)) File(root, t.substring(2).replace('\\', '/')) else if (t.startsWith("\\")) File(root, t.replace('\\', '/')) else File(cwd, t.replace('\\', '/'))
    }
    fun run(cmd: String) {
        lines.add(path(cwd) + ">" + cmd)
        val parts = cmd.trim().split(Regex("\\s+"), 2)
        val c = parts[0].lowercase(); val a = parts.getOrElse(1) { "" }
        when (c) {
            "" -> {}
            "cls" -> lines.clear()
            "ver" -> { lines.add(""); lines.add("Microsoft Windows [Sürüm 10.0.19045.2006]") }
            "echo" -> lines.add(a)
            "hostname" -> lines.add(Build.MODEL)
            "whoami" -> lines.add("pc\\kullanıcı")
            "date" -> lines.add("Geçerli tarih: " + SimpleDateFormat("dd.MM.yyyy EEEE", TR).format(Date()))
            "time" -> lines.add("Geçerli saat: " + SimpleDateFormat("HH:mm:ss,SS", TR).format(Date()))
            "dir" -> {
                val l = (resolve(if (a.isEmpty()) "." else a).listFiles()?.toList() ?: emptyList()).sortedWith(compareBy({ !it.isDirectory }, { it.name.lowercase() }))
                lines.add(" ${path(cwd)} dizini"); lines.add("")
                l.forEach { f -> lines.add(SimpleDateFormat("dd.MM.yyyy  HH:mm", TR).format(Date(f.lastModified())) + (if (f.isDirectory) "    <DIR>          " else "    " + f.length().toString().padStart(14) + " ") + f.name) }
                lines.add("      ${l.count { !it.isDirectory }} Dosya   ${l.count { it.isDirectory }} Dizin")
            }
            "cd", "chdir" -> {
                if (a.isEmpty()) lines.add(path(cwd))
                else if (a == "..") { if (cwd != root) cwd = cwd.parentFile ?: root }
                else { val t = resolve(a); if (t.isDirectory) cwd = t else lines.add("Sistem belirtilen yolu bulamıyor.") }
            }
            "mkdir", "md" -> { if (!resolve(a).mkdirs()) lines.add("Alt dizin veya dosya zaten var.") }
            "del", "erase" -> { if (!resolve(a).let { it.isFile && it.delete() }) lines.add("Sistem belirtilen dosyayı bulamıyor.") }
            "type" -> { try { lines.addAll(resolve(a).readLines().take(300)) } catch (e: Exception) { lines.add("Sistem belirtilen dosyayı bulamıyor.") } }
            "ipconfig" -> {
                lines.add(""); lines.add("Windows IP Yapılandırması"); lines.add("")
                try {
                    NetworkInterface.getNetworkInterfaces().toList().forEach { ni ->
                        val ips = ni.inetAddresses.toList().filterIsInstance<Inet4Address>().filter { !it.isLoopbackAddress }
                        if (ips.isNotEmpty()) { lines.add("Bağdaştırıcı ${ni.name}:"); ips.forEach { lines.add("   IPv4 Adresi . . . . . . . . . . : " + it.hostAddress) }; lines.add("") }
                    }
                } catch (e: Exception) { lines.add("Ağ bilgisi alınamadı.") }
            }
            "systeminfo" -> {
                lines.add("Ana Bilgisayar Adı:        " + Build.MODEL); lines.add("İşletim Sistemi Adı:       Microsoft Windows 10 (Android " + Build.VERSION.RELEASE + ")")
                lines.add("Sistem Üreticisi:          " + Build.MANUFACTURER); lines.add("İşlemci:                   " + Build.SUPPORTED_ABIS.first())
            }
            "help" -> {
                lines.add("Desteklenen komutlar: CD, CLS, DATE, DEL, DIR, ECHO, HELP, HOSTNAME, IPCONFIG, MD, SYSTEMINFO, TIME, TYPE, VER, WHOAMI")
                lines.add("Diğer her komut cihazın kabuğunda (sh) çalıştırılır: ping, ls, df, getprop ...")
            }
            "exit" -> lines.add("Pencereyi kapatmak için ✕ düğmesini kullanın.")
            else -> scope.launch {
                val out = withContext(Dispatchers.IO) {
                    try { val p = ProcessBuilder("sh", "-c", cmd).directory(cwd).redirectErrorStream(true).start(); val o = p.inputStream.bufferedReader().readText(); p.waitFor(); o } catch (e: Exception) { "" }
                }
                if (out.isBlank()) lines.add("'$c' iç veya dış komut, çalıştırılabilir program ya da toplu iş dosyası olarak tanınmıyor.") else lines.addAll(out.trimEnd().lines().take(300))
                lines.add("")
            }
        }
        if (c != "cls" && c.isNotEmpty() && c != "ver" && c != "ipconfig" && c != "dir") lines.add("")
    }
    Column(Modifier.fillMaxSize().background(Color.Black).padding(6.dp)) {
        LazyColumn(Modifier.weight(1f), state = ls) {
            items(lines.size) { i -> Text(lines[i], color = Color(0xFFCCCCCC), fontSize = 12.sp, fontFamily = FontFamily.Monospace) }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(path(cwd) + ">", color = Color(0xFFCCCCCC), fontSize = 12.sp, fontFamily = FontFamily.Monospace)
            BasicTextField(
                inp, { inp = it }, Modifier.weight(1f).padding(start = 4.dp), singleLine = true,
                textStyle = TextStyle(color = Color.White, fontSize = 12.sp, fontFamily = FontFamily.Monospace), cursorBrush = SolidColor(Color.White),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done), keyboardActions = KeyboardActions(onDone = { run(inp); inp = "" })
            )
        }
    }
}

/* ---------------- Paint ---------------- */
class PStroke(val color: Color, val w: Float, val pts: List<Offset>)

@Composable
fun PaintApp() {
    val strokes = remember { mutableStateListOf<PStroke>() }
    var cur by remember { mutableStateOf<List<Offset>>(emptyList()) }
    var color by remember { mutableStateOf(Color.Black) }
    var w by remember { mutableStateOf(6f) }
    var size by remember { mutableStateOf(IntSize.Zero) }
    var msg by remember { mutableStateOf("") }
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().background(Color(0xFF2B2B2B)).horizontalScroll(rememberScrollState()).padding(6.dp), verticalAlignment = Alignment.CenterVertically) {
            listOf(Color.Black, Color.White, Color(0xFFE81123), Color(0xFFF7630C), Color(0xFFFFB900), Color(0xFF16C60C), Color(0xFF0078D7), Color(0xFF886CE4), Color(0xFFE3008C), Color(0xFF767676)).forEach { c ->
                Box(Modifier.padding(2.dp).size(26.dp).background(c).border(if (c == color) 2.dp else 1.dp, if (c == color) Th.accent else Color(0xFF666666)).clickable { color = c })
            }
            Spacer(Modifier.width(8.dp))
            listOf(2f, 6f, 14f, 28f).forEach { x -> Box(Modifier.padding(2.dp)) { Chip("${x.toInt()}", w == x) { w = x } } }
            TxtBtn("Silgi") { color = Color.White }
            Btn(Ic.undo, strokes.isNotEmpty()) { strokes.removeAt(strokes.lastIndex) }
            TxtBtn("Temizle") { strokes.clear() }
            Btn(Ic.save) {
                try {
                    val bmp = android.graphics.Bitmap.createBitmap(size.width.coerceAtLeast(1), size.height.coerceAtLeast(1), android.graphics.Bitmap.Config.ARGB_8888)
                    val cv = android.graphics.Canvas(bmp); cv.drawColor(android.graphics.Color.WHITE)
                    val pt = android.graphics.Paint().apply { isAntiAlias = true; style = android.graphics.Paint.Style.STROKE; strokeCap = android.graphics.Paint.Cap.ROUND; strokeJoin = android.graphics.Paint.Join.ROUND }
                    strokes.forEach { s ->
                        pt.color = s.color.toArgb(); pt.strokeWidth = s.w
                        val p = android.graphics.Path(); p.moveTo(s.pts[0].x, s.pts[0].y); s.pts.drop(1).forEach { p.lineTo(it.x, it.y) }; cv.drawPath(p, pt)
                    }
                    val dir = File(Environment.getExternalStorageDirectory(), "Pictures"); dir.mkdirs()
                    val f = File(dir, "Paint_" + System.currentTimeMillis() + ".png")
                    f.outputStream().use { bmp.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it) }
                    msg = "Kaydedildi: " + f.name
                } catch (e: Exception) { msg = "Kaydedilemedi" }
            }
            T(msg, 11, GREY, Modifier.padding(start = 8.dp))
        }
        Canvas(
            Modifier.weight(1f).fillMaxWidth().background(Color.White).onSizeChanged { size = it }.pointerInput(color, w) {
                detectDragGestures(
                    onDragStart = { cur = listOf(it) },
                    onDragEnd = { if (cur.size > 1) strokes.add(PStroke(color, w, cur)); cur = emptyList() },
                    onDragCancel = { cur = emptyList() }
                ) { c, _ -> c.consume(); cur = cur + c.position }
            }
        ) {
            fun draw(p: List<Offset>, col: Color, wd: Float) {
                if (p.size > 1) {
                    val path = Path(); path.moveTo(p[0].x, p[0].y); p.drop(1).forEach { path.lineTo(it.x, it.y) }
                    drawPath(path, col, style = Stroke(wd, cap = StrokeCap.Round, join = StrokeJoin.Round))
                }
            }
            strokes.forEach { draw(it.pts, it.color, it.w) }
            draw(cur, color, w)
        }
    }
}

/* ---------------- Geri Dönüşüm Kutusu ---------------- */
@Composable
fun RecycleBin() {
    val rev = Bin.rev
    val binItems = remember(rev) { Bin.items() }
    var sel by remember { mutableStateOf<File?>(null) }
    val root = Environment.getExternalStorageDirectory().path
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().background(PANEL).horizontalScroll(rememberScrollState())) {
            TxtBtn("Geri Dönüşüm Kutusunu boşalt", binItems.isNotEmpty()) { Bin.empty(); sel = null }
            TxtBtn("Seçili öğeyi geri yükle", sel != null) { sel?.let { Bin.restore(it) }; sel = null }
            TxtBtn("Tüm öğeleri geri yükle", binItems.isNotEmpty()) { binItems.forEach { Bin.restore(it) }; sel = null }
        }
        Row(Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 6.dp)) { T("Ad", 11, GREY, Modifier.weight(1f)); T("Özgün konum", 11, GREY, Modifier.weight(1f)); T("Boyut", 11, GREY, Modifier.width(64.dp)) }
        if (binItems.isEmpty()) T("Geri Dönüşüm Kutusu boş.", 13, GREY, Modifier.padding(16.dp))
        LazyColumn(Modifier.weight(1f)) {
            items(binItems) { f ->
                val (v, c) = fileVec(f)
                Row(Modifier.fillMaxWidth().background(if (sel == f) Th.accent.copy(alpha = 0.35f) else Color.Transparent).clickable { sel = f }.padding(horizontal = 10.dp, vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) {
                    Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) { Ico(v, 18, c); Spacer(Modifier.width(8.dp)); T(Bin.label(f), 12) }
                    T("C:" + (File(Bin.origin(f)).parent ?: "").removePrefix(root).replace('/', '\\'), 11, GREY, Modifier.weight(1f))
                    T(if (f.isDirectory) "" else sz(f.length()), 11, GREY, Modifier.width(64.dp))
                }
            }
        }
        T("${binItems.size} öğe", 11, GREY, Modifier.padding(8.dp))
    }
}

/* ---------------- Microsoft Edge ---------------- */
@Composable
fun Edge(start: String = "https://www.bing.com", bar: Boolean = true) {
    var input by remember { mutableStateOf(start) }
    val wv = remember { arrayOfNulls<WebView>(1) }
    fun go() {
        val t = input.trim()
        val u = if (t.startsWith("http")) t else if (t.contains(".") && !t.contains(" ")) "https://$t" else "https://www.bing.com/search?q=" + Uri.encode(t)
        wv[0]?.loadUrl(u)
    }
    Column(Modifier.fillMaxSize()) {
        if (bar) Row(Modifier.fillMaxWidth().background(Color(0xFF2B2B2B)).padding(4.dp), verticalAlignment = Alignment.CenterVertically) {
            Btn(Ic.back) { wv[0]?.goBack() }; Btn(Ic.fwd) { wv[0]?.goForward() }; Btn(Ic.refresh) { wv[0]?.reload() }; Btn(Ic.home) { wv[0]?.loadUrl("https://www.bing.com") }
            Field(input, "Ara veya adres gir", Modifier.weight(1f)) { input = it }
            TxtBtn("Git") { go() }
        }
        AndroidView(
            factory = { c ->
                WebView(c).apply {
                    settings.javaScriptEnabled = true; settings.domStorageEnabled = true
                    webViewClient = object : WebViewClient() { override fun onPageFinished(v: WebView?, u: String?) { if (u != null) input = u } }
                    loadUrl(start); wv[0] = this
                }
            },
            modifier = Modifier.weight(1f).fillMaxWidth()
        )
    }
}
