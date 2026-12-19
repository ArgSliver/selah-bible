package com.selah.bible.data

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters

enum class SelahHoliday(
    val id: String,
    val displayName: String,
    val greeting: String,
    val bannerSubtitle: String,
    val ctaLabel: String,
    val visualLabel: String,
    val accentHex: Long
) {
    THANKSGIVING(
        id = "thanksgiving",
        displayName = "Thanksgiving",
        greeting = "Happy Thanksgiving!",
        bannerSubtitle = "Pause and give thanks to the Lord — His steadfast love endures forever.",
        ctaLabel = "Verses on Giving Thanks",
        visualLabel = "Autumn Leaves",
        accentHex = 0xFFD9822B
    ),
    CHRISTMAS(
        id = "christmas",
        displayName = "Christmas",
        greeting = "Merry Christmas!",
        bannerSubtitle = "For unto us a Child is born — celebrate the wonder of Emmanuel, God with us.",
        ctaLabel = "What Christmas Is Really About",
        visualLabel = "Light Snowfall",
        accentHex = 0xFF6BB5E8
    ),
    PALM_SUNDAY(
        id = "palm_sunday",
        displayName = "Palm Sunday",
        greeting = "Blessed Palm Sunday!",
        bannerSubtitle = "Hosanna in the highest! Walk with Jesus as the humble King enters Jerusalem.",
        ctaLabel = "Read About Palm Sunday",
        visualLabel = "Drifting Palm Motes",
        accentHex = 0xFF6FA85D
    ),
    EASTER(
        id = "easter",
        displayName = "Easter",
        greeting = "He Is Risen! Happy Easter!",
        bannerSubtitle = "The tomb is empty — rejoice in the resurrection and living hope of Christ.",
        ctaLabel = "What Easter Is Really About",
        visualLabel = "Easter Sunrise Rays",
        accentHex = 0xFFE5B84B
    );

    companion object {
        fun fromId(id: String): SelahHoliday? = entries.find { it.id == id }
    }
}

data class DevotionalSection(
    val heading: String,
    val body: String
)

data class HolidayPassageItem(
    val theme: String,
    val location: VerseLocation,
    val fallbackKjvText: String
)

data class HolidayDevotional(
    val holiday: SelahHoliday,
    val modalTitle: String,
    val modalSubtitle: String,
    val sections: List<DevotionalSection>,
    val passages: List<HolidayPassageItem>,
    val showAdventChallengeCta: Boolean = false
)

/**
 * 100% offline holiday & liturgical calendar calculator with curated non-repeating
 * holiday Verse of the Day pools and rich devotional content.
 */
object SeasonalCalendar {

    const val SIM_AUTO = ""
    const val SIM_ADVENT = "advent"

    /**
     * Exact Gregorian Easter Sunday date for any year (Anonymous / Meeus-Jones-Butcher algorithm).
     */
    fun computeEasterSunday(year: Int): LocalDate {
        val a = year % 19
        val b = year / 100
        val c = year % 100
        val d = b / 4
        val e = b % 4
        val f = (b + 8) / 25
        val g = (b - f + 1) / 3
        val h = (19 * a + b - d - g + 15) % 30
        val i = c / 4
        val k = c % 4
        val l = (32 + 2 * e + 2 * i - h - k) % 7
        val m = (a + 11 * h + 22 * l) / 451
        val month = (h + l - 7 * m + 114) / 31
        val day = ((h + l - 7 * m + 114) % 31) + 1
        return LocalDate.of(year, month, day)
    }

    fun computePalmSunday(year: Int): LocalDate = computeEasterSunday(year).minusDays(7)

    /** US Thanksgiving: 4th Thursday of November. */
    fun computeThanksgiving(year: Int): LocalDate =
        LocalDate.of(year, 11, 1).with(TemporalAdjusters.dayOfWeekInMonth(4, DayOfWeek.THURSDAY))

    fun computeChristmas(year: Int): LocalDate = LocalDate.of(year, 12, 25)

    fun detectHoliday(date: LocalDate): SelahHoliday? {
        val y = date.year
        return when (date) {
            computeThanksgiving(y) -> SelahHoliday.THANKSGIVING
            computeChristmas(y) -> SelahHoliday.CHRISTMAS
            computePalmSunday(y) -> SelahHoliday.PALM_SUNDAY
            computeEasterSunday(y) -> SelahHoliday.EASTER
            else -> null
        }
    }

    fun isAdventCountdownSeason(date: LocalDate): Boolean =
        date.monthValue == 12 && date.dayOfMonth in 1..25

    fun effectiveDate(settings: UserSettings, realNow: LocalDate = LocalDate.now()): LocalDate {
        val y = realNow.year
        return when (settings.debugSimulatedHoliday) {
            SelahHoliday.THANKSGIVING.id -> computeThanksgiving(y)
            SelahHoliday.CHRISTMAS.id -> computeChristmas(y)
            SelahHoliday.PALM_SUNDAY.id -> computePalmSunday(y)
            SelahHoliday.EASTER.id -> computeEasterSunday(y)
            SIM_ADVENT -> LocalDate.of(y, 12, 12)
            else -> realNow
        }
    }

    fun activeHoliday(settings: UserSettings, realNow: LocalDate = LocalDate.now()): SelahHoliday? {
        return detectHoliday(effectiveDate(settings, realNow))
    }

    fun isSimulationActive(settings: UserSettings): Boolean =
        settings.debugSimulatedHoliday.isNotBlank()

    fun simulationLabel(simId: String): String = when (simId) {
        SelahHoliday.THANKSGIVING.id -> "Thanksgiving"
        SelahHoliday.CHRISTMAS.id -> "Christmas Day"
        SelahHoliday.PALM_SUNDAY.id -> "Palm Sunday"
        SelahHoliday.EASTER.id -> "Easter Sunday"
        SIM_ADVENT -> "Advent Season (Dec 12)"
        else -> "Real Date (Auto)"
    }

    /**
     * Holiday-specific non-repeating Verse of the Day pools (~14–18 passages each) so
     * every year brings a fresh, meaningful Scripture on that holiday.
     */
    fun votdPoolFor(holiday: SelahHoliday): List<VerseLocation> = when (holiday) {
        SelahHoliday.THANKSGIVING -> listOf(
            VerseLocation(19, 100, 4, 5),   // Psalm 100:4-5
            VerseLocation(19, 107, 1, 1),   // Psalm 107:1
            VerseLocation(19, 118, 1, 1),   // Psalm 118:1
            VerseLocation(19, 136, 1, 1),   // Psalm 136:1
            VerseLocation(19, 9, 1, 1),     // Psalm 9:1
            VerseLocation(19, 28, 7, 7),    // Psalm 28:7
            VerseLocation(19, 69, 30, 30),  // Psalm 69:30
            VerseLocation(19, 95, 2, 3),    // Psalm 95:2-3
            VerseLocation(13, 16, 34, 34),  // 1 Chronicles 16:34
            VerseLocation(52, 5, 16, 18),   // 1 Thessalonians 5:16-18
            VerseLocation(51, 3, 15, 17),   // Colossians 3:15-17
            VerseLocation(51, 2, 6, 7),     // Colossians 2:6-7
            VerseLocation(51, 4, 2, 2),     // Colossians 4:2
            VerseLocation(50, 4, 6, 7),     // Philippians 4:6-7
            VerseLocation(49, 5, 20, 20),   // Ephesians 5:20
            VerseLocation(47, 9, 15, 15),   // 2 Corinthians 9:15
            VerseLocation(59, 1, 17, 17),   // James 1:17
            VerseLocation(58, 12, 28, 28)   // Hebrews 12:28
        )

        SelahHoliday.CHRISTMAS -> listOf(
            VerseLocation(42, 2, 10, 11),   // Luke 2:10-11
            VerseLocation(42, 2, 13, 14),   // Luke 2:13-14
            VerseLocation(42, 2, 7, 7),     // Luke 2:7
            VerseLocation(23, 9, 6, 6),     // Isaiah 9:6
            VerseLocation(23, 7, 14, 14),   // Isaiah 7:14
            VerseLocation(40, 1, 21, 21),   // Matthew 1:21
            VerseLocation(40, 1, 23, 23),   // Matthew 1:23
            VerseLocation(40, 2, 1, 2),     // Matthew 2:1-2
            VerseLocation(40, 2, 10, 11),   // Matthew 2:10-11
            VerseLocation(43, 1, 14, 14),   // John 1:14
            VerseLocation(43, 3, 16, 16),   // John 3:16
            VerseLocation(48, 4, 4, 5),     // Galatians 4:4-5
            VerseLocation(33, 5, 2, 2),     // Micah 5:2
            VerseLocation(47, 9, 15, 15),   // 2 Corinthians 9:15
            VerseLocation(42, 1, 30, 32),   // Luke 1:30-32
            VerseLocation(42, 1, 46, 47),   // Luke 1:46-47
            VerseLocation(56, 2, 11, 11),   // Titus 2:11
            VerseLocation(62, 4, 9, 9)      // 1 John 4:9
        )

        SelahHoliday.PALM_SUNDAY -> listOf(
            VerseLocation(40, 21, 9, 9),    // Matthew 21:9
            VerseLocation(40, 21, 5, 5),    // Matthew 21:5
            VerseLocation(38, 9, 9, 9),     // Zechariah 9:9
            VerseLocation(43, 12, 12, 13),  // John 12:12-13
            VerseLocation(41, 11, 9, 10),   // Mark 11:9-10
            VerseLocation(42, 19, 37, 38),  // Luke 19:37-38
            VerseLocation(42, 19, 40, 40),  // Luke 19:40
            VerseLocation(19, 118, 24, 26), // Psalm 118:24-26
            VerseLocation(19, 24, 7, 8),    // Psalm 24:7-8
            VerseLocation(50, 2, 8, 11),    // Philippians 2:8-11
            VerseLocation(23, 62, 11, 11),  // Isaiah 62:11
            VerseLocation(66, 7, 9, 10),    // Revelation 7:9-10
            VerseLocation(40, 21, 15, 16),  // Matthew 21:15-16
            VerseLocation(19, 118, 22, 23)  // Psalm 118:22-23
        )

        SelahHoliday.EASTER -> listOf(
            VerseLocation(40, 28, 5, 6),    // Matthew 28:5-6
            VerseLocation(41, 16, 6, 6),    // Mark 16:6
            VerseLocation(42, 24, 5, 6),    // Luke 24:5-6
            VerseLocation(43, 11, 25, 26),  // John 11:25-26
            VerseLocation(43, 20, 19, 20),  // John 20:19-20
            VerseLocation(46, 15, 3, 4),    // 1 Corinthians 15:3-4
            VerseLocation(46, 15, 20, 22),  // 1 Corinthians 15:20-22
            VerseLocation(46, 15, 55, 57),  // 1 Corinthians 15:55-57
            VerseLocation(45, 6, 4, 4),     // Romans 6:4
            VerseLocation(45, 6, 9, 9),     // Romans 6:9
            VerseLocation(45, 8, 11, 11),   // Romans 8:11
            VerseLocation(45, 8, 34, 34),   // Romans 8:34
            VerseLocation(60, 1, 3, 3),     // 1 Peter 1:3
            VerseLocation(44, 2, 24, 24),   // Acts 2:24
            VerseLocation(44, 4, 33, 33),   // Acts 4:33
            VerseLocation(50, 3, 10, 10),   // Philippians 3:10
            VerseLocation(66, 1, 17, 18),   // Revelation 1:17-18
            VerseLocation(51, 3, 1, 1)      // Colossians 3:1
        )
    }

    /**
     * Rich devotional guide + tappable Scripture list for each holiday.
     * Fallback KJV text ensures every card looks complete even on the built-in Starter pack.
     */
    fun devotionalFor(holiday: SelahHoliday): HolidayDevotional = when (holiday) {
        SelahHoliday.THANKSGIVING -> HolidayDevotional(
            holiday = SelahHoliday.THANKSGIVING,
            modalTitle = "A Heart of Thankfulness",
            modalSubtitle = "Biblical gratitude in every season",
            sections = listOf(
                DevotionalSection(
                    heading = "Why We Give Thanks",
                    body = "Scripture invites us to give thanks not because life is always effortless, but because God's goodness and mercy never shift. Gratitude turns our eyes from what feels lacking toward the faithful Giver behind every good gift."
                ),
                DevotionalSection(
                    heading = "Entering His Presence with Praise",
                    body = "Throughout the Psalms, thanksgiving is the doorway into peace and worship. Naming even small mercies—daily bread, forgiveness, family, breath, and grace—anchors our hearts in joy."
                ),
                DevotionalSection(
                    heading = "A Simple Thanksgiving Prayer",
                    body = "Lord, thank You for Your unfailing love, for every blessing seen and unseen, and for walking with us through every season. Teach us to carry thankful hearts far beyond today."
                )
            ),
            passages = listOf(
                HolidayPassageItem(
                    "Enter His Gates with Thanksgiving",
                    VerseLocation(19, 100, 4, 5),
                    "Enter into his gates with thanksgiving, and into his courts with praise: be thankful unto him, and bless his name. For the LORD is good; his mercy is everlasting; and his truth endureth to all generations."
                ),
                HolidayPassageItem(
                    "Give Thanks in All Circumstances",
                    VerseLocation(52, 5, 16, 18),
                    "Rejoice evermore. Pray without ceasing. In every thing give thanks: for this is the will of God in Christ Jesus concerning you."
                ),
                HolidayPassageItem(
                    "His Mercy Endures Forever",
                    VerseLocation(19, 107, 1, 1),
                    "O give thanks unto the LORD, for he is good: for his mercy endureth for ever."
                ),
                HolidayPassageItem(
                    "Peace Through Thankful Prayer",
                    VerseLocation(50, 4, 6, 7),
                    "Be careful for nothing; but in every thing by prayer and supplication with thanksgiving let your requests be made known unto God. And the peace of God, which passeth all understanding, shall keep your hearts and minds through Christ Jesus."
                ),
                HolidayPassageItem(
                    "Every Good Gift Is from Above",
                    VerseLocation(59, 1, 17, 17),
                    "Every good gift and every perfect gift is from above, and cometh down from the Father of lights, with whom is no variableness, neither shadow of turning."
                ),
                HolidayPassageItem(
                    "Let the Peace of Christ Rule",
                    VerseLocation(51, 3, 15, 17),
                    "And let the peace of God rule in your hearts, to the which also ye are called in one body; and be ye thankful. Let the word of Christ dwell in you richly in all wisdom... And whatsoever ye do in word or deed, do all in the name of the Lord Jesus, giving thanks to God and the Father by him."
                ),
                HolidayPassageItem(
                    "Thanks for His Indescribable Gift",
                    VerseLocation(47, 9, 15, 15),
                    "Thanks be unto God for his unspeakable gift."
                )
            )
        )

        SelahHoliday.CHRISTMAS -> HolidayDevotional(
            holiday = SelahHoliday.CHRISTMAS,
            modalTitle = "What Christmas Is Really About",
            modalSubtitle = "Emmanuel — God with us",
            sections = listOf(
                DevotionalSection(
                    heading = "The Light Enters the World",
                    body = "Long before Bethlehem, prophets spoke of a promised Savior—a Wonderful Counselor, Mighty God, and Prince of Peace. Christmas celebrates the moment eternity stepped into time as Jesus was born in humility."
                ),
                DevotionalSection(
                    heading = "Not a Palace, but a Manger",
                    body = "The King of kings did not arrive with earthly pomp. He was laid in a feeding trough, announced first to ordinary shepherds watching their flocks at night—showing that God's love reaches the humble, the weary, and every single heart."
                ),
                DevotionalSection(
                    heading = "The Greatest Gift Ever Given",
                    body = "Beneath the lights and gifts, Christmas is God's own gift of Himself: the Word became flesh and dwelt among us so that through Christ we could know forgiveness, peace, and eternal life."
                )
            ),
            passages = listOf(
                HolidayPassageItem(
                    "Good Tidings of Great Joy",
                    VerseLocation(42, 2, 10, 11),
                    "And the angel said unto them, Fear not: for, behold, I bring you good tidings of great joy, which shall be to all people. For unto you is born this day in the city of David a Saviour, which is Christ the Lord."
                ),
                HolidayPassageItem(
                    "Glory to God in the Highest",
                    VerseLocation(42, 2, 13, 14),
                    "And suddenly there was with the angel a multitude of the heavenly host praising God, and saying, Glory to God in the highest, and on earth peace, good will toward men."
                ),
                HolidayPassageItem(
                    "Unto Us a Child Is Born",
                    VerseLocation(23, 9, 6, 6),
                    "For unto us a child is born, unto us a son is given: and the government shall be upon his shoulder: and his name shall be called Wonderful, Counsellor, The mighty God, The everlasting Father, The Prince of Peace."
                ),
                HolidayPassageItem(
                    "The Word Became Flesh",
                    VerseLocation(43, 1, 14, 14),
                    "And the Word was made flesh, and dwelt among us, (and we beheld his glory, the glory as of the only begotten of the Father,) full of grace and truth."
                ),
                HolidayPassageItem(
                    "Emmanuel — God with Us",
                    VerseLocation(40, 1, 21, 23),
                    "And she shall bring forth a son, and thou shalt call his name JESUS: for he shall save his people from their sins... and they shall call his name Emmanuel, which being interpreted is, God with us."
                ),
                HolidayPassageItem(
                    "The Wise Men Rejoiced",
                    VerseLocation(40, 2, 10, 11),
                    "When they saw the star, they rejoiced with exceeding great joy. And when they were come into the house, they saw the young child with Mary his mother, and fell down, and worshipped him."
                ),
                HolidayPassageItem(
                    "In the Fullness of Time",
                    VerseLocation(48, 4, 4, 5),
                    "But when the fulness of the time was come, God sent forth his Son, made of a woman, made under the law, to redeem them that were under the law, that we might receive the adoption of sons."
                )
            ),
            showAdventChallengeCta = true
        )

        SelahHoliday.PALM_SUNDAY -> HolidayDevotional(
            holiday = SelahHoliday.PALM_SUNDAY,
            modalTitle = "The Meaning of Palm Sunday",
            modalSubtitle = "Hosanna — The humble King enters Jerusalem",
            sections = listOf(
                DevotionalSection(
                    heading = "A King Riding on a Donkey",
                    body = "Fulfilling Zechariah's prophecy centuries earlier, Jesus entered Jerusalem not on a warhorse, but on a humble colt. He came not to conquer by earthly force, but to win our hearts through sacrificial love."
                ),
                DevotionalSection(
                    heading = "What \"Hosanna\" Means",
                    body = "As crowds laid cloaks and palm branches along the road, they cried \"Hosanna!\"—meaning \"Save us now!\" Palm Sunday begins Holy Week, reminding us that Jesus heard that cry and walked willingly toward the cross to save us."
                ),
                DevotionalSection(
                    heading = "Preparing Our Hearts for Easter",
                    body = "Today invites quiet reflection and wholehearted praise: welcoming Christ as King not just with our lips in celebration, but with steadfast faith through every valley."
                )
            ),
            passages = listOf(
                HolidayPassageItem(
                    "Hosanna to the Son of David",
                    VerseLocation(40, 21, 9, 9),
                    "And the multitudes that went before, and that followed, cried, saying, Hosanna to the son of David: Blessed is he that cometh in the name of the Lord; Hosanna in the highest."
                ),
                HolidayPassageItem(
                    "Prophecy of the Humble King",
                    VerseLocation(38, 9, 9, 9),
                    "Rejoice greatly, O daughter of Zion; shout, O daughter of Jerusalem: behold, thy King cometh unto thee: he is just, and having salvation; lowly, and riding upon an ass, and upon a colt the foal of an ass."
                ),
                HolidayPassageItem(
                    "Branches of Palm Trees",
                    VerseLocation(43, 12, 12, 13),
                    "On the next day much people that were come to the feast, when they heard that Jesus was coming to Jerusalem, took branches of palm trees, and went forth to meet him, and cried, Hosanna: Blessed is the King of Israel that cometh in the name of the Lord."
                ),
                HolidayPassageItem(
                    "Even the Stones Would Cry Out",
                    VerseLocation(42, 19, 37, 40),
                    "The whole multitude of the disciples began to rejoice and praise God with a loud voice... Saying, Blessed be the King that cometh in the name of the Lord: peace in heaven, and glory in the highest. And he answered and said unto them, I tell you that, if these should hold their peace, the stones would immediately cry out."
                ),
                HolidayPassageItem(
                    "This Is the Day the Lord Has Made",
                    VerseLocation(19, 118, 24, 26),
                    "This is the day which the LORD hath made; we will rejoice and be glad in it. Save now, I beseech thee, O LORD... Blessed be he that cometh in the name of the LORD."
                ),
                HolidayPassageItem(
                    "Every Knee Shall Bow",
                    VerseLocation(50, 2, 8, 11),
                    "And being found in fashion as a man, he humbled himself, and became obedient unto death, even the death of the cross. Wherefore God also hath highly exalted him, and given him a name which is above every name."
                )
            )
        )

        SelahHoliday.EASTER -> HolidayDevotional(
            holiday = SelahHoliday.EASTER,
            modalTitle = "What Easter Is Really About",
            modalSubtitle = "He is not here; for He is risen!",
            sections = listOf(
                DevotionalSection(
                    heading = "The Empty Tomb Changes Everything",
                    body = "On the third day at dawn, the stone was rolled away and the angel declared the words that still echo across history: \"He is not here, for He is risen.\" Death did not have the final word."
                ),
                DevotionalSection(
                    heading = "Forgiveness & New Life",
                    body = "Through the cross, Christ carried the weight of our sin; through the resurrection, He opened the way to a new, unshakeable life. Because He lives, guilt is lifted and hope is alive."
                ),
                DevotionalSection(
                    heading = "Walking in Resurrection Hope",
                    body = "Easter is more than a single Sunday—it is the daily assurance that the same Spirit who raised Jesus from the dead walks with you, renews your strength, and promises eternal life."
                )
            ),
            passages = listOf(
                HolidayPassageItem(
                    "He Is Risen, as He Said",
                    VerseLocation(40, 28, 5, 6),
                    "And the angel answered and said unto the women, Fear not ye: for I know that ye seek Jesus, which was crucified. He is not here: for he is risen, as he said. Come, see the place where the Lord lay."
                ),
                HolidayPassageItem(
                    "I Am the Resurrection and the Life",
                    VerseLocation(43, 11, 25, 26),
                    "Jesus said unto her, I am the resurrection, and the life: he that believeth in me, though he were dead, yet shall he live: and whosoever liveth and believeth in me shall never die."
                ),
                HolidayPassageItem(
                    "Why Seek the Living Among the Dead?",
                    VerseLocation(42, 24, 5, 6),
                    "Why seek ye the living among the dead? He is not here, but is risen."
                ),
                HolidayPassageItem(
                    "Born Again to a Living Hope",
                    VerseLocation(60, 1, 3, 3),
                    "Blessed be the God and Father of our Lord Jesus Christ, which according to his abundant mercy hath begotten us again unto a lively hope by the resurrection of Jesus Christ from the dead."
                ),
                HolidayPassageItem(
                    "Victory Over Death",
                    VerseLocation(46, 15, 55, 57),
                    "O death, where is thy sting? O grave, where is thy victory? ... But thanks be to God, which giveth us the victory through our Lord Jesus Christ."
                ),
                HolidayPassageItem(
                    "Walk in Newness of Life",
                    VerseLocation(45, 6, 4, 4),
                    "Therefore we are buried with him by baptism into death: that like as Christ was raised up from the dead by the glory of the Father, even so we also should walk in newness of life."
                ),
                HolidayPassageItem(
                    "Alive Forevermore",
                    VerseLocation(66, 1, 17, 18),
                    "Fear not; I am the first and the last: I am he that liveth, and was dead; and, behold, I am alive for evermore, Amen."
                )
            )
        )
    }

    /**
     * Built-in public-domain KJV fallback verses for holiday VOTDs when the user only has
     * the built-in KJV Starter pack and hasn't imported a full Bible yet.
     */
    fun fallbackKjvVersesFor(holiday: SelahHoliday): List<Pair<VerseLocation, String>> =
        devotionalFor(holiday).passages.map { it.location to it.fallbackKjvText }
}
