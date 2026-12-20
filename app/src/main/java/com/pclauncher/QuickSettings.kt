package com.pclauncher

import android.bluetooth.BluetoothManager
import android.content.Context
import android.content.Intent
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.location.LocationManager
import android.media.AudioManager
import android.net.Uri
import android.net.wifi.WifiManager
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.gestures.detectTapGestures
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

private val QS_ON = Color(0xFF6B69D6)

/** Win11 "Hızlı ayarlar": gerçek durumlar, dokun = değiştir, uzun bas = ayrıntı. */
@Composable
fun QuickSettings(onKind: (String?) -> Unit, onOpen: (String) -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val cr = ctx.contentResolver
    val wm = remember { ctx.applicationContext.getSystemService(Context.WIFI_SERVICE) as WifiManager }
    val bt = remember { (ctx.getSystemService(Context.BLUETOOTH_SERVICE) as BluetoothManager).adapter }
    val am = remember { ctx.getSystemService(Context.AUDIO_SERVICE) as AudioManager }
    val pm = remember { ctx.getSystemService(Context.POWER_SERVICE) as PowerManager }
    val lm = remember { ctx.getSystemService(Context.LOCATION_SERVICE) as LocationManager }
    val cm = remember { ctx.getSystemService(Context.CAMERA_SERVICE) as CameraManager }
    var tick by remember { mutableStateOf(0) }
    var torch by remember { mutableStateOf(false) }
    val camId = remember {
        try { cm.cameraIdList.firstOrNull { cm.getCameraCharacteristics(it).get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true } } catch (e: Exception) { null }
    }
    DisposableEffect(Unit) {
        val cb = object : CameraManager.TorchCallback() {
            override fun onTorchModeChanged(cameraId: String, enabled: Boolean) { if (cameraId == camId) torch = enabled }
        }
        try { cm.registerTorchCallback(cb, null) } catch (_: Exception) {}
        onDispose { try { cm.unregisterTorchCallback(cb) } catch (_: Exception) {} }
    }
    LaunchedEffect(Unit) { while (true) { delay(1500); tick++ } }
    val rooted = Root.has == true
    fun gi(k: String, d: Int): Int = try { Settings.Global.getInt(cr, k, d) } catch (e: Exception) { d }
    val wifi = remember(tick) { try { wm.isWifiEnabled } catch (e: Exception) { false } }
    val btOn = remember(tick) { bt?.isEnabled == true }
    val air = remember(tick) { gi(Settings.Global.AIRPLANE_MODE_ON, 0) == 1 }
    val data = remember(tick) { gi("mobile_data", 1) == 1 }
    val loc = remember(tick) { try { if (Build.VERSION.SDK_INT >= 28) lm.isLocationEnabled else true } catch (e: Exception) { false } }
    val rot = remember(tick) { try { Settings.System.getInt(cr, Settings.System.ACCELEROMETER_ROTATION, 1) == 1 } catch (e: Exception) { true } }
    val quiet = remember(tick) { am.ringerMode != AudioManager.RINGER_MODE_NORMAL }
    val saver = remember(tick) { pm.isPowerSaveMode }
    val tether = remember(tick) { try { wm.javaClass.getMethod("isWifiApEnabled").invoke(wm) as Boolean } catch (e: Exception) { false } }

    fun tap(label: String) {
        when (label) {
            "Wi-Fi" -> if (rooted) scope.launch { Root.su("svc wifi " + (if (wifi) "disable" else "enable")) }
                else if (Build.VERSION.SDK_INT < 29) { try { wm.isWifiEnabled = !wifi } catch (_: Exception) {} } else wifiPanel(ctx)
            "Bluetooth" -> if (rooted) scope.launch { Root.su("svc bluetooth " + (if (btOn) "disable" else "enable")) } else go(ctx, Settings.ACTION_BLUETOOTH_SETTINGS)
            "Etkin nokta" -> onKind("wifi")
            "Uçak modu" -> if (rooted) scope.launch { Root.su("cmd connectivity airplane-mode " + (if (air) "disable" else "enable")) } else go(ctx, Settings.ACTION_AIRPLANE_MODE_SETTINGS)
            "Mobil veri" -> if (rooted) scope.launch { Root.su("svc data " + (if (data) "disable" else "enable")) } else go(ctx, Settings.ACTION_WIRELESS_SETTINGS)
            "Konum" -> if (rooted) scope.launch { Root.su("settings put secure location_mode " + (if (loc) "0" else "3")) } else go(ctx, Settings.ACTION_LOCATION_SOURCE_SETTINGS)
            "Döndürme" -> if (Settings.System.canWrite(ctx)) { Settings.System.putInt(cr, Settings.System.ACCELEROMETER_ROTATION, if (rot) 0 else 1) }
                else { try { ctx.startActivity(Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS, Uri.parse("package:" + ctx.packageName)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) } catch (_: Exception) {} }
            "Sessiz" -> try { am.ringerMode = if (quiet) AudioManager.RINGER_MODE_NORMAL else AudioManager.RINGER_MODE_SILENT } catch (e: SecurityException) { go(ctx, Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS) }
            "Fener" -> try { val id = camId; if (id != null) cm.setTorchMode(id, !torch) } catch (_: Exception) {}
            "Pil tasarrufu" -> if (rooted) scope.launch { Root.su("settings put global low_power " + (if (saver) "0" else "1")) } else go(ctx, Settings.ACTION_BATTERY_SAVER_SETTINGS)
            "Gece ışığı" -> go(ctx, "android.settings.NIGHT_DISPLAY_SETTINGS")
            "Erişilebilirlik" -> go(ctx, Settings.ACTION_ACCESSIBILITY_SETTINGS)
            else -> onOpen("settings")
        }
    }
    fun longTap(label: String) {
        when (label) {
            "Wi-Fi", "Etkin nokta" -> onKind("wifi")
            "Bluetooth" -> onKind("bt")
            "Konum" -> go(ctx, Settings.ACTION_LOCATION_SOURCE_SETTINGS)
            "Mobil veri" -> go(ctx, Settings.ACTION_WIRELESS_SETTINGS)
            else -> tap(label)
        }
    }

    val tiles = listOf<Triple<ImageVector, String, Boolean?>>(
        Triple(Ic.wifi, "Wi-Fi", wifi), Triple(Ic.bt, "Bluetooth", btOn), Triple(Ic.tether, "Etkin nokta", tether),
        Triple(Ic.plane, "Uçak modu", air), Triple(Ic.swap, "Mobil veri", data), Triple(Ic.loc, "Konum", loc),
        Triple(Ic.rotateScreen, "Döndürme", rot), Triple(Ic.dnd, "Sessiz", quiet), Triple(Ic.torch, "Fener", torch),
        Triple(Ic.batSave, "Pil tasarrufu", saver), Triple(Ic.night, "Gece ışığı", false), Triple(Ic.access, "Erişilebilirlik", null),
        Triple(Ic.desktop, "Cihaz düzeni", null)
    )
    Column {
        tiles.chunked(3).forEach { row ->
            Row(Modifier.fillMaxWidth().padding(bottom = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { (ic, label, st) ->
                    val on = st == true
                    Column(
                        Modifier.weight(1f).height(76.dp).clip(RoundedCornerShape(10.dp)).background(if (on) QS_ON else Color(0x33FFFFFF))
                            .pointerInput(label) { detectTapGestures(onTap = { tap(label) }, onLongPress = { longTap(label) }) }.padding(10.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Ico(ic, 22)
                        Column {
                            T(label, 14, b = on)
                            val status = if (label == "Cihaz düzeni") "auto" else if (st == null) "" else if (st) "Açık" else "Kapalı"
                            if (status.isNotEmpty()) T(status, 11, if (on) Color(0xFFE0E0FF) else GREY)
                        }
                    }
                }
                repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
        val max = remember { am.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1) }
        var v by remember { mutableStateOf(am.getStreamVolume(AudioManager.STREAM_MUSIC).toFloat()) }
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 4.dp)) {
            Ico(Ic.vol, 20)
            Slider(v, { v = it; am.setStreamVolume(AudioManager.STREAM_MUSIC, it.roundToInt(), 0) }, Modifier.weight(1f).padding(horizontal = 8.dp), valueRange = 0f..max.toFloat(),
                colors = SliderDefaults.colors(thumbColor = QS_ON, activeTrackColor = QS_ON))
            T("${(v / max * 100).roundToInt()}", 13, m = Modifier.width(28.dp))
        }
        Row(Modifier.fillMaxWidth().clickable { scope.launch { Root.has = null; Root.init() } }.padding(top = 10.dp, bottom = 4.dp), horizontalArrangement = Arrangement.Center) {
            T(if (rooted) "Doğrudan denetim etkin ✓" else "Doğrudan denetimi etkinleştir", 14)
        }
    }
}
