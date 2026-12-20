package com.pclauncher

import android.Manifest
import android.app.Activity
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioManager
import android.net.wifi.ScanResult
import android.net.wifi.WifiManager
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import android.os.Build
import android.provider.Settings
import androidx.compose.foundation.*
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.ui.text.TextStyle
import kotlinx.coroutines.launch
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.*
import androidx.core.app.NotificationManagerCompat
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

fun go(ctx: Context, action: String) { try { ctx.startActivity(Intent(action).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) } catch (_: Exception) {} }
fun req(ctx: Context, p: String) { (ctx as? Activity)?.requestPermissions(arrayOf(p), 1) }
fun wifiPanel(ctx: Context) {
    if (Build.VERSION.SDK_INT >= 29) go(ctx, Settings.Panel.ACTION_INTERNET_CONNECTIVITY) else go(ctx, Settings.ACTION_WIFI_SETTINGS)
}

@Composable
fun Field(v: String, hint: String, mod: Modifier, onV: (String) -> Unit) {
    Box(mod.height(34.dp).background(BG).border(1.dp, LINE).padding(horizontal = 8.dp), contentAlignment = Alignment.CenterStart) {
        if (v.isEmpty()) T(hint, 12, GREY)
        BasicTextField(v, onV, singleLine = true, textStyle = TextStyle(color = Color.White, fontSize = 12.sp), cursorBrush = SolidColor(Color.White))
    }
}

@Composable
fun Toggle(v: androidx.compose.ui.graphics.vector.ImageVector, label: String, state: String, on: Boolean, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().background(if (on) Th.accent else Color(0xFF3A3A3A)).clickable { onClick() }.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
        Ico(v, 20); Spacer(Modifier.width(12.dp)); T(label, 13, m = Modifier.weight(1f)); T(state, 12)
    }
}

@Composable
fun BoxScope.Flyout(kind: String, apps: List<App>, onOpen: (String) -> Unit, onKind: (String?) -> Unit) {
    val m = Modifier.align(Alignment.BottomEnd).padding(4.dp).fillMaxWidth(0.98f).widthIn(max = 340.dp)
        .let { if (kind == "notif") it.fillMaxHeight() else it }
        .clip(androidx.compose.foundation.shape.RoundedCornerShape(14.dp)).background(Color(0xF2262B33)).border(1.dp, LINE, androidx.compose.foundation.shape.RoundedCornerShape(14.dp)).clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { }.padding(12.dp)
    Column(m) {
        when (kind) {
            "wifi" -> WifiPanel()
            "bt" -> BtPanel()
            "vol" -> VolPanel()
            "clock" -> CalPanel()
            "qs" -> QuickSettings(onKind, onOpen)
            else -> NotifPanel(apps, onOpen, onKind)
        }
    }
}

@Composable
fun WifiPanel() {
    val ctx = LocalContext.current
    val wm = ctx.applicationContext.getSystemService(Context.WIFI_SERVICE) as WifiManager
    var tick by remember { mutableStateOf(0) }
    val on = remember(tick) { try { wm.isWifiEnabled } catch (e: Exception) { false } }
    val perm = remember(tick) { ctx.checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED }
    val nets = remember(tick) {
        if (on && perm) try { wm.scanResults.filter { it.SSID.isNotEmpty() }.distinctBy { it.SSID }.sortedByDescending { it.level } } catch (e: Exception) { emptyList<ScanResult>() } else emptyList<ScanResult>()
    }
    val cur = remember(tick) { if (on && perm) try { wm.connectionInfo.ssid.trim('"') } catch (e: Exception) { "" } else "" }
    LaunchedEffect(on, perm) { while (on && perm) { try { wm.startScan() } catch (_: Exception) {}; delay(4000); tick++ } }
    T("Wi-Fi", 18, m = Modifier.padding(bottom = 8.dp))
    val scope = rememberCoroutineScope()
    val rooted = Root.has == true
    var msg by remember { mutableStateOf("") }
    var pwFor by remember { mutableStateOf<ScanResult?>(null) }
    var pw by remember { mutableStateOf("") }
    Toggle(if (on) Ic.wifi else Ic.wifiOff, "Wi-Fi", if (on) "Açık" else "Kapalı", on) {
        if (rooted) { scope.launch { Root.su("svc wifi " + (if (on) "disable" else "enable")); delay(1500); tick++ } }
        else if (Build.VERSION.SDK_INT < 29) { try { wm.isWifiEnabled = !on } catch (_: Exception) {}; tick++ } else { wifiPanel(ctx); tick++ }
    }
    if (!perm) Box(Modifier.padding(top = 8.dp).background(Color(0xFF3A3A3A)).clickable { req(ctx, Manifest.permission.ACCESS_FINE_LOCATION) }.padding(10.dp)) { T("Ağları listelemek için konum izni ver", 12) }
    pwFor?.let { n ->
        Row(Modifier.padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Field(pw, n.SSID + " parolası", Modifier.weight(1f)) { pw = it }
            TxtBtn("Bağlan") {
                val sec = if (n.capabilities.contains("SAE") && !n.capabilities.contains("PSK")) "wpa3" else "wpa2"
                scope.launch { msg = Root.su("cmd wifi connect-network " + shq(n.SSID) + " " + sec + " " + shq(pw)).trim(); pwFor = null; delay(3000); tick++ }
            }
        }
    }
    if (msg.isNotEmpty()) T(msg, 10, GREY, Modifier.padding(top = 4.dp), lines = 3)
    LazyColumn(Modifier.heightIn(max = 280.dp).padding(top = 6.dp)) {
        items(nets) { n ->
            Row(Modifier.fillMaxWidth().clickable {
                if (rooted) {
                    if (n.capabilities.contains("WPA") || n.capabilities.contains("WEP") || n.capabilities.contains("SAE")) { pwFor = n; pw = "" }
                    else scope.launch { msg = Root.su("cmd wifi connect-network " + shq(n.SSID) + " open").trim(); delay(3000); tick++ }
                } else wifiPanel(ctx)
            }.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                Ico(Ic.wifi, 18, if (n.level > -65) Color.White else GREY); Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) { T(n.SSID, 13); if (n.SSID == cur) T("Bağlı", 11, Th.accent) }
            }
        }
    }
    T("Bağlanmak için sistem Wi-Fi paneli açılır (Android 10+ kısıtı).", 10, GREY, Modifier.padding(top = 6.dp), lines = 2)
    var hs by remember { mutableStateOf<WifiManager.LocalOnlyHotspotReservation?>(null) }
    var hsInfo by remember { mutableStateOf("") }
    val tetherOn = remember(tick) { try { wm.javaClass.getMethod("isWifiApEnabled").invoke(wm) as Boolean } catch (e: Exception) { false } }
    Spacer(Modifier.height(10.dp))
    var apOn by remember { mutableStateOf(false) }
    var apSsid by remember { mutableStateOf("PCLauncher") }
    var apPass by remember { mutableStateOf("12345678") }
    Toggle(Ic.tether, "Mobil etkin nokta", if (apOn || tetherOn) "Açık" else if (rooted) "Kapalı" else "Aç / Kapat", apOn || tetherOn) {
        if (rooted) scope.launch {
            if (apOn || tetherOn) { msg = Root.su("cmd wifi stop-softap").trim(); apOn = false }
            else { msg = Root.su("cmd wifi start-softap " + shq(apSsid) + " wpa2 " + shq(apPass)).trim(); apOn = true }
            delay(1500); tick++
        } else try { ctx.startActivity(Intent().setClassName("com.android.settings", "com.android.settings.TetherSettings").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) } catch (e: Exception) { go(ctx, Settings.ACTION_WIRELESS_SETTINGS) }
    }
    if (rooted && !(apOn || tetherOn)) Row(Modifier.padding(top = 4.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Field(apSsid, "Ağ adı", Modifier.weight(1f)) { apSsid = it }
        Field(apPass, "Parola (8+)", Modifier.weight(1f)) { apPass = it }
    }
    Spacer(Modifier.height(4.dp))
    Toggle(Ic.wifi, "Yerel etkin nokta", if (hs != null) "Açık" else "Kapalı", hs != null) {
        if (hs != null) { hs?.close(); hs = null; hsInfo = "" }
        else if (!perm) req(ctx, Manifest.permission.ACCESS_FINE_LOCATION)
        else try {
            wm.startLocalOnlyHotspot(object : WifiManager.LocalOnlyHotspotCallback() {
                override fun onStarted(r: WifiManager.LocalOnlyHotspotReservation?) {
                    hs = r
                    hsInfo = try {
                        if (Build.VERSION.SDK_INT >= 30) { val c = r!!.softApConfiguration; "Ağ: ${c.ssid}   Parola: ${c.passphrase}" }
                        else { val c = r!!.wifiConfiguration; "Ağ: ${c?.SSID}   Parola: ${c?.preSharedKey}" }
                    } catch (e: Exception) { "Etkin" }
                }
                override fun onFailed(reason: Int) { hsInfo = "Başlatılamadı ($reason)" }
            }, null)
        } catch (e: Exception) { hsInfo = "Başlatılamadı" }
    }
    if (hsInfo.isNotEmpty()) T(hsInfo, 11, Color(0xFFFFD25A), Modifier.padding(top = 4.dp), lines = 3)
    T("İnternet paylaşımı için sistemin etkin nokta ayarı açılır. Yerel etkin nokta internet paylaşmaz.", 10, GREY, Modifier.padding(top = 4.dp), lines = 3)
}

@Composable
fun CalPanel() {
    var off by remember { mutableStateOf(0) }
    var now by remember { mutableStateOf(Date()) }
    LaunchedEffect(Unit) { while (true) { now = Date(); delay(1000) } }
    val today = Calendar.getInstance(TR).apply { time = now }
    val cal = Calendar.getInstance(TR).apply { time = now; set(Calendar.DAY_OF_MONTH, 1); add(Calendar.MONTH, off) }
    val first = (cal.get(Calendar.DAY_OF_WEEK) + 5) % 7
    val dim = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
    T(SimpleDateFormat("HH:mm:ss", TR).format(now), 34)
    T(SimpleDateFormat("d MMMM yyyy, EEEE", TR).format(now), 13, Th.accent, Modifier.padding(bottom = 10.dp))
    Row(verticalAlignment = Alignment.CenterVertically) {
        T(SimpleDateFormat("MMMM yyyy", TR).format(cal.time), 14, m = Modifier.weight(1f))
        Btn(Ic.chevL) { off-- }; Btn(Ic.chevR) { off++ }
    }
    Row(Modifier.fillMaxWidth().padding(top = 6.dp)) {
        listOf("Pt", "Sa", "Ça", "Pe", "Cu", "Ct", "Pz").forEach { d -> Box(Modifier.weight(1f), contentAlignment = Alignment.Center) { T(d, 11, GREY) } }
    }
    for (r in 0..5) Row(Modifier.fillMaxWidth()) {
        for (c in 0..6) {
            val d = r * 7 + c - first + 1
            val isToday = off == 0 && d == today.get(Calendar.DAY_OF_MONTH)
            Box(Modifier.weight(1f).height(36.dp).padding(1.dp).background(if (isToday) Th.accent else Color.Transparent), contentAlignment = Alignment.Center) {
                if (d in 1..dim) T("$d", 12, if (isToday) Color.White else Color(0xFFDDDDDD))
            }
        }
    }
    Box(Modifier.padding(top = 8.dp).clickable { off = 0 }.padding(6.dp)) { T("Bugüne dön", 12, Th.accent) }
}

@Composable
fun BtPanel() {
    val ctx = LocalContext.current
    val ad = (ctx.getSystemService(Context.BLUETOOTH_SERVICE) as BluetoothManager).adapter
    var tick by remember { mutableStateOf(0) }
    val perm = Build.VERSION.SDK_INT < 31 || ctx.checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT) == PackageManager.PERMISSION_GRANTED
    val on = remember(tick) { ad?.isEnabled == true }
    val paired = remember(tick) { if (perm && ad != null) try { ad.bondedDevices.toList() } catch (e: Exception) { emptyList<BluetoothDevice>() } else emptyList<BluetoothDevice>() }
    LaunchedEffect(Unit) { while (true) { delay(1500); tick++ } }
    val scope = rememberCoroutineScope()
    T("Bluetooth", 18, m = Modifier.padding(bottom = 8.dp))
    Toggle(Ic.bt, "Bluetooth", if (on) "Açık" else "Kapalı", on) {
        if (Root.has == true) { scope.launch { Root.su("svc bluetooth " + (if (on) "disable" else "enable")); delay(1500); tick++ }; return@Toggle }
        if (ad == null) return@Toggle
        if (!perm) { req(ctx, Manifest.permission.BLUETOOTH_CONNECT); return@Toggle }
        try {
            if (!on) ctx.startActivity(Intent(BluetoothAdapter.ACTION_REQUEST_ENABLE).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            else if (Build.VERSION.SDK_INT < 33) ad.disable() else go(ctx, Settings.ACTION_BLUETOOTH_SETTINGS)
        } catch (e: Exception) { go(ctx, Settings.ACTION_BLUETOOTH_SETTINGS) }
        tick++
    }
    T("Eşleşmiş cihazlar", 12, GREY, Modifier.padding(top = 10.dp, bottom = 4.dp))
    LazyColumn(Modifier.heightIn(max = 240.dp)) {
        items(paired) { d ->
            Row(Modifier.fillMaxWidth().clickable { go(ctx, Settings.ACTION_BLUETOOTH_SETTINGS) }.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                Ico(Ic.bt, 18); Spacer(Modifier.width(12.dp)); T(try { d.name ?: d.address } catch (e: Exception) { "Cihaz" }, 13)
            }
        }
    }
    Box(Modifier.padding(top = 8.dp).clickable { go(ctx, Settings.ACTION_BLUETOOTH_SETTINGS) }.padding(6.dp)) { T("Bluetooth ayarlarına git", 12, Th.accent) }
}

@Composable
fun VolPanel() {
    val ctx = LocalContext.current
    val am = ctx.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    val max = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
    var v by remember { mutableStateOf(am.getStreamVolume(AudioManager.STREAM_MUSIC).toFloat()) }
    fun set(x: Float) { v = x.coerceIn(0f, max.toFloat()); am.setStreamVolume(AudioManager.STREAM_MUSIC, v.roundToInt(), 0) }
    T("Ses", 18, m = Modifier.padding(bottom = 8.dp))
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(40.dp).clickable { set(if (v > 0f) 0f else max / 2f) }, contentAlignment = Alignment.Center) { Ico(if (v == 0f) Ic.mute else Ic.vol, 22) }
        Slider(v, { set(it) }, Modifier.weight(1f), valueRange = 0f..max.toFloat(), steps = (max - 1).coerceAtLeast(0),
            colors = SliderDefaults.colors(thumbColor = Th.accent, activeTrackColor = Th.accent))
        T("${(v / max * 100).roundToInt()}", 14, m = Modifier.width(30.dp))
    }
    Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(Modifier.weight(1f).background(Color(0xFF3A3A3A)).clickable { set(v - 1) }.padding(12.dp), contentAlignment = Alignment.Center) { T("Sesi kıs  −", 13) }
        Box(Modifier.weight(1f).background(Color(0xFF3A3A3A)).clickable { set(v + 1) }.padding(12.dp), contentAlignment = Alignment.Center) { T("Sesi aç  +", 13) }
    }
}

@Composable
fun ColumnScope.NotifPanel(apps: List<App>, onOpen: (String) -> Unit, onKind: (String?) -> Unit) {
    val ctx = LocalContext.current
    val byPkg = remember { apps.associateBy { it.pkg } }
    val granted = NotificationManagerCompat.getEnabledListenerPackages(ctx).contains(ctx.packageName)
    Row(verticalAlignment = Alignment.CenterVertically) {
        T("Bildirimler", 16, m = Modifier.weight(1f))
        if (Notifs.items.isNotEmpty()) Box(Modifier.clickable { Notifs.svc?.cancelAllNotifications() }.padding(6.dp)) { T("Tümünü temizle", 12, Th.accent) }
    }
    Spacer(Modifier.height(6.dp))
    if (!granted) Box(Modifier.background(Th.accent).clickable { go(ctx, Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS) }.padding(12.dp)) { T("Bildirimleri görmek için erişim ver", 13) }
    else if (Notifs.items.isEmpty()) T("Yeni bildirim yok", 13, GREY, Modifier.padding(8.dp))
    LazyColumn(Modifier.weight(1f)) {
        items(Notifs.items, key = { it.key }) { n ->
            Row(Modifier.fillMaxWidth().padding(vertical = 3.dp).background(Color(0xFF333333)).padding(10.dp), verticalAlignment = Alignment.Top) {
                val a = byPkg[n.pkg]
                if (a != null) Image(a.icon, null, Modifier.size(22.dp)) else Ico(Ic.bell, 22)
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) { T(n.title, 13, b = true); if (n.text.isNotEmpty()) T(n.text, 12, GREY, lines = 2) }
                Box(Modifier.clickable { Notifs.svc?.cancelNotification(n.key) }.padding(4.dp)) { Ico(Ic.close, 14, GREY) }
            }
        }
    }
    Spacer(Modifier.height(8.dp))
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        listOf(Triple(Ic.wifi, "Wi-Fi", "wifi"), Triple(Ic.bt, "Bluetooth", "bt"), Triple(Ic.plane, "Uçak modu", "air"), Triple(Ic.settings, "Tüm ayarlar", "set")).forEach { (v, l, k) ->
            Column(Modifier.weight(1f).background(Color(0xFF3A3A3A)).clickable {
                when (k) { "air" -> go(ctx, Settings.ACTION_AIRPLANE_MODE_SETTINGS); "set" -> onOpen("settings"); else -> onKind(k) }
            }.padding(vertical = 12.dp), horizontalAlignment = Alignment.CenterHorizontally) { Ico(v, 20); Spacer(Modifier.height(4.dp)); T(l, 10) }
        }
    }
}
