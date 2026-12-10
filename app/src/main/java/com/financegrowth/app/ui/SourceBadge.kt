package com.financegrowth.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.financegrowth.app.util.SourcePresets

@Composable
fun SourceBadge(
    iconKey: String,
    colorHex: Long,
    name: String,
    size: Dp = 40.dp
) {
    val brandColor = Color(colorHex)
    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(brandColor),
        contentAlignment = Alignment.Center
    ) {
        when (iconKey) {
            "CASH" -> Icon(
                imageVector = Icons.Default.Payments,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(size * 0.54f)
            )
            "UPI" -> Icon(
                imageVector = Icons.Default.QrCode2,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(size * 0.54f)
            )
            "BANK" -> Icon(
                imageVector = Icons.Default.AccountBalance,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(size * 0.52f)
            )
            else -> {
                val badge = SourcePresets.badgeTextFor(iconKey, name)
                Text(
                    text = badge,
                    color = Color.White,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = if (badge.length <= 2) 12.sp else if (badge.length == 3) 10.sp else 8.5.sp,
                    maxLines = 1
                )
            }
        }
    }
}
