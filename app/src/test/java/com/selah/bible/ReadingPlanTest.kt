package com.selah.bible

import com.selah.bible.data.BibleCanon
import com.selah.bible.data.ReadingPlanCatalog
import com.selah.bible.data.SeasonalCalendar
import com.selah.bible.data.SelahHoliday
import com.selah.bible.notify.ReminderScheduler
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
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
    fun christmasAdventChallengeHas25ValidDevotionalDays() {
        val plan = ReadingPlanCatalog.getById(ReadingPlanCatalog.PLAN_ID_CHRISTMAS_ADVENT)
        assertEquals(25, plan.totalDays)
        assertEquals(25, plan.days.size)
        plan.days.forEachIndexed { idx, day ->
            assertEquals(idx + 1, day.dayNumber)
            assertTrue("Day ${day.dayNumber} needs a title", !day.dayTitle.isNullOrBlank())
            assertTrue("Day ${day.dayNumber} needs a reflection", !day.dayReflection.isNullOrBlank())
            assertTrue("Day ${day.dayNumber} needs at least one chapter", day.assignments.isNotEmpty())
            day.assignments.forEach { a ->
                val book = BibleCanon.getById(a.bookId)
                assertTrue("Valid chapter for ${book.name}", a.chapter in 1..book.chapters)
            }
        }
    }

    @Test
    fun seasonalCalendarComputesExactHolidayDates() {
        // Easter Sunday: 2026 = Apr 5, 2027 = Mar 28, 2028 = Apr 16
        assertEquals(LocalDate.of(2026, 4, 5), SeasonalCalendar.computeEasterSunday(2026))
        assertEquals(LocalDate.of(2027, 3, 28), SeasonalCalendar.computeEasterSunday(2027))
        assertEquals(LocalDate.of(2028, 4, 16), SeasonalCalendar.computeEasterSunday(2028))

        // Palm Sunday: Easter - 7 days
        assertEquals(LocalDate.of(2026, 3, 29), SeasonalCalendar.computePalmSunday(2026))
        assertEquals(LocalDate.of(2027, 3, 21), SeasonalCalendar.computePalmSunday(2027))

        // US Thanksgiving: 4th Thursday of November
        assertEquals(LocalDate.of(2026, 11, 26), SeasonalCalendar.computeThanksgiving(2026))
        assertEquals(LocalDate.of(2027, 11, 25), SeasonalCalendar.computeThanksgiving(2027))

        // Holiday detection & Advent window
        assertEquals(SelahHoliday.THANKSGIVING, SeasonalCalendar.detectHoliday(LocalDate.of(2026, 11, 26)))
        assertEquals(SelahHoliday.CHRISTMAS, SeasonalCalendar.detectHoliday(LocalDate.of(2026, 12, 25)))
        assertEquals(SelahHoliday.PALM_SUNDAY, SeasonalCalendar.detectHoliday(LocalDate.of(2026, 3, 29)))
        assertEquals(SelahHoliday.EASTER, SeasonalCalendar.detectHoliday(LocalDate.of(2026, 4, 5)))
        assertNull(SeasonalCalendar.detectHoliday(LocalDate.of(2026, 7, 14)))

        assertTrue(SeasonalCalendar.isAdventCountdownSeason(LocalDate.of(2026, 12, 1)))
        assertTrue(SeasonalCalendar.isAdventCountdownSeason(LocalDate.of(2026, 12, 24)))
        assertTrue(SeasonalCalendar.isAdventCountdownSeason(LocalDate.of(2026, 12, 25)))
        assertFalse(SeasonalCalendar.isAdventCountdownSeason(LocalDate.of(2026, 11, 30)))
        assertFalse(SeasonalCalendar.isAdventCountdownSeason(LocalDate.of(2026, 12, 26)))
        assertFalse(SeasonalCalendar.isAdventCountdownSeason(LocalDate.of(2026, 12, 28)))

        // Christmas Devotional only appears in visiblePlans during Dec 1–25
        val dec12Plans = ReadingPlanCatalog.visiblePlans(LocalDate.of(2026, 12, 12)).map { it.id }
        assertTrue(ReadingPlanCatalog.PLAN_ID_CHRISTMAS_ADVENT in dec12Plans)

        val dec25Plans = ReadingPlanCatalog.visiblePlans(LocalDate.of(2026, 12, 25)).map { it.id }
        assertTrue(ReadingPlanCatalog.PLAN_ID_CHRISTMAS_ADVENT in dec25Plans)

        val dec26Plans = ReadingPlanCatalog.visiblePlans(LocalDate.of(2026, 12, 26)).map { it.id }
        assertFalse(ReadingPlanCatalog.PLAN_ID_CHRISTMAS_ADVENT in dec26Plans)

        val dec28Plans = ReadingPlanCatalog.visiblePlans(LocalDate.of(2026, 12, 28)).map { it.id }
        assertFalse(ReadingPlanCatalog.PLAN_ID_CHRISTMAS_ADVENT in dec28Plans)

        val julyPlans = ReadingPlanCatalog.visiblePlans(LocalDate.of(2026, 7, 4)).map { it.id }
        assertFalse(ReadingPlanCatalog.PLAN_ID_CHRISTMAS_ADVENT in julyPlans)

        // Off-season fallback retires christmas_advent_25 back to canonical_365
        assertEquals(
            "canonical_365",
            ReadingPlanCatalog.resolveActivePlan(
                ReadingPlanCatalog.PLAN_ID_CHRISTMAS_ADVENT,
                LocalDate.of(2026, 12, 28)
            ).id
        )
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
