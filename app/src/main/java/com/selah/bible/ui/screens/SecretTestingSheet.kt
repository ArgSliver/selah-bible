package com.selah.bible.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Science
import androidx.compose.material.icons.outlined.Widgets
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.selah.bible.data.SeasonalCalendar
import com.selah.bible.data.SelahHoliday
import com.selah.bible.data.UserSettings
import com.selah.bible.data.VotdPassage
import com.selah.bible.ui.components.SectionLabel
import com.selah.bible.ui.theme.LocalSelahPalette
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SecretTestingSheet(
    settings: UserSettings,
    currentVotd: VotdPassage,
    onSetSimulatedHoliday: (String) -> Unit,
    onToggleSeasonalVisuals: (Boolean) -> Unit,
    onPreviewHolidayModal: (SelahHoliday) -> Unit,
    onDrawFreshVotd: () -> Unit,
    onOpenChristmasChallenge: () -> Unit,
    onOpenHomePreview: () -> Unit,
    onSendTestDailyNotif: () -> Unit,
    onSendTestChallengeNotif: () -> Unit,
    onRefreshWidgets: () -> Unit,
    onDismiss: () -> Unit
) {
    val palette = LocalSelahPalette.current
    val activeHoliday = SeasonalCalendar.activeHoliday(settings)
    val effectiveDate = SeasonalCalendar.effectiveDate(settings)

    // In-lab Flame Ripple animation preview
    var flameTestTrigger by remember { mutableIntStateOf(0) }
    val rippleProgress = remember { Animatable(0f) }
    val flameScale = remember { Animatable(1f) }
    val flameFlash = remember { Animatable(0f) }

    LaunchedEffect(flameTestTrigger) {
        if (flameTestTrigger > 0) {
            rippleProgress.snapTo(0f)
            flameScale.snapTo(1f)
            flameFlash.snapTo(1f)
            launch { rippleProgress.animateTo(1f, tween(540, easing = FastOutSlowInEasing)) }
            launch { flameFlash.animateTo(0f, tween(480, easing = FastOutSlowInEasing)) }
            launch {
                flameScale.animateTo(1.26f, tween(130, easing = FastOutSlowInEasing))
                flameScale.animateTo(0.95f, tween(110, easing = FastOutSlowInEasing))
                flameScale.animateTo(1.0f, tween(140, easing = FastOutSlowInEasing))
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = palette.surface
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 660.dp),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Outlined.Science,
                        contentDescription = null,
                        tint = palette.accent,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Column {
                        Text(
                            text = "Selah Feature Testing Lab",
                            color = palette.textPrimary,
                            fontSize = 19.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Effective date: $effectiveDate • ${SeasonalCalendar.simulationLabel(settings.debugSimulatedHoliday)}",
                            color = palette.textSecondary,
                            fontSize = 12.sp
                        )
                    }
                }
            }

            // 1. Holiday & Season Simulator
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(palette.surfaceAlt)
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SectionLabel("1. Simulate Holiday / Season")
                    Text(
                        text = "Simulates the date across the entire app (Home greeting, Holiday VOTD, Snowfall / Leaves / Sunrise visuals, and Advent prompt).",
                        color = palette.textSecondary,
                        fontSize = 11.5.sp,
                        lineHeight = 16.sp
                    )
                    val simOptions = listOf(
                        SeasonalCalendar.SIM_AUTO to "Real Date (Auto)",
                        SelahHoliday.CHRISTMAS.id to "Christmas (Dec 25)",
                        SeasonalCalendar.SIM_ADVENT to "Advent (Dec 12)",
                        SelahHoliday.THANKSGIVING.id to "Thanksgiving",
                        SelahHoliday.PALM_SUNDAY.id to "Palm Sunday",
                        SelahHoliday.EASTER.id to "Easter Sunday"
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        simOptions.forEach { (id, label) ->
                            val selected = settings.debugSimulatedHoliday == id
                            Surface(
                                onClick = { onSetSimulatedHoliday(id) },
                                shape = RoundedCornerShape(10.dp),
                                color = if (selected) palette.accent else palette.surface,
                                border = BorderStroke(1.dp, if (selected) palette.accent else palette.border)
                            ) {
                                Text(
                                    text = label,
                                    color = if (selected) palette.onAccent else palette.textPrimary,
                                    fontSize = 12.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = {
                                onDismiss()
                                onOpenHomePreview()
                            },
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = palette.accent,
                                contentColor = palette.onAccent
                            ),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text("View on Home Page", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                        if (SeasonalCalendar.isSimulationActive(settings)) {
                            OutlinedButton(
                                onClick = { onSetSimulatedHoliday(SeasonalCalendar.SIM_AUTO) },
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, palette.border)
                            ) {
                                Text("Reset Date", color = palette.textPrimary, fontSize = 12.sp)
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = activeHoliday?.visualLabel ?: "Seasonal Visual Effects",
                                color = palette.textPrimary,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = if (activeHoliday != null) {
                                    "Active right now for ${activeHoliday.displayName}"
                                } else {
                                    "Pick a holiday above to preview Snowfall, Leaves, Palm Motes, or Sunrise Rays"
                                },
                                color = palette.textSecondary,
                                fontSize = 11.sp
                            )
                        }
                        Switch(
                            checked = settings.seasonalVisualsEnabled,
                            onCheckedChange = onToggleSeasonalVisuals
                        )
                    }
                }
            }

            // 2. Holiday Devotional Modals Preview
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(palette.surfaceAlt)
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SectionLabel("2. Preview Holiday Devotional Pages")
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SelahHoliday.entries.forEach { holiday ->
                            val tint = Color(holiday.accentHex)
                            Surface(
                                onClick = { onPreviewHolidayModal(holiday) },
                                shape = RoundedCornerShape(10.dp),
                                color = tint.copy(alpha = 0.16f),
                                border = BorderStroke(1.dp, tint.copy(alpha = 0.5f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        Icons.Outlined.AutoAwesome,
                                        contentDescription = null,
                                        tint = tint,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(Modifier.width(5.dp))
                                    Text(
                                        text = holiday.displayName,
                                        color = palette.textPrimary,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                    }
                    OutlinedButton(
                        onClick = {
                            onDismiss()
                            onOpenChristmasChallenge()
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, palette.accent)
                    ) {
                        Icon(Icons.Outlined.CalendarMonth, contentDescription = null, tint = palette.accent, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Open 25-Day Christmas Devotional Challenge", color = palette.accent, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }

            // 3. Holiday / Daily VOTD Randomizer Tester
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(palette.surfaceAlt)
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SectionLabel("3. Verse of the Day Tester")
                    Text(
                        text = "${currentVotd.reference()} (${currentVotd.translationCode})",
                        color = palette.accent,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "“${currentVotd.text}”",
                        color = palette.textPrimary,
                        fontSize = 12.5.sp,
                        lineHeight = 18.sp
                    )
                    OutlinedButton(
                        onClick = onDrawFreshVotd,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, palette.border)
                    ) {
                        Icon(Icons.Outlined.Refresh, contentDescription = null, tint = palette.accent, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (activeHoliday != null) "Draw Another ${activeHoliday.displayName} Verse" else "Draw Fresh Daily Verse",
                            color = palette.textPrimary,
                            fontSize = 12.sp
                        )
                    }
                }
            }

            // 4. Flame Ripple, Notifications & Widgets Tester
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(palette.surfaceAlt)
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    SectionLabel("4. Animations, Notifications & Widgets")

                    // Flame ripple preview row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier.size(34.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                val rp = rippleProgress.value
                                if (rp in 0.01f..0.99f) {
                                    Box(
                                        modifier = Modifier
                                            .size(22.dp)
                                            .graphicsLayer {
                                                val s = 1f + rp * 1.45f
                                                scaleX = s
                                                scaleY = s
                                                alpha = (1f - rp) * 0.72f
                                            }
                                            .border(2.dp, Color(0xFFFF8C3A), CircleShape)
                                    )
                                }
                                Icon(
                                    imageVector = Icons.Outlined.LocalFireDepartment,
                                    contentDescription = null,
                                    tint = lerp(palette.accent, Color(0xFFFF7A29), flameFlash.value),
                                    modifier = Modifier
                                        .size(22.dp)
                                        .graphicsLayer {
                                            scaleX = flameScale.value
                                            scaleY = flameScale.value
                                        }
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                            Text("Streak Flame Ripple", color = palette.textPrimary, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                        }
                        Surface(
                            onClick = { flameTestTrigger++ },
                            shape = RoundedCornerShape(8.dp),
                            color = palette.accent
                        ) {
                            Text(
                                text = "Trigger",
                                color = palette.onAccent,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = onSendTestDailyNotif,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, palette.border)
                        ) {
                            Icon(Icons.Outlined.NotificationsActive, contentDescription = null, tint = palette.accent, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Test Daily Notif", color = palette.textPrimary, fontSize = 11.sp)
                        }
                        OutlinedButton(
                            onClick = onSendTestChallengeNotif,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, palette.border)
                        ) {
                            Icon(Icons.Outlined.NotificationsActive, contentDescription = null, tint = palette.accent, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Test Plan Notif", color = palette.textPrimary, fontSize = 11.sp)
                        }
                    }

                    OutlinedButton(
                        onClick = onRefreshWidgets,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, palette.border)
                    ) {
                        Icon(Icons.Outlined.Widgets, contentDescription = null, tint = palette.accent, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Force Sync Home Screen Widgets", color = palette.textPrimary, fontSize = 12.sp)
                    }
                }
            }
        }
    }
}
