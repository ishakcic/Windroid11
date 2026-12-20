package com.pclauncher

import android.content.Context
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest

/** Güncelleme sistemi: GitHub Release'lerinden son sürümü okur, doğrular, indirir, kurar. */
object Upd {
    var checking by mutableStateOf(false)
    var downloading by mutableStateOf(false)
    var latestCode by mutableStateOf(0)
    var latestName by mutableStateOf("")
    var notes by mutableStateOf("")
    var assetUrl by mutableStateOf("")
    var status by mutableStateOf("")
    var progress by mutableStateOf(0f)
    var lastCheck by mutableStateOf(0L)
    var dismissed by mutableStateOf(false)
    val available: Boolean get() = latestCode > BuildConfig.VERSION_CODE

    fun prefs(ctx: Context) = ctx.getSharedPreferences("pc", Context.MODE_PRIVATE)
    fun repo(ctx: Context): String = (prefs(ctx).getString("upd_repo", "") ?: "").ifBlank { BuildConfig.REPO }
    private fun token(ctx: Context): String = prefs(ctx).getString("upd_token", "") ?: ""

    suspend fun check(ctx: Context) {
        val repo = repo(ctx); val token = token(ctx)
        if (repo.isBlank()) { status = "Güncelleme kaynağı yok. Ayarlar'dan GitHub deposunu (kullanıcı/depo) girin."; return }
        checking = true; status = "Güncellemeler denetleniyor…"
        try {
            val json = withContext(Dispatchers.IO) {
                val c = URL("https://api.github.com/repos/$repo/releases/latest").openConnection() as HttpURLConnection
                c.connectTimeout = 10_000; c.readTimeout = 15_000
                c.setRequestProperty("Accept", "application/vnd.github+json")
                if (token.isNotBlank()) c.setRequestProperty("Authorization", "Bearer $token")
                if (c.responseCode != 200) throw IllegalStateException("GitHub yanıtı: ${c.responseCode}")
                c.inputStream.bufferedReader().readText()
            }
            val o = JSONObject(json)
            val tag = o.getString("tag_name")
            latestCode = tag.substringAfterLast('.').filter { it.isDigit() }.toIntOrNull() ?: 0
            latestName = tag.removePrefix("v")
            notes = o.optString("body", "")
            assetUrl = ""
            val assets = o.getJSONArray("assets")
            for (i in 0 until assets.length()) {
                val a = assets.getJSONObject(i)
                if (a.getString("name").endsWith(".apk")) { assetUrl = if (token.isNotBlank()) a.getString("url") else a.getString("browser_download_url"); break }
            }
            lastCheck = System.currentTimeMillis(); dismissed = false
            status = if (available) "Yeni sürüm var: $latestName" else "Cihazınız güncel."
        } catch (e: Exception) {
            status = "Denetlenemedi: ${e.message}"
        } finally { checking = false }
    }

    private fun certs(pi: PackageInfo?): Set<String> {
        if (Build.VERSION.SDK_INT < 28) return emptySet()
        val si = pi?.signingInfo ?: return emptySet()
        val arr = if (si.hasMultipleSigners()) si.apkContentsSigners else si.signingCertificateHistory
        return arr.map { s -> MessageDigest.getInstance("SHA-256").digest(s.toByteArray()).joinToString("") { "%02x".format(it) } }.toSet()
    }

    /** İndirir ve doğrular: paket adı, sürüm ve imza. Doğrulanamazsa null döner. */
    suspend fun download(ctx: Context): File? {
        if (assetUrl.isBlank()) { status = "Sürümde APK dosyası bulunamadı."; return null }
        val token = token(ctx)
        downloading = true; progress = 0f; status = "İndiriliyor…"
        try {
            val out = File(ctx.cacheDir, "update/PCLauncher-$latestName.apk")
            withContext(Dispatchers.IO) {
                out.parentFile?.mkdirs()
                val c = URL(assetUrl).openConnection() as HttpURLConnection
                c.connectTimeout = 15_000; c.readTimeout = 30_000
                if (token.isNotBlank()) { c.setRequestProperty("Authorization", "Bearer $token"); c.setRequestProperty("Accept", "application/octet-stream") }
                if (c.responseCode != 200) throw IllegalStateException("İndirme yanıtı: ${c.responseCode}")
                val total = c.contentLengthLong
                c.inputStream.use { i ->
                    out.outputStream().use { o ->
                        val buf = ByteArray(16 * 1024); var done = 0L
                        while (true) {
                            val n = i.read(buf); if (n <= 0) break
                            o.write(buf, 0, n); done += n
                            if (total > 0) progress = done.toFloat() / total
                        }
                    }
                }
            }
            val pm = ctx.packageManager
            val flags = if (Build.VERSION.SDK_INT >= 28) PackageManager.GET_SIGNING_CERTIFICATES else 0
            val pi = pm.getPackageArchiveInfo(out.path, flags)
            if (pi == null || pi.packageName != ctx.packageName) { out.delete(); status = "İndirilen dosya geçersiz (paket uyuşmuyor)."; return null }
            @Suppress("DEPRECATION") val code = if (Build.VERSION.SDK_INT >= 28) pi.longVersionCode.toInt() else pi.versionCode
            if (code < latestCode) { out.delete(); status = "İndirilen sürüm beklenenden eski, tekrar deneyin."; return null }
            val mine = certs(pm.getPackageInfo(ctx.packageName, flags)); val theirs = certs(pi)
            if (mine.isNotEmpty() && theirs.isNotEmpty() && mine.intersect(theirs).isEmpty()) {
                status = "İmza uyuşmuyor: bu kurulum farklı anahtarla imzalanmış. Önce uygulamayı kaldırıp son sürümü bir kez elle kurun."
                return null
            }
            status = "İndirildi, doğrulandı."
            return out
        } catch (e: Exception) {
            status = "İndirilemedi: ${e.message}"; return null
        } finally { downloading = false }
    }

    suspend fun install(ctx: Context, f: File) {
        if (Root.has == true) {
            status = "Yükleniyor…"
            val r = Root.su("pm install -r -d " + shq(f.path) + " 2>&1")
            status = if (r.contains("Success")) "Güncelleme yüklendi." else "Yükleme başarısız: " + r.trim()
        } else withContext(Dispatchers.Main) { doInstall(ctx, f); status = "Sistem yükleyicisi açıldı, onaylayın." }
    }
}

@Composable
fun BoxScope.UpdateToast(onOpen: () -> Unit, onLater: () -> Unit) {
    Column(
        Modifier.align(Alignment.BottomEnd).padding(12.dp).width(300.dp).clip(RoundedCornerShape(12.dp))
            .background(Color(0xF2262B33)).border(1.dp, LINE, RoundedCornerShape(12.dp)).padding(14.dp)
    ) {
        T("Bilgisayar Güncellemesi", 13, GREY)
        Spacer(Modifier.padding(2.dp))
        T("Yeni sürüm hazır: ${Upd.latestName}", 15, b = true, lines = 2)
        Spacer(Modifier.padding(4.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(Modifier.clip(RoundedCornerShape(6.dp)).background(Th.accent).clickable { onOpen() }.padding(horizontal = 14.dp, vertical = 8.dp)) { T("Güncelle", 13, Color.Black) }
            Row(Modifier.clip(RoundedCornerShape(6.dp)).background(Color(0x33FFFFFF)).clickable { onLater() }.padding(horizontal = 14.dp, vertical = 8.dp)) { T("Sonra", 13) }
        }
    }
}
