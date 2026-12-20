package com.pclauncher

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun Chk(on: Boolean, label: String, onToggle: () -> Unit) {
    Row(Modifier.clickable { onToggle() }, verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(20.dp).clip(RoundedCornerShape(4.dp)).background(if (on) Color(0xFF4CC2FF) else Color(0xFF3A4245)), contentAlignment = Alignment.Center) {
            if (on) Ico(Ic.check, 14, Color(0xFF0B2A3A))
        }
        Spacer(Modifier.width(8.dp)); T(label, 14, lines = 2)
    }
}

/** HyperDroid "Uygulama Yükleyici": bir web sitesini uygulama gibi yükler (masaüstü kısayolu + kendi penceresi). */
@Composable
fun WebInstaller(onInstall: (String, String, Boolean) -> Unit) {
    var name by remember { mutableStateOf("") }
    var url by remember { mutableStateOf("") }
    var autoIcon by remember { mutableStateOf(true) }
    var shortcut by remember { mutableStateOf(true) }
    var msg by remember { mutableStateOf("") }
    Column(Modifier.fillMaxSize().background(Color(0xFF1E2426))) {
        Row(Modifier.weight(1f).fillMaxWidth().padding(24.dp)) {
            Column(Modifier.weight(1f)) {
                Box {
                    if (name.isEmpty()) Text("Uygulama Adı", color = Color(0xFF8A9499), fontSize = 34.sp)
                    BasicTextField(name, { name = it }, singleLine = true, textStyle = TextStyle(color = Color.White, fontSize = 34.sp), cursorBrush = SolidColor(Color.White))
                }
                Box(Modifier.padding(vertical = 10.dp).fillMaxWidth().height(1.dp).background(Color(0x22FFFFFF)))
                Box(Modifier.fillMaxWidth().height(44.dp).clip(RoundedCornerShape(6.dp)).background(Color(0xFF2A3133)).padding(horizontal = 14.dp), contentAlignment = Alignment.CenterStart) {
                    if (url.isEmpty()) T("https://www.app.com", 15, Color(0xFF8A9499))
                    BasicTextField(url, { url = it }, singleLine = true, textStyle = TextStyle(color = Color.White, fontSize = 15.sp), cursorBrush = SolidColor(Color.White))
                }
                Spacer(Modifier.height(12.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Chk(autoIcon, "Simge") { autoIcon = !autoIcon }
                    T("  •  ", 14); T("Uygulama başlatıldığında otomatik yükle.", 14, lines = 2)
                }
                Spacer(Modifier.height(16.dp))
                T("Özellikler", 15)
                Spacer(Modifier.height(6.dp))
                T("•  ui.CONNECTION.INTERNET", 14, Color(0xFFB8C0C4)); T("•  ui.WINDOW.RESIZABLE", 14, Color(0xFFB8C0C4))
            }
            Spacer(Modifier.width(16.dp))
            Box(Modifier.size(94.dp).background(Color(0xFF5BCBFF)), contentAlignment = Alignment.Center) {
                Ico(Ic.image, 56, Color(0xFF0D47A1))
                Box(Modifier.align(Alignment.BottomEnd).padding(8.dp).size(24.dp).clip(CircleShape).background(Color(0xFF2EC4A6)), contentAlignment = Alignment.Center) { Ico(Ic.refresh, 14, Color.White) }
            }
        }
        Row(Modifier.fillMaxWidth().background(Color(0xFF191E20)).padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Chk(shortcut, "Masaüstü kısayolu oluştur") { shortcut = !shortcut }
            Spacer(Modifier.weight(1f))
            if (msg.isNotEmpty()) T(msg, 12, Color(0xFFB8C0C4), Modifier.padding(end = 12.dp))
            Box(Modifier.clip(RoundedCornerShape(4.dp)).background(Color(0xFF4CC2FF)).clickable {
                val n = name.trim(); var u = url.trim()
                if (n.isEmpty() || u.isEmpty()) msg = "Ad ve adres gerekli"
                else {
                    if (!u.startsWith("http")) u = "https://$u"
                    onInstall(n, u, shortcut); msg = "“$n” yüklendi"; name = ""; url = ""
                }
            }.padding(horizontal = 28.dp, vertical = 10.dp)) { T("Yükle", 14, Color(0xFF0B2A3A)) }
        }
    }
}
