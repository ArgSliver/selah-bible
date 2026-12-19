package com.selah.bible.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.selah.bible.data.SeasonalCalendar
import com.selah.bible.data.SelahHoliday
import com.selah.bible.data.VerseLocation
import com.selah.bible.ui.theme.LocalSelahPalette

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HolidayDevotionalSheet(
    holiday: SelahHoliday,
    isHolidayActiveToday: Boolean,
    seasonalVisualsEnabled: Boolean,
    activeTranslationCode: String,
    loadPassageText: (VerseLocation) -> String,
    onToggleSeasonalVisuals: (Boolean) -> Unit,
    onOpenReader: (bookId: Int, chapter: Int, verse: Int?) -> Unit,
    onOpenChristmasChallenge: () -> Unit,
    onDismiss: () -> Unit
) {
    val palette = LocalSelahPalette.current
    val devotional = remember(holiday) { SeasonalCalendar.devotionalFor(holiday) }
    val holidayTint = Color(holiday.accentHex)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = palette.surface
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 640.dp),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 30.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Column {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = holidayTint.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, holidayTint.copy(alpha = 0.45f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.AutoAwesome,
                                contentDescription = null,
                                tint = holidayTint,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = holiday.greeting,
                                color = holidayTint,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = devotional.modalTitle,
                        color = palette.textPrimary,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = devotional.modalSubtitle,
                        color = palette.textSecondary,
                        fontSize = 13.sp
                    )
                }
            }

            // Toggle seasonal visual ONLY when this holiday is currently active
            if (isHolidayActiveToday) {
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(palette.surfaceAlt)
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = holiday.visualLabel,
                                color = palette.textPrimary,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "Subtle festive visual effect for ${holiday.displayName}",
                                color = palette.textSecondary,
                                fontSize = 11.sp
                            )
                        }
                        Switch(
                            checked = seasonalVisualsEnabled,
                            onCheckedChange = onToggleSeasonalVisuals
                        )
                    }
                }
            }

            // Reflections on the meaning of the holiday
            items(devotional.sections) { sec ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = palette.surfaceAlt,
                    border = BorderStroke(1.dp, palette.border.copy(alpha = 0.6f))
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            text = sec.heading,
                            color = holidayTint,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = sec.body,
                            color = palette.textPrimary,
                            fontSize = 13.5.sp,
                            lineHeight = 20.sp
                        )
                    }
                }
            }

            if (devotional.showAdventChallengeCta) {
                item {
                    Button(
                        onClick = {
                            onDismiss()
                            onOpenChristmasChallenge()
                        },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = holidayTint,
                            contentColor = Color(0xFF0A0F14)
                        ),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Outlined.CalendarMonth, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Open 25-Day Christmas Devotional Challenge", fontWeight = FontWeight.Bold)
                    }
                }
            }

            item {
                Spacer(Modifier.height(4.dp))
                SectionLabel("Scripture Readings for ${holiday.displayName}")
            }

            items(devotional.passages) { item ->
                val resolved = remember(item.location, activeTranslationCode) {
                    val live = loadPassageText(item.location)
                    if (live.isNotBlank()) live to activeTranslationCode else item.fallbackKjvText to "KJV"
                }

                Surface(
                    onClick = {
                        onDismiss()
                        onOpenReader(item.location.bookId, item.location.chapter, item.location.startVerse)
                    },
                    shape = RoundedCornerShape(12.dp),
                    color = palette.surfaceAlt,
                    border = BorderStroke(1.dp, palette.border)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = item.theme,
                                color = palette.textPrimary,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = "${item.location.reference()} • ${resolved.second}",
                                color = holidayTint,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "“${resolved.first}”",
                            color = palette.textPrimary.copy(alpha = 0.92f),
                            fontSize = 13.5.sp,
                            lineHeight = 20.sp
                        )
                        Spacer(Modifier.height(8.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Outlined.AutoStories,
                                contentDescription = null,
                                tint = palette.accent,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = "Read in Chapter →",
                                color = palette.accent,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        }
    }
}
