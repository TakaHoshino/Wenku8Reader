package com.hoshino.wenku8reader.data

import java.util.regex.Matcher
import java.util.regex.Pattern

/** HTML parsing helpers ported from the Python tool (wenku8/jieqi CMS). */
object Parsers {

    private val WHITESPACE = Regex("\\s+")
    private val ANY_TAG = Regex("<[^>]+>")

    /**
     * Java `Matcher.group(n)` 是平台类型，Kotlin 推断为 `String?`；
     * 统一非空提取（null → ""），消除 `matcher(CharSequence)` / `clean(String)` 处的空值告警。
     */
    private fun Matcher.groupOrEmpty(n: Int): String = group(n) ?: ""

    private val SEARCH_CAPTION = Pattern.compile(
        "<caption>.*?结果.*?</caption>\\s*<tr>(.*?)</table>", Pattern.DOTALL
    )
    private val SEARCH_BOOK_LINK = Pattern.compile(
        "href=\"(?:/?)book/(\\d+)\\.htm\"[^>]*>([^<]+)</a>"
    )

    private val BOOK_TITLE = Pattern.compile("<title>(.*?)</title>", Pattern.DOTALL)
    private val TABLE_ROW = Pattern.compile("<tr>(.*?)</tr>", Pattern.DOTALL)
    private val TABLE_CELL = Pattern.compile("<td[^>]*>(.*?)</td>", Pattern.DOTALL)
    private val BOOK_DESC = Pattern.compile(
        "<span class=\"hottext\">内容简介：</span><br[^>]*?><span[^>]*>(.*?)</span>",
        Pattern.DOTALL
    )
    private val DESC_SPLIT = Regex("<br\\s*/?>|</p>", RegexOption.IGNORE_CASE)
    private val BOOK_COVER = Pattern.compile("<img[^>]+src=\"([^\"]+s\\.jpg)\"")
    private val BOOK_TAGS = Pattern.compile(
        "作品Tags：\\s*(?:</b>)?\\s*(.*?)(?:</b>|<br|</span>|<b\\s)",
        Pattern.DOTALL
    )
    private val GID_FROM_INDEX = Pattern.compile("href=\"/novel/(\\d+)/\\d+/index\\.htm\"")
    private val GID_FROM_CHAPTER = Pattern.compile("href=\"/novel/(\\d+)/\\d+/\\d+\\.htm\"")
    /**
     * 搜索结果封面 URL：`src="…/image/{gid}/{bookId}/{bookId}s.jpg"`。
     * 组 1 = 封面地址，组 2 = bookId——一次匹配同时拿到两者，
     * 不再对同一个 URL 二次跑正则（原 `COVER_URL_IN_RESULT` + `IMAGE_BOOKID_PATTERN`）。
     * `/image/` 前用 `*` 而非 `+`：站点也会给纯相对路径（`/image/1/2/2s.jpg`），
     * 这种写法才能匹配到，再由 [absolutizeCover] 补全域名。
     */
    private val COVER_URL_IN_RESULT = Pattern.compile(
        "src=\"([^\"]*/image/\\d+/(\\d+)/\\d+s\\.jpg)\""
    )
    private const val IMG_DOMAIN = "https://img.wenku8.com"

    /**
     * 把封面地址补全为绝对 URL。站点在详情页给绝对地址，在标签/书单页给相对路径
     * （`/image/…`），协议相对地址 `//img.…` 也可能出现；不补全的话图片按页面地址解析会 404。
     * `parseSearchResults` 与 `parseBookList` 共用同一实现，避免两处行为漂移。
     */
    private fun absolutizeCover(url: String): String {
        val u = url.trim()
        val absolute = when {
            u.isEmpty() -> u
            // 协议相对地址：补上 https:，不能直接拼域名（否则会变成 https://img…//img…）
            u.startsWith("//") -> "https:$u"
            u.startsWith("/") -> IMG_DOMAIN + u
            // 已带 scheme（http(s)、data: 等）的地址原样保留，不擅自改域名
            u.contains(":") -> u
            else -> "$IMG_DOMAIN/$u"
        }
        // 站点常给 http:// 图片地址，而应用默认禁止明文流量，必须升级为 https，
        // 否则 Android 会拦截请求、封面全部加载失败。
        return Wenku8Hosts.normalizeImageUrl(absolute)
    }

    private val HOME_BLOCKTITLE = Pattern.compile(
        "<div class=\"blocktitle\"[^>]*>(.*?)</div>", Pattern.DOTALL
    )
    /**
     * 任意书籍链接。列表页的名称、封面和副信息都可能来自同一张卡片的后续节点，
     * 因此先记录每条链接的位置，再按“下一本不同的书”切出整张卡片的 HTML 片段。
     */
    private val BOOK_LINK = Pattern.compile(
        "<a\\b[^>]*?href=['\"](?:[^'\"]*?/)?book/(\\d+)\\.htm['\"][^>]*>(.*?)</a>",
        Pattern.DOTALL or Pattern.CASE_INSENSITIVE,
    )
    private val LINK_TITLE = Pattern.compile("title=['\"]([^'\"]*)['\"]")
    private val IMG_SRC = Pattern.compile("<img[^>]+src=['\"]([^'\"]+)['\"]")
    private val PARAGRAPH = Pattern.compile(
        "<p[^>]*>(.*?)</p>", Pattern.DOTALL or Pattern.CASE_INSENSITIVE,
    )
    private val AUTHOR_LABEL = Pattern.compile(
        "(?:小说作者|作者)\\s*[:：]\\s*(.*?)(?=\\s*(?:/|(?:文库|出版社|类别|分类|最后更新|更新时间|更新|全文长度|字数|文章状态|状态|Tags|标签|简介)\\s*[:：]|$))",
        Pattern.DOTALL or Pattern.CASE_INSENSITIVE,
    )
    private val UPDATE_LABEL = Pattern.compile(
        "(?:最后更新|更新时间|更新)\\s*[:：]\\s*([0-9]{4}[-/.年][0-9]{1,2}[-/.月][0-9]{1,2}日?)",
        Pattern.CASE_INSENSITIVE,
    )
    private val WORD_COUNT_LABEL = Pattern.compile(
        "(?:全文长度|字数)\\s*[:：]\\s*([0-9]+(?:\\.[0-9]+)?\\s*(?:[KkMm万千])?)",
        Pattern.CASE_INSENSITIVE,
    )
    private val STATUS_LABEL = Pattern.compile(
        "(?:文章状态|状态)\\s*[:：]\\s*(已完结|未完结|连载中|完结)",
        Pattern.CASE_INSENSITIVE,
    )
    private val STATUS_VALUE = Regex("已完结|未完结|连载中|完结")
    private val DESCRIPTION_LABEL = Pattern.compile(
        "简介\\s*[:：]\\s*(.*?)(?=\\s*(?:Tags|标签)\\s*[:：]|$)",
        Pattern.DOTALL or Pattern.CASE_INSENSITIVE,
    )

    private val TOC_VOLUME_OR_CHAPTER = Pattern.compile(
        "<td[^>]*class=\"(vcss|ccss)\"[^>]*>\\s*(.*?)\\s*</td>", Pattern.DOTALL
    )
    private val TOC_CHAPTER_LINK = Pattern.compile(
        "<a[^>]+href=\"([^\"]+)\"[^>]*>([^<]+?)</a>", Pattern.DOTALL
    )
    private val CHAPTER_ID = Regex("(\\d+)\\.htm$")

    private val CHAPTER_TITLE = Pattern.compile("<div id=\"title\">(.*?)</div>", Pattern.DOTALL)
    private val CHAPTER_IMG = Pattern.compile("<img[^>]+src=\"([^\"]+)\"")
    private val CONTENT_WATERMARK = Regex(
        "<ul[^>]*id=\"contentdp\"[^>]*>.*?</ul>", RegexOption.DOT_MATCHES_ALL
    )
    private val LINE_BREAK = Regex("<br\\s*/?>")
    private val PARAGRAPH_END = Regex("</p>", RegexOption.IGNORE_CASE)
    /** 折叠正文里的连续空行。提到文件级常量，避免 parseChapter 每章都新建一次正则。 */
    private val MULTI_NEWLINE = Regex("\n{3,}")

    private val BOOKCASE_LINK = Pattern.compile(
        "<a[^>]+href=\"([^\"]*readbookcase\\.php[^\"]*)\"[^>]*>([^<]+?)</a>", Pattern.DOTALL
    )
    /** 新版书架若改用普通详情链接，仍至少能展示书 id 与书名。 */
    private val GENERIC_BOOK_LINK = Pattern.compile(
        "<a[^>]+href=\"[^\"]*?/book/(\\d+)\\.htm\"[^>]*>([^<]+?)</a>",
        Pattern.DOTALL or Pattern.CASE_INSENSITIVE,
    )

    internal fun unescape(s: String): String = s
        .replace("&nbsp;", " ")
        .replace("&lt;", "<")
        .replace("&gt;", ">")
        .replace("&quot;", "\"")
        .replace("&#39;", "'")
        .replace("&amp;", "&")

    private fun clean(s: String): String =
        unescape(s).replace(WHITESPACE, " ").trim()

    internal fun stripTags(s: String): String = s.replace(ANY_TAG, "")

    private data class BookAnchor(
        val id: Int,
        val start: Int,
        val whole: String,
        val text: String,
    )

    private data class CardDetails(
        val author: String = "",
        val status: String = "",
        val lastUpdate: String = "",
        val wordCount: String = "",
        val description: String = "",
    )

    /** 提取卡片中所有 `<p>` 的无标签文本；旧版页面没有 `<p>` 时调用方会回退到整段文本。 */
    private fun cardParagraphs(segment: String): List<String> {
        val paragraphs = mutableListOf<String>()
        val m = PARAGRAPH.matcher(segment)
        while (m.find()) {
            val text = clean(stripTags(m.groupOrEmpty(1)))
            if (text.isNotEmpty()) paragraphs.add(text)
        }
        return paragraphs
    }

    private fun parseCardDetails(segment: String): CardDetails {
        val paragraphs = cardParagraphs(segment)
        val allText = clean(stripTags(segment))

        val author = (paragraphs.firstOrNull { AUTHOR_LABEL.matcher(it).find() } ?: allText)
            .let { text -> AUTHOR_LABEL.matcher(text).takeIf { it.find() }?.groupOrEmpty(1) }
            ?.let(::clean)
            .orEmpty()

        val metaText = paragraphs.firstOrNull {
            it.contains("更新") || it.contains("字数") || it.contains("全文长度")
        } ?: allText
        val lastUpdate = UPDATE_LABEL.matcher(metaText)
            .takeIf { it.find() }?.groupOrEmpty(1)?.let(::clean).orEmpty()
        val wordCount = WORD_COUNT_LABEL.matcher(metaText)
            .takeIf { it.find() }?.groupOrEmpty(1)?.let(::clean).orEmpty()

        var status = STATUS_LABEL.matcher(metaText)
            .takeIf { it.find() }?.groupOrEmpty(1).orEmpty()
        if (status.isEmpty() && (
                metaText.contains("更新") ||
                    metaText.contains("字数") ||
                    metaText.contains("全文长度")
                )
        ) {
            status = STATUS_VALUE.find(metaText)?.value.orEmpty()
        }

        val descriptionParagraph = paragraphs.lastOrNull { it.contains("简介") }
        val description = (descriptionParagraph?.let { DESCRIPTION_LABEL.matcher(it) }?.takeIf { it.find() }?.groupOrEmpty(1)
            ?: DESCRIPTION_LABEL.matcher(allText).takeIf { it.find() }?.groupOrEmpty(1))
            ?.let(::clean)
            .orEmpty()

        return CardDetails(author, status, lastUpdate, wordCount, description)
    }

    private fun parseBookAnchor(
        anchor: BookAnchor,
        segment: String,
        coverById: Map<Int, String>,
    ): HomeBook? {
        val titleAttr = LINK_TITLE.matcher(anchor.whole)
            .let { if (it.find()) it.groupOrEmpty(1) else null }
        val name = if (titleAttr != null) clean(titleAttr) else clean(stripTags(anchor.text))
        if (name.isEmpty()) return null

        val cover = IMG_SRC.matcher(anchor.whole)
            .takeIf { it.find() }
            ?.groupOrEmpty(1)
            ?.let(::absolutizeCover)
            ?: coverById[anchor.id]
        val details = parseCardDetails(segment)
        return HomeBook(
            id = anchor.id,
            name = name,
            coverUrl = cover,
            author = details.author,
            status = details.status,
            lastUpdate = details.lastUpdate,
            wordCount = details.wordCount,
            description = details.description,
        )
    }

    private fun mergeBook(existing: HomeBook, incoming: HomeBook): HomeBook = existing.copy(
        name = existing.name.ifBlank { incoming.name },
        coverUrl = existing.coverUrl ?: incoming.coverUrl,
        author = existing.author.ifBlank { incoming.author },
        status = existing.status.ifBlank { incoming.status },
        lastUpdate = existing.lastUpdate.ifBlank { incoming.lastUpdate },
        wordCount = existing.wordCount.ifBlank { incoming.wordCount },
        description = existing.description.ifBlank { incoming.description },
    )

    /**
     * 解析页面中所有书籍卡片。
     *
     * LightNovelReader 对应的 wenku8 页面把卡片放在相邻节点中（封面链接、作者、更新/字数、
     * 简介分属不同 `<p>`）。这里以书籍链接为锚点，切到“下一本不同的书”为止，兼容：
     * - 新版卡片：左侧封面链接 + 右侧多行 `<p>`；
     * - 旧版 `/book/{id}.htm` 简单列表：只有书名与可选封面；
     * - 搜索结果表格：封面链接、标题链接指向同一本书，仍合并为一条。
     * 解析不到的字段保持空值，不在这里发起任何详情页请求。
     */
    private fun parseBookCards(html: String): List<HomeBook> {
        val anchors = mutableListOf<BookAnchor>()
        val bm = BOOK_LINK.matcher(html)
        while (bm.find()) {
            val id = bm.groupOrEmpty(1).toIntOrNull() ?: continue
            anchors.add(BookAnchor(id, bm.start(), bm.groupOrEmpty(0), bm.groupOrEmpty(2)))
        }
        if (anchors.isEmpty()) return emptyList()

        val boundaries = IntArray(anchors.size)
        for (i in anchors.indices.reversed()) {
            boundaries[i] = when {
                i == anchors.lastIndex -> html.length
                anchors[i + 1].id != anchors[i].id -> anchors[i + 1].start
                else -> boundaries[i + 1]
            }
        }

        val coverById = mutableMapOf<Int, String>()
        val cm = COVER_URL_IN_RESULT.matcher(html)
        while (cm.find()) {
            val id = cm.groupOrEmpty(2).toIntOrNull() ?: continue
            coverById[id] = absolutizeCover(cm.groupOrEmpty(1))
        }

        val books = LinkedHashMap<Int, HomeBook>()
        anchors.forEachIndexed { i, anchor ->
            val segment = html.substring(anchor.start, boundaries[i])
            val book = parseBookAnchor(anchor, segment, coverById) ?: return@forEachIndexed
            // 旧搜索页的“我要阅读”按钮也指向同一本书，跳过它并等待真正的标题链接。
            if (book.name == "我要阅读") return@forEachIndexed
            books[book.id] = books[book.id]?.let { mergeBook(it, book) } ?: book
        }
        return books.values.toList()
    }

    // ------------------------------------------------------------------ //
    fun parseSearchResults(html: String): List<SearchResult> {
        val m = SEARCH_CAPTION.matcher(html)
        if (!m.find()) return emptyList()
        return parseBookCards(m.groupOrEmpty(1))
    }

    // ------------------------------------------------------------------ //
    fun parseBookInfo(html: String, id: Int): BookInfo {
        var title = ""
        val tm = BOOK_TITLE.matcher(html)
        if (tm.find()) {
            val parts = clean(tm.groupOrEmpty(1)).split(" - ")
            if (parts.isNotEmpty()) title = parts[0]
        }

        var author = ""
        var category = ""
        var status = ""
        var lastUpdate = ""
        var wordCount = ""
        val rm = TABLE_ROW.matcher(html)
        while (rm.find()) {
            val cm = TABLE_CELL.matcher(rm.groupOrEmpty(1))
            while (cm.find()) {
                val cell = clean(stripTags(cm.groupOrEmpty(1)))
                when {
                    cell.startsWith("文库分类") && category.isEmpty() ->
                        category = cell.substringAfter("：", "")
                    cell.startsWith("小说作者") && author.isEmpty() ->
                        author = cell.substringAfter("：", "")
                    cell.startsWith("文章状态") && status.isEmpty() ->
                        status = cell.substringAfter("：", "")
                    cell.startsWith("最后更新") && lastUpdate.isEmpty() ->
                        lastUpdate = cell.substringAfter("：", "")
                    cell.startsWith("全文长度") && wordCount.isEmpty() ->
                        wordCount = cell.substringAfter("：", "")
                }
            }
        }

        var desc = ""
        val dm = BOOK_DESC.matcher(html)
        if (dm.find()) {
            val parts = dm.groupOrEmpty(1).split(DESC_SPLIT)
            val paras = parts.mapNotNull { p ->
                val t = clean(stripTags(p))
                t.ifEmpty { null }
            }
            desc = paras.joinToString("\n")
        }

        var cover: String? = null
        val cm = BOOK_COVER.matcher(html)
        // 详情页封面是绝对地址，但站点给的是 http://；统一经 absolutizeCover 补全/升级协议
        if (cm.find()) cover = absolutizeCover(cm.groupOrEmpty(1))

        val tags = mutableListOf<String>()
        val tm2 = BOOK_TAGS.matcher(html)
        if (tm2.find()) {
            // 捕获组可能含 <a> 等标签（如 <a href="tags.php?t=穿越">穿越</a>），先剥离再按空白拆分
            ANY_TAG.replace(tm2.groupOrEmpty(1), " ").split(WHITESPACE)
                .map { it.trim() }
                .filter { it.isNotEmpty() }.forEach { tags.add(it) }
        }

        var gid: Int? = null
        val gm = GID_FROM_INDEX.matcher(html)
        if (gm.find()) gid = gm.groupOrEmpty(1).toIntOrNull()
        if (gid == null) {
            val g2 = GID_FROM_CHAPTER.matcher(html)
            if (g2.find()) gid = g2.groupOrEmpty(1).toIntOrNull()
        }

        return BookInfo(id, title, author, category, status, lastUpdate,
            wordCount, desc, cover, gid, tags)
    }

    // ------------------------------------------------------------------ //
    /** Parse the wenku8 homepage (index.php) into its content blocks. */
    fun parseHomepage(html: String): List<HomeSection> {
        val sections = mutableListOf<HomeSection>()
        // blocks are siblings, each wrapped in <div class="block">…</div>
        val parts = html.split("<div class=\"block\">")
        for (part in parts) {
            val tm = HOME_BLOCKTITLE.matcher(part)
            if (!tm.find()) continue
            val title = clean(stripTags(tm.groupOrEmpty(1)))
                .substringBefore('(')
                .substringBefore('（')
                .trim()
            if (title.isEmpty()) continue

            val books = parseBookCards(part)
            if (books.isEmpty()) continue
            sections.add(HomeSection(title, books))
        }
        return sections
    }

    // ------------------------------------------------------------------ //
    /** Parse a book result page (search / tag / list) into books with full list-card metadata. */
    fun parseBookList(html: String): List<HomeBook> = parseBookCards(html)

    // ------------------------------------------------------------------ //
    fun parseChapterIndex(html: String): List<Volume> {
        val volumes = mutableListOf<Volume>()
        var currentName = ""
        var currentChapters = mutableListOf<Chapter>()
        var hasVolume = false

        fun flush() {
            if (hasVolume || currentChapters.isNotEmpty()) {
                volumes.add(Volume(currentName, currentChapters))
                currentChapters = mutableListOf()
                hasVolume = false
            }
        }

        val m = TOC_VOLUME_OR_CHAPTER.matcher(html)
        while (m.find()) {
            val cls = m.groupOrEmpty(1)
            val content = m.groupOrEmpty(2)
            if (cls == "vcss") {
                flush()
                currentName = clean(stripTags(content))
                hasVolume = true
                continue
            }
            val am = TOC_CHAPTER_LINK.matcher(content)
            if (am.find()) {
                val cid = CHAPTER_ID.find(am.groupOrEmpty(1))?.groupValues?.get(1) ?: continue
                currentChapters.add(Chapter(cid, clean(am.groupOrEmpty(2))))
            }
        }
        flush()
        return volumes
    }

    // ------------------------------------------------------------------ //
    fun parseChapter(html: String): ChapterContent {
        var title = ""
        val tm = CHAPTER_TITLE.matcher(html)
        if (tm.find()) title = clean(tm.groupOrEmpty(1))

        // Locate the #content region by index. This is robust against nested
        // <div> elements (e.g. <div class="divimage">…</div> for illustrations).
        val marker = "<div id=\"content\">"
        val start = html.indexOf(marker)
        var raw: String? = null
        if (start >= 0) {
            val bodyStart = start + marker.length
            val foot = html.indexOf("<div id=\"footlink\"")
            raw = if (foot > bodyStart) {
                html.substring(bodyStart, foot)
            } else {
                html.substring(bodyStart)
            }
        }
        if (raw == null) return ChapterContent(title, "", emptyList())

        // illustration image urls（同样可能是 http://，需升级协议，否则被明文流量策略拦截）
        val images = mutableListOf<String>()
        val im = CHAPTER_IMG.matcher(raw)
        while (im.find()) images.add(Wenku8Hosts.normalizeImageUrl(im.groupOrEmpty(1)))

        var body = raw.replace(CONTENT_WATERMARK, "")
        body = body.replace(LINE_BREAK, "\n")
        body = body.replace(PARAGRAPH_END, "\n")
        var text = body.replace(ANY_TAG, "")
        text = unescape(text).replace("\u3000", "  ")
        val lines = text.split("\n").map { it.trim() }
        text = lines.joinToString("\n").replace(MULTI_NEWLINE, "\n\n").trim()
        return ChapterContent(title, text, images)
    }

    // ------------------------------------------------------------------ //

    enum class BookcasePageKind {
        BOOKSHELF,
        LOGIN_REQUIRED,
        OTHER,
    }

    /**
     * 区分站方书架、登录页与其他页面。
     *
     * 旧模板用 `checkform` 标记书架；新版页面即使不再输出该名称，仍会包含
     * `readbookcase.php` / `addbookcase.php` 操作链接。两者都接受，避免把真实
     * 书架误判成“其他页面”。必须先判书架，再判登录页。
     */
    fun classifyBookcasePage(html: String): BookcasePageKind = when {
        html.contains("checkform") ||
            html.contains("readbookcase.php") ||
            html.contains("addbookcase.php") ||
            html.contains("您的书架") ||
            html.contains("我的书架") -> BookcasePageKind.BOOKSHELF
        html.contains("login.php") -> BookcasePageKind.LOGIN_REQUIRED
        else -> BookcasePageKind.OTHER
    }

    fun parseBookcase(html: String): List<BookcaseItem> {
        class Row {
            var aid: Int = 0
            var bid: Int = 0
            var name: String = ""
            var latest: String? = null
            var latestCid: String? = null
        }
        val rows = LinkedHashMap<String, Row>()
        val m = BOOKCASE_LINK.matcher(html)
        while (m.find()) {
            // href 先反转义：站点可能把 `&` 写成 `&amp;`，那样下面的参数拆分只会得到
            // 一个 `amp;bid` 键，整页书架会被解析成空列表（而且是静默的）。
            val href = unescape(m.groupOrEmpty(1))
            val text = clean(m.groupOrEmpty(2))
            val qs = href.substringAfter("?", "")
            val params = qs.split("&")
                .mapNotNull { kv ->
                    val p = kv.split("=", limit = 2)
                    if (p.size == 2) p[0] to p[1] else null
                }.toMap()
            val bid = params["bid"] ?: continue
            val row = rows.getOrPut(bid) {
                Row().apply {
                    aid = params["aid"]?.toIntOrNull() ?: 0
                    // bid 是"移出书架"必需的记录 id（站点 checkbox 的 value 也是它）
                    this.bid = bid.toIntOrNull() ?: 0
                }
            }
            if (params.containsKey("cid")) {
                row.latest = text
                row.latestCid = params["cid"]
            } else if (row.name.isEmpty()) {
                row.name = text
            }
        }
        if (rows.isNotEmpty()) {
            return rows.values.map { BookcaseItem(it.aid, it.name, it.latest, it.latestCid, it.bid) }
        }

        // 新版模板兜底：仅展示普通详情链接；拿不到书架记录 id 时 bid=0，移出操作会失败，
        // 但书架内容不再因为模板改名而整体不可见。旧 readbookcase 模板仍走上面的完整路径。
        val genericRows = linkedMapOf<Int, String>()
        val gm = GENERIC_BOOK_LINK.matcher(html)
        while (gm.find()) {
            val id = gm.groupOrEmpty(1).toIntOrNull() ?: continue
            val name = clean(gm.groupOrEmpty(2))
            if (id > 0 && name.isNotEmpty()) genericRows.putIfAbsent(id, name)
        }
        return genericRows.map { (id, name) -> BookcaseItem(id, name, null, null, 0) }
    }

    // ------------------------------------------------------------------ //
    /** Split a full-novel TXT into chapters using the chapter index. */
    fun splitFullTxt(txt: String, volumes: List<Volume>): List<ChapterContent> {
        val text = txt.replace("\r\n", "\n").replace("\r", "\n")

        val chapters = mutableListOf<Pair<String, String>>() // header -> name
        for (v in volumes) {
            for (ch in v.chapters) {
                chapters.add((v.name + " " + ch.name).trim() to ch.name)
            }
        }

        // 只有目录里真实出现过的章节头文本才需要记录行号。原实现给全文每一行都建
        // "文本 → 行号列表" 的全量 map（几十万条装箱 Integer），这是 10MB 级 TXT 的主要开销；
        // 按章节头过滤后条目数等于章节数，正文行的去重不再需要全量索引。
        val expectedHeaders = HashSet<String>(chapters.size * 2)
        chapters.forEach { expectedHeaders.add(it.first) }

        // 一次遍历同时完成两件事（原实现要对每行 trim 两次）：
        //   1) headerMap：行号 → 去空白后的行文本，正文切片阶段直接按行号取，无需二次 trim；
        //      空白行为 null，等价于原实现里"trim 后为空的行跳过"。
        //      用"按行号索引的 ArrayList"承载（而不是 HashMap<Int, String>）：语义同为
        //      O(1) 随机访问，但不为每个行号装箱 Integer、不建哈希节点——实测后者在 MB 级
        //      文本上反而比旧实现更慢、分配更多，与本次优化的目的相悖。
        //   2) headerLines：章节头文本 → 出现过的行号（升序），用于按游标顺序定位章节起点。
        val headerMap = ArrayList<String?>()
        val headerLines = HashMap<String, MutableList<Int>>()
        // 按 '\n' 手工扫描而不是 lineSequence()/split()：lineSequence 的分隔符序列要为每条
        // 行边界建对象，实测比旧实现还慢；手工扫描只做一次 substring + 一次 trim，
        // 且无需再保留整份"原始行数组"，峰值内存更低。
        var lineStart = 0
        while (true) {
            val nl = text.indexOf('\n', lineStart)
            val end = if (nl < 0) text.length else nl
            val line = text.substring(lineStart, end).trim()
            headerMap.add(line.ifEmpty { null })
            if (line.isNotEmpty() && line in expectedHeaders) {
                headerLines.getOrPut(line) { mutableListOf() }.add(headerMap.size - 1)
            }
            if (nl < 0) break
            lineStart = nl + 1
        }
        val totalLines = headerMap.size

        val positions = IntArray(chapters.size) { -1 }
        var cursor = -1
        for ((i, pair) in chapters.withIndex()) {
            val list = headerLines[pair.first] ?: emptyList()
            var found = -1
            for (idx in list) if (idx > cursor) { found = idx; break }
            positions[i] = found
            if (found >= 0) cursor = found
        }

        val next = IntArray(positions.size) { -1 }
        var last: Int? = null
        for (i in positions.indices.reversed()) {
            next[i] = last ?: -1
            if (positions[i] >= 0) last = positions[i]
        }

        val result = mutableListOf<ChapterContent>()
        for ((i, pair) in chapters.withIndex()) {
            val start = positions[i]
            if (start < 0) {
                result.add(ChapterContent(pair.second, ""))
                continue
            }
            val end = if (next[i] >= 0) next[i] else totalLines
            val body = mutableListOf<String>()
            for (li in start + 1 until end) {
                // 缺失即为空白行，跳过；已有文本是建索引时 trim 过的，不再重复 trim
                val line = headerMap[li] ?: continue
                if (line.contains("轻小说文库") ||
                    line.contains("wenku8", ignoreCase = true) ||
                    line.startsWith("★")) continue
                if (line.all { it == '-' || it == '―' || it == '=' }) continue
                body.add(line)
            }
            result.add(ChapterContent(pair.second, body.joinToString("\n")))
        }
        return result
    }
}
