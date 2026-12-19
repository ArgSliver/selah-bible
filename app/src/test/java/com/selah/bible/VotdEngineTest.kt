package com.selah.bible

import com.selah.bible.data.BibleVerse
import com.selah.bible.data.StarterKjvData
import com.selah.bible.data.VotdCoherence
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Random

class VotdEngineTest {

    @Test
    fun rejectsGenealogyFragments() {
        val verses = listOf(
            BibleVerse("kjv", 1, 11, 12, "And Arphaxad lived five and thirty years, and begat Salah:"),
            BibleVerse("kjv", 1, 11, 13, "And Arphaxad lived after he begat Salah four hundred and three years, and begat sons and daughters.")
        )
        assertNull(VotdCoherence.buildCoherentPassage(verses, 0))
        assertNull(VotdCoherence.buildCoherentPassage(verses, 1))
    }

    @Test
    fun expandsIncompleteClauseToCompleteCoherentThought() {
        val verses = listOf(
            BibleVerse("kjv", 45, 8, 38, "For I am persuaded, that neither death, nor life, nor angels, nor principalities, nor powers, nor things present, nor things to come,"),
            BibleVerse("kjv", 45, 8, 39, "Nor height, nor depth, nor any other creature, shall be able to separate us from the love of God, which is in Christ Jesus our Lord.")
        )
        val result = VotdCoherence.buildCoherentPassage(verses, 0)
        assertNotNull(result)
        val (loc, text) = result!!
        assertEquals(38, loc.startVerse)
        assertEquals(39, loc.endVerse)
        assertTrue(text.endsWith("Lord."))
    }

    @Test
    fun expandsBackwardWhenStartingWithDanglingContinuation() {
        val verses = listOf(
            BibleVerse("kjv", 45, 8, 38, "For I am persuaded, that neither death, nor life, nor angels, nor principalities, nor powers, nor things present, nor things to come,"),
            BibleVerse("kjv", 45, 8, 39, "Nor height, nor depth, nor any other creature, shall be able to separate us from the love of God, which is in Christ Jesus our Lord.")
        )
        val result = VotdCoherence.buildCoherentPassage(verses, 1)
        assertNotNull(result)
        assertEquals(38, result!!.first.startVerse)
        assertEquals(39, result.first.endVerse)
    }

    @Test
    fun drawsNonRepeatingCoherentVersesAcrossStarterPack() {
        val byChapter = StarterKjvData.verses
            .map { BibleVerse("kjv", it.bookId, it.chapter, it.verse, it.text) }
            .groupBy { it.bookId to it.chapter }
        val chapters = byChapter.keys.toList()
        val shown = mutableSetOf<String>()
        val rng = Random(42L)

        // Draw 40 consecutive days and confirm zero duplicates and clean punctuation
        repeat(40) {
            val pick = VotdCoherence.selectRandomCoherent(
                availableChapters = chapters,
                chapterLoader = { b, c -> byChapter[b to c].orEmpty() },
                alreadyShownKeys = shown,
                random = rng
            )
            assertNotNull("Expected a coherent verse on draw $it", pick)
            val key = VotdCoherence.historyKey(pick!!.first)
            assertTrue("Verse should not repeat in history: $key", key !in shown)
            shown.add(key)
            val lastChar = pick.second.trimEnd().last()
            assertTrue("Passage should end cleanly: ${pick.second}", lastChar == '.' || lastChar == '?' || lastChar == '!')
        }
    }

    @Test
    fun rejectsRitualAndDanglingNarrativeFragments() {
        val verses = listOf(
            BibleVerse("kjv", 3, 4, 3, "If the priest that is anointed do sin according to the sin of the people; then let him bring for his sin a young bullock without blemish unto the LORD for a sin offering."),
            BibleVerse("kjv", 9, 1, 1, "And it came to pass in those days that he went up from his city year by year.")
        )
        assertNull(VotdCoherence.buildCoherentPassage(verses, 0))
        assertNull(VotdCoherence.buildCoherentPassage(verses, 1))
    }

    @Test
    fun prioritizesInspirationalCuratedAndContextualVersesOverObscureChapters() {
        val chapters = mapOf(
            (3 to 1) to listOf(
                BibleVerse("mev", 3, 1, 3, "If his offering is a burnt offering from the herd, let him offer a male without blemish."),
                BibleVerse("mev", 3, 1, 5, "He shall kill the bullock before the LORD and sprinkle the blood around the altar.")
            ),
            (19 to 23) to listOf(
                BibleVerse("mev", 19, 23, 1, "The LORD is my shepherd; I shall not want."),
                BibleVerse("mev", 19, 23, 2, "He makes me lie down in green pastures; He leads me beside still waters."),
                BibleVerse("mev", 19, 23, 3, "He restores my soul; He leads me in the paths of righteousness for His name's sake."),
                BibleVerse("mev", 19, 23, 4, "Even though I walk through the valley of the shadow of death, I will fear no evil; for You are with me; Your rod and Your staff, they comfort me.")
            ),
            (50 to 4) to listOf(
                BibleVerse("mev", 50, 4, 6, "Be anxious for nothing, but in everything, by prayer and supplication with gratitude, make your requests known to God."),
                BibleVerse("mev", 50, 4, 7, "And the peace of God, which surpasses all understanding, will protect your hearts and minds through Christ Jesus."),
                BibleVerse("mev", 50, 4, 13, "I can do all things because of Christ who strengthens me.")
            )
        )

        val shown = mutableSetOf<String>()
        val rng = Random(7L)
        repeat(4) {
            val pick = VotdCoherence.selectRandomCoherent(
                availableChapters = chapters.keys.toList(),
                chapterLoader = { b, c -> chapters[b to c].orEmpty() },
                alreadyShownKeys = shown,
                random = rng
            )
            assertNotNull(pick)
            assertTrue("Should pick inspirational Psalms/Philippians, never Leviticus ritual", pick!!.first.bookId != 3)
            shown.add(VotdCoherence.historyKey(pick.first))
        }

        val upliftingScore = VotdCoherence.scoreInspirationalContext(
            50,
            "And the peace of God, which surpasses all understanding, will protect your hearts and minds through Christ Jesus."
        )
        val vagueNarrativeScore = VotdCoherence.scoreInspirationalContext(
            11,
            "He stayed in that city for three days and sent messengers to the gate."
        )
        assertTrue(
            "Inspirational verse ($upliftingScore) should outscore vague narrative ($vagueNarrativeScore)",
            upliftingScore > vagueNarrativeScore + 4
        )
    }

    @Test
    fun holidayVotdDrawsNonRepeatingHolidaySpecificVerses() {
        val rng = Random(1225L)
        for (holiday in com.selah.bible.data.SelahHoliday.entries) {
            val allowed = (com.selah.bible.data.SeasonalCalendar.votdPoolFor(holiday) +
                com.selah.bible.data.SeasonalCalendar.fallbackKjvVersesFor(holiday).map { it.first })
                .map { VotdCoherence.historyKey(it) }
                .toSet()
            val shown = mutableSetOf<String>()
            // Draw 5 consecutive years for each holiday — must stay inside that holiday's pool with zero repeats!
            repeat(5) { yearIdx ->
                val pick = VotdCoherence.selectRandomCoherent(
                    availableChapters = emptyList(),
                    chapterLoader = { _, _ -> emptyList() },
                    alreadyShownKeys = shown,
                    random = rng,
                    holiday = holiday
                )
                assertNotNull("Expected holiday verse for $holiday draw $yearIdx", pick)
                val key = VotdCoherence.historyKey(pick!!.first)
                assertTrue("Pick $key should belong to $holiday pool", key in allowed)
                assertTrue("Holiday verse $key should not repeat across years", key !in shown)
                shown.add(key)
            }
        }
    }
}
