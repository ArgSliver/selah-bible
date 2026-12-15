package com.selah.bible.data

/**
 * Curated pool of ~225 timeless, inspirational, motivational, comforting, and
 * self-contained Bible passages stored purely as canonical references (bookId, chapter,
 * startVerse, endVerse) so every passage renders natively in whichever translation
 * the user has active (KJV, NLT, NIV, ESV, MEV, or any imported Bible).
 */
object VotdCuratedPool {

    val passages: List<VerseLocation> = listOf(
        // Genesis & Pentateuch
        VerseLocation(1, 1, 1, 1),       // Genesis 1:1
        VerseLocation(1, 1, 27, 27),     // Genesis 1:27
        VerseLocation(1, 28, 15, 15),    // Genesis 28:15
        VerseLocation(2, 14, 14, 14),    // Exodus 14:14
        VerseLocation(2, 15, 2, 2),      // Exodus 15:2
        VerseLocation(4, 6, 24, 26),     // Numbers 6:24-26
        VerseLocation(5, 7, 9, 9),       // Deuteronomy 7:9
        VerseLocation(5, 31, 6, 6),      // Deuteronomy 31:6
        VerseLocation(5, 31, 8, 8),      // Deuteronomy 31:8

        // History & Wisdom
        VerseLocation(6, 1, 5, 5),       // Joshua 1:5
        VerseLocation(6, 1, 8, 8),       // Joshua 1:8
        VerseLocation(6, 1, 9, 9),       // Joshua 1:9
        VerseLocation(9, 16, 7, 7),      // 1 Samuel 16:7
        VerseLocation(13, 16, 11, 11),   // 1 Chronicles 16:11
        VerseLocation(14, 7, 14, 14),    // 2 Chronicles 7:14
        VerseLocation(14, 15, 7, 7),     // 2 Chronicles 15:7
        VerseLocation(16, 8, 10, 10),    // Nehemiah 8:10
        VerseLocation(18, 19, 25, 25),   // Job 19:25
        VerseLocation(21, 3, 1, 1),      // Ecclesiastes 3:1
        VerseLocation(21, 3, 11, 11),    // Ecclesiastes 3:11
        VerseLocation(21, 4, 9, 10),     // Ecclesiastes 4:9-10

        // Psalms
        VerseLocation(19, 1, 1, 3),      // Psalm 1:1-3
        VerseLocation(19, 16, 8, 8),     // Psalm 16:8
        VerseLocation(19, 16, 11, 11),   // Psalm 16:11
        VerseLocation(19, 18, 2, 2),     // Psalm 18:2
        VerseLocation(19, 19, 14, 14),   // Psalm 19:14
        VerseLocation(19, 23, 1, 3),     // Psalm 23:1-3
        VerseLocation(19, 23, 4, 4),     // Psalm 23:4
        VerseLocation(19, 23, 6, 6),     // Psalm 23:6
        VerseLocation(19, 27, 1, 1),     // Psalm 27:1
        VerseLocation(19, 27, 4, 4),     // Psalm 27:4
        VerseLocation(19, 27, 14, 14),   // Psalm 27:14
        VerseLocation(19, 28, 7, 7),     // Psalm 28:7
        VerseLocation(19, 29, 11, 11),   // Psalm 29:11
        VerseLocation(19, 30, 5, 5),     // Psalm 30:5
        VerseLocation(19, 31, 24, 24),   // Psalm 31:24
        VerseLocation(19, 32, 8, 8),     // Psalm 32:8
        VerseLocation(19, 34, 4, 4),     // Psalm 34:4
        VerseLocation(19, 34, 8, 8),     // Psalm 34:8
        VerseLocation(19, 34, 18, 18),   // Psalm 34:18
        VerseLocation(19, 37, 4, 5),     // Psalm 37:4-5
        VerseLocation(19, 37, 7, 7),     // Psalm 37:7
        VerseLocation(19, 37, 23, 24),   // Psalm 37:23-24
        VerseLocation(19, 40, 1, 2),     // Psalm 40:1-2
        VerseLocation(19, 42, 11, 11),   // Psalm 42:11
        VerseLocation(19, 46, 1, 1),     // Psalm 46:1
        VerseLocation(19, 46, 10, 10),   // Psalm 46:10
        VerseLocation(19, 51, 10, 10),   // Psalm 51:10
        VerseLocation(19, 55, 22, 22),   // Psalm 55:22
        VerseLocation(19, 56, 3, 3),     // Psalm 56:3
        VerseLocation(19, 61, 2, 2),     // Psalm 61:2
        VerseLocation(19, 62, 1, 2),     // Psalm 62:1-2
        VerseLocation(19, 62, 5, 6),     // Psalm 62:5-6
        VerseLocation(19, 63, 1, 1),     // Psalm 63:1
        VerseLocation(19, 63, 3, 3),     // Psalm 63:3
        VerseLocation(19, 73, 26, 26),   // Psalm 73:26
        VerseLocation(19, 84, 11, 11),   // Psalm 84:11
        VerseLocation(19, 86, 5, 5),     // Psalm 86:5
        VerseLocation(19, 90, 12, 12),   // Psalm 90:12
        VerseLocation(19, 91, 1, 2),     // Psalm 91:1-2
        VerseLocation(19, 91, 4, 4),     // Psalm 91:4
        VerseLocation(19, 91, 11, 11),   // Psalm 91:11
        VerseLocation(19, 94, 19, 19),   // Psalm 94:19
        VerseLocation(19, 100, 4, 5),    // Psalm 100:4-5
        VerseLocation(19, 103, 2, 5),    // Psalm 103:2-5
        VerseLocation(19, 103, 11, 12),  // Psalm 103:11-12
        VerseLocation(19, 107, 1, 1),    // Psalm 107:1
        VerseLocation(19, 118, 6, 6),    // Psalm 118:6
        VerseLocation(19, 118, 24, 24),  // Psalm 118:24
        VerseLocation(19, 119, 11, 11),  // Psalm 119:11
        VerseLocation(19, 119, 105, 105),// Psalm 119:105
        VerseLocation(19, 119, 114, 114),// Psalm 119:114
        VerseLocation(19, 121, 1, 2),    // Psalm 121:1-2
        VerseLocation(19, 121, 7, 8),    // Psalm 121:7-8
        VerseLocation(19, 126, 5, 5),    // Psalm 126:5
        VerseLocation(19, 127, 1, 1),    // Psalm 127:1
        VerseLocation(19, 136, 1, 1),    // Psalm 136:1
        VerseLocation(19, 138, 8, 8),    // Psalm 138:8
        VerseLocation(19, 139, 14, 14),  // Psalm 139:14
        VerseLocation(19, 139, 23, 24),  // Psalm 139:23-24
        VerseLocation(19, 143, 8, 8),    // Psalm 143:8
        VerseLocation(19, 145, 18, 18),  // Psalm 145:18
        VerseLocation(19, 147, 3, 3),    // Psalm 147:3

        // Proverbs
        VerseLocation(20, 1, 7, 7),      // Proverbs 1:7
        VerseLocation(20, 2, 6, 6),      // Proverbs 2:6
        VerseLocation(20, 3, 3, 4),      // Proverbs 3:3-4
        VerseLocation(20, 3, 5, 6),      // Proverbs 3:5-6
        VerseLocation(20, 3, 9, 10),     // Proverbs 3:9-10
        VerseLocation(20, 4, 23, 23),    // Proverbs 4:23
        VerseLocation(20, 9, 10, 10),    // Proverbs 9:10
        VerseLocation(20, 10, 12, 12),   // Proverbs 10:12
        VerseLocation(20, 11, 25, 25),   // Proverbs 11:25
        VerseLocation(20, 12, 25, 25),   // Proverbs 12:25
        VerseLocation(20, 14, 26, 26),   // Proverbs 14:26
        VerseLocation(20, 15, 1, 1),     // Proverbs 15:1
        VerseLocation(20, 15, 13, 13),   // Proverbs 15:13
        VerseLocation(20, 16, 3, 3),     // Proverbs 16:3
        VerseLocation(20, 16, 9, 9),     // Proverbs 16:9
        VerseLocation(20, 16, 24, 24),   // Proverbs 16:24
        VerseLocation(20, 17, 17, 17),   // Proverbs 17:17
        VerseLocation(20, 17, 22, 22),   // Proverbs 17:22
        VerseLocation(20, 18, 10, 10),   // Proverbs 18:10
        VerseLocation(20, 19, 21, 21),   // Proverbs 19:21
        VerseLocation(20, 21, 21, 21),   // Proverbs 21:21
        VerseLocation(20, 22, 6, 6),     // Proverbs 22:6
        VerseLocation(20, 27, 17, 17),   // Proverbs 27:17
        VerseLocation(20, 28, 1, 1),     // Proverbs 28:1
        VerseLocation(20, 29, 25, 25),   // Proverbs 29:25
        VerseLocation(20, 30, 5, 5),     // Proverbs 30:5

        // Prophets
        VerseLocation(23, 12, 2, 2),     // Isaiah 12:2
        VerseLocation(23, 26, 3, 3),     // Isaiah 26:3
        VerseLocation(23, 30, 15, 15),   // Isaiah 30:15
        VerseLocation(23, 30, 21, 21),   // Isaiah 30:21
        VerseLocation(23, 40, 8, 8),     // Isaiah 40:8
        VerseLocation(23, 40, 28, 29),   // Isaiah 40:28-29
        VerseLocation(23, 40, 31, 31),   // Isaiah 40:31
        VerseLocation(23, 41, 10, 10),   // Isaiah 41:10
        VerseLocation(23, 41, 13, 13),   // Isaiah 41:13
        VerseLocation(23, 43, 1, 2),     // Isaiah 43:1-2
        VerseLocation(23, 43, 18, 19),   // Isaiah 43:18-19
        VerseLocation(23, 53, 5, 5),     // Isaiah 53:5
        VerseLocation(23, 54, 10, 10),   // Isaiah 54:10
        VerseLocation(23, 54, 17, 17),   // Isaiah 54:17
        VerseLocation(23, 55, 8, 9),     // Isaiah 55:8-9
        VerseLocation(23, 58, 11, 11),   // Isaiah 58:11
        VerseLocation(24, 17, 7, 8),     // Jeremiah 17:7-8
        VerseLocation(24, 29, 11, 11),   // Jeremiah 29:11
        VerseLocation(24, 29, 12, 13),   // Jeremiah 29:12-13
        VerseLocation(24, 31, 3, 3),     // Jeremiah 31:3
        VerseLocation(24, 33, 3, 3),     // Jeremiah 33:3
        VerseLocation(25, 3, 22, 23),    // Lamentations 3:22-23
        VerseLocation(25, 3, 25, 25),    // Lamentations 3:25
        VerseLocation(27, 12, 3, 3),     // Daniel 12:3
        VerseLocation(33, 6, 8, 8),      // Micah 6:8
        VerseLocation(33, 7, 7, 8),      // Micah 7:7-8
        VerseLocation(34, 1, 7, 7),      // Nahum 1:7
        VerseLocation(35, 3, 17, 19),    // Habakkuk 3:17-19
        VerseLocation(36, 3, 17, 17),    // Zephaniah 3:17

        // Gospels
        VerseLocation(40, 5, 3, 6),      // Matthew 5:3-6
        VerseLocation(40, 5, 8, 9),      // Matthew 5:8-9
        VerseLocation(40, 5, 14, 16),    // Matthew 5:14-16
        VerseLocation(40, 6, 21, 21),    // Matthew 6:21
        VerseLocation(40, 6, 26, 26),    // Matthew 6:26
        VerseLocation(40, 6, 33, 33),    // Matthew 6:33
        VerseLocation(40, 6, 34, 34),    // Matthew 6:34
        VerseLocation(40, 7, 7, 8),      // Matthew 7:7-8
        VerseLocation(40, 7, 12, 12),    // Matthew 7:12
        VerseLocation(40, 11, 28, 30),   // Matthew 11:28-30
        VerseLocation(40, 17, 20, 20),   // Matthew 17:20
        VerseLocation(40, 19, 26, 26),   // Matthew 19:26
        VerseLocation(40, 22, 37, 39),   // Matthew 22:37-39
        VerseLocation(40, 28, 19, 20),   // Matthew 28:19-20
        VerseLocation(41, 9, 23, 23),    // Mark 9:23
        VerseLocation(41, 10, 27, 27),   // Mark 10:27
        VerseLocation(41, 10, 45, 45),   // Mark 10:45
        VerseLocation(41, 11, 24, 24),   // Mark 11:24
        VerseLocation(42, 1, 37, 37),    // Luke 1:37
        VerseLocation(42, 6, 31, 31),    // Luke 6:31
        VerseLocation(42, 6, 38, 38),    // Luke 6:38
        VerseLocation(42, 12, 32, 32),   // Luke 12:32
        VerseLocation(42, 18, 27, 27),   // Luke 18:27
        VerseLocation(43, 1, 1, 1),      // John 1:1
        VerseLocation(43, 1, 4, 5),      // John 1:4-5
        VerseLocation(43, 1, 12, 12),    // John 1:12
        VerseLocation(43, 1, 16, 16),    // John 1:16
        VerseLocation(43, 3, 16, 16),    // John 3:16
        VerseLocation(43, 3, 17, 17),    // John 3:17
        VerseLocation(43, 6, 35, 35),    // John 6:35
        VerseLocation(43, 8, 12, 12),    // John 8:12
        VerseLocation(43, 8, 31, 32),    // John 8:31-32
        VerseLocation(43, 10, 10, 10),   // John 10:10
        VerseLocation(43, 10, 11, 11),   // John 10:11
        VerseLocation(43, 10, 27, 28),   // John 10:27-28
        VerseLocation(43, 11, 25, 25),   // John 11:25
        VerseLocation(43, 13, 34, 35),   // John 13:34-35
        VerseLocation(43, 14, 1, 2),     // John 14:1-2
        VerseLocation(43, 14, 6, 6),     // John 14:6
        VerseLocation(43, 14, 27, 27),   // John 14:27
        VerseLocation(43, 15, 4, 5),     // John 15:4-5
        VerseLocation(43, 15, 9, 9),     // John 15:9
        VerseLocation(43, 15, 11, 11),   // John 15:11
        VerseLocation(43, 15, 13, 13),   // John 15:13
        VerseLocation(43, 16, 33, 33),   // John 16:33

        // Acts, Epistles & Revelation
        VerseLocation(44, 1, 8, 8),      // Acts 1:8
        VerseLocation(44, 4, 12, 12),    // Acts 4:12
        VerseLocation(44, 16, 31, 31),   // Acts 16:31
        VerseLocation(45, 1, 16, 16),    // Romans 1:16
        VerseLocation(45, 5, 1, 1),      // Romans 5:1
        VerseLocation(45, 5, 3, 5),      // Romans 5:3-5
        VerseLocation(45, 5, 8, 8),      // Romans 5:8
        VerseLocation(45, 6, 23, 23),    // Romans 6:23
        VerseLocation(45, 8, 1, 1),      // Romans 8:1
        VerseLocation(45, 8, 18, 18),    // Romans 8:18
        VerseLocation(45, 8, 26, 26),    // Romans 8:26
        VerseLocation(45, 8, 28, 28),    // Romans 8:28
        VerseLocation(45, 8, 31, 31),    // Romans 8:31
        VerseLocation(45, 8, 37, 37),    // Romans 8:37
        VerseLocation(45, 8, 38, 39),    // Romans 8:38-39
        VerseLocation(45, 10, 9, 9),     // Romans 10:9
        VerseLocation(45, 10, 17, 17),   // Romans 10:17
        VerseLocation(45, 12, 1, 2),     // Romans 12:1-2
        VerseLocation(45, 12, 9, 10),    // Romans 12:9-10
        VerseLocation(45, 12, 12, 12),   // Romans 12:12
        VerseLocation(45, 12, 18, 18),   // Romans 12:18
        VerseLocation(45, 12, 21, 21),   // Romans 12:21
        VerseLocation(45, 15, 4, 4),     // Romans 15:4
        VerseLocation(45, 15, 13, 13),   // Romans 15:13
        VerseLocation(46, 2, 9, 9),      // 1 Corinthians 2:9
        VerseLocation(46, 10, 13, 13),   // 1 Corinthians 10:13
        VerseLocation(46, 10, 31, 31),   // 1 Corinthians 10:31
        VerseLocation(46, 13, 4, 7),     // 1 Corinthians 13:4-7
        VerseLocation(46, 13, 13, 13),   // 1 Corinthians 13:13
        VerseLocation(46, 15, 57, 58),   // 1 Corinthians 15:57-58
        VerseLocation(46, 16, 13, 14),   // 1 Corinthians 16:13-14
        VerseLocation(47, 1, 3, 4),      // 2 Corinthians 1:3-4
        VerseLocation(47, 4, 8, 9),      // 2 Corinthians 4:8-9
        VerseLocation(47, 4, 16, 18),    // 2 Corinthians 4:16-18
        VerseLocation(47, 5, 7, 7),      // 2 Corinthians 5:7
        VerseLocation(47, 5, 17, 17),    // 2 Corinthians 5:17
        VerseLocation(47, 9, 8, 8),      // 2 Corinthians 9:8
        VerseLocation(47, 12, 9, 9),     // 2 Corinthians 12:9
        VerseLocation(48, 2, 20, 20),    // Galatians 2:20
        VerseLocation(48, 5, 22, 23),    // Galatians 5:22-23
        VerseLocation(48, 6, 2, 2),      // Galatians 6:2
        VerseLocation(48, 6, 9, 9),      // Galatians 6:9
        VerseLocation(49, 2, 8, 9),      // Ephesians 2:8-9
        VerseLocation(49, 2, 10, 10),    // Ephesians 2:10
        VerseLocation(49, 3, 16, 17),    // Ephesians 3:16-17
        VerseLocation(49, 3, 20, 21),    // Ephesians 3:20-21
        VerseLocation(49, 4, 2, 3),      // Ephesians 4:2-3
        VerseLocation(49, 4, 32, 32),    // Ephesians 4:32
        VerseLocation(49, 6, 10, 11),    // Ephesians 6:10-11
        VerseLocation(50, 1, 6, 6),      // Philippians 1:6
        VerseLocation(50, 2, 3, 4),      // Philippians 2:3-4
        VerseLocation(50, 3, 13, 14),    // Philippians 3:13-14
        VerseLocation(50, 4, 4, 4),      // Philippians 4:4
        VerseLocation(50, 4, 6, 7),      // Philippians 4:6-7
        VerseLocation(50, 4, 8, 8),      // Philippians 4:8
        VerseLocation(50, 4, 13, 13),    // Philippians 4:13
        VerseLocation(50, 4, 19, 19),    // Philippians 4:19
        VerseLocation(51, 1, 16, 17),    // Colossians 1:16-17
        VerseLocation(51, 2, 6, 7),      // Colossians 2:6-7
        VerseLocation(51, 3, 1, 2),      // Colossians 3:1-2
        VerseLocation(51, 3, 12, 14),    // Colossians 3:12-14
        VerseLocation(51, 3, 15, 15),    // Colossians 3:15
        VerseLocation(51, 3, 17, 17),    // Colossians 3:17
        VerseLocation(51, 3, 23, 24),    // Colossians 3:23-24
        VerseLocation(52, 5, 11, 11),    // 1 Thessalonians 5:11
        VerseLocation(52, 5, 16, 18),    // 1 Thessalonians 5:16-18
        VerseLocation(53, 3, 3, 3),      // 2 Thessalonians 3:3
        VerseLocation(53, 3, 5, 5),      // 2 Thessalonians 3:5
        VerseLocation(54, 4, 12, 12),    // 1 Timothy 4:12
        VerseLocation(54, 6, 6, 7),      // 1 Timothy 6:6-7
        VerseLocation(55, 1, 7, 7),      // 2 Timothy 1:7
        VerseLocation(55, 3, 16, 17),    // 2 Timothy 3:16-17
        VerseLocation(55, 4, 7, 7),      // 2 Timothy 4:7
        VerseLocation(58, 4, 12, 12),    // Hebrews 4:12
        VerseLocation(58, 4, 16, 16),    // Hebrews 4:16
        VerseLocation(58, 10, 23, 24),   // Hebrews 10:23-24
        VerseLocation(58, 11, 1, 1),     // Hebrews 11:1
        VerseLocation(58, 11, 6, 6),     // Hebrews 11:6
        VerseLocation(58, 12, 1, 2),     // Hebrews 12:1-2
        VerseLocation(58, 13, 5, 6),     // Hebrews 13:5-6
        VerseLocation(58, 13, 8, 8),     // Hebrews 13:8
        VerseLocation(59, 1, 2, 4),      // James 1:2-4
        VerseLocation(59, 1, 5, 5),      // James 1:5
        VerseLocation(59, 1, 12, 12),    // James 1:12
        VerseLocation(59, 1, 17, 17),    // James 1:17
        VerseLocation(59, 1, 19, 19),    // James 1:19
        VerseLocation(59, 1, 22, 22),    // James 1:22
        VerseLocation(59, 4, 7, 8),      // James 4:7-8
        VerseLocation(59, 4, 10, 10),    // James 4:10
        VerseLocation(60, 1, 3, 3),      // 1 Peter 1:3
        VerseLocation(60, 2, 9, 9),      // 1 Peter 2:9
        VerseLocation(60, 3, 15, 15),    // 1 Peter 3:15
        VerseLocation(60, 4, 8, 8),      // 1 Peter 4:8
        VerseLocation(60, 5, 6, 7),      // 1 Peter 5:6-7
        VerseLocation(60, 5, 10, 10),    // 1 Peter 5:10
        VerseLocation(61, 1, 3, 3),      // 2 Peter 1:3
        VerseLocation(61, 3, 9, 9),      // 2 Peter 3:9
        VerseLocation(62, 1, 7, 7),      // 1 John 1:7
        VerseLocation(62, 1, 9, 9),      // 1 John 1:9
        VerseLocation(62, 3, 1, 1),      // 1 John 3:1
        VerseLocation(62, 3, 18, 18),    // 1 John 3:18
        VerseLocation(62, 4, 4, 4),      // 1 John 4:4
        VerseLocation(62, 4, 7, 8),      // 1 John 4:7-8
        VerseLocation(62, 4, 16, 16),    // 1 John 4:16
        VerseLocation(62, 4, 18, 19),    // 1 John 4:18-19
        VerseLocation(62, 5, 4, 4),      // 1 John 5:4
        VerseLocation(62, 5, 14, 14),    // 1 John 5:14
        VerseLocation(65, 1, 24, 25),    // Jude 1:24-25
        VerseLocation(66, 1, 8, 8),      // Revelation 1:8
        VerseLocation(66, 3, 20, 20),    // Revelation 3:20
        VerseLocation(66, 21, 4, 4),     // Revelation 21:4
        VerseLocation(66, 21, 5, 5),     // Revelation 21:5
        VerseLocation(66, 22, 13, 13)    // Revelation 22:13
    )
}
