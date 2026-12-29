package com.selah.bible.data

import java.time.LocalDate

/**
 * Deterministic, 100% offline Bible reading challenges.
 * Generates exact day-by-day chapter assignments covering all 1,189 chapters
 * for the full-Bible 365-day challenges.
 */
object ReadingPlanCatalog {

    const val PLAN_ID_CHRISTMAS_ADVENT = "christmas_advent_25"

    val plans: List<ReadingPlan> by lazy {
        listOf(
            buildCanonicalYearPlan(),
            buildBalancedYearPlan(),
            buildChristmasAdvent25Plan(),
            buildNewTestament90Plan(),
            buildPsalmsProverbs60Plan(),
            buildGospels30Plan()
        )
    }

    fun getById(id: String): ReadingPlan = plans.find { it.id == id } ?: plans.first()

    /**
     * Seasonal plans (like the 25-Day Christmas Devotional) are only visible during their season
     * (Dec 1 – Dec 25) and automatically hide once Christmas has passed (Dec 26 – Nov 30).
     */
    fun isSeasonalPlanAvailable(planId: String, effectiveDate: LocalDate): Boolean {
        return when (planId) {
            PLAN_ID_CHRISTMAS_ADVENT -> SeasonalCalendar.isAdventCountdownSeason(effectiveDate)
            else -> true
        }
    }

    fun visiblePlans(effectiveDate: LocalDate): List<ReadingPlan> {
        return plans.filter { isSeasonalPlanAvailable(it.id, effectiveDate) }
    }

    fun resolveActivePlan(planId: String, effectiveDate: LocalDate): ReadingPlan {
        val available = visiblePlans(effectiveDate)
        return available.find { it.id == planId } ?: available.first()
    }

    private fun chaptersInRange(bookIds: Iterable<Int>): List<ChapterAssignment> = buildList {
        for (bookId in bookIds) {
            val book = BibleCanon.getById(bookId)
            for (ch in 1..book.chapters) {
                add(ChapterAssignment(bookId, ch))
            }
        }
    }

    private fun distributeAcrossDays(
        chapters: List<ChapterAssignment>,
        totalDays: Int
    ): List<ReadingPlanDay> {
        val total = chapters.size
        val days = ArrayList<ReadingPlanDay>(totalDays)
        var cursor = 0
        for (day in 1..totalDays) {
            val remainingChapters = total - cursor
            val remainingDays = totalDays - day + 1
            val count = (remainingChapters + remainingDays - 1) / remainingDays
            val slice = if (count > 0 && cursor < total) {
                chapters.subList(cursor, (cursor + count).coerceAtMost(total)).toList()
            } else {
                emptyList()
            }
            cursor += slice.size
            days.add(ReadingPlanDay(dayNumber = day, assignments = slice))
        }
        return days
    }

    /**
     * All 1,189 chapters from Genesis 1 to Revelation 22 in 365 days (~3-4 chapters/day).
     */
    private fun buildCanonicalYearPlan(): ReadingPlan {
        val allChapters = chaptersInRange(1..66)
        return ReadingPlan(
            id = "canonical_365",
            title = "Bible in a Year (Canonical)",
            subtitle = "Genesis to Revelation • 1,189 chapters in 365 days",
            totalDays = 365,
            days = distributeAcrossDays(allChapters, 365)
        )
    }

    /**
     * All 1,189 chapters in 365 days, blending Old Testament + Wisdom/Psalms + New Testament
     * so every single day stays varied and engaging.
     */
    private fun buildBalancedYearPlan(): ReadingPlan {
        val otNarrativeAndProphets = chaptersInRange((1..17) + (23..39))
        val wisdomAndPsalms = chaptersInRange(18..22)
        val ntChapters = chaptersInRange(40..66)

        val otDays = distributeAcrossDays(otNarrativeAndProphets, 365)
        val wisdomDays = distributeAcrossDays(wisdomAndPsalms, 365)
        val ntDays = distributeAcrossDays(ntChapters, 365)

        val combinedDays = (0 until 365).map { idx ->
            val dayAssignments = buildList {
                addAll(otDays[idx].assignments)
                addAll(wisdomDays[idx].assignments)
                addAll(ntDays[idx].assignments)
            }
            ReadingPlanDay(dayNumber = idx + 1, assignments = dayAssignments)
        }

        return ReadingPlan(
            id = "balanced_365",
            title = "Bible in a Year (Balanced Mix)",
            subtitle = "Daily OT + Wisdom/Psalms + NT blend • 365 days",
            totalDays = 365,
            days = combinedDays
        )
    }

    /**
     * 25-Day Christmas Devotional Challenge (Dec 1 – Dec 25):
     * Journeys from the earliest promises of a Savior through the prophets to Bethlehem and Christmas Day.
     */
    private fun buildChristmasAdvent25Plan(): ReadingPlan {
        val entries = listOf(
            Triple("The First Promise", "In the very shadow of Eden's fall, God promised a Redeemer.", listOf(ChapterAssignment(1, 3))),
            Triple("Blessing for All Nations", "Through Abraham's family, God vowed to bless every family on earth.", listOf(ChapterAssignment(1, 12))),
            Triple("A Star Out of Jacob", "Even from afar, a rising star and scepter of Israel were foretold.", listOf(ChapterAssignment(4, 24))),
            Triple("An Eternal Kingdom", "God promised David a Son whose throne would endure forever.", listOf(ChapterAssignment(10, 7))),
            Triple("The Anointed King", "The nations rage, yet God establishes His chosen King.", listOf(ChapterAssignment(19, 2))),
            Triple("A Righteous Reign", "A prayer for the coming King who defends the poor and brings peace.", listOf(ChapterAssignment(19, 72))),
            Triple("The Sign of Emmanuel", "A virgin shall conceive and bear a Son called God With Us.", listOf(ChapterAssignment(23, 7))),
            Triple("Unto Us a Child Is Born", "Wonderful Counselor, Mighty God, Everlasting Father, Prince of Peace.", listOf(ChapterAssignment(23, 9))),
            Triple("A Shoot from Jesse", "The Spirit of the Lord rests upon the Branch who brings justice.", listOf(ChapterAssignment(23, 11))),
            Triple("Prepare the Way", "Comfort, comfort My people — make straight a highway for our God.", listOf(ChapterAssignment(23, 40))),
            Triple("The Suffering Servant", "The Child born in Bethlehem came to bear our griefs and heal us.", listOf(ChapterAssignment(23, 53))),
            Triple("Arise, Shine", "Your light has come, and nations are drawn to the brightness of His dawn.", listOf(ChapterAssignment(23, 60))),
            Triple("O Little Town of Bethlehem", "Out of small Bethlehem comes the Ruler whose origins are from eternity.", listOf(ChapterAssignment(33, 5))),
            Triple("Behold, Your King Comes", "Rejoice greatly — your righteous, gentle King comes bringing salvation.", listOf(ChapterAssignment(38, 9))),
            Triple("The Sun of Righteousness", "After centuries of waiting, the messenger prepares the way before dawn.", listOf(ChapterAssignment(39, 3), ChapterAssignment(39, 4))),
            Triple("The Promise to Mary", "Nothing is impossible with God — Mary answers with humble surrender.", listOf(ChapterAssignment(42, 1))),
            Triple("Joseph's Quiet Faith", "You shall call His name Jesus, for He will save His people from their sins.", listOf(ChapterAssignment(40, 1))),
            Triple("The Word Became Flesh", "In the beginning was the Word — and He made His dwelling among us.", listOf(ChapterAssignment(43, 1))),
            Triple("In the Fullness of Time", "At the exact right moment in history, God sent forth His Son.", listOf(ChapterAssignment(48, 4))),
            Triple("The Humility of Christ", "He emptied Himself and took the form of a servant out of love.", listOf(ChapterAssignment(50, 2))),
            Triple("Radiance of God's Glory", "In these last days, God has spoken to us directly through His Son.", listOf(ChapterAssignment(58, 1))),
            Triple("Grace Has Appeared", "The grace of God that brings salvation has appeared to all people.", listOf(ChapterAssignment(56, 2), ChapterAssignment(56, 3))),
            Triple("The Wise Men's Journey", "Guided by the star, travelers from afar bow and offer their treasures.", listOf(ChapterAssignment(40, 2))),
            Triple("Christmas Eve: Good Tidings", "Glory to God in the highest, and on earth peace to those on whom His favor rests.", listOf(ChapterAssignment(42, 2))),
            Triple("Christmas Day: Emmanuel Forever", "He who came in a manger will dwell with His people forever and make all things new.", listOf(ChapterAssignment(66, 21), ChapterAssignment(66, 22)))
        )

        val days = entries.mapIndexed { idx, (title, reflection, chapters) ->
            ReadingPlanDay(
                dayNumber = idx + 1,
                assignments = chapters,
                dayTitle = title,
                dayReflection = reflection
            )
        }

        return ReadingPlan(
            id = PLAN_ID_CHRISTMAS_ADVENT,
            title = "Christmas Devotional (25 Days)",
            subtitle = "Countdown to Christmas • Prophecy to the Manger • 25 days",
            totalDays = 25,
            days = days
        )
    }

    private fun buildNewTestament90Plan(): ReadingPlan {
        val ntChapters = chaptersInRange(40..66)
        return ReadingPlan(
            id = "nt_90",
            title = "New Testament in 90 Days",
            subtitle = "Matthew to Revelation • ~3 chapters/day",
            totalDays = 90,
            days = distributeAcrossDays(ntChapters, 90)
        )
    }

    private fun buildPsalmsProverbs60Plan(): ReadingPlan {
        val psalmsAndProverbs = chaptersInRange(listOf(19, 20))
        return ReadingPlan(
            id = "psalms_proverbs_60",
            title = "Psalms & Proverbs in 60 Days",
            subtitle = "Daily worship and wisdom • 181 chapters",
            totalDays = 60,
            days = distributeAcrossDays(psalmsAndProverbs, 60)
        )
    }

    private fun buildGospels30Plan(): ReadingPlan {
        val gospels = chaptersInRange(40..43)
        return ReadingPlan(
            id = "gospels_30",
            title = "The Four Gospels in 30 Days",
            subtitle = "Walk through the life of Jesus • 89 chapters",
            totalDays = 30,
            days = distributeAcrossDays(gospels, 30)
        )
    }
}
