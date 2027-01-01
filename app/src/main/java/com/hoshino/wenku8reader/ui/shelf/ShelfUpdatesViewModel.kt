package com.hoshino.wenku8reader.ui.shelf

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hoshino.wenku8reader.data.BookListInfo
import com.hoshino.wenku8reader.data.ShelfUpdateStamp
import com.hoshino.wenku8reader.data.Wenku8Client
import com.hoshino.wenku8reader.data.formatBookDate
import com.hoshino.wenku8reader.data.local.LibraryBook
import com.hoshino.wenku8reader.data.local.LibraryStore
import com.hoshino.wenku8reader.data.local.ShelfUpdateStore
import com.hoshino.wenku8reader.data.updateDay
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** 两次自动检查的最小间隔：App API 串行限流（每本 1.5~2s），不能每次回到前台都全量扫。 */
private const val AUTO_CHECK_INTERVAL_MS = 6 * 60 * 60 * 1000L

/**
 * 书架更新通知：扫描本地书架（多书架开启时即全部书架，[LibraryStore] 本就整库返回）
 * 中每本书的最后更新日期，与持久化的 [ShelfUpdateStamp] 按日期比较，产生红点与「最近更新」列表。
 *
 * 网络走 App API 官方通道（串行 + 1.5~2s 随机延迟），一本书一次请求；
 * 每本书查完立即落盘，中途被杀进度也不丢。自动检查 6 小时去抖，通知页可手动刷新。
 */
class ShelfUpdatesViewModel(
    private val libraryStore: LibraryStore,
    private val store: ShelfUpdateStore,
    private val client: Wenku8Client,
) : ViewModel() {

    /** 通知页的一行：书目 + 最新更新日 + 最新章节标题（可得时）+ 未读标记。 */
    data class Entry(
        val book: BookListInfo,
        val latestDay: String,
        val latestTitle: String,
        val unread: Boolean,
    )

    data class UiState(
        val checking: Boolean = false,
        val checkedCount: Int = 0,
        val totalCount: Int = 0,
        val bookCount: Int = 0,
        val entries: List<Entry> = emptyList(),
        val unreadCount: Int = 0,
        /** 本轮检查存在失败的请求（网络异常或脏数据），页面给出弱提示但不阻塞。 */
        val failed: Boolean = false,
    )

    private val _ui = MutableStateFlow(UiState())
    val ui: StateFlow<UiState> = _ui.asStateFlow()

    private var books: List<LibraryBook> = emptyList()
    private var stamps: MutableMap<Int, ShelfUpdateStamp> = mutableMapOf()
    private var checkJob: Job? = null

    init {
        stamps.putAll(store.loadStamps())
        rebuild()
        viewModelScope.launch {
            libraryStore.observeAll().collect { loaded ->
                books = loaded
                seedBaselines(loaded)
                rebuild()
            }
        }
        // 启动按去抖窗口决定是否自动检查（VM 是容器级单例，回到前台也会再触发）
        onForeground()
    }

    /** 回到前台时按需自动检查：距上次全量检查超过 [AUTO_CHECK_INTERVAL_MS] 才发起。 */
    fun onForeground() {
        if (System.currentTimeMillis() - store.lastCheckAt() < AUTO_CHECK_INTERVAL_MS) return
        check(manual = false)
    }

    /** 手动刷新：重新读一遍书架并强制全量检查。 */
    fun refresh() {
        viewModelScope.launch {
            books = libraryStore.all()
            seedBaselines(books)
            rebuild()
            check(manual = true)
        }
    }

    /** 打开通知页时调用：红点清零，「最近更新」列表保留。 */
    fun markSeen() {
        var changed = false
        stamps.replaceAll { _, stamp ->
            if (stamp.unread) {
                changed = true
                stamp.markSeen()
            } else {
                stamp
            }
        }
        if (changed) {
            store.saveStamps(stamps)
            rebuild()
        }
    }

    private fun check(manual: Boolean) {
        if (checkJob?.isActive == true) return
        checkJob = viewModelScope.launch {
            val snapshot = books
            _ui.update {
                it.copy(
                    checking = true,
                    checkedCount = 0,
                    totalCount = snapshot.size,
                    bookCount = snapshot.size,
                    failed = false,
                )
            }
            if (snapshot.isEmpty()) {
                store.setLastCheckAt(System.currentTimeMillis())
                _ui.update { it.copy(checking = false) }
                return@launch
            }
            var failures = 0
            snapshot.forEachIndexed { index, book ->
                val remote = try {
                    client.currentBookUpdate(book.book.id)
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (_: Exception) {
                    null
                }
                val day = updateDay(remote)
                if (remote == null || day == null) {
                    failures++
                } else {
                    var next = (stamps[book.book.id] ?: ShelfUpdateStamp()).record(day)
                    // 判定为有更新（或首次记录后已有更新）才补一次目录请求拿最新章节标题，
                    // 没更新的书不做额外请求
                    if (next.recentlyUpdated && next.latestTitle.isBlank()) {
                        val head = try {
                            client.currentBookChapterHead(book.book.id)
                        } catch (cancelled: CancellationException) {
                            throw cancelled
                        } catch (_: Exception) {
                            null
                        }
                        val cid = head?.cid?.trim()?.toLongOrNull() ?: 0L
                        if (cid > 0) next = next.withTitle(head?.name.orEmpty())
                    }
                    stamps[book.book.id] = next
                    // 逐本落盘：几百本的扫描可能持续数分钟，被杀也不丢已查到的结果
                    store.saveStamps(stamps)
                    rebuild()
                }
                _ui.update { it.copy(checkedCount = index + 1) }
            }
            store.setLastCheckAt(System.currentTimeMillis())
            _ui.update { it.copy(checking = false, failed = failures > 0) }
        }
    }

    /** 新入架的书用本地元数据日期种基线：远程一旦比它新，立即判为"有更新"。 */
    private fun seedBaselines(loaded: List<LibraryBook>) {
        var changed = false
        loaded.forEach { book ->
            val current = stamps[book.book.id] ?: ShelfUpdateStamp()
            val seeded = current.seedBaseline(updateDay(book.book.lastUpdate))
            if (seeded != current) {
                stamps[book.book.id] = seeded
                changed = true
            }
        }
        if (changed) store.saveStamps(stamps)
    }

    private fun rebuild() {
        val byId = books.associateBy { it.book.id }
        val entries = stamps.mapNotNull { (id, stamp) ->
            val book = byId[id]?.book ?: return@mapNotNull null
            if (!stamp.recentlyUpdated) return@mapNotNull null
            Entry(
                book = BookListInfo(
                    id = book.id,
                    name = book.title,
                    coverUrl = book.coverUrl,
                    author = book.author,
                    status = book.status,
                    lastUpdate = formatBookDate(stamp.latest),
                    wordCount = book.wordCount,
                    description = book.description,
                ),
                latestDay = stamp.latest,
                latestTitle = stamp.latestTitle,
                unread = stamp.unread,
            )
        }.sortedByDescending { it.latestDay }
        // 红点按**全部在架书籍**的未读印章统计，而不是只数列表项：
        // 正常流程里 unread ⟹ latest > baseline（必然在列表中），
        // 但本地元数据被详情页刷新过等边界下红点不能漏报。
        val unreadCount = stamps.count { (id, stamp) -> id in byId && stamp.unread }
        // bookCount 同样要在 rebuild 里维护：6h 去抖窗口内不会发起检查，
        // 但书架变化（装后首启、加书/删书）必须立刻反映到空态判断上
        _ui.update {
            it.copy(
                entries = entries,
                unreadCount = unreadCount,
                bookCount = books.size,
                totalCount = if (it.checking) maxOf(it.totalCount, books.size) else 0,
            )
        }
    }
}
