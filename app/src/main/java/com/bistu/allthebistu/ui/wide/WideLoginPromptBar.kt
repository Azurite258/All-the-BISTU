package com.bistu.allthebistu.ui.wide

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** 宽屏平板用的紧凑登录提示胶囊（替代手机端的全宽横条）。 */
@Composable
internal fun WideLoginPromptBar(
    onLogin: () -> Unit,
    onDismiss: () -> Unit
) {
    val t = rememberWideTokens()
    val shape = RoundedCornerShape(99.dp)
    Row(
        modifier = Modifier
            .shadow(10.dp, shape, clip = false)
            .clip(shape)
            .background(t.cardSolid.copy(alpha = 0.96f))
            .border(1.dp, t.cardBorder, shape)
            .padding(start = 14.dp, end = 8.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = "还没登录",
            fontSize = 12.5.sp,
            fontWeight = FontWeight.SemiBold,
            color = t.textPrimary
        )
        Text(
            text = "登录后同步课表与成绩",
            fontSize = 11.5.sp,
            color = t.textMuted,
            maxLines = 1
        )
        WideChip(text = "去登录", onClick = onLogin, primary = true, height = 28.dp)
        Text(
            text = "稍后",
            fontSize = 11.5.sp,
            color = t.textMuted,
            modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .clickable(onClick = onDismiss)
                .padding(horizontal = 6.dp, vertical = 6.dp)
        )
    }
}
