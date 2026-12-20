package com.personal.windroid11.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CropSquare
import androidx.compose.material.icons.filled.Minimize
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.personal.windroid11.ui.theme.Win11Accent

/**
 * Otantik 4 kareli Windows 11 logosu.
 */
@Composable
fun Windows11Logo(size: Dp = 22.dp) {
    Canvas(modifier = Modifier.size(size)) {
        val gap = this.size.width * 0.08f
        val cell = (this.size.width - gap) / 2f

        drawRect(color = Color(0xFF4CC2FF), topLeft = Offset(0f, 0f), size = Size(cell, cell))
        drawRect(color = Color(0xFF2899F5), topLeft = Offset(cell + gap, 0f), size = Size(cell, cell))
        drawRect(color = Color(0xFF0078D4), topLeft = Offset(0f, cell + gap), size = Size(cell, cell))
        drawRect(color = Color(0xFF005FB8), topLeft = Offset(cell + gap, cell + gap), size = Size(cell, cell))
    }
}

/**
 * Birebir Windows 11 hap şeklinde açma/kapama anahtarı.
 */
@Composable
fun Win11ToggleSwitch(
    checked: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .width(42.dp)
            .height(22.dp)
            .clip(RoundedCornerShape(11.dp))
            .background(if (checked) Win11Accent else Color.Transparent)
            .border(
                width = 1.2.dp,
                color = if (checked) Win11Accent else Color(0xFF9B9B9B),
                shape = RoundedCornerShape(11.dp)
            )
            .clickable(onClick = onToggle)
            .padding(horizontal = 4.dp),
        contentAlignment = if (checked) Alignment.CenterEnd else Alignment.CenterStart
    ) {
        Box(
            modifier = Modifier
                .size(14.dp)
                .clip(CircleShape)
                .background(if (checked) Color.Black else Color(0xFFD0D0D0))
        )
    }
}

/**
 * Windows 11 Pencere Başlık Çubuğu (─, □, ✕ düğmeleriyle).
 */
@Composable
fun Win11WindowTitleBar(
    title: String,
    icon: ImageVector,
    iconTint: Color,
    isMaximized: Boolean,
    onMinimize: () -> Unit,
    onToggleMaximize: () -> Unit,
    onClose: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(38.dp)
            .background(Color(0xFF19191B))
            .padding(start = 12.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = title,
                color = Color.White,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium
            )
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            WindowControlButton(
                icon = Icons.Default.Minimize,
                contentDescription = "Küçült",
                hoverColor = Color(0x22FFFFFF),
                onClick = onMinimize
            )
            WindowControlButton(
                icon = Icons.Default.CropSquare,
                contentDescription = if (isMaximized) "Küçük Pencere" else "Tam Ekran",
                hoverColor = Color(0x22FFFFFF),
                onClick = onToggleMaximize
            )
            WindowControlButton(
                icon = Icons.Default.Close,
                contentDescription = "Kapat",
                hoverColor = Color(0xFFE81123),
                isClose = true,
                onClick = onClose
            )
        }
    }
}

@Composable
private fun WindowControlButton(
    icon: ImageVector,
    contentDescription: String,
    hoverColor: Color,
    isClose: Boolean = false,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(width = 36.dp, height = 30.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(if (isClose) hoverColor.copy(alpha = 0.78f) else Color.Transparent)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = Color.White,
            modifier = Modifier.size(14.dp)
        )
    }
}
