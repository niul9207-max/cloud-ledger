package com.example.yunzhangben.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.yunzhangben.ui.theme.Divider
import com.example.yunzhangben.ui.theme.Primary
import com.example.yunzhangben.ui.theme.Surface
import com.example.yunzhangben.ui.theme.TextPrimary
import com.example.yunzhangben.ui.theme.TextSecondary
import com.example.yunzhangben.ui.theme.WarningColor

@Composable
fun PageHeader(
    title: String,
    subtitle: String? = null,
    trailing: (@Composable () -> Unit)? = null
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, fontSize = 25.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
            if (subtitle != null) {
                Text(subtitle, fontSize = 12.sp, color = TextSecondary)
            }
        }
        trailing?.invoke()
    }
}

@Composable
fun SyncBadge(pending: Int, modifier: Modifier = Modifier) {
    val synced = pending == 0
    val color = if (synced) TextSecondary else WarningColor
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(if (synced) Color(0xFFEFF3FA) else Color(0xFFFFF4E3))
            .padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier.size(6.dp).clip(CircleShape)
                .background(if (synced) Color(0xFF9CA3AF) else WarningColor)
        )
        Text(
            if (synced) " 已同步" else " 待同步 $pending",
            fontSize = 11.sp,
            color = color,
            fontWeight = FontWeight.Medium
        )
    }
}

@Composable
fun AppCard(
    modifier: Modifier = Modifier,
    color: Color = Surface,
    content: @Composable () -> Unit
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(color)
            .padding(16.dp)
    ) {
        content()
    }
}

@Composable
fun CategoryBadge(icon: String, size: Int = 42, background: Color = Color(0xFFF1F4FA)) {
    Box(
        modifier = Modifier
            .size(size.dp)
            .clip(CircleShape)
            .background(background),
        contentAlignment = Alignment.Center
    ) {
        Text(icon, fontSize = (size * 0.46f).sp)
    }
}

@Composable
fun EmptyState(text: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.fillMaxWidth().padding(vertical = 40.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text("—", fontSize = 28.sp, color = Divider)
        Text(text, fontSize = 13.sp, color = TextSecondary, modifier = Modifier.padding(top = 6.dp))
    }
}

@Composable
fun ClickRow(
    title: String,
    titleColor: Color = TextPrimary,
    trailing: @Composable () -> Unit = { Text("›", fontSize = 18.sp, color = TextSecondary) },
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(title, fontSize = 15.sp, color = titleColor, modifier = Modifier.weight(1f))
        trailing()
    }
}

@Composable
fun SectionTitle(text: String, action: String? = null, onAction: (() -> Unit)? = null) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = TextPrimary,
            modifier = Modifier.weight(1f))
        if (action != null && onAction != null) {
            Text(action, fontSize = 12.sp, color = Primary, modifier = Modifier.clickable(onClick = onAction))
        }
    }
}
