package com.selah.bible.data.importer

import android.content.Context
import android.net.Uri
import com.selah.bible.data.BibleCanon
import com.selah.bible.data.BibleVerse
import com.selah.bible.data.ImportProgress
import java.io.File
import java.io.FileOutputStream
import java.net.URLDecoder
import java.util.zip.ZipEntry
import java.util.zip.ZipFile
import javax.xml.parsers.DocumentBuilderFactory
import org.w3c.dom.Element

data class ParsedImportBatch(
    val detected: DetectedTranslation,
    val verses: List<BibleVerse>
)

/**
 * Pure-Kotlin, Reference-Bible & Study-Bible-aware streaming EPUB parser.
 * - Parses OPF metadata, spine order (skipping non-linear footnote files), and EPUB 2/3 TOC
 *   (toc.ncx & nav.xhtml) so Calibre/Kindle index_split_*.html and #filepos anchors get exact
 *   book & chapter boundaries
 * - Decodes whitespace entities (&nbsp;/&#160;) BEFORE matching chapter/verse tags
 * - Uses balanced-tag removal for nested study-note/cross-reference blocks
 * - Preserves verse-number links (<a href="#ref_1_1">1</a>) while stripping letter/symbol callouts
 * - Marks headings with ⟦H⟧, drop-cap chapters with CHAPTER N, and inline verse numbers with ⟦N⟧
 */
object EpubImporter {

    private val skippedFileKeywords = listOf(
        "cover", "copyright", "colophon", "glossary", "concordance", "dictionary",
        "maps", "timeline", "credits", "acknowledg", "dedication", "backmatter",
        "frontmatter", "studynote", "study_note", "footnote", "endnote",
        "tableofcontents", "subject_index", "topic_index", "scripture_index",
        "crossref", "cross_ref", "cross-ref"
    )

    private val scriptStyleAsideRegex = Regex(
        "<(script|style|head|nav|aside)\\b[^>]*>[\\s\\S]*?</\\1>",
        RegexOption.IGNORE_CASE
    )
    private val noteBlockOpenTagRegex = Regex(
        "<(div|section|p)\\b[^>]*class=[\"'][^\"']*(?:study[-_]?note|footnote|endnote|cross[-_]?ref|crossref|\\bxref\\b|commentary|sidebar|callout|profile|note[-_]?body|fn[-_]?text|ref[-_]?list|reference[-_]?list|margin[-_]?note)[^\"']*[\"'][^>]*>",
        RegexOption.IGNORE_CASE
    )
    private val imgAltRegex = Regex(
        "<img\\b[^>]*alt=[\"']([^\"']{2,64})[\"'][^>]*/?>",
        RegexOption.IGNORE_CASE
    )
    private val emptyAnchorRegex = Regex(
        "<a\\b[^>]*>(?:\\s*</a>)|<a\\b[^>]*/>",
        RegexOption.IGNORE_CASE
    )
    private val explicitNoterefRegex = Regex(
        "<a\\b[^>]*(?:epub:type=[\"'][^\"']*noteref[^\"']*[\"']|class=[\"'][^\"']*(?:noteref|footnote|endnote)[^\"']*[\"'])[^>]*>[\\s\\S]*?</a>",
        RegexOption.IGNORE_CASE
    )
    // Footnote definition paragraphs at the end of a book (e.g. Passio MEV index_split_040.html):
    // <p><sup ...><small ...><a href="index_split_039.html#filepos...">1</a></small></sup> <span class="italic">17</span> Likely about...</p>
    private val footnoteDefParagraphRegex = Regex(
        "<p\\b[^>]*>\\s*(?:<a\\b[^>]*>\\s*</a>\\s*)*<sup\\b[^>]*>(?:<[^>]+>)*<a\\b[^>]*href=[\"'][^\"'#]+#[^\"']+[\"'][^>]*>[\\s\\S]*?</a>(?:<[^>]+>)*</sup>[\\s\\S]*?</p>",
        RegexOption.IGNORE_CASE
    )
    // Mid-verse cross-file superscript footnote & cross-reference callouts (e.g. <sup><small><a href="index_split_012.html#filepos...">1</a></small></sup>)
    // Real verse numbers NEVER link to a different HTML file!
    private val crossFileSupCalloutRegex = Regex(
        "<sup\\b[^>]*>(?:<[^>]+>)*<a\\b[^>]*href=[\"'][^\"'#]+#[^\"']+[\"'][^>]*>[\\s\\S]*?</a>(?:<[^>]+>)*</sup>",
        RegexOption.IGNORE_CASE
    )
    private val softNoteRefLinkRegex = Regex(
        "<a\\b[^>]*(?:href=[\"'][^\"']*#(?:fn|ftn|note|endnote|xref|ref)[^\"']*[\"']|class=[\"'][^\"']*(?:\\bfn\\b|xref|crossref)[^\"']*[\"'])[^>]*>([\\s\\S]*?)</a>",
        RegexOption.IGNORE_CASE
    )
    private val inlineFootnoteCalloutRegex = Regex(
        "<a\\b[^>]*href=[^>]*>(?:<[^>]+>)*\\s*(?:\\[?[a-z]{1,2}\\]?|\\([a-z]{1,2}\\)|[a-z](?:\\s*[,\\-]\\s*[a-z])+|[*†‡§‖¶]+|\\d{1,3}\\s*:\\s*\\d{1,3}(?:[-–—]\\d{1,3})?)\\s*(?:<[^>]+>)*</a>" +
            "|<sup\\b[^>]*>(?:<[^>]+>)*\\s*(?:\\[?[a-z]{1,2}\\]?|\\([a-z]{1,2}\\)|[a-z](?:\\s*[,\\-]\\s*[a-z])+|[*†‡§‖¶]+)\\s*(?:<[^>]+>)*</sup>" +
            "|<span\\b[^>]*class=[\"'][^\"']*(?:xref|crossref|\\bfn\\b|footnote|noteref|callout)[^\"']*[\"'][^>]*>(?:<[^>]+>)*\\s*(?:\\[?[a-z]{1,2}\\]?|[*†‡§‖¶]+|[a-z]\\d?)\\s*(?:<[^>]+>)*</span>",
        RegexOption.IGNORE_CASE
    )
    private val headingTagRegex = Regex(
        "<h([1-4])\\b[^>]*>([\\s\\S]*?)</h\\1>",
        RegexOption.IGNORE_CASE
    )
    private val headingClassParagraphRegex = Regex(
        "<p\\b[^>]*class=[\"'][^\"']*(?:book[-_]?title|booktitle|chapter[-_]?title|chap[-_]?title|subhead|section[-_]?head|pericope|\\bmt[1-3]?\\b|\\bms[1-3]?\\b|\\bs[1-3]\\b)[^\"']*[\"'][^>]*>([\\s\\S]*?)</p>",
        RegexOption.IGNORE_CASE
    )
    // Calibre pericope subheadings like <p class="calibre_29"><span class="bold">The Law About the Altar</span></p>
    private val boldOnlySubheadingParagraphRegex = Regex(
        "<p\\b[^>]*>\\s*<(?:b|strong|span\\b[^>]*class=[\"'][^\"']*\\bbold\\b[^\"']*[\"'])[^>]*>([^<]{3,90})</(?:b|strong|span)>\\s*</p>",
        RegexOption.IGNORE_CASE
    )
    private val chapterDropCapRegex = Regex(
        "<(?:span|div|h[1-6]|p|b|strong|a|font)\\b[^>]*class=[\"'][^\"']*(?:chap(?:ter)?(?:[-_]?(?:num|number))?|cnum|ch[-_]?num|drop[-_]?cap|dropcap|\\bchap\\b|\\bch\\b|\\bcn\\b|\\bc\\b)[^\"']*[\"'][^>]*>(?:<[^>]+>)*\\s*(\\d{1,3})\\s*(?:<[^>]+>)*</(?:span|div|h[1-6]|p|b|strong|a|font)>",
        RegexOption.IGNORE_CASE
    )
    private val verseClassTagRegex = Regex(
        "<(?:sup|span|a|b|strong|i|em|small|font)\\b[^>]*class=[\"'][^\"']*(?:verse[-_]?num(?:ber)?|versenum|vnum|\\bverse\\b|\\bv\\b|\\bvn\\b)[^\"']*[\"'][^>]*>(?:<[^>]+>)*\\s*(\\d{1,3})(?:[-–—]\\d{1,3})?\\s*(?:<[^>]+>)*</(?:sup|span|a|b|strong|i|em|small|font)>",
        RegexOption.IGNORE_CASE
    )
    private val plainSupVerseRegex = Regex(
        "<sup\\b[^>]*>(?:<[^>]+>)*\\s*(\\d{1,3})(?:[-–—]\\d{1,3})?\\s*(?:<[^>]+>)*</sup>",
        RegexOption.IGNORE_CASE
    )
    // Calibre/Kindle-converted EPUBs rename verse classes to generic calibreXX spans/bold/anchor tags
    private val genericInlineVerseRegex = Regex(
        "<(span|b|strong|a|small|font)\\b[^>]*>(?:<(?:span|b|strong|a|i|em|small|font)\\b[^>]*>)*\\s*(\\d{1,3})\\s*(?:</(?:span|b|strong|a|i|em|small|font)>)*</\\1>",
        RegexOption.IGNORE_CASE
    )
    private val tagWithIdRegex = Regex(
        "<([a-zA-Z][a-zA-Z0-9]*)\\b([^>]*\\b(?:id|name)=[\"']([^\"']+)[\"'][^>]*)>",
        RegexOption.IGNORE_CASE
    )
    private val navAnchorRegex = Regex(
        "<a\\b[^>]*href=[\"']([^\"']+)[\"'][^>]*>([\\s\\S]*?)</a>",
        RegexOption.IGNORE_CASE
    )
    private val tableCellTags = Regex("</?(?:td|th)\\b[^>]*>", RegexOption.IGNORE_CASE)
    private val blockBreakTags = Regex(
        "</?(?:p|div|h[1-6]|br|li|tr|section|article|blockquote)\\b[^>]*>",
        RegexOption.IGNORE_CASE
    )
    private val allTagsRegex = Regex("<[^>]+>")
    private val numericEntityRegex = Regex("&#(\\d+);")
    private val hexEntityRegex = Regex("&#x([0-9a-fA-F]+);")

    private data class OpfInfo(
        val spinePaths: List<String>,
        val title: String?,
        val metadataSample: String,
        val ncxPath: String?,
        val navPath: String?
    )

    internal data class TocIndex(
        val fileLabels: Map<String, String> = emptyMap(),
        val anchorLabels: Map<String, Map<String, String>> = emptyMap()
    )

    fun parseFromUri(
        context: Context,
        uri: Uri,
        fileName: String,
        overrideTranslationId: String? = null,
        onProgress: (ImportProgress) -> Unit
    ): ParsedImportBatch {
        onProgress(ImportProgress("Reading EPUB archive…", 0.05f, 0))

        val tempFile = File(context.cacheDir, "import_temp.epub")
        try {
            context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(tempFile).use { output ->
                    input.copyTo(output, bufferSize = 32 * 1024)
                }
            } ?: error("Unable to open selected EPUB file.")

            return parseZipFile(tempFile, fileName, overrideTranslationId, onProgress)
        } finally {
            tempFile.delete()
        }
    }

    internal fun parseZipFile(
        epubFile: File,
        fileName: String,
        overrideTranslationId: String? = null,
        onProgress: (ImportProgress) -> Unit = {}
    ): ParsedImportBatch {
        val placeholderId = overrideTranslationId ?: "pending"
        val parser = BibleTextParser(placeholderId)
        val frontMatterSample = StringBuilder()
        var opfTitle: String? = null

        ZipFile(epubFile).use { zip ->
            val entryLookup = buildEntryLookup(zip)
            val opfInfo = resolveOpf(zip, entryLookup)
            opfTitle = opfInfo.title
            frontMatterSample.append(opfInfo.metadataSample).append('\n')

            val tocIndex = parseToc(zip, entryLookup, opfInfo.ncxPath, opfInfo.navPath)

            val allSpine = if (opfInfo.spinePaths.isNotEmpty()) {
                opfInfo.spinePaths
            } else {
                zip.entries().asSequence()
                    .map { it.name }
                    .filter { it.endsWith(".xhtml", true) || it.endsWith(".html", true) || it.endsWith(".htm", true) }
                    .sorted()
                    .toList()
            }

            // Sample first few frontmatter/copyright sections for translation auto-detection
            allSpine.take(6).forEach { path ->
                if (frontMatterSample.length < 4000) {
                    val e = resolveZipEntry(zip, entryLookup, path) ?: return@forEach
                    val raw = zip.getInputStream(e).bufferedReader(Charsets.UTF_8).use { it.readText() }
                    val stripped = decodeHtmlEntities(allTagsRegex.replace(scriptStyleAsideRegex.replace(raw, " "), " "))
                    frontMatterSample.append(stripped.take(900)).append('\n')
                }
            }

            val entriesToRead = allSpine.filterNot { isNonScripturePath(it) }
            val total = entriesToRead.size.coerceAtLeast(1)
            entriesToRead.forEachIndexed { idx, entryPath ->
                val entry = resolveZipEntry(zip, entryLookup, entryPath) ?: return@forEachIndexed
                val normalizedPath = normalizeZipPath(entry.name)

                val tocFileLabel = tocIndex.fileLabels[normalizedPath]
                    ?: tocIndex.fileLabels[entryPath]
                    ?: tocIndex.fileLabels[normalizedPath.lowercase()]
                if (!tocFileLabel.isNullOrBlank()) {
                    parser.hintSectionTitle(tocFileLabel)
                } else {
                    parser.hintSectionTitle(entryPath.substringAfterLast('/'))
                }

                val anchors = tocIndex.anchorLabels[normalizedPath]
                    ?: tocIndex.anchorLabels[entryPath]
                    ?: tocIndex.anchorLabels[normalizedPath.lowercase()]
                    ?: emptyMap()

                // Fast-skip trailing back-matter files (e.g. 1,100+ cross-reference files after Concordance/Maps)
                if (parser.isInBackMatter && tocFileLabel.isNullOrBlank() && anchors.isEmpty() &&
                    tocIndex.fileLabels.size >= 20 && parser.parsedCount >= 1000
                ) {
                    return@forEachIndexed
                }

                val html = zip.getInputStream(entry).bufferedReader(Charsets.UTF_8).use { it.readText() }
                val plain = htmlToStructuredText(html, anchors)
                parser.feedText(plain)

                if (idx % 3 == 0 || idx == total - 1) {
                    val frac = 0.08f + 0.82f * ((idx + 1).toFloat() / total)
                    onProgress(
                        ImportProgress(
                            stage = "Parsing EPUB (${idx + 1}/$total sections)…",
                            fraction = frac,
                            versesParsed = parser.parsedCount,
                            currentBook = parser.currentBookName
                        )
                    )
                }
            }
        }

        val rawVerses = parser.finish()
        val detected = TranslationDetector.detect(
            fileName = fileName,
            metadataTitle = opfTitle,
            frontMatterSample = frontMatterSample.toString(),
            verses = rawVerses
        )
        val finalId = overrideTranslationId ?: detected.id
        val verses = rawVerses.map { it.copy(translationId = finalId) }
        return ParsedImportBatch(detected.copy(id = finalId), verses)
    }

    internal fun isNonScripturePath(path: String): Boolean {
        val base = path.substringAfterLast('/').lowercase()
        val stem = base.substringBeforeLast('.')
        // Never skip Calibre's index_split_000.html / text_split_000.html chapters!
        if ("split" in stem) return false
        if (stem == "toc" || stem == "nav" || stem == "contents" || stem == "index") return true
        if (stem.startsWith("xref") || stem.startsWith("fn_") || stem.startsWith("notes_")) return true
        return skippedFileKeywords.any { it in stem }
    }

    private fun buildEntryLookup(zip: ZipFile): Map<String, ZipEntry> {
        val map = HashMap<String, ZipEntry>()
        val entries = zip.entries()
        while (entries.hasMoreElements()) {
            val e = entries.nextElement()
            val norm = normalizeZipPath(e.name)
            map[e.name] = e
            map[norm] = e
            map[norm.lowercase()] = e
        }
        return map
    }

    private fun resolveZipEntry(zip: ZipFile, lookup: Map<String, ZipEntry>, rawPath: String): ZipEntry? {
        val norm = normalizeZipPath(rawPath)
        zip.getEntry(rawPath)?.let { return it }
        zip.getEntry(norm)?.let { return it }
        lookup[norm]?.let { return it }
        lookup[norm.lowercase()]?.let { return it }
        val decoded = decodePercentPath(norm)
        if (decoded != norm) {
            zip.getEntry(decoded)?.let { return it }
            lookup[decoded]?.let { return it }
            lookup[decoded.lowercase()]?.let { return it }
        }
        return null
    }

    private fun decodePercentPath(path: String): String {
        if ('%' !in path) return path
        return runCatching {
            // Preserve literal '+' characters when URL-decoding %XX sequences
            URLDecoder.decode(path.replace("+", "%2B"), "UTF-8")
        }.getOrDefault(path)
    }

    private fun newSafeDomBuilder(): DocumentBuilderFactory {
        return DocumentBuilderFactory.newInstance().apply {
            isNamespaceAware = true
            runCatching { setFeature("http://apache.org/xml/features/nonvalidating/load-external-dtd", false) }
            runCatching { setFeature("http://xml.org/sax/features/external-general-entities", false) }
            runCatching { setFeature("http://xml.org/sax/features/external-parameter-entities", false) }
            runCatching { isValidating = false }
        }
    }

    private fun resolveOpf(zip: ZipFile, entryLookup: Map<String, ZipEntry>): OpfInfo {
        val containerEntry = resolveZipEntry(zip, entryLookup, "META-INF/container.xml")
            ?: return OpfInfo(emptyList(), null, "", null, null)

        val opfPath = runCatching {
            zip.getInputStream(containerEntry).use { stream ->
                val doc = newSafeDomBuilder().newDocumentBuilder().parse(stream)
                val roots = doc.getElementsByTagNameNS("*", "rootfile")
                if (roots.length > 0) {
                    (roots.item(0) as? Element)?.getAttribute("full-path")?.takeIf { it.isNotBlank() }
                } else null
            }
        }.getOrNull() ?: return OpfInfo(emptyList(), null, "", null, null)

        val opfEntry = resolveZipEntry(zip, entryLookup, opfPath)
            ?: return OpfInfo(emptyList(), null, "", null, null)
        val baseDir = if ('/' in opfEntry.name) opfEntry.name.substringBeforeLast('/') + "/" else ""

        val manifestHref = HashMap<String, String>()
        val manifestMediaType = HashMap<String, String>()
        val linearSpineIds = ArrayList<String>()
        val allSpineIds = ArrayList<String>()
        var dcTitle: String? = null
        val metaText = StringBuilder()
        var ncxId: String? = null
        var navHref: String? = null
        var ncxHref: String? = null

        runCatching {
            zip.getInputStream(opfEntry).use { stream ->
                val doc = newSafeDomBuilder().newDocumentBuilder().parse(stream)

                val spineNodes = doc.getElementsByTagNameNS("*", "spine")
                if (spineNodes.length > 0) {
                    val tocAttr = (spineNodes.item(0) as? Element)?.getAttribute("toc")
                    if (!tocAttr.isNullOrBlank()) ncxId = tocAttr
                }

                val items = doc.getElementsByTagNameNS("*", "item")
                for (i in 0 until items.length) {
                    val el = items.item(i) as? Element ?: continue
                    val id = el.getAttribute("id")
                    val href = el.getAttribute("href")
                    val mediaType = el.getAttribute("media-type")
                    val props = el.getAttribute("properties")
                    if (id.isNotBlank() && href.isNotBlank()) {
                        manifestHref[id] = href
                        manifestMediaType[id] = mediaType
                        if (props.split(Regex("\\s+")).any { it.equals("nav", true) }) {
                            navHref = href
                        }
                        if (mediaType.equals("application/x-dtbncx+xml", true) || href.endsWith(".ncx", true)) {
                            ncxHref = href
                        }
                    }
                }

                val itemRefs = doc.getElementsByTagNameNS("*", "itemref")
                for (i in 0 until itemRefs.length) {
                    val el = itemRefs.item(i) as? Element ?: continue
                    val idref = el.getAttribute("idref")
                    if (idref.isBlank()) continue
                    allSpineIds.add(idref)
                    val linear = el.getAttribute("linear")
                    if (!linear.equals("no", true)) {
                        linearSpineIds.add(idref)
                    }
                }

                val metaTags = listOf("title", "publisher", "rights", "description", "creator", "subject")
                for (tag in metaTags) {
                    val nodes = doc.getElementsByTagNameNS("*", tag)
                    for (i in 0 until nodes.length) {
                        val txt = nodes.item(i)?.textContent?.trim().orEmpty()
                        if (txt.isNotEmpty()) {
                            if (tag == "title" && dcTitle == null) dcTitle = txt
                            metaText.append(txt).append(' ')
                        }
                    }
                }
            }
        }

        val chosenIds = if (linearSpineIds.isNotEmpty()) linearSpineIds else allSpineIds
        val paths = chosenIds.mapNotNull { id ->
            val href = manifestHref[id]?.substringBefore('#') ?: return@mapNotNull null
            normalizeZipPath(baseDir + decodePercentPath(href))
        }
        val resolvedNcx = (ncxId?.let { manifestHref[it] } ?: ncxHref)?.let {
            normalizeZipPath(baseDir + decodePercentPath(it.substringBefore('#')))
        }
        val resolvedNav = navHref?.let {
            normalizeZipPath(baseDir + decodePercentPath(it.substringBefore('#')))
        }
        return OpfInfo(paths, dcTitle, metaText.toString(), resolvedNcx, resolvedNav)
    }

    private fun parseToc(
        zip: ZipFile,
        entryLookup: Map<String, ZipEntry>,
        ncxPath: String?,
        navPath: String?
    ): TocIndex {
        val fileLabels = LinkedHashMap<String, String>()
        val anchorLabels = LinkedHashMap<String, MutableMap<String, String>>()

        fun recordTocEntry(baseDir: String, rawSrc: String, rawLabel: String) {
            val label = rawLabel.replace(Regex("\\s+"), " ").trim()
            if (label.isEmpty() || label.length > 100) return
            val srcFile = rawSrc.substringBefore('#').trim()
            val fragment = if ('#' in rawSrc) rawSrc.substringAfter('#').trim() else ""
            if (srcFile.isEmpty()) return
            val fullPath = normalizeZipPath(baseDir + decodePercentPath(srcFile))
            val keyLower = fullPath.lowercase()

            if (fragment.isEmpty()) {
                // Prefer the first meaningful book/chapter label for a file
                if (keyLower !in fileLabels || isUsefulBookOrChapterLabel(label)) {
                    if (keyLower !in fileLabels) {
                        fileLabels[fullPath] = label
                        fileLabels[keyLower] = label
                    }
                }
            } else {
                val map = anchorLabels.getOrPut(keyLower) { LinkedHashMap() }
                if (fragment !in map) {
                    map[fragment] = label
                }
                // Also record file-level hint if the file has no file-level label yet and this is a book title
                if (keyLower !in fileLabels && BibleCanon.findByFullBookTitle(label) != null) {
                    fileLabels[fullPath] = label
                    fileLabels[keyLower] = label
                }
            }
        }

        // 1. Parse EPUB 2 toc.ncx
        if (!ncxPath.isNullOrBlank()) {
            resolveZipEntry(zip, entryLookup, ncxPath)?.let { entry ->
                val baseDir = if ('/' in entry.name) entry.name.substringBeforeLast('/') + "/" else ""
                runCatching {
                    zip.getInputStream(entry).use { stream ->
                        val doc = newSafeDomBuilder().newDocumentBuilder().parse(stream)
                        val navPoints = doc.getElementsByTagNameNS("*", "navPoint")
                        for (i in 0 until navPoints.length) {
                            val np = navPoints.item(i) as? Element ?: continue
                            var labelText = ""
                            var contentSrc = ""
                            val children = np.childNodes
                            for (c in 0 until children.length) {
                                val child = children.item(c) as? Element ?: continue
                                val local = child.localName ?: child.tagName.substringAfter(':')
                                if (local.equals("navLabel", true)) {
                                    labelText = child.textContent?.trim().orEmpty()
                                } else if (local.equals("content", true)) {
                                    contentSrc = child.getAttribute("src").trim()
                                }
                            }
                            if (labelText.isNotEmpty() && contentSrc.isNotEmpty()) {
                                recordTocEntry(baseDir, contentSrc, labelText)
                            }
                        }
                    }
                }
            }
        }

        // 2. Parse EPUB 3 nav.xhtml if toc.ncx wasn't present or was empty
        if (fileLabels.isEmpty() && anchorLabels.isEmpty() && !navPath.isNullOrBlank()) {
            resolveZipEntry(zip, entryLookup, navPath)?.let { entry ->
                val baseDir = if ('/' in entry.name) entry.name.substringBeforeLast('/') + "/" else ""
                val raw = zip.getInputStream(entry).bufferedReader(Charsets.UTF_8).use { it.readText() }
                for (m in navAnchorRegex.findAll(raw)) {
                    val href = m.groupValues[1].trim()
                    val label = decodeHtmlEntities(allTagsRegex.replace(m.groupValues[2], " ")).trim()
                    if (href.isNotEmpty() && label.isNotEmpty()) {
                        recordTocEntry(baseDir, href, label)
                    }
                }
            }
        }

        return TocIndex(fileLabels, anchorLabels)
    }

    private fun isUsefulBookOrChapterLabel(label: String): Boolean {
        if (BibleCanon.findByFullBookTitle(label) != null) return true
        return Regex("^(?:chapter|psalm)\\s+\\d{1,3}\\b", RegexOption.IGNORE_CASE).containsMatchIn(label)
    }

    private fun normalizeZipPath(path: String): String {
        val parts = ArrayList<String>()
        for (seg in path.replace('\\', '/').split('/')) {
            when (seg) {
                "", "." -> Unit
                ".." -> if (parts.isNotEmpty()) parts.removeAt(parts.lastIndex)
                else -> parts.add(seg)
            }
        }
        return parts.joinToString("/")
    }

    /**
     * Removes <div/section/p class="...footnote|study-note|crossref..."> blocks using balanced tag
     * depth tracking so nested <div> elements never break surrounding scripture markup.
     */
    private fun stripBalancedNoteBlocks(html: String): String {
        val out = StringBuilder(html.length)
        var cursor = 0
        while (cursor < html.length) {
            val openMatch = noteBlockOpenTagRegex.find(html, cursor) ?: break
            out.append(html, cursor, openMatch.range.first)
            out.append('\n')

            val tagName = openMatch.groupValues[1].lowercase()
            val openPat = Regex("<$tagName\\b[^>]*>", RegexOption.IGNORE_CASE)
            val closePat = Regex("</$tagName\\s*>", RegexOption.IGNORE_CASE)

            var pos = openMatch.range.last + 1
            var depth = 1
            while (pos < html.length && depth > 0) {
                val nextClose = closePat.find(html, pos)
                if (nextClose == null) {
                    pos = html.length
                    break
                }
                val nextOpen = openPat.find(html, pos)
                if (nextOpen != null && nextOpen.range.first < nextClose.range.first) {
                    depth += 1
                    pos = nextOpen.range.last + 1
                } else {
                    depth -= 1
                    pos = nextClose.range.last + 1
                }
            }
            cursor = pos
        }
        if (cursor < html.length) {
            out.append(html, cursor, html.length)
        }
        return out.toString()
    }

    private fun injectTocAnchors(html: String, anchorLabels: Map<String, String>): String {
        if (anchorLabels.isEmpty()) return html
        return tagWithIdRegex.replace(html) { m ->
            val id = m.groupValues[3]
            val label = anchorLabels[id]
            if (label != null) {
                "\n⟦H⟧$label\n${m.value}"
            } else {
                m.value
            }
        }
    }

    internal fun htmlToStructuredText(
        html: String,
        anchorLabels: Map<String, String> = emptyMap()
    ): String {
        // 1. Collapse raw source newlines (HTML whitespace) and decode spacing/punctuation entities FIRST
        //    so tags like <sup>1&nbsp;</sup> or <span class="v">2&#160;</span> match cleanly!
        var s = html.replace("\r\n", " ").replace('\r', ' ').replace('\n', ' ')
        s = decodeSpacingAndPunctuationEntities(s)
        s = scriptStyleAsideRegex.replace(s, "\n")
        s = stripBalancedNoteBlocks(s)
        // 2. Inject TOC book/chapter anchor headings before stripping empty anchors
        if (anchorLabels.isNotEmpty()) {
            s = injectTocAnchors(s, anchorLabels)
        }
        // 3. Preserve decorative image book titles (<img alt="Genesis"/>)
        s = imgAltRegex.replace(s) { m ->
            val alt = m.groupValues[1].trim()
            if (BibleCanon.findByFullBookTitle(alt) != null) "\n⟦H⟧$alt\n" else ""
        }
        s = emptyAnchorRegex.replace(s, "")
        // 4. Strip end-of-book footnote definition paragraphs and mid-verse cross-file superscript callouts
        //    (e.g. <sup><small><a href="index_split_012.html#filepos...">1</a></small></sup> inside Genesis 1:2!)
        //    WITHOUT deleting same-file verse-number links (<a href="#v2">2</a> or <a href="#ref_1_1">1</a>)!
        s = footnoteDefParagraphRegex.replace(s, "\n")
        s = crossFileSupCalloutRegex.replace(s, "")
        s = explicitNoterefRegex.replace(s, "")
        s = softNoteRefLinkRegex.replace(s) { m ->
            val innerVisible = allTagsRegex.replace(m.groupValues[1], "").trim()
            val asNum = innerVisible.toIntOrNull()
            if (asNum != null && asNum in 1..176) {
                " ⟦$asNum⟧ "
            } else {
                ""
            }
        }
        s = inlineFootnoteCalloutRegex.replace(s, "")
        // 5. Convert drop-cap chapter numbers into explicit CHAPTER lines
        s = chapterDropCapRegex.replace(s) { m -> "\nCHAPTER ${m.groupValues[1]}\n" }
        // 6. Tag clean h1-h4, heading-class, and bold-only pericope subheadings with ⟦H⟧
        s = headingTagRegex.replace(s) { m ->
            val rawInner = m.groupValues[2]
            if ("CHAPTER " in rawInner || "⟦" in rawInner) {
                "\n$rawInner\n"
            } else {
                val inner = allTagsRegex.replace(rawInner, "").replace(Regex("\\s+"), " ").trim()
                if (inner.isNotEmpty() && inner.length <= 100) "\n⟦H⟧$inner\n" else "\n$rawInner\n"
            }
        }
        s = headingClassParagraphRegex.replace(s) { m ->
            val rawInner = m.groupValues[1]
            if ("CHAPTER " in rawInner || "⟦" in rawInner) {
                "\n$rawInner\n"
            } else {
                val inner = allTagsRegex.replace(rawInner, "").replace(Regex("\\s+"), " ").trim()
                if (inner.isNotEmpty() && inner.length <= 100) "\n⟦H⟧$inner\n" else "\n$rawInner\n"
            }
        }
        s = boldOnlySubheadingParagraphRegex.replace(s) { m ->
            val inner = m.groupValues[1].replace(Regex("\\s+"), " ").trim()
            val endsSentence = inner.endsWith('.') || inner.endsWith('?') || inner.endsWith('!') ||
                inner.endsWith(',') || inner.endsWith(';') || inner.endsWith('”') || inner.endsWith('"')
            if (inner.isNotEmpty() && !endsSentence && inner.any { it.isLetter() } && "⟦" !in inner) {
                "\n⟦H⟧$inner\n"
            } else {
                m.value
            }
        }
        // 7. Convert verse tags (including nested <a>/<b> inside <sup>, class="verse", and Calibre <span>/<b>/<a>N)
        s = verseClassTagRegex.replace(s) { m -> " ⟦${m.groupValues[1]}⟧ " }
        s = plainSupVerseRegex.replace(s) { m -> " ⟦${m.groupValues[1]}⟧ " }
        s = genericInlineVerseRegex.replace(s) { m -> " ⟦${m.groupValues[2]}⟧ " }
        s = tableCellTags.replace(s, " ")
        s = blockBreakTags.replace(s, "\n")
        // 8. Strip remaining inline tags without inserting spaces so small-caps (L<span>ORD</span>) stay intact
        s = allTagsRegex.replace(s, "")
        s = decodeHtmlEntities(s)
        return s
    }

    private fun decodeSpacingAndPunctuationEntities(input: String): String {
        return input
            .replace("&nbsp;", " ")
            .replace("&#160;", " ")
            .replace("&#xA0;", " ", ignoreCase = true)
            .replace("&thinsp;", " ")
            .replace("&ensp;", " ")
            .replace("&emsp;", " ")
            .replace("&#8201;", " ")
            .replace("&#8202;", " ")
            .replace("&#8203;", "")
            .replace("&zwnj;", "")
            .replace("&zwj;", "")
            .replace("&ldquo;", "“")
            .replace("&rdquo;", "”")
            .replace("&lsquo;", "‘")
            .replace("&rsquo;", "’")
            .replace("&mdash;", "—")
            .replace("&ndash;", "–")
    }

    private fun decodeHtmlEntities(input: String): String {
        var s = decodeSpacingAndPunctuationEntities(input)
            .replace("&amp;", "&")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace("&quot;", "\"")
            .replace("&apos;", "'")
        s = numericEntityRegex.replace(s) { m ->
            val cp = m.groupValues[1].toIntOrNull()
            if (cp != null && cp in 32..0x10FFFF) String(Character.toChars(cp)) else " "
        }
        s = hexEntityRegex.replace(s) { m ->
            val cp = m.groupValues[1].toIntOrNull(16)
            if (cp != null && cp in 32..0x10FFFF) String(Character.toChars(cp)) else " "
        }
        return s
    }
}
