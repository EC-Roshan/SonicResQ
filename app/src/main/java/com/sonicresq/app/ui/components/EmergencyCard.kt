package com.sonicresq.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sonicresq.app.domain.model.Emergency
import com.sonicresq.app.domain.model.EmergencyStatus
import com.sonicresq.app.domain.model.LocationSource
import com.sonicresq.app.ui.theme.NavyOutline
import com.sonicresq.app.ui.theme.NavySurface
import com.sonicresq.app.ui.theme.TextMuted
import com.sonicresq.app.ui.theme.TextPrimary
import com.sonicresq.app.ui.theme.severityColor
import com.sonicresq.app.ui.theme.severityLabel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** One compact row in a list of emergencies. */
@Composable
fun EmergencyHistoryCard(
    emergency: Emergency,
    onClick: () -> Unit
) {
    val color = severityColor(emergency.severity)

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        color = NavySurface,
        border = BorderStroke(1.dp, NavyOutline)
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(color.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center
            ) {
                Text(emergency.type.emoji, fontSize = 22.sp)
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = emergency.type.displayName,
                    color = TextPrimary,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "${severityLabel(emergency.severity)} • ${emergency.victims} people • ${shortTime(emergency.timestamp)}",
                    color = color,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(statusLabel(emergency.status), color = TextMuted, fontSize = 12.sp)
            }

            Text("›", color = TextMuted, fontSize = 24.sp)
        }
    }
}

fun statusLabel(status: EmergencyStatus): String =
    when (status) {
        EmergencyStatus.DRAFT -> "Draft"
        EmergencyStatus.READY -> "Ready"
        EmergencyStatus.SENDING -> "📡 Sending…"
        EmergencyStatus.SENT -> "📤 Sent • no reply yet"
        EmergencyStatus.RECEIVED -> "📥 Received from nearby phone"
        EmergencyStatus.ACKNOWLEDGED -> "✅ Help acknowledged"
        EmergencyStatus.FAILED -> "⚠ Could not send"
    }

fun locationSourceLabel(source: LocationSource): String =
    when (source) {
        LocationSource.GPS -> "GPS"
        LocationSource.LAST_KNOWN -> "Last known location"
        LocationSource.MANUAL -> "Typed by user"
        LocationSource.UNKNOWN -> "Location unavailable"
    }

fun formatTimestamp(timestamp: Long): String =
    SimpleDateFormat("dd MMM yyyy • hh:mm a", Locale.getDefault()).format(Date(timestamp))

private fun shortTime(timestamp: Long): String =
    SimpleDateFormat("hh:mm a", Locale.getDefault()).format(Date(timestamp))
