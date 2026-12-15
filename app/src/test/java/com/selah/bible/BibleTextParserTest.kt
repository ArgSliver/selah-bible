package com.selah.bible

import com.selah.bible.data.importer.BibleTextParser
import com.selah.bible.data.importer.EpubImporter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BibleTextParserTest {

    @Test
    fun parsesExplicitReferenceLines() {
        val parser = BibleTextParser("kjv")
        parser.feedText(
            """
            Genesis 1:1 In the beginning God created the heaven and the earth.
            Genesis 1:2 And the earth was without form, and void.
            John 3:16 For God so loved the world, that he gave his only begotten Son.
            """.trimIndent()
        )
        val verses = parser.finish()
        assertEquals(3, verses.size)
        assertEquals(1, verses[0].bookId)
        assertEquals(1, verses[0].chapter)
        assertEquals(1, verses[0].verse)
        assertEquals(43, verses[2].bookId)
        assertEquals(3, verses[2].chapter)
        assertEquals(16, verses[2].verse)
    }

    @Test
    fun parsesClassicKjvLongTitlesAndRomanNumerals() {
        val parser = BibleTextParser("kjv_full")
        parser.feedText(
            """
            The First Book of Moses, Called Genesis
            CHAPTER I
            1:1 In the beginning God created the heaven and the earth. 1:2 And the earth was without form, and void.
            The First Book of Samuel, Otherwise Called, The First Book of the Kings
            CHAPTER III
            1 And the child Samuel ministered unto the LORD before Eli.
            The Gospel According to Saint Matthew
            CHAPTER V
            3 Blessed are the poor in spirit: for theirs is the kingdom of heaven.
            The First Epistle of Paul the Apostle to the Corinthians
            CHAPTER XIII
            13 And now abideth faith, hope, charity, these three; but the greatest of these is charity.
            The General Epistle of James
            CHAPTER I
            5 If any of you lack wisdom, let him ask of God.
            The Revelation of Saint John the Divine
            CHAPTER XXI
            1 And I saw a new heaven and a new earth.
            """.trimIndent()
        )
        val verses = parser.finish()
        val bookIds = verses.map { it.bookId }.toSet()
        assertEquals(setOf(1, 9, 40, 46, 59, 66), bookIds)
        assertEquals(7, verses.size)
    }

    @Test
    fun parsesNltStudyBibleDropCapImplicitVerseOneAndStripsNotes() {
        val html = """
            <html><body>
              <h1>Psalms</h1>
              <p><span class="chapter-num">23</span>The LORD is my shepherd; I have all that I need.<a epub:type="noteref" href="#fn1">a</a>
              <sup><a href="#v2">2</a></sup>He lets me rest in green meadows; he leads me beside peaceful streams.</p>
              <aside epub:type="footnote"><p>23:1 Study note about shepherds that must NOT overwrite scripture.</p></aside>
              <div class="study-note"><p>23:2 Another study commentary block.</p></div>
            </body></html>
        """.trimIndent()

        val structured = EpubImporter.htmlToStructuredText(html)
        val parser = BibleTextParser("nlt")
        parser.feedText(structured)
        val verses = parser.finish()

        assertEquals(2, verses.size)
        assertEquals(19, verses[0].bookId)
        assertEquals(23, verses[0].chapter)
        assertEquals(1, verses[0].verse)
        assertTrue(verses[0].text.contains("shepherd"))
        assertFalse(verses[0].text.contains("Study note"))
        assertEquals(2, verses[1].verse)
        assertTrue(verses[1].text.contains("green meadows"))
    }

    @Test
    fun ignoresPdfRunningHeadersMidChapter() {
        val parser = BibleTextParser("kjv_full")
        parser.feedText(
            """
            GENESIS
            CHAPTER 1
            1 In the beginning God created the heaven and the earth.
            24  GENESIS 1:1–15
            GENESIS 1
            2 And the earth was without form, and void.
            """.trimIndent()
        )
        val verses = parser.finish()
        assertEquals(2, verses.size)
        assertEquals(1, verses[0].verse)
        assertEquals(2, verses[1].verse)
    }

    @Test
    fun parsesRuthSongOfSongsAmosAndMarkWithStudyBibleIntros() {
        val parser = BibleTextParser("nlt")

        val ruthHtml = """
            <html><body>
              <h1>Ruth</h1>
              <h2>Introduction</h2>
              <p>Judges 17:6 In those days Israel had no king; all the people did whatever seemed right in their own eyes.</p>
              <p><span class="chapter">1</span>In the days when the judges ruled in Israel, a severe famine came upon the land.
              <sup>2</sup>The man's name was Elimelech, and his wife was Naomi.</p>
            </body></html>
        """.trimIndent()
        parser.hintSectionTitle("08_RUT.xhtml")
        parser.feedText(EpubImporter.htmlToStructuredText(ruthHtml))

        val songHtml = """
            <html><body>
              <h1>Song of Songs (Song of Solomon)</h1>
              <h2>Introduction</h2>
              <p>1 Kings 4:32 He composed some 3,000 proverbs and wrote 1,005 songs.</p>
              <p><span class="chapter-number">1</span>This is Solomon's song of songs, more wonderful than any other.</p>
              <p>Young Woman</p>
              <p><sup>2</sup>Kiss me and kiss me again, for your love is sweeter than wine.</p>
            </body></html>
        """.trimIndent()
        parser.hintSectionTitle("22_SOL.xhtml")
        parser.feedText(EpubImporter.htmlToStructuredText(songHtml))

        val amosHtml = """
            <html><body>
              <h1>Amos</h1>
              <h2>Overview</h2>
              <p>2 Kings 14:25 Jeroboam II recovered the territories of Israel.</p>
              <p><span class="c">1</span>This message was given to Amos, a shepherd from the town of Tekoa in Judah.
              <sup>2</sup>This is what he saw and heard: "The LORD's voice will roar from Zion."</p>
            </body></html>
        """.trimIndent()
        parser.hintSectionTitle("30_AMO.xhtml")
        parser.feedText(EpubImporter.htmlToStructuredText(amosHtml))

        val markHtml = """
            <html><body>
              <h1>Mark</h1>
              <h2>Introduction</h2>
              <p>Isaiah 40:3 Listen! It's the voice of someone shouting, "Clear the way through the wilderness for the LORD!"</p>
              <p><span class="chapter-num">1</span>This is the Good News about Jesus the Messiah, the Son of God.
              <sup>2</sup>It began just as the prophet Isaiah had written.</p>
            </body></html>
        """.trimIndent()
        parser.hintSectionTitle("41_MAR.xhtml")
        parser.feedText(EpubImporter.htmlToStructuredText(markHtml))

        val verses = parser.finish()
        val bookIds = verses.map { it.bookId }.toSet()
        assertEquals(setOf(8, 22, 30, 41), bookIds)
        assertEquals(8, verses.size)
    }

    @Test
    fun parsesPdfWithIntrosAndH2DropCapSubtitles() {
        // 1. PDF with "Introduction" / "Outline" followed by leading verse numbers (no EPUB markers!)
        val pdfParser = BibleTextParser("nlt")
        pdfParser.feedText(
            """
            GENESIS
            Introduction
            Outline
            1 In the beginning God created the heavens and the earth.
            2 The earth was formless and empty, and darkness covered the deep waters.
            EXODUS
            Overview
            1 These are the names of the sons of Israel who moved to Egypt with their father, Jacob.
            RUTH
            Background
            1 In the days when the judges ruled in Israel, a severe famine came upon the land.
            """.trimIndent()
        )
        val pdfVerses = pdfParser.finish()
        assertEquals(setOf(1, 2, 8), pdfVerses.map { it.bookId }.toSet())
        assertEquals(4, pdfVerses.size)

        // 2. EPUB where <h2> wraps BOTH a drop-cap chapter number AND a subtitle
        val html = """
            <html><body>
              <h1>Mark: The Gospel of the Servant</h1>
              <h2><span class="drop-cap">1</span> John the Baptist Prepares the Way</h2>
              <p>This is the Good News about Jesus the Messiah, the Son of God.
              <sup>2</sup>It began just as the prophet Isaiah had written.</p>
            </body></html>
        """.trimIndent()
        val epubParser = BibleTextParser("nlt")
        epubParser.feedText(EpubImporter.htmlToStructuredText(html))
        val epubVerses = epubParser.finish()
        assertEquals(2, epubVerses.size)
        assertEquals(41, epubVerses[0].bookId)
        assertEquals(1, epubVerses[0].chapter)
        assertEquals(1, epubVerses[0].verse)
        assertEquals(2, epubVerses[1].verse)
    }

    @Test
    fun parsesCalibreNltAndFiltersStudyNotesAndCrossRefs() {
        val html = """
            <html><body>
              <h1>Psalms</h1>
              <p><span class="calibre10">23</span>The LORD is my shepherd; I have all that I need.
              <span class="calibre14">2</span>He lets me rest in green meadows; he leads me beside peaceful streams.
              <span class="calibre14">3</span>He renews my strength. He guides me along right paths, bringing honor to his name.
              <span class="calibre14">4</span>Even when I walk through the darkest valley, I will not be afraid, for you are close beside me.
              <span class="calibre14">5</span>You prepare a feast for me in the presence of my enemies.
              <span class="calibre14">6</span>Surely your goodness and unfailing love will pursue me all the days of my life.</p>
              <p>23:6 The Lord expresses his unfailing love through the goodness of his presence and other benefits that he alone provides (69:16; 86:17; 109:21; see 18:6; 61:4). Ps 24 The shepherd of Ps 23 takes possession of Zion.</p>
              <p><sup>7</sup> Ps 32:10; <sup>10</sup> Ps 26:1-2; 39:1; <sup>13</sup> Josh <sup>21</sup> Hos <sup>28</sup> Isa</p>
              <p><span class="calibre10">24</span>The earth is the LORD's, and everything in it.
              <span class="calibre14">2</span>For he laid the earth's foundation on the seas.</p>
            </body></html>
        """.trimIndent()

        val parser = BibleTextParser("nlt")
        parser.feedText(EpubImporter.htmlToStructuredText(html))
        val verses = parser.finish()

        val ps23 = verses.filter { it.bookId == 19 && it.chapter == 23 }
        val ps24 = verses.filter { it.bookId == 19 && it.chapter == 24 }

        assertEquals(listOf(1, 2, 3, 4, 5, 6), ps23.map { it.verse })
        assertTrue(ps23.first().text.contains("shepherd"))
        assertTrue(ps23.last().text.contains("goodness and unfailing love"))
        assertFalse(ps23.any { it.text.contains("69:16") || it.text.contains("Josh") || it.text.contains("Ps 32:10") })

        assertEquals(listOf(1, 2), ps24.map { it.verse })
        assertTrue(ps24.first().text.contains("earth is the LORD"))
    }

    @Test
    fun parsesMultiParagraphCalibreRolloversSmallCapsAndIndexSplitPaths() {
        assertFalse(EpubImporter.isNonScripturePath("OEBPS/index_split_001.html"))
        assertFalse(EpubImporter.isNonScripturePath("text/index_split_042.xhtml"))
        assertTrue(EpubImporter.isNonScripturePath("OEBPS/toc.xhtml"))
        assertTrue(EpubImporter.isNonScripturePath("OEBPS/nav.xhtml"))
        assertTrue(EpubImporter.isNonScripturePath("OEBPS/studynotes_01.xhtml"))

        val html = """
            <html><body>
              <h1>Genesis</h1>
              <p><a id="c1"></a><span class="calibre10">1</span>In the beginning God created the heavens and the earth.</p>
              <p><a id="v2"/><b>2</b>The earth was formless and empty, and darkness covered the deep waters.</p>
              <p><span class="calibre14">3</span>Then God said, "Let there be light," and there was light.</p>
              <p><span class="calibre14">4</span>And God saw that the light was good.</p>
              <p><b>1:1</b> Commentary on creation without any parenthesized citations.</p>
              <p>This second paragraph of commentary must not append onto verse 4.</p>
              <p><span class="calibre10">2</span>So the creation of the heavens and the earth and everything in them was completed.</p>
              <p><span class="calibre14">2</span>On the seventh day God had finished his work of creation, so he rested.</p>
              <p><span class="calibre14">3</span>And the L<span class="sc">ORD</span> God blessed the seventh day and declared it holy.</p>
            </body></html>
        """.trimIndent()

        val parser = BibleTextParser("nlt")
        parser.feedText(EpubImporter.htmlToStructuredText(html))
        val verses = parser.finish()

        val ch1 = verses.filter { it.bookId == 1 && it.chapter == 1 }
        val ch2 = verses.filter { it.bookId == 1 && it.chapter == 2 }
        assertEquals(listOf(1, 2, 3, 4), ch1.map { it.verse })
        assertFalse(ch1.last().text.contains("commentary"))
        assertEquals(listOf(1, 2, 3), ch2.map { it.verse })
        assertTrue(ch2.last().text.contains("LORD God"))
    }

    @Test
    fun parsesPdfAttachedSuperscriptsAndSeeContinuationLines() {
        val parser = BibleTextParser("nlt")
        parser.feedText(
            """
            1 JOHN
            CHAPTER 3
            1See how very much our Father loves us, for he calls us his children, and that is what we are!
            Also the people who belong to this world don't recognize that we are God's children because they don't know him.
            2Dear friends, we are already God's children, but he has not yet shown us what we will be like when Christ appears.3And all who have this eager expectation will keep themselves pure, just as he is pure.
            """.trimIndent()
        )
        val verses = parser.finish()
        assertEquals(3, verses.size)
        assertEquals(62, verses[0].bookId)
        assertEquals(3, verses[0].chapter)
        assertEquals(1, verses[0].verse)
        assertTrue(verses[0].text.startsWith("See how very much"))
        assertTrue(verses[0].text.contains("Also the people"))
        assertEquals(2, verses[1].verse)
        assertEquals(3, verses[2].verse)
        assertTrue(verses[2].text.contains("eager expectation"))
    }

    @Test
    fun preventsMidChapterBookHijacksHandlesPdfDropCapAndRevertsPageNumbers() {
        val parser = BibleTextParser("niv")
        parser.feedText(
            """
            1 KINGS
            11
            1 King Solomon, however, loved many foreign women besides Pharaoh's daughter.
            He
            built a high place for Chemosh.
            Am I
            not the king?
            2 And Rehoboam his
            son.
            3 And he set up one in
            Dan
            and the other in Bethel.
            4 Then Solomon rested with his ancestors.
            12 Rehoboam went to Shechem, for all Israel had gone there to make him king.
            2 When Jeroboam son of Nebat heard this, he returned from Egypt.
            3 So they sent for Jeroboam, and he and the whole assembly of Israel went to Rehoboam.
            13
            4 "Your father put a heavy yoke on us, but now lighten the harsh labor."
            5 Rehoboam answered, "Go away for three days and then come back to me."
            13 By the word of the LORD a man of God came from Judah to Bethel.
            2 By the word of the LORD he cried out against the altar.
            """.trimIndent()
        )
        val verses = parser.finish()
        // Must stay strictly in 1 Kings (id = 11) — never hijacked to Hebrews, Amos, Song of Solomon, or Daniel!
        assertEquals(setOf(11), verses.map { it.bookId }.toSet())
        val ch11 = verses.filter { it.chapter == 11 }
        val ch12 = verses.filter { it.chapter == 12 }
        val ch13 = verses.filter { it.chapter == 13 }
        assertEquals(listOf(1, 2, 3, 4), ch11.map { it.verse })
        assertEquals(listOf(1, 2, 3, 4, 5), ch12.map { it.verse })
        assertTrue(ch12.first().text.contains("Rehoboam went to Shechem"))
        // Page number "13" between 12:3 and 12:4 must have auto-reverted to chapter 12!
        assertTrue(ch12[3].text.contains("heavy yoke"))
        assertEquals(listOf(1, 2), ch13.map { it.verse })
        assertTrue(ch13.first().text.contains("man of God"))
    }

    @Test
    fun parsesNivAbbreviatedInlineExplicitRefsAcrossAllShortCodes() {
        val parser = BibleTextParser("niv")
        parser.feedText(
            """
            James
            1
            Ja. 1:1 James, a servant of God and of the Lord Jesus Christ, To the twelve tribes scattered among the nations: Greetings. Ja. 1:2 Consider it pure joy, my brothers, whenever you face trials of many kinds, Ja. 1:3 because you know that the testing of your faith develops perseverance. Ja. 1:4 Perseverance must finish its work so that you may be mature and complete, not lacking anything.
            Ja. 1:5 If any of you lacks wisdom, he should ask God, who gives generously to all without finding fault, and it will be given to him.
            Ja. 2:1 My brothers, as believers in our glorious Lord Jesus Christ, don't show favoritism.
            1 Sa. 1:1 There was a certain man from Ramathaim, a Zuphite from the hill country of Ephraim.
            2 Ch. 16:1 In the thirty-sixth year of Asa's reign Baasha king of Israel went up against Judah.
            So. 1:1 Solomon's Song of Songs.
            1 Co. 13:4 Love is patient, love is kind.
            Ph. 4:13 I can do everything through him who gives me strength.
            Pm. 1:1 Paul, a prisoner of Christ Jesus, and Timothy our brother.
            1 Pt. 1:3 Praise be to the God and Father of our Lord Jesus Christ!
            1 Jo. 4:8 Whoever does not love does not know God, because God is love.
            Jd. 1:1 Jude, a servant of Jesus Christ and a brother of James.
            Rv. 21:1 Then I saw a new heaven and a new earth.
            """.trimIndent()
        )
        val verses = parser.finish()
        val jas1 = verses.filter { it.bookId == 59 && it.chapter == 1 }
        val jas2 = verses.filter { it.bookId == 59 && it.chapter == 2 }
        assertEquals(listOf(1, 2, 3, 4, 5), jas1.map { it.verse })
        assertTrue(jas1[0].text.startsWith("James, a servant of God"))
        assertFalse(jas1.any { it.text.contains("Ja. 1:") })
        assertEquals(listOf(1), jas2.map { it.verse })

        // Confirm every newly added short abbreviation resolved to its exact canonical book!
        val expectedBooks = setOf(59, 9, 14, 22, 46, 50, 57, 60, 62, 65, 66)
        assertEquals(expectedBooks, verses.map { it.bookId }.toSet())
    }

    @Test
    fun parsesEndToEndReferenceBibleEpubWithTocAnchorsNbspLinksAndCrossRefs() {
        val tmpEpub = java.io.File.createTempFile("mev_thinline_ref_", ".epub")
        try {
            java.util.zip.ZipOutputStream(tmpEpub.outputStream()).use { zos ->
                fun addEntry(name: String, content: String) {
                    zos.putNextEntry(java.util.zip.ZipEntry(name))
                    zos.write(content.toByteArray(Charsets.UTF_8))
                    zos.closeEntry()
                }

                addEntry(
                    "META-INF/container.xml",
                    """
                    <?xml version="1.0"?>
                    <container version="1.0" xmlns="urn:oasis:names:tc:opendocument:xmlns:container">
                      <rootfiles>
                        <rootfile full-path="OEBPS/content.opf" media-type="application/oebps-package+xml"/>
                      </rootfiles>
                    </container>
                    """.trimIndent()
                )
                addEntry(
                    "OEBPS/content.opf",
                    """
                    <?xml version="1.0" encoding="utf-8"?>
                    <package xmlns="http://www.idpf.org/2007/opf" version="2.0">
                      <metadata xmlns:dc="http://purl.org/dc/elements/1.1/">
                        <dc:title>Thinline Reference Bible: Modern English Version</dc:title>
                        <dc:creator>Passio Faith</dc:creator>
                      </metadata>
                      <manifest>
                        <item id="ncx" href="toc.ncx" media-type="application/x-dtbncx+xml"/>
                        <item id="s1" href="Text/index_split_001.html" media-type="application/xhtml+xml"/>
                        <item id="fn" href="Text/index_split_099.html" media-type="application/xhtml+xml"/>
                      </manifest>
                      <spine toc="ncx">
                        <itemref idref="s1"/>
                        <itemref idref="fn" linear="no"/>
                      </spine>
                    </package>
                    """.trimIndent()
                )
                addEntry(
                    "OEBPS/toc.ncx",
                    """
                    <?xml version="1.0" encoding="utf-8"?>
                    <ncx xmlns="http://www.daisy.org/z3986/2005/ncx/" version="2005-1">
                      <navMap>
                        <navPoint id="p1"><navLabel><text>Genesis</text></navLabel><content src="Text/index_split_001.html#filepos1000"/></navPoint>
                        <navPoint id="p2"><navLabel><text>Chapter 2</text></navLabel><content src="Text/index_split_001.html#filepos2000"/></navPoint>
                        <navPoint id="p3"><navLabel><text>Psalms</text></navLabel><content src="Text/index_split_001.html#filepos3000"/></navPoint>
                        <navPoint id="p4"><navLabel><text>Concordance</text></navLabel><content src="Text/index_split_001.html#filepos9000"/></navPoint>
                      </navMap>
                    </ncx>
                    """.trimIndent()
                )
                addEntry(
                    "OEBPS/Text/index_split_001.html",
                    """
                    <html><body>
                      <a id="filepos1000"></a>
                      <p class="calibre_title">G E N E S I S</p>
                      <p class="nav"><a href="#c1">1</a> | <a href="#c2">2</a> | <a href="#c3">3</a></p>
                      <div><a href="#c1">1</a></div>
                      <div><a href="#c2">2</a></div>
                      <div><a href="#c1">1</a></div>
                      <p class="calibre1">
                        <sup>1&nbsp;</sup>In the beginning God created the heavens and the earth.<a href="index_split_099.html#fn1"><sup>a</sup></a>
                        <span class="calibre5">2&#160;</span>The earth was formless and empty, and darkness covered the deep waters.<sup>aa</sup>
                        <a href="#ref_gen1_3">3</a>&nbsp;Then God said, "Let there be light," and there was light.<span class="xref">b</span>
                      </p>
                      <p>a John 1:1; Heb. 11:3</p>
                      <p>Ps. 33:6</p>
                      <div class="footnote"><div>1:1 Nested footnote div that must never leak into scripture.</div></div>
                      <a id="filepos2000"></a>
                      <p class="calibre1">
                        <span class="calibre5">1&nbsp;</span>Thus the heavens and the earth were finished, and all the host of them.
                        <span class="calibre5">2&nbsp;</span>On the seventh day God ended His work which He had done.
                      </p>
                      <a id="filepos3000"></a>
                      <p>Psalm 23</p>
                      <p>To the Chief Musician. A Psalm of David.</p>
                      <p>
                        <sup>1&nbsp;</sup>The L<span>ORD</span> is my shepherd; I shall not want.
                        <sup>2&nbsp;</sup>He makes me lie down in green pastures; He leads me beside still waters.
                      </p>
                      <a id="filepos9000"></a>
                      <p>John 3:16 Backmatter concordance entry that must NOT pollute scripture.</p>
                    </body></html>
                    """.trimIndent()
                )
                addEntry(
                    "OEBPS/Text/index_split_099.html",
                    """
                    <html><body>
                      <p>Genesis 1:1 Non-linear endnote file that must be skipped completely.</p>
                    </body></html>
                    """.trimIndent()
                )
            }

            val batch = EpubImporter.parseZipFile(
                epubFile = tmpEpub,
                fileName = "Thinline Reference Bible_ Moder - Passio Faith.epub"
            )
            assertEquals("mev", batch.detected.id)
            assertEquals("MEV", batch.detected.code)

            val gen1 = batch.verses.filter { it.bookId == 1 && it.chapter == 1 }
            val gen2 = batch.verses.filter { it.bookId == 1 && it.chapter == 2 }
            val ps23 = batch.verses.filter { it.bookId == 19 && it.chapter == 23 }
            val johnVerses = batch.verses.filter { it.bookId == 43 }

            assertEquals(listOf(1, 2, 3), gen1.map { it.verse })
            assertTrue(gen1[0].text.contains("heavens and the earth"))
            assertFalse(gen1[0].text.contains("John 1:1"))
            assertFalse(gen1[0].text.contains("Nested footnote"))
            assertTrue(gen1[2].text.contains("Let there be light"))

            assertEquals(listOf(1, 2), gen2.map { it.verse })
            assertTrue(gen2[0].text.contains("heavens and the earth were finished"))

            assertEquals(listOf(1, 2), ps23.map { it.verse })
            assertTrue("Superscription should be replaced by explicit verse 1: ${ps23[0].text}", ps23[0].text.contains("LORD is my shepherd"))
            assertFalse(ps23[0].text.contains("Chief Musician"))

            assertTrue("Back-matter concordance must not inject John 3:16", johnVerses.isEmpty())
        } finally {
            tmpEpub.delete()
        }
    }

    @Test
    fun infersKjvAndNltMetadataFromFilenames() {
        val (id1, code1, _) = BibleTextParser.inferTranslationMeta("NLT Study Bible.epub")
        assertEquals("nlt", id1)
        assertEquals("NLT", code1)

        val (id2, code2, _) = BibleTextParser.inferTranslationMeta("The Holy Bible_KJV.pdf")
        assertEquals("kjv", id2)
        assertEquals("KJV", code2)
    }
}
