package com.selah.bible.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.selah.bible.data.ReadingPlan
import com.selah.bible.data.ReadingPlanCatalog
import com.selah.bible.data.UserSettings
import com.selah.bible.ui.components.SectionLabel
import com.selah.bible.ui.components.SelahCard
import com.selah.bible.ui.theme.LocalSelahPalette
import java.time.LocalDate

@Composable
fun PlansScreen(
    settings: UserSettings,
    availablePlans: List<ReadingPlan>,
    activePlan: ReadingPlan,
    completedKeys: Set<String>,
    onStartPlan: (String) -> Unit,
    onStopPlan: () -> Unit,
    onSelectPlan: (String) -> Unit,
    onToggleChapterDone: (planId: String, chapterKey: String, completed: Boolean) -> Unit,
    onResetPlan: (String) -> Unit,
    onOpenChapter: (bookId: Int, chapter: Int) -> Unit
) {
    val palette = LocalSelahPalette.current
    var showManageDialog by remember { mutableStateOf(false) }
    var previewPlanId by remember(settings.activePlanId, availablePlans) {
        mutableStateOf(
            availablePlans.find { it.id == settings.activePlanId }?.id
                ?: availablePlans.firstOrNull()?.id
                ?: activePlan.id
        )
    }

    val isStarted = settings.hasStartedPlan
    val displayPlan = if (isStarted) {
        activePlan
    } else {
        availablePlans.find { it.id == previewPlanId } ?: availablePlans.firstOrNull() ?: activePlan
    }

    val todayNumber = ((LocalDate.now().toEpochDay() - settings.planStartEpochDay).toInt() + 1)
        .coerceIn(1, activePlan.totalDays)
    val completedDays = activePlan.days.count { day ->
        day.assignments.isNotEmpty() && day.assignments.all { it.key() in completedKeys }
    }
    val pct = if (activePlan.totalChapters > 0) {
        (completedKeys.size * 100) / activePlan.totalChapters
    } else 0

    val listState = rememberLazyListState()
    LaunchedEffect(activePlan.id, isStarted) {
        if (isStarted) {
            val firstIncompleteIdx = activePlan.days.indexOfFirst { d ->
                d.assignments.any { it.key() !in completedKeys }
            }.takeIf { it >= 0 } ?: (todayNumber - 1)
            listState.scrollToItem((firstIncompleteIdx + 2).coerceAtLeast(0))
        } else {
            listState.scrollToItem(0)
        }
    }

    LazyColumn(
        state = listState,
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Reading Challenges",
                        color = palette.textPrimary,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (isStarted) {
                            "100% offline • Progress counts toward your streak"
                        } else {
                            "Choose a plan and start whenever you're ready"
                        },
                        color = palette.textSecondary,
                        fontSize = 12.sp
                    )
                }
                if (isStarted) {
                    IconButton(onClick = { showManageDialog = true }) {
                        Icon(
                            imageVector = Icons.Outlined.RestartAlt,
                            contentDescription = "Manage Challenge",
                            tint = palette.textSecondary
                        )
                    }
                }
            }
        }

        // Plan Selector Row (seasonally filtered so Christmas Devotional only shows in Dec 1–25)
        item(key = "plan_selector") {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(availablePlans, key = { it.id }) { plan ->
                    val selected = plan.id == displayPlan.id
                    Surface(
                        onClick = {
                            if (isStarted) {
                                onSelectPlan(plan.id)
                            } else {
                                previewPlanId = plan.id
                            }
                        },
                        shape = RoundedCornerShape(12.dp),
                        color = if (selected) palette.accent else palette.surface,
                        border = BorderStroke(1.dp, if (selected) palette.accent else palette.border)
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                            Text(
                                text = plan.title,
                                color = if (selected) palette.onAccent else palette.textPrimary,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "${plan.totalDays} days • ${plan.totalChapters} ch",
                                color = if (selected) palette.onAccent.copy(alpha = 0.8f) else palette.textSecondary,
                                fontSize = 11.sp
                            )
                        }
                    }
                }
            }
        }

        if (!isStarted) {
            // Clean & simple Start Challenge card (no auto-start!)
            item(key = "start_preview") {
                val day1 = displayPlan.days.firstOrNull()
                SelahCard(modifier = Modifier.fillMaxWidth()) {
                    SectionLabel("Ready When You Are")
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = displayPlan.title,
                        color = palette.textPrimary,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = displayPlan.subtitle,
                        color = palette.textSecondary,
                        fontSize = 13.sp,
                        lineHeight = 19.sp
                    )
                    Spacer(Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = palette.surfaceAlt
                        ) {
                            Text(
                                text = "${displayPlan.totalDays} days",
                                color = palette.textPrimary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = palette.surfaceAlt
                        ) {
                            Text(
                                text = "${displayPlan.totalChapters} chapters",
                                color = palette.textPrimary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }

                    if (day1 != null) {
                        Spacer(Modifier.height(12.dp))
                        Text(
                            text = "Day 1 begins with: ${day1.assignments.joinToString(", ") { it.fullLabel() }}",
                            color = palette.textSecondary,
                            fontSize = 12.sp
                        )
                    }

                    Spacer(Modifier.height(16.dp))
                    Button(
                        onClick = { onStartPlan(displayPlan.id) },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = palette.accent,
                            contentColor = palette.onAccent
                        ),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(vertical = 12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.PlayArrow,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("Start Challenge", fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        } else {
            // Summary Card
            item(key = "summary") {
                SelahCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SectionLabel(activePlan.title)
                        Text(
                            text = "$pct%",
                            color = palette.accent,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(activePlan.subtitle, color = palette.textSecondary, fontSize = 12.sp)
                    Spacer(Modifier.height(10.dp))
                    LinearProgressIndicator(
                        progress = {
                            if (activePlan.totalChapters > 0) {
                                completedKeys.size.toFloat() / activePlan.totalChapters
                            } else 0f
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(7.dp)
                            .clip(RoundedCornerShape(4.dp)),
                        color = palette.accent,
                        trackColor = palette.surfaceAlt
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "${completedKeys.size} / ${activePlan.totalChapters} chapters",
                            color = palette.textSecondary,
                            fontSize = 12.sp
                        )
                        Text(
                            text = "$completedDays / ${activePlan.totalDays} days complete",
                            color = palette.textSecondary,
                            fontSize = 12.sp
                        )
                    }
                }
            }

            // Day-by-Day Cards
            items(activePlan.days, key = { "${activePlan.id}_day_${it.dayNumber}" }) { day ->
                val allDone = day.assignments.isNotEmpty() && day.assignments.all { it.key() in completedKeys }
                val isToday = day.dayNumber == todayNumber

                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = palette.surface,
                    border = BorderStroke(
                        width = if (isToday) 1.5.dp else 1.dp,
                        color = when {
                            isToday -> palette.accent
                            allDone -> palette.accent.copy(alpha = 0.35f)
                            else -> palette.border
                        }
                    )
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = "Day ${day.dayNumber}",
                                    color = if (isToday) palette.accent else palette.textPrimary,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                if (isToday) {
                                    Spacer(Modifier.width(8.dp))
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = palette.accent.copy(alpha = 0.16f)
                                    ) {
                                        Text(
                                            text = "TODAY",
                                            color = palette.accent,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }

                            if (allDone) {
                                Text("Completed ✓", color = palette.accent, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }

                        if (!day.dayTitle.isNullOrBlank()) {
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = day.dayTitle,
                                color = palette.textPrimary,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        if (!day.dayReflection.isNullOrBlank()) {
                            Text(
                                text = day.dayReflection,
                                color = palette.textSecondary,
                                fontSize = 12.sp,
                                lineHeight = 17.sp
                            )
                        }

                        Spacer(Modifier.height(8.dp))

                        day.assignments.forEach { assignment ->
                            val checked = assignment.key() in completedKeys
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { onOpenChapter(assignment.bookId, assignment.chapter) }
                                    .padding(vertical = 6.dp, horizontal = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                    Icon(
                                        imageVector = if (checked) Icons.Outlined.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
                                        contentDescription = "Toggle Completed",
                                        tint = if (checked) palette.accent else palette.textSecondary,
                                        modifier = Modifier
                                            .size(22.dp)
                                            .clickable {
                                                onToggleChapterDone(activePlan.id, assignment.key(), !checked)
                                            }
                                    )
                                    Spacer(Modifier.width(10.dp))
                                    Text(
                                        text = assignment.fullLabel(),
                                        color = if (checked) palette.textSecondary else palette.textPrimary,
                                        fontSize = 14.sp
                                    )
                                }
                                Text(
                                    text = "Read →",
                                    color = palette.accent,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }

    if (showManageDialog) {
        AlertDialog(
            onDismissRequest = { showManageDialog = false },
            containerColor = palette.surface,
            title = { Text("Manage Challenge", color = palette.textPrimary) },
            text = {
                Text(
                    "Restart ${activePlan.title} from Day 1, or stop the challenge for now. Your daily reading streak is always preserved.",
                    color = palette.textSecondary
                )
            },
            confirmButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    TextButton(onClick = {
                        onStopPlan()
                        showManageDialog = false
                    }) {
                        Text("Stop", color = palette.textSecondary)
                    }
                    TextButton(onClick = {
                        onResetPlan(activePlan.id)
                        showManageDialog = false
                    }) {
                        Text("Restart Day 1", color = palette.accent, fontWeight = FontWeight.Bold)
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { showManageDialog = false }) {
                    Text("Cancel", color = palette.textSecondary)
                }
            }
        )
    }
}
