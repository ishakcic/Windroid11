package com.pclauncher

import android.app.ActivityManager
import android.content.Context
import android.net.TrafficStats
import android.os.BatteryManager
import android.os.SystemClock
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class Proc(val pid: Int, val name: String, val cpu: Float, val rss: Long)
class PRow(val key: String, val label: String, val icon: ImageBitmap?, val cpu: Float, val mem: Long, val isApp: Boolean, val pids: List<Int>)

object Perf {
    val cpuHist = mutableStateListOf<Float>()
    val diskHist = mutableStateListOf<Float>()
    val netHist = mutableStateListOf<Float>()
    var cpu by mutableStateOf(0f)
    var diskRate by mutableStateOf(0f)
    var netDown by mutableStateOf(0f)
    var netUp by mutableStateOf(0f)
    var procs by mutableStateOf(listOf<Proc>())
    private var lastTot = 0L
    private var lastIdle = 0L
    private var lastP = HashMap<Int, Long>()
    private var lastDisk = 0L
    private var lastT = 0L
    private var lastRx = 0L
    private var lastTx = 0L
    private var names = HashMap<Int, String>()
    private var n = 0

    fun push(l: MutableList<Float>, v: Float) { l.add(v); if (l.size > 60) l.removeAt(0) }

    suspend fun tick(root: Boolean) {
        val now = System.nanoTime()
        val dt = if (lastT == 0L) 1f else ((now - lastT) / 1e9f).coerceAtLeast(0.2f)
        val rx = TrafficStats.getTotalRxBytes(); val tx = TrafficStats.getTotalTxBytes()
        if (lastT != 0L && rx >= 0 && tx >= 0) {
            netDown = (rx - lastRx) / 1024f / dt; netUp = (tx - lastTx) / 1024f / dt
            push(netHist, ((netDown + netUp) / 2000f).coerceIn(0f, 1f))
        }
        lastRx = rx; lastTx = tx
        if (root) {
            val cmd = "head -1 /proc/stat; echo '@@'; for d in /proc/[0-9]*; do read s < \$d/stat 2>/dev/null && echo \"\$s\"; done; echo '@@'; cat /proc/diskstats" +
                (if (n % 5 == 0) "; echo '@@'; ps -A -o PID,NAME" else "")
            try { parse(Root.su(cmd), dt) } catch (_: Exception) {}
        }
        lastT = now; n++
    }

    private fun parse(out: String, dt: Float) {
        val secs = out.split("@@\n")
        if (secs.size < 3) return
        val c = secs[0].trim().split(Regex("\\s+")).drop(1).mapNotNull { it.toLongOrNull() }
        var dTot = 0L
        if (c.size >= 5) {
            val tot = c.take(8).sum(); val idle = c[3] + c[4]
            if (lastTot != 0L && tot > lastTot) {
                dTot = tot - lastTot
                cpu = 100f * (dTot - (idle - lastIdle)) / dTot
                push(cpuHist, cpu / 100f)
            }
            lastTot = tot; lastIdle = idle
        }
        val cur = HashMap<Int, Long>(); val list = ArrayList<Proc>()
        for (line in secs[1].lineSequence()) {
            val l = line.indexOf('('); val r = line.lastIndexOf(')')
            if (l < 0 || r < 0) continue
            val pid = line.substring(0, l).trim().toIntOrNull() ?: continue
            val f = line.substring(r + 2).split(' ')
            if (f.size < 22) continue
            val ticks = (f[11].toLongOrNull() ?: 0L) + (f[12].toLongOrNull() ?: 0L)
            val rss = (f[21].toLongOrNull() ?: 0L) * 4096L
            cur[pid] = ticks
            val old = lastP[pid]
            val pc = if (old != null && dTot > 0) 100f * (ticks - old).coerceAtLeast(0L) / dTot else 0f
            list.add(Proc(pid, names[pid] ?: line.substring(l + 1, r), pc, rss))
        }
        lastP = cur
        if (list.isNotEmpty()) procs = list
        var sec = 0L
        val diskRe = Regex("(sd[a-z]|mmcblk\\d+|nvme\\d+n\\d+|vd[a-z])")
        for (line in secs[2].lineSequence()) {
            val p = line.trim().split(Regex("\\s+"))
            if (p.size > 9 && diskRe.matches(p[2])) sec += (p[5].toLongOrNull() ?: 0L) + (p[9].toLongOrNull() ?: 0L)
        }
        if (lastDisk != 0L && sec >= lastDisk) { diskRate = (sec - lastDisk) * 512f / 1048576f / dt; push(diskHist, (diskRate / 200f).coerceIn(0f, 1f)) }
        lastDisk = sec
        if (secs.size > 3) {
            val m = HashMap<Int, String>()
            secs[3].lineSequence().drop(1).forEach { ln ->
                val p = ln.trim().split(Regex("\\s+"), 2)
                val id = p[0].toIntOrNull()
                if (id != null && p.size > 1) m[id] = p[1]
            }
            names = m
        }
    }
}

fun fmtUp(ms: Long): String { val s = ms / 1000; return "%d:%02d:%02d:%02d".format(s / 86400, s / 3600 % 24, s / 60 % 60, s % 60) }

@Composable
fun TaskMgr(apps: List<App>, narrow: Boolean) { if (Root.has == true) TaskMgrRoot(apps, narrow) else TaskMgrBasic(apps, narrow) }

@Composable
fun HCell(label: String, value: String, h: Float, onClick: () -> Unit) {
    Column(Modifier.width(66.dp).background(heat(h)).clickable { onClick() }.padding(4.dp), horizontalAlignment = Alignment.End) { T(value, 12); T(label, 10, GREY) }
}

@Composable
fun ProcRow(r: PRow, sel: Boolean, maxC: Float, maxM: Long, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().background(if (sel) Th.accent.copy(alpha = 0.35f) else Color.Transparent).clickable { onClick() }.padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
            val ic = r.icon
            if (ic != null) Image(ic, null, Modifier.size(18.dp)) else Box(Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp)); T(r.label, 12)
        }
        Box(Modifier.width(66.dp).background(heat(r.cpu / maxC)).padding(4.dp), contentAlignment = Alignment.CenterEnd) { T("%.1f%%".format(r.cpu), 11) }
        Box(Modifier.width(66.dp).background(heat(r.mem.toFloat() / maxM)).padding(4.dp), contentAlignment = Alignment.CenterEnd) { T(sz(r.mem), 11) }
    }
}

@Composable
fun TaskMgrRoot(apps: List<App>, narrow: Boolean) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var tab by remember { mutableStateOf(0) }
    var perf by remember { mutableStateOf("CPU") }
    var sort by remember { mutableStateOf("cpu") }
    var sel by remember { mutableStateOf<String?>(null) }
    val memHist = remember { mutableStateListOf<Float>() }
    val am = ctx.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
    val mi = remember { ActivityManager.MemoryInfo() }
    LaunchedEffect(Unit) { while (true) { Perf.tick(true); am.getMemoryInfo(mi); Perf.push(memHist, 1f - mi.availMem.toFloat() / mi.totalMem); delay(2000) } }
    val bm = ctx.getSystemService(Context.BATTERY_SERVICE) as BatteryManager
    val lvl = bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)
    val memPct = ((memHist.lastOrNull() ?: 0f) * 100).toInt()
    val byPkg = remember(apps) { apps.associateBy { it.pkg } }
    val rows = remember(Perf.procs, sort) {
        val m = LinkedHashMap<String, MutableList<Proc>>()
        Perf.procs.filter { it.rss > 0 }.forEach { m.getOrPut(it.name.substringBefore(':')) { mutableListOf() }.add(it) }
        m.map { (k, l) ->
            val a = byPkg[k]
            PRow(k, a?.label ?: k.substringAfterLast('/'), a?.icon, l.sumOf { it.cpu.toDouble() }.toFloat(), l.sumOf { it.rss }, a != null, l.map { it.pid })
        }.sortedWith(
            when (sort) {
                "mem" -> compareByDescending<PRow> { it.mem }
                "name" -> compareBy<PRow> { it.label.lowercase() }
                else -> compareByDescending<PRow> { it.cpu }.thenByDescending { it.mem }
            }
        )
    }
    val maxC = (rows.maxOfOrNull { it.cpu } ?: 1f).coerceAtLeast(1f)
    val maxM = (rows.maxOfOrNull { it.mem } ?: 1L).coerceAtLeast(1L)
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().background(PANEL)) {
            listOf("İşlemler", "Performans").forEachIndexed { i, t -> Box(Modifier.background(if (tab == i) BG else Color.Transparent).clickable { tab = i }.padding(horizontal = 16.dp, vertical = 9.dp)) { T(t, 12) } }
        }
        if (tab == 0) {
            Row(Modifier.fillMaxWidth().background(Color(0xFF252525)), verticalAlignment = Alignment.Bottom) {
                Box(Modifier.weight(1f).clickable { sort = "name" }.padding(10.dp)) { T("Ad", 12, GREY) }
                HCell("CPU", "%${Perf.cpu.toInt()}", Perf.cpu / 100f) { sort = "cpu" }
                HCell("Bellek", "%$memPct", memPct / 100f) { sort = "mem" }
            }
            val apps2 = rows.filter { it.isApp }; val bg = rows.filter { !it.isApp }.take(80)
            LazyColumn(Modifier.weight(1f)) {
                item { T("Uygulamalar (${apps2.size})", 12, Th.accent, Modifier.padding(horizontal = 10.dp, vertical = 6.dp), true) }
                items(apps2) { r -> ProcRow(r, sel == r.key, maxC, maxM) { sel = r.key } }
                item { T("Arka plan işlemleri (${bg.size})", 12, Th.accent, Modifier.padding(horizontal = 10.dp, vertical = 6.dp), true) }
                items(bg) { r -> ProcRow(r, sel == r.key, maxC, maxM) { sel = r.key } }
            }
            Row(Modifier.fillMaxWidth().background(PANEL).padding(8.dp), horizontalArrangement = Arrangement.End) {
                val s = rows.firstOrNull { it.key == sel }
                Box(Modifier.background(if (s != null) Color(0xFF4A4A4A) else Color(0xFF333333)).clickable(enabled = s != null) {
                    if (s != null) scope.launch { Root.su(if (s.isApp) "am force-stop ${s.key}" else "kill -9 ${s.pids.joinToString(" ")}"); sel = null }
                }.padding(horizontal = 16.dp, vertical = 8.dp)) { T("Görevi sonlandır", 12, if (s != null) Color.White else GREY) }
            }
        } else Row(Modifier.weight(1f).fillMaxWidth()) {
            Column(Modifier.width(if (narrow) 112.dp else 170.dp).fillMaxHeight().verticalScroll(rememberScrollState()).padding(6.dp)) {
                listOf(
                    Triple("CPU", "%${Perf.cpu.toInt()}", Perf.cpuHist), Triple("Bellek", "%$memPct", memHist),
                    Triple("Disk", "%.1f MB/sn".format(Perf.diskRate), Perf.diskHist), Triple("Ağ", "${(Perf.netDown + Perf.netUp).toInt()} KB/sn", Perf.netHist)
                ).forEach { (n, v, h) ->
                    Column(Modifier.fillMaxWidth().background(if (perf == n) Color(0x22FFFFFF) else Color.Transparent).clickable { perf = n }.padding(8.dp)) {
                        T(n, 12); T(v, 11, GREY)
                        Graph(h, if (n == "CPU") Color(0xFF17A1E8) else if (n == "Bellek") Color(0xFFAA46BE) else if (n == "Disk") Color(0xFF4DBA5E) else Color(0xFFD97C2B), Modifier.fillMaxWidth().height(26.dp).padding(top = 4.dp))
                    }
                }
                Column(Modifier.fillMaxWidth().clickable { perf = "Pil" }.background(if (perf == "Pil") Color(0x22FFFFFF) else Color.Transparent).padding(8.dp)) { T("Pil", 12); T("%$lvl", 11, GREY) }
            }
            Column(Modifier.weight(1f).padding(14.dp).verticalScroll(rememberScrollState())) {
                val stats: @Composable (List<Pair<String, String>>) -> Unit = { l ->
                    Row(Modifier.horizontalScroll(rememberScrollState()).padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(24.dp)) { l.forEach { (k, v) -> Column { T(k, 11, GREY); T(v, 16) } } }
                }
                when (perf) {
                    "CPU" -> {
                        T("CPU", 20); T("Toplam işlemci kullanımı", 11, GREY, Modifier.padding(vertical = 4.dp))
                        Graph(Perf.cpuHist, Color(0xFF17A1E8), Modifier.fillMaxWidth().height(170.dp))
                        stats(listOf("Kullanım" to "%${Perf.cpu.toInt()}", "İşlem" to "${Perf.procs.size}", "Çekirdek" to "${Runtime.getRuntime().availableProcessors()}", "Çalışma süresi" to fmtUp(SystemClock.elapsedRealtime())))
                    }
                    "Bellek" -> {
                        T("Bellek", 20); T(sz(mi.totalMem), 11, GREY, Modifier.padding(vertical = 4.dp))
                        Graph(memHist, Color(0xFFAA46BE), Modifier.fillMaxWidth().height(170.dp))
                        stats(listOf("Kullanımda" to sz(mi.totalMem - mi.availMem), "Kullanılabilir" to sz(mi.availMem), "Toplam" to sz(mi.totalMem)))
                    }
                    "Disk" -> {
                        T("Disk", 20); T("Okuma + yazma hızı", 11, GREY, Modifier.padding(vertical = 4.dp))
                        Graph(Perf.diskHist, Color(0xFF4DBA5E), Modifier.fillMaxWidth().height(170.dp))
                        stats(listOf("Hız" to "%.1f MB/sn".format(Perf.diskRate)))
                    }
                    "Ağ" -> {
                        T("Ağ", 20); T("Wi-Fi + mobil toplam", 11, GREY, Modifier.padding(vertical = 4.dp))
                        Graph(Perf.netHist, Color(0xFFD97C2B), Modifier.fillMaxWidth().height(170.dp))
                        stats(listOf("Gönder" to "${Perf.netUp.toInt()} KB/sn", "Al" to "${Perf.netDown.toInt()} KB/sn"))
                    }
                    else -> { T("Pil", 20); T(if (bm.isCharging) "Şarj oluyor" else "Pil ile çalışıyor", 11, GREY, Modifier.padding(vertical = 4.dp)); Bar(lvl / 100f, 320.dp, Color(0xFF4DBA5E)); stats(listOf("Doluluk" to "%$lvl")) }
                }
            }
        }
    }
}
