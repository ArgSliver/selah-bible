package com.selah.bible

import com.selah.bible.data.BibleCanon
import com.selah.bible.data.ReadingPlanCatalog
import com.selah.bible.notify.ReminderScheduler
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDateTime
import java.time.ZoneOffset

class ReadingPlanTest {

    @Test
    fun canonHas66BooksAnd1189Chapters() {
        assertEquals(66, BibleCanon.books.size)
        assertEquals(1189, BibleCanon.totalChapters())
    }

    @Test
    fun canonicalYearPlanCoversEveryChapterExactlyOnce() {
        val plan = ReadingPlanCatalog.getById("canonical_365")
        assertEquals(365, plan.days.size)
        val allKeys = plan.days.flatMap { d -> d.assignments.map { it.key() } }
        assertEquals(1189, allKeys.size)
        assertEquals(1189, allKeys.toSet().size)
    }

    @Test
    fun balancedYearPlanCoversEveryChapterExactlyOnce() {
        val plan = ReadingPlanCatalog.getById("balanced_365")
        assertEquals(365, plan.days.size)
        val allKeys = plan.days.flatMap { d -> d.assignments.map { it.key() } }
        assertEquals(1189, allKeys.size)
        assertEquals(1189, allKeys.toSet().size)
    }

    @Test
    fun newTestament90PlanCoversAll260NtChapters() {
        val plan = ReadingPlanCatalog.getById("nt_90")
        assertEquals(90, plan.days.size)
        val allKeys = plan.days.flatMap { d -> d.assignments.map { it.key() } }
        assertEquals(260, allKeys.size)
        assertEquals(260, allKeys.toSet().size)
    }

    @Test
    fun reminderSchedulerComputesNextDayAndFormatsTime() {
        assertEquals("12:00 AM", ReminderScheduler.formatTime(0, 0))
        assertEquals("8:00 AM", ReminderScheduler.formatTime(8, 0))
        assertEquals("12:30 PM", ReminderScheduler.formatTime(12, 30))
        assertEquals("9:15 PM", ReminderScheduler.formatTime(21, 15))

        val morning = LocalDateTime.of(2026, 12, 3, 7, 0)
        val sameDayTrigger = ReminderScheduler.nextTriggerMillis(8, 0, morning, ZoneOffset.UTC)
        assertEquals(
            LocalDateTime.of(2026, 12, 3, 8, 0).toInstant(ZoneOffset.UTC).toEpochMilli(),
            sameDayTrigger
        )

        val evening = LocalDateTime.of(2026, 12, 3, 20, 0)
        val nextDayTrigger = ReminderScheduler.nextTriggerMillis(8, 0, evening, ZoneOffset.UTC)
        assertEquals(
            LocalDateTime.of(2026, 12, 4, 8, 0).toInstant(ZoneOffset.UTC).toEpochMilli(),
            nextDayTrigger
        )
    }
}
