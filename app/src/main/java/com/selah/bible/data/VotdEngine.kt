package com.selah.bible.data

import java.security.SecureRandom
import java.time.LocalDate

/**
 * Coherent, Non-Looping Verse of the Day Engine.
 *
 * Guarantees:
 * 1. NOT A LOOP: Uses cryptographic entropy (SecureRandom) and tracks every shown
 *    passage in persistent history so verses never repeat in a fixed yearly cycle.
 * 2. COHERENT PASSAGES: Automatically filters out genealogies/fragments and expands
 *    mid-sentence verses backward/forward (up to 3 verses) so every Verse of the Day
 *    is a complete, self-contained thought.
 * 3. TRANSLATION-AGNOSTIC: Works on KJV, NLT, or any user-imported EPUB/PDF Bible,
 *    and re-renders today's exact reference when switching translations.
 */
object VotdCoherence {

    private val excludedNoise = Regex(
        "\\b(begat|were numbered|numbered of them|the sons of|generations of|cubits|shekels|families of the|border of|coast of|cities with their villages|burnt offering|sin offering|trespass offering|meat offering|peace offering|bullock|he goat|leprosy|unclean|carcase|carcass|slaughter|smote|slew|slain|pestilence|chariots|horsemen|concubine|eunuch|foreskin|circumcis|suburbs|census|encamped|pitched in)\\b",
        RegexOption.IGNORE_CASE
    )

    private val danglingStart = Regex(
        "^(and|but|for|therefore|wherefore|then|so|yet|because|nor|neither|which|who|whom|whose|that|likewise|moreover|furthermore|nevertheless|also|thus)\\b",
        RegexOption.IGNORE_CASE
    )

    private val danglingNarrativeStart = Regex(
        "^(he said|she said|they said|and he said|and they said|saying,|answered and said|and it came to pass|now it came to pass|it came to pass|after these things|in those days|now when|and when|then he|then they|and he|and she|and they|so he|so they|he answered|they answered|these are the|this is the number|the next day|on the morrow)",
        RegexOption.IGNORE_CASE
    )

    private val standaloneDanglingStart = Regex(
        "^(Nor|Neither|Wherefore|Therefore|Saying|Moreover|Furthermore|Likewise|Nevertheless|Nevertheless,|However,|Otherwise|Again,|And\\s+(?:he|she|they|it|then|when|after)|Then\\s+(?:he|she|they|it)|So\\s+(?:he|she|they|it)|He\\s+(?:went|came|took|sent|returned|departed|built|reigned|slept)|They\\s+(?:went|came|took|sent|returned|departed|built))\\b",
        RegexOption.IGNORE_CASE
    )

    private val inspirationalKeywords = Regex(
        "\\b(love|loved|loving|grace|mercy|merciful|peace|hope|joy|rejoice|glad|strength|strengthen|strong|courage|courageous|faith|faithful|trust|trusting|heart|soul|spirit|light|wisdom|wise|truth|guide|leadeth|leads|comfort|refuge|shepherd|forgive|forgiveness|bless|blessed|blessing|promise|goodness|steadfast|renew|delight|fear not|not afraid|be strong|be still|rest|heal|healing|kindness|patience|patient|persever|endure|overcome|eternal|glory|praise|thank|thanksgiving|pray|prayer|seek|righteous|righteousness|humble|gentle|compassion|rock|shield|salvation|deliver|help|helper|abide|living|life|mighty|almighty|wonderful|counsel|shelter|shadow|wings|good|kind|forgiven|redeem|saved|victory|triumph|crown|reward|wait on|wait upon|cast your|anxious|worry|troubled)\\b",
        RegexOption.IGNORE_CASE
    )

    // Devotional & motivational books prioritized for dynamic discovery draws beyond the curated pool
    private val devotionalBookIds = setOf(
        19, // Psalms
        20, // Proverbs
        23, // Isaiah
        25, // Lamentations
        40, 41, 42, 43, // Gospels
        45, 46, 47, 48, 49, 50, 51, 52, 53, 54, 55, 56, 57, 58, 59, 60, 61, 62, 63, 64, 65 // Epistles
    )

    private fun endsCleanly(text: String): Boolean {
        val trimmed = text.trimEnd()
        if (trimmed.isEmpty()) return false
        val last = trimmed.last()
        if (last == '.' || last == '!' || last == '?') return true
        if ((last == '"' || last == '”' || last == '\'' || last == '’' || last == ')') && trimmed.length >= 2) {
            val prev = trimmed[trimmed.length - 2]
            return prev == '.' || prev == '!' || prev == '?'
        }
        return false
    }

    private fun endsOpenClause(text: String): Boolean {
        val trimmed = text.trimEnd()
        if (trimmed.isEmpty()) return false
        val last = trimmed.last()
        return last == ',' || last == ';' || last == ':' || last == '-' || last == '—'
    }

    /**
     * Scores how uplifting, motivational, and self-contained a coherent passage is.
     * Higher scores favor rich devotional themes and clear standalone context.
     */
    fun scoreInspirationalContext(bookId: Int, text: String): Int {
        var score = 0
        if (bookId in devotionalBookIds) score += 2
        if (bookId == 19 || bookId == 20 || bookId in 45..62) score += 1

        val uniqueHits = inspirationalKeywords.findAll(text)
            .map { it.value.lowercase() }
            .toSet()
            .size
        score += (uniqueHits * 2).coerceAtMost(8)

        // Ideal standalone reading length (not too cryptic, not an overwhelming wall of text)
        if (text.length in 55..290) score += 2
        else if (text.length in 35..380) score += 1

        // Penalize narrative third-person snippets that lack clear subject context
        val startsWithPronoun = Regex("^(He|She|They|Him|Her|Them|His|Their|It)\\b").containsMatchIn(text.trim())
        val namesAnchorSubject = Regex("\\b(God|LORD|Lord|Christ|Jesus|Spirit|Almighty|Shepherd|Father|wisdom|righteous|blessed|whoever|whosoever|everyone|man|one)\\b", RegexOption.IGNORE_CASE)
            .containsMatchIn(text)
        if (startsWithPronoun && !namesAnchorSubject) {
            score -= 4
        }

        // Penalize heavy quote-only fragments without attribution
        if (text.count { it == '"' || it == '“' || it == '”' } == 1) {
            score -= 2
        }

        return score
    }

    /**
     * Given a chapter's ordered verses and a chosen index, attempts to build a coherent
     * 1-to-3 verse passage. Returns null if the candidate is a genealogy/ritual/narrative
     * fragment or cannot form a complete, readable thought within widget-friendly bounds.
     */
    fun buildCoherentPassage(
        chapterVerses: List<BibleVerse>,
        anchorIndex: Int,
        minChars: Int = 35,
        maxChars: Int = 440
    ): Pair<VerseLocation, String>? {
        if (anchorIndex !in chapterVerses.indices) return null
        val anchor = chapterVerses[anchorIndex]
        if (excludedNoise.containsMatchIn(anchor.text)) return null
        if (danglingNarrativeStart.containsMatchIn(anchor.text.trim())) return null

        var startIdx = anchorIndex
        var endIdx = anchorIndex

        // If the anchor verse clearly continues an unclosed clause from the preceding verse, include the preceding verse.
        if (startIdx > 0 &&
            danglingStart.containsMatchIn(chapterVerses[startIdx].text.trim()) &&
            endsOpenClause(chapterVerses[startIdx - 1].text)
        ) {
            val prev = chapterVerses[startIdx - 1]
            if (!excludedNoise.containsMatchIn(prev.text) &&
                !danglingNarrativeStart.containsMatchIn(prev.text.trim()) &&
                prev.verse == chapterVerses[startIdx].verse - 1
            ) {
                startIdx -= 1
            }
        }

        // Expand forward up to 3 total verses if the current ending is mid-sentence (ends with , ; : or no terminal punctuation)
        while (!endsCleanly(chapterVerses[endIdx].text) &&
            endIdx + 1 < chapterVerses.size &&
            (endIdx - startIdx + 1) < 3
        ) {
            val next = chapterVerses[endIdx + 1]
            if (next.verse != chapterVerses[endIdx].verse + 1) break
            if (excludedNoise.containsMatchIn(next.text)) return null
            endIdx += 1
        }

        val slice = chapterVerses.subList(startIdx, endIdx + 1)
        val combined = slice.joinToString(" ") { it.text.trim() }.replace(Regex("\\s+"), " ").trim()

        if (combined.length < minChars || combined.length > maxChars) return null
        if (!endsCleanly(combined)) return null
        if (excludedNoise.containsMatchIn(combined)) return null

        // Avoid awkward standalone fragments that begin with unresolved transitions or narrative pronouns
        if (standaloneDanglingStart.containsMatchIn(combined)) {
            return null
        }

        val loc = VerseLocation(
            bookId = anchor.bookId,
            chapter = anchor.chapter,
            startVerse = slice.first().verse,
            endVerse = slice.last().verse
        )
        return loc to combined
    }

    private fun loadCuratedPassage(
        loc: VerseLocation,
        chapterLoader: (bookId: Int, chapter: Int) -> List<BibleVerse>
    ): Pair<VerseLocation, String>? {
        val verses = chapterLoader(loc.bookId, loc.chapter).sortedBy { it.verse }
        if (verses.isEmpty()) return null
        val startIdx = verses.indexOfFirst { it.verse == loc.startVerse }
        var endIdx = verses.indexOfFirst { it.verse == loc.endVerse }
        if (startIdx < 0 || endIdx < startIdx) return null
        if (endIdx - startIdx + 1 < loc.endVerse - loc.startVerse + 1) return null

        // If a translation (e.g. KJV Romans 12:12) ends a curated verse with ";" or ":", expand forward cleanly
        var expanded = 0
        while (!endsCleanly(verses[endIdx].text) && endIdx + 1 < verses.size && expanded < 2) {
            if (verses[endIdx + 1].verse != verses[endIdx].verse + 1) break
            endIdx += 1
            expanded += 1
        }

        val slice = verses.subList(startIdx, endIdx + 1)
        val text = slice.joinToString(" ") { it.text.trim() }.replace(Regex("\\s+"), " ").trim()
        if (text.length < 20 || text.length > 520 || !endsCleanly(text)) return null
        val finalLoc = loc.copy(endVerse = slice.last().verse)
        return finalLoc to text
    }

    /**
     * Picks an inspirational, motivational, and contextually complete non-repeating passage.
     *
     * Strategy:
     * 1. Strongly prioritizes the curated ~225-passage devotional pool (~85% of draws while
     *    fresh curated passages remain in the user's active Bible), randomly shuffled via
     *    SecureRandom and tracked in history so it never feels mechanical or repetitive.
     * 2. Blends in high-scoring inspirational & contextual discoveries (~15% on full Bibles,
     *    and seamlessly after curated passages are exhausted) drawn from devotional books
     *    (Psalms, Proverbs, Isaiah, Gospels, Epistles) and ranked by [scoreInspirationalContext].
     */
    fun selectRandomCoherent(
        availableChapters: List<Pair<Int, Int>>,
        chapterLoader: (bookId: Int, chapter: Int) -> List<BibleVerse>,
        alreadyShownKeys: Set<String>,
        random: java.util.Random = SecureRandom(),
        holiday: SelahHoliday? = null
    ): Pair<VerseLocation, String>? {
        val availableSet = availableChapters.toHashSet()

        // Holiday Mode (Thanksgiving, Christmas, Palm Sunday, Easter):
        // Pick a random, non-repeating holiday-themed verse from the active Bible,
        // or fall back to built-in public-domain KJV holiday verses if the user only has Starter KJV.
        if (holiday != null) {
            val holidayPool = SeasonalCalendar.votdPoolFor(holiday)
            val unshownHoliday = holidayPool.filter {
                (it.bookId to it.chapter) in availableSet && historyKey(it) !in alreadyShownKeys
            }
            for (loc in unshownHoliday.shuffled(random)) {
                val loaded = loadCuratedPassage(loc, chapterLoader)
                if (loaded != null) return loaded
            }
            val anyAvailableHoliday = holidayPool.filter { (it.bookId to it.chapter) in availableSet }
            for (loc in anyAvailableHoliday.shuffled(random)) {
                val loaded = loadCuratedPassage(loc, chapterLoader)
                if (loaded != null) return loaded
            }
            // Fallback for Starter KJV pack (before full Bible import): still show a genuine random holiday verse!
            val fallbacks = SeasonalCalendar.fallbackKjvVersesFor(holiday)
            val unshownFallbacks = fallbacks.filter { historyKey(it.first) !in alreadyShownKeys }
            val chosenFallback = (if (unshownFallbacks.isNotEmpty()) unshownFallbacks else fallbacks)
                .shuffled(random)
                .firstOrNull()
            if (chosenFallback != null) return chosenFallback
        }

        if (availableChapters.isEmpty()) return null

        val unshownCurated = VotdCuratedPool.passages.filter {
            (it.bookId to it.chapter) in availableSet && historyKey(it) !in alreadyShownKeys
        }

        // 85% curated devotional pick when fresh curated passages are available;
        // 15% high-scoring inspirational discovery when a richer Bible (30+ chapters) is installed.
        val preferCurated = unshownCurated.isNotEmpty() && (availableChapters.size < 30 || random.nextInt(100) < 85)

        if (preferCurated) {
            for (loc in unshownCurated.shuffled(random)) {
                val loaded = loadCuratedPassage(loc, chapterLoader)
                if (loaded != null) return loaded
            }
        }

        // Phase 1: Scored inspirational discovery from devotional chapters (Psalms, Proverbs, Isaiah, Gospels, Epistles)
        val devotionalChapters = availableChapters.filter { it.first in devotionalBookIds }
        val discoveryPool = if (devotionalChapters.isNotEmpty()) devotionalChapters else availableChapters
        val weighted = ArrayList<Pair<Int, Int>>(discoveryPool.size * 3)
        for (pair in discoveryPool) {
            val weight = BibleCanon.getById(pair.first).genre.votdWeight.coerceAtLeast(1)
            repeat(weight) { weighted.add(pair) }
        }

        var bestDiscovery: Pair<VerseLocation, String>? = null
        var bestScore = Int.MIN_VALUE
        val probeAttempts = 64
        for (attempt in 0 until probeAttempts) {
            val (bookId, chapter) = weighted[random.nextInt(weighted.size)]
            val verses = chapterLoader(bookId, chapter)
            if (verses.isEmpty()) continue
            val anchorIdx = random.nextInt(verses.size)
            val candidate = buildCoherentPassage(verses, anchorIdx) ?: continue
            val key = historyKey(candidate.first)
            if (key in alreadyShownKeys) continue
            val score = scoreInspirationalContext(candidate.first.bookId, candidate.second)
            if (score > bestScore) {
                bestScore = score
                bestDiscovery = candidate
                if (score >= 9 && attempt >= 10) break
            }
        }

        // Only accept a dynamic discovery draw if it is genuinely inspirational & well-contextualized
        if (bestDiscovery != null && bestScore >= 5) {
            return bestDiscovery
        }

        // If the 15% discovery roll didn't find a top-tier verse, fall back to an unshown curated passage
        if (unshownCurated.isNotEmpty()) {
            for (loc in unshownCurated.shuffled(random)) {
                val loaded = loadCuratedPassage(loc, chapterLoader)
                if (loaded != null) return loaded
            }
        }

        if (bestDiscovery != null) {
            return bestDiscovery
        }

        // Phase 2: Thorough shuffled scan of devotional chapters first, then remaining chapters
        val orderedScan = (devotionalChapters.shuffled(random) +
            availableChapters.filterNot { it.first in devotionalBookIds }.shuffled(random))
        var bestScan: Pair<VerseLocation, String>? = null
        var bestScanScore = Int.MIN_VALUE
        var fallbackReuse: Pair<VerseLocation, String>? = null

        for ((bookId, chapter) in orderedScan) {
            val verses = chapterLoader(bookId, chapter)
            val indices = verses.indices.shuffled(random)
            for (idx in indices) {
                val candidate = buildCoherentPassage(verses, idx) ?: continue
                val key = historyKey(candidate.first)
                if (key !in alreadyShownKeys) {
                    val sc = scoreInspirationalContext(candidate.first.bookId, candidate.second)
                    if (sc > bestScanScore) {
                        bestScanScore = sc
                        bestScan = candidate
                    }
                    if (sc >= 6) return candidate
                } else if (fallbackReuse == null) {
                    fallbackReuse = candidate
                }
            }
        }
        if (bestScan != null) return bestScan

        // Phase 3: Freshly shuffled curated passage if every passage has been shown
        val allAvailableCurated = VotdCuratedPool.passages.filter { (it.bookId to it.chapter) in availableSet }
        for (loc in allAvailableCurated.shuffled(random)) {
            val loaded = loadCuratedPassage(loc, chapterLoader)
            if (loaded != null) return loaded
        }

        if (fallbackReuse != null) return fallbackReuse

        // Absolute fallback if imported text has unusual punctuation
        val (bookId, chapter) = availableChapters[random.nextInt(availableChapters.size)]
        val verses = chapterLoader(bookId, chapter)
        val first = verses.firstOrNull() ?: return null
        return VerseLocation(bookId, chapter, first.verse, first.verse) to first.text
    }

    fun historyKey(loc: VerseLocation): String = "${loc.bookId}:${loc.chapter}:${loc.startVerse}"
}

class VotdEngine(
    private val db: BibleDatabase,
    private val settings: SettingsStore
) {
    private val random = SecureRandom()

    fun getTodayVotd(forceNew: Boolean = false): VotdPassage = synchronized(VotdEngine::class.java) {
        val currentSettings = settings.current()
        val effectiveDate = SeasonalCalendar.effectiveDate(currentSettings)
        val activeHoliday = SeasonalCalendar.detectHoliday(effectiveDate)
        val todayEpoch = effectiveDate.toEpochDay()
        val translationId = currentSettings.activeTranslationId
        val translation = db.getTranslation(translationId)
            ?: db.getTranslations().firstOrNull()
        val activeId = translation?.id ?: StarterKjvData.TRANSLATION_ID
        val activeCode = translation?.code ?: StarterKjvData.TRANSLATION_CODE

        if (!forceNew) {
            val existing = db.getVotdForDay(todayEpoch)
            if (existing != null) {
                val matchesHoliday = if (activeHoliday == null) {
                    true
                } else {
                    val allowedKeys = (SeasonalCalendar.votdPoolFor(activeHoliday) +
                        SeasonalCalendar.fallbackKjvVersesFor(activeHoliday).map { it.first })
                        .map { VotdCoherence.historyKey(it) }
                        .toSet()
                    VotdCoherence.historyKey(existing) in allowedKeys
                }
                if (matchesHoliday) {
                    val renderedText = db.getPassageText(
                        activeId,
                        existing.bookId,
                        existing.chapter,
                        existing.startVerse,
                        existing.endVerse
                    ).ifBlank {
                        if (activeHoliday != null) {
                            SeasonalCalendar.fallbackKjvVersesFor(activeHoliday)
                                .find { VotdCoherence.historyKey(it.first) == VotdCoherence.historyKey(existing) }
                                ?.second.orEmpty()
                        } else ""
                    }
                    if (renderedText.isNotBlank()) {
                        return@synchronized VotdPassage(
                            epochDay = todayEpoch,
                            bookId = existing.bookId,
                            chapter = existing.chapter,
                            startVerse = existing.startVerse,
                            endVerse = existing.endVerse,
                            text = renderedText,
                            translationCode = activeCode
                        )
                    }
                }
            }
        }

        val availableChapters = db.getAvailableChapters(activeId)
        val shownKeys = db.getVotdHistoryKeys()

        val selected = VotdCoherence.selectRandomCoherent(
            availableChapters = availableChapters,
            chapterLoader = { b, c -> db.getChapterVerses(activeId, b, c) },
            alreadyShownKeys = shownKeys,
            random = random,
            holiday = activeHoliday
        )

        if (selected != null) {
            val (loc, text) = selected
            // If history covered everything and forced a reuse on normal days, clear old history cycle
            if (activeHoliday == null && VotdCoherence.historyKey(loc) in shownKeys && shownKeys.size > 20) {
                db.clearOldVotdHistoryExceptToday(todayEpoch)
            }
            db.saveVotdForDay(todayEpoch, loc)
            val displayCode = if (db.getPassageText(activeId, loc.bookId, loc.chapter, loc.startVerse, loc.endVerse).isNotBlank()) {
                activeCode
            } else {
                "KJV"
            }
            return@synchronized VotdPassage(
                epochDay = todayEpoch,
                bookId = loc.bookId,
                chapter = loc.chapter,
                startVerse = loc.startVerse,
                endVerse = loc.endVerse,
                text = text,
                translationCode = displayCode
            )
        }

        return@synchronized VotdPassage(
            epochDay = todayEpoch,
            bookId = 19,
            chapter = 46,
            startVerse = 10,
            endVerse = 10,
            text = "Be still, and know that I am God: I will be exalted among the heathen, I will be exalted in the earth.",
            translationCode = activeCode
        )
    }
}
