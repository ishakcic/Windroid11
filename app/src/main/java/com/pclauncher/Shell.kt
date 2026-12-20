package com.pclauncher

import android.os.Environment
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.*
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date

/* ---- Çizilmiş Windows 10 simgeleri ---- */
@Composable
fun FolderIcon(s: Int, blue: Boolean = false) {
    Canvas(Modifier.size(s.dp)) {
        val w = size.width; val h = size.height
        drawRoundRect(Color(0xFFE8A712), Offset(w * 0.06f, h * 0.12f), Size(w * 0.34f, h * 0.18f), CornerRadius(w * 0.04f))
        drawRoundRect(Color(0xFFE8A712), Offset(w * 0.06f, h * 0.2f), Size(w * 0.88f, h * 0.68f), CornerRadius(w * 0.05f))
        drawRoundRect(Color(0xFFFFD25A), Offset(w * 0.06f, h * 0.32f), Size(w * 0.88f, h * 0.56f), CornerRadius(w * 0.05f))
        if (blue) drawRect(Color(0xFF2D9CDB), Offset(w * 0.06f, h * 0.74f), Size(w * 0.88f, h * 0.14f))
    }
}

@Composable
fun PcIcon(s: Int) {
    Canvas(Modifier.size(s.dp)) {
        val w = size.width; val h = size.height
        drawRoundRect(Color(0xFF9AA7B5), Offset(w * 0.05f, h * 0.1f), Size(w * 0.9f, h * 0.62f), CornerRadius(w * 0.05f))
        drawRect(Brush.linearGradient(listOf(Color(0xFF4CC2FF), Color(0xFF0A6ED1))), Offset(w * 0.1f, h * 0.16f), Size(w * 0.8f, h * 0.5f))
        drawRect(Color(0xFF9AA7B5), Offset(w * 0.4f, h * 0.72f), Size(w * 0.2f, h * 0.1f))
        drawRoundRect(Color(0xFF9AA7B5), Offset(w * 0.25f, h * 0.82f), Size(w * 0.5f, h * 0.08f), CornerRadius(w * 0.03f))
    }
}

@Composable
fun BinIcon(s: Int) {
    Canvas(Modifier.size(s.dp)) {
        val w = size.width; val h = size.height
        drawRoundRect(Color(0xFFDDE6EE), Offset(w * 0.2f, h * 0.22f), Size(w * 0.6f, h * 0.68f), CornerRadius(w * 0.06f))
        drawRoundRect(Color(0xFFB8C4CE), Offset(w * 0.14f, h * 0.12f), Size(w * 0.72f, h * 0.12f), CornerRadius(w * 0.04f))
        drawRect(Color(0xFFB8C4CE), Offset(w * 0.4f, h * 0.06f), Size(w * 0.2f, h * 0.08f))
        for (i in 0..2) drawRect(Color(0xFF8FA2B2), Offset(w * (0.32f + 0.14f * i), h * 0.32f), Size(w * 0.04f, h * 0.5f))
    }
}

/* ---- Geri Dönüşüm Kutusu ---- */
object Bin {
    val dir = File(Environment.getExternalStorageDirectory(), ".PCRecycle")
    var rev by mutableStateOf(0)
    fun put(f: File) {
        try {
            dir.mkdirs()
            val id = System.currentTimeMillis().toString() + "__" + f.name
            val t = File(dir, id)
            if (!f.renameTo(t)) { f.copyRecursively(t); f.deleteRecursively() }
            File(dir, "$id.origin").writeText(f.path)
            rev++
        } catch (_: Exception) {}
    }
    fun items(): List<File> = dir.listFiles()?.filter { !it.name.endsWith(".origin") }?.sortedByDescending { it.name } ?: emptyList()
    fun origin(f: File): String = try { File(dir, f.name + ".origin").readText() } catch (e: Exception) { "" }
    fun label(f: File): String = f.name.substringAfter("__")
    fun restore(f: File) {
        try {
            val o = File(origin(f)); o.parentFile?.mkdirs()
            var t = o; var i = 1
            while (t.exists()) { i++; t = File(o.parentFile, o.nameWithoutExtension + " ($i)" + (if (o.extension.isEmpty()) "" else "." + o.extension)) }
            if (!f.renameTo(t)) { f.copyRecursively(t); f.deleteRecursively() }
            File(dir, f.name + ".origin").delete(); rev++
        } catch (_: Exception) {}
    }
    fun empty() { dir.listFiles()?.forEach { it.deleteRecursively() }; rev++ }
}

/* ---- Açılış / kilit / oturum açma ---- */
@Composable
fun BootScreen() {
    val t = rememberInfiniteTransition(label = "boot")
    val a by t.animateFloat(0f, 360f, infiniteRepeatable(tween(1100, easing = LinearEasing), RepeatMode.Restart), label = "arc")
    Box(Modifier.fillMaxSize().background(Color.Black), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            WinLogo(84, Color(0xFF0A84FF))
            Spacer(Modifier.height(56.dp))
            Canvas(Modifier.size(36.dp)) { drawArc(Color.White, a, 110f, false, style = Stroke(5f, cap = StrokeCap.Round)) }
        }
    }
}

@Composable
fun LockScreen(now: Date, onOpen: () -> Unit) {
    Box(Modifier.fillMaxSize().background(Color(0x55000000)).clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { onOpen() }) {
        Column(Modifier.align(Alignment.BottomStart).padding(start = 36.dp, bottom = 110.dp)) {
            T(SimpleDateFormat("HH:mm", TR).format(now), 84)
            T(SimpleDateFormat("d MMMM, EEEE", TR).format(now), 24)
        }
        T("Başlamak için dokunun", 13, Color(0xCCFFFFFF), Modifier.align(Alignment.BottomCenter).padding(bottom = 36.dp))
    }
}

@Composable
fun LoginScreen(onLogin: () -> Unit, onPower: () -> Unit) {
    Box(Modifier.fillMaxSize().background(Color(0xCC101820)).clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { }) {
        Column(Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.size(120.dp).clip(CircleShape).background(Color(0xFF5A5A5A)), contentAlignment = Alignment.Center) { Ico(Ic.person, 96, Color(0xFFDDDDDD)) }
            Spacer(Modifier.height(18.dp)); T("Kullanıcı", 24)
            Spacer(Modifier.height(18.dp))
            Box(Modifier.background(Th.accent).clickable { onLogin() }.padding(horizontal = 40.dp, vertical = 12.dp)) { T("Oturum aç", 14) }
        }
        Row(Modifier.align(Alignment.BottomEnd).padding(24.dp), horizontalArrangement = Arrangement.spacedBy(22.dp)) {
            Ico(Ic.wifi, 22); Ico(Ic.access, 22)
            Box(Modifier.clickable { onPower() }) { Ico(Ic.power, 22) }
        }
    }
}

/* ---- Win11 görev çubuğu / masaüstü yardımcıları ---- */
@Composable
fun WeatherGlyph() {
    Canvas(Modifier.size(22.dp)) {
        val w = size.width
        drawCircle(Color(0xFFFFB900), w * 0.28f, Offset(w * 0.42f, w * 0.4f))
        drawRoundRect(Color(0xFFF2F2F2), Offset(w * 0.25f, w * 0.5f), Size(w * 0.7f, w * 0.34f), CornerRadius(w * 0.17f))
    }
}

@Composable
fun SnapGlyph() {
    Canvas(Modifier.size(26.dp)) {
        val w = size.width
        drawRoundRect(Color(0xFF5AB4FF), Offset(w * 0.05f, w * 0.1f), Size(w * 0.42f, w * 0.8f), CornerRadius(w * 0.06f))
        drawRoundRect(Color(0xFFE8F2FF), Offset(w * 0.53f, w * 0.1f), Size(w * 0.42f, w * 0.36f), CornerRadius(w * 0.06f))
        drawRoundRect(Color(0xFF5AB4FF), Offset(w * 0.53f, w * 0.54f), Size(w * 0.42f, w * 0.36f), CornerRadius(w * 0.06f))
    }
}

/** Masaüstü kısayol oku. */
@Composable
fun WithArrow(content: @Composable () -> Unit) {
    Box {
        content()
        Box(Modifier.align(Alignment.BottomStart).size(14.dp).background(Color.White), contentAlignment = Alignment.Center) {
            androidx.compose.material3.Text("↗", color = Color(0xFF0078D4), fontSize = 9.sp)
        }
    }
}

/** Win11 tarzı renkli klasör: gövde rengi + üstte simge. */
@Composable
fun TypedFolder(glyph: androidx.compose.ui.graphics.vector.ImageVector, body: Color, s: Int) {
    Box(contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(s.dp)) {
            val w = size.width; val h = size.height
            drawRoundRect(body.copy(alpha = 0.65f), Offset(w * 0.06f, h * 0.14f), Size(w * 0.38f, h * 0.2f), CornerRadius(w * 0.05f))
            drawRoundRect(body, Offset(w * 0.06f, h * 0.24f), Size(w * 0.88f, h * 0.66f), CornerRadius(w * 0.06f))
        }
        Ico(glyph, (s * 0.46f).toInt(), Color.White, Modifier.padding(top = (s * 0.1f).dp))
    }
}
