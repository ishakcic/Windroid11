package com.personal.windroid11.util

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.media.AudioManager
import android.net.ConnectivityManager
import android.net.wifi.WifiConfiguration
import android.net.wifi.WifiManager
import android.os.BatteryManager
import android.os.Build
import android.provider.Settings
import androidx.core.content.ContextCompat
import com.personal.windroid11.model.SystemStatus
import java.lang.reflect.Method
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

class SystemController(private val context: Context) {

    private val wifiManager: WifiManager? =
        context.applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager

    private val bluetoothAdapter: BluetoothAdapter? =
        (context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager)?.adapter

    private val connectivityManager: ConnectivityManager? =
        context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager

    private val audioManager: AudioManager? =
        context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager

    fun getCurrentStatus(): SystemStatus {
        val batteryIntent = context.registerReceiver(
            null,
            IntentFilter(Intent.ACTION_BATTERY_CHANGED)
        )
        val level = batteryIntent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = batteryIntent?.getIntExtra(BatteryManager.EXTRA_SCALE, -1) ?: -1
        val batteryPct = if (level >= 0 && scale > 0) (level * 100) / scale else 100
        val status = batteryIntent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        val isCharging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
            status == BatteryManager.BATTERY_STATUS_FULL

        val now = Date()
        val timeText = SimpleDateFormat("HH:mm", Locale.getDefault()).format(now)
        val dateText = SimpleDateFormat("dd.MM.yyyy", Locale.getDefault()).format(now)

        val wifiEnabled = try {
            wifiManager?.isWifiEnabled == true
        } catch (_: Exception) {
            false
        }

        val btEnabled = try {
            bluetoothAdapter?.isEnabled == true
        } catch (_: Exception) {
            false
        }

        val volRatio = try {
            val am = audioManager
            if (am != null) {
                val max = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
                am.getStreamVolume(AudioManager.STREAM_MUSIC).toFloat() / max.toFloat()
            } else 0.5f
        } catch (_: Exception) {
            0.5f
        }

        return SystemStatus(
            isWifiEnabled = wifiEnabled,
            wifiSsid = if (wifiEnabled) "Bağlı" else "Kapalı",
            isBluetoothEnabled = btEnabled,
            isHotspotEnabled = isHotspotActive(),
            batteryLevel = batteryPct,
            isCharging = isCharging,
            timeText = timeText,
            dateText = dateText,
            volumeRatio = volRatio
        )
    }

    fun setMediaVolume(ratio: Float) {
        val am = audioManager ?: return
        try {
            val max = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
            val target = (ratio.coerceIn(0f, 1f) * max).roundToInt()
            am.setStreamVolume(AudioManager.STREAM_MUSIC, target, 0)
        } catch (_: Exception) {
        }
    }

    @Suppress("DEPRECATION")
    fun toggleWifi(): String {
        val wm = wifiManager ?: return "Wi-Fi yöneticisine erişilemedi."
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            try {
                val panelIntent = Intent(Settings.Panel.ACTION_WIFI).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(panelIntent)
                "Android 10+ Wi-Fi paneli açıldı."
            } catch (_: Exception) {
                openWifiSettings()
                "Wi-Fi ayarları açıldı."
            }
        } else {
            val target = !wm.isWifiEnabled
            val ok = wm.setWifiEnabled(target)
            if (ok) {
                if (target) "Wi-Fi açıldı." else "Wi-Fi kapatıldı."
            } else {
                "Wi-Fi durumu değiştirilemedi."
            }
        }
    }

    @SuppressLint("MissingPermission")
    @Suppress("DEPRECATION")
    fun toggleBluetooth(): String {
        val adapter = bluetoothAdapter ?: return "Bu cihazda Bluetooth desteği bulunamadı."

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.BLUETOOTH_CONNECT
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                return "Bluetooth için BLUETOOTH_CONNECT izni gerekiyor."
            }
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            return try {
                if (!adapter.isEnabled) {
                    val enableIntent = Intent(BluetoothAdapter.ACTION_REQUEST_ENABLE).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    context.startActivity(enableIntent)
                    "Bluetooth açma isteği gönderildi."
                } else {
                    val settingsIntent = Intent(Settings.ACTION_BLUETOOTH_SETTINGS).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    context.startActivity(settingsIntent)
                    "Android 13+ üzerinde kapatmak için Bluetooth ayarları açıldı."
                }
            } catch (_: Exception) {
                "Bluetooth ayarları açılamadı."
            }
        }

        return try {
            val success = if (adapter.isEnabled) adapter.disable() else adapter.enable()
            if (success) {
                if (adapter.isEnabled) "Bluetooth kapatılıyor..." else "Bluetooth açılıyor..."
            } else {
                "Bluetooth durumu değiştirilemedi."
            }
        } catch (e: SecurityException) {
            "Bluetooth izni eksik: ${e.message}"
        }
    }

    @Suppress("DEPRECATION")
    fun toggleHotspot(): String {
        val currentlyActive = isHotspotActive()

        val cm = connectivityManager
        if (cm != null) {
            try {
                if (!currentlyActive) {
                    val callbackClass = Class.forName(
                        "android.net.ConnectivityManager\$OnStartTetheringCallback"
                    )
                    val startMethod: Method = cm.javaClass.getDeclaredMethod(
                        "startTethering",
                        Int::class.javaPrimitiveType,
                        Boolean::class.javaPrimitiveType,
                        callbackClass
                    )
                    startMethod.isAccessible = true
                    startMethod.invoke(cm, 0, false, null)
                    return "Hotspot başlatma komutu gönderildi."
                } else {
                    val stopMethod: Method = cm.javaClass.getDeclaredMethod(
                        "stopTethering",
                        Int::class.javaPrimitiveType
                    )
                    stopMethod.isAccessible = true
                    stopMethod.invoke(cm, 0)
                    return "Hotspot durdurma komutu gönderildi."
                }
            } catch (_: Exception) {
            }
        }

        val wm = wifiManager
        if (wm != null) {
            try {
                val method = wm.javaClass.getMethod(
                    "setWifiApEnabled",
                    WifiConfiguration::class.java,
                    Boolean::class.javaPrimitiveType
                )
                val result = method.invoke(wm, null, !currentlyActive) as? Boolean ?: false
                if (result) {
                    return if (!currentlyActive) "Hotspot açıldı." else "Hotspot kapatıldı."
                }
            } catch (_: Exception) {
            }
        }

        openHotspotSettings()
        return "Hotspot sistem kısıtlı; ağ ayarları açıldı."
    }

    fun isHotspotActive(): Boolean {
        val wm = wifiManager ?: return false
        return try {
            val method = wm.javaClass.getDeclaredMethod("isWifiApEnabled")
            method.isAccessible = true
            method.invoke(wm) as? Boolean ?: false
        } catch (_: Exception) {
            false
        }
    }

    fun openWifiSettings() {
        val intent = Intent(Settings.ACTION_WIFI_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }

    fun openHotspotSettings() {
        val intent = Intent(Settings.ACTION_WIRELESS_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }

    fun openSystemSettings() {
        val intent = Intent(Settings.ACTION_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }

    fun openDefaultLauncherSettings() {
        val intent = Intent(Settings.ACTION_HOME_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }

    fun attemptPowerAction(reboot: Boolean): String {
        val command = if (reboot) "su -c reboot" else "su -c reboot -p"
        return try {
            val process = Runtime.getRuntime().exec(arrayOf("sh", "-c", command))
            val exitCode = process.waitFor()
            if (exitCode == 0) {
                if (reboot) "Yeniden başlatılıyor..." else "Cihaz kapatılıyor..."
            } else {
                "Kapatma/yeniden başlatma için root veya sistem uygulaması yetkisi gerekir."
            }
        } catch (_: Exception) {
            "Standart Android cihazlarda güç işlemi yalnızca fiziksel güç tuşu veya root ile yapılabilir."
        }
    }
}
