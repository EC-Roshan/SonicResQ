package com.sonicresq.app.ui.sendhelp

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sonicresq.app.domain.model.Emergency
import com.sonicresq.app.domain.model.EmergencyCondition
import com.sonicresq.app.domain.model.EmergencyFactory
import com.sonicresq.app.domain.model.EmergencyType
import com.sonicresq.app.domain.model.LocationSource
import com.sonicresq.app.ui.components.BigButton
import com.sonicresq.app.ui.components.ChoiceChip
import com.sonicresq.app.ui.components.Panel
import com.sonicresq.app.ui.components.ScreenFrame
import com.sonicresq.app.ui.components.SectionLabel
import com.sonicresq.app.ui.components.SelectTile
import com.sonicresq.app.ui.components.emoji
import com.sonicresq.app.ui.components.locationSourceLabel
import com.sonicresq.app.ui.components.shortName
import com.sonicresq.app.ui.location.LocationManager
import com.sonicresq.app.ui.theme.Cyan
import com.sonicresq.app.ui.theme.NavyOutline
import com.sonicresq.app.ui.theme.NavyRaised
import com.sonicresq.app.ui.theme.SosRed
import com.sonicresq.app.ui.theme.TextMuted
import com.sonicresq.app.ui.theme.TextPrimary
import com.sonicresq.app.ui.theme.severityColor
import com.sonicresq.app.ui.theme.severityLabel
import kotlinx.coroutines.launch

/** Everything on one page: type, condition, urgency, people, location, broadcast. */
@Composable
fun SendHelpScreen(
    onBackClick: () -> Unit,
    onEmergencyReady: (Emergency) -> Unit
) {

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val locationManager = remember { LocationManager(context) }

    var type by remember { mutableStateOf(EmergencyType.SOS) }
    var condition by remember { mutableStateOf(EmergencyCondition.NONE) }
    var severity by remember { mutableIntStateOf(5) }
    var people by remember { mutableIntStateOf(1) }
    var location by remember { mutableStateOf("UNKNOWN") }
    var locationSource by remember { mutableStateOf(LocationSource.UNKNOWN) }
    var locating by remember { mutableStateOf(false) }

    suspend fun refreshLocation() {
        if (!locationManager.hasPermission()) return
        locating = true
        val result = locationManager.getCurrentLocation()
        location = result.location
        locationSource = result.source
        locating = false
    }

    LaunchedEffect(Unit) { refreshLocation() }

    ScreenFrame(
        onBack = onBackClick,
        bottomBar = {
            BigButton(
                text = "🚨  BROADCAST EMERGENCY",
                color = SosRed,
                onClick = {
                    EmergencyFactory.create(
                        type = type,
                        severity = severity,
                        victims = people,
                        condition = condition,
                        location = location,
                        locationSource = locationSource
                    )
                        .onSuccess(onEmergencyReady)
                        .onFailure {
                            Toast.makeText(context, it.message ?: "Please check the form", Toast.LENGTH_LONG).show()
                        }
                }
            )
        }
    ) {

        item {
            Column {
                Text("Send help", color = TextPrimary, fontSize = 26.sp, fontWeight = FontWeight.ExtraBold)
                Text("Fill what you can. Everything has a default.", color = TextMuted, fontSize = 14.sp)
            }
        }

        // ---------------- TYPE ----------------
        item {
            Column {
                SectionLabel("What happened?")
                Spacer(modifier = Modifier.height(10.dp))
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    EmergencyType.entries.chunked(3).forEach { row ->
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            row.forEach { option ->
                                SelectTile(
                                    emoji = option.emoji,
                                    label = option.shortName,
                                    selected = option == type,
                                    accent = SosRed,
                                    onClick = { type = option },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }
        }

        // ---------------- CONDITION ----------------
        item {
            Column {
                SectionLabel("Condition")
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    EmergencyCondition.entries.forEach { option ->
                        ChoiceChip(
                            label = option.displayName,
                            selected = option == condition,
                            accent = Cyan,
                            onClick = { condition = option }
                        )
                    }
                }
            }
        }

        // ---------------- URGENCY ----------------
        item {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    SectionLabel("Urgency")
                    Spacer(modifier = Modifier.weight(1f))
                    Text(
                        severityLabel(severity),
                        color = severityColor(severity),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 1.sp
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    (1..5).forEach { level ->
                        ChoiceChip(
                            label = level.toString(),
                            selected = level == severity,
                            accent = severityColor(level),
                            onClick = { severity = level },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        // ---------------- PEOPLE ----------------
        item {
            Column {
                SectionLabel("People needing help")
                Spacer(modifier = Modifier.height(10.dp))
                Panel {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        StepButton("−") { if (people > 1) people-- }
                        Text(
                            text = people.toString(),
                            modifier = Modifier.weight(1f),
                            color = TextPrimary,
                            fontSize = 34.sp,
                            fontWeight = FontWeight.ExtraBold,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                        )
                        StepButton("+") { if (people < 99) people++ }
                    }
                }
            }
        }

        // ---------------- LOCATION ----------------
        item {
            Column {
                SectionLabel("Location")
                Spacer(modifier = Modifier.height(10.dp))
                Panel {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("📍", fontSize = 22.sp)
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (locating) "Finding your location…" else location,
                                color = TextPrimary,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = if (locationManager.hasPermission()) locationSourceLabel(locationSource)
                                else "Allow location permission to include it",
                                color = TextMuted,
                                fontSize = 12.sp
                            )
                        }
                        StepButton("↻") { scope.launch { refreshLocation() } }
                    }
                }
            }
        }
    }
}

@Composable
private fun StepButton(symbol: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(48.dp)
            .clip(CircleShape)
            .background(NavyRaised)
            .border(1.dp, NavyOutline, CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(symbol, color = TextPrimary, fontSize = 22.sp, fontWeight = FontWeight.Bold)
    }
}
