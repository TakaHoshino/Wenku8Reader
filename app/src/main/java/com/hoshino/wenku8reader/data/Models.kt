package com.hoshino.wenku8reader.data

import androidx.compose.runtime.Immutable

/**
 * 书籍列表（首页、标签书单、搜索结果、作者作品）统一展示模型。
 *
 * 列表页能直接解析出的副信息都放在这里；解析不到时保持空字符串，
 * 由卡片按字段省略对应行，绝不为补齐卡片而逐本请求详情页。
 */
@Immutable
data class BookListInfo(
    val id: Int,
    val name: String,
    val coverUrl: String? = null,
    val author: String = "",
    val status: String = "",
    val lastUpdate: String = "",
    val wordCount: String = "",
    val description: String = "",
)

/** 搜索结果沿用原名称；列表字段与 [BookListInfo] 完全一致。 */
typealias SearchResult = BookListInfo

/** Book detail parsed from /book/{id}.htm */
@Immutable
data class BookInfo(
    val id: Int,
    val title: String = "",
    val author: String = "",
    val category: String = "",
    val status: String = "",
    val lastUpdate: String = "",
    val wordCount: String = "",
    val description: String = "",
    val coverUrl: String? = null,
    val groupId: Int? = null,
    val tags: List<String> = emptyList(),
)

/** One chapter in the chapter index */
@Immutable
data class Chapter(val cid: String, val name: String)

/** One volume in the chapter index */
@Immutable
data class Volume(val name: String, val chapters: List<Chapter> = emptyList())

/** Parsed chapter body */
@Immutable
data class ChapterContent(
    val title: String,
    val text: String,
    val images: List<String> = emptyList(),
)

/**
 * 站方书架的一行。
 *
 * [aid] 是**书 id**（与 `/book/{id}.htm`、本地书架的 bookId 同一套编号）；
 * [bid] 是**书架记录 id**——站点用它来"移出书架"（`bookcase.php?delid=<bid>`）。
 * 两者不相等，混用会移错/移不掉，所以都要保留。
 */
@Immutable
data class BookcaseItem(
    val aid: Int,
    val name: String,
    val latestName: String? = null,
    val latestCid: String? = null,
    val bid: Int = 0,
)

/** A chapter flattened out of the volume tree, for the reader */
@Immutable
data class FlatChapter(val index: Int, val cid: String, val name: String)

/** 首页 / 标签书单沿用原名称；列表字段与 [BookListInfo] 完全一致。 */
typealias HomeBook = BookListInfo

/** A homepage section (block title + its books) */
@Immutable
data class HomeSection(val title: String, val books: List<HomeBook>)
