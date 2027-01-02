package com.hoshino.wenku8reader.ui.miuix

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.Coil
import com.hoshino.wenku8reader.R
import com.hoshino.wenku8reader.data.HomeSection
import com.hoshino.wenku8reader.ui.common.CoverImage
import com.hoshino.wenku8reader.ui.common.coverImageRequest
import com.hoshino.wenku8reader.ui.components.SkeletonBlock
import com.hoshino.wenku8reader.ui.components.SkeletonHost
import com.hoshino.wenku8reader.ui.explore.ExploreUiState
import com.hoshino.wenku8reader.ui.navigation.PadCoverCardWidth
import com.hoshino.wenku8reader.ui.navigation.PadCoverHeight
import com.hoshino.wenku8reader.ui.navigation.PadCoverWidth
import com.hoshino.wenku8reader.ui.navigation.isPadWidth
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.VerticalScrollBar
import top.yukonga.miuix.kmp.basic.rememberScrollBarAdapter
import top.yukonga.miuix.kmp.theme.MiuixTheme

// ------------------------------------------------------------------ //
// 推荐页签
// ------------------------------------------------------------------ //

@Composable
internal fun MiuixHomeBody(
    ui: ExploreUiState,
    onOpenBook: (Int) -> Unit,
    onRefresh: () -> Unit,
) {
    val listState = rememberLazyListState()
    // 与 Material 版相同的封面预取：滚动时提前解码下面两个区块的封面，
    // 避免「区块组合 + 图片解码」挤在同一帧。
    val context = LocalContext.current
    val density = LocalDensity.current
    val imageLoader = remember { Coil.imageLoader(context) }
    val prefetchWidth = if (isPadWidth()) PadCoverWidth else 104.dp
    val prefetchHeight = if (isPadWidth()) PadCoverHeight else 146.dp
    LaunchedEffect(ui.sections) {
        snapshotFlow { listState.firstVisibleItemIndex }
            .collect { index ->
                val sectionIdx = index - 1
                if (sectionIdx in 0 until ui.sections.lastIndex) {
                    ui.sections.drop(sectionIdx + 1).take(2).forEach { section ->
                        section.books.forEach { book ->
                            book.coverUrl?.let { url ->
                                runCatching {
                                    imageLoader.enqueue(
                                        coverImageRequest(
                                            context = context,
                                            url = url,
                                            widthPx = with(density) { prefetchWidth.roundToPx() },
                                            heightPx = with(density) { prefetchHeight.roundToPx() },
                                        ),
                                    )
                                }
                            }
                        }
                    }
                }
            }
    }

    when {
        ui.homeLoading && ui.sections.isEmpty() -> MiuixHomeSkeleton()

        ui.homeError != null && ui.sections.isEmpty() -> MiuixEmptyState(
            title = stringResource(
                R.string.home_error,
                ui.homeError.asString(LocalContext.current),
            ),
            error = true,
            icon = Icons.Filled.Refresh,
            actionText = stringResource(R.string.action_retry),
            onAction = onRefresh,
            modifier = Modifier.fillMaxSize(),
        )

        ui.sections.isEmpty() -> MiuixEmptyState(
            title = stringResource(R.string.home_empty),
            icon = Icons.AutoMirrored.Filled.MenuBook,
            modifier = Modifier.fillMaxSize(),
        )

        else -> Box(Modifier.fillMaxSize()) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                state = listState,
            ) {
                item(key = "subtitle") {
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .padding(start = 16.dp, end = 8.dp, top = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = stringResource(R.string.home_subtitle),
                            style = MiuixTheme.textStyles.subtitle,
                            color = MiuixTheme.colorScheme.onBackground,
                            modifier = Modifier.weight(1f),
                        )
                        MiuixIconButton(
                            icon = Icons.Filled.Refresh,
                            contentDescription = stringResource(R.string.action_refresh),
                            onClick = onRefresh,
                        )
                    }
                }
                items(ui.sections, key = { it.title }, contentType = { "section" }) { section ->
                    MiuixHomeSectionBlock(section = section, onOpenBook = onOpenBook)
                }
                item(key = "tail") { Spacer(Modifier.height(24.dp + LocalFloatingBarInset.current)) }
            }
            // 长列表右侧的 miuix 滚动条（与目录页、书单页一致）
            VerticalScrollBar(
                adapter = rememberScrollBarAdapter(listState),
                modifier = Modifier.align(Alignment.CenterEnd),
            )
        }
    }
}

@Composable
internal fun MiuixHomeSectionBlock(section: HomeSection, onOpenBook: (Int) -> Unit) {
    Column(Modifier.fillMaxWidth()) {
        Text(
            text = section.title,
            style = MiuixTheme.textStyles.title4,
            color = MiuixTheme.colorScheme.onBackground,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(start = 16.dp, top = 14.dp, bottom = 6.dp),
        )
        if (section.books.any { it.coverUrl != null }) {
            LazyRow(
                Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 16.dp),
            ) {
                items(section.books.take(10), key = { it.id }) { book ->
                    MiuixCoverCard(book, onOpenBook)
                }
            }
        } else {
            // 纯文字榜单：miuix 卡片 + 序号列表
            MiuixRankCard(section = section, onOpenBook = onOpenBook)
        }
    }
}

/** 文字榜单卡片：序号 + 书名，整行可点。 */
@Composable
internal fun MiuixRankCard(section: HomeSection, onOpenBook: (Int) -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        cornerRadius = 16.dp,
        insideMargin = PaddingValues(vertical = 4.dp),
        colors = CardDefaults.defaultColors(
            color = MiuixTheme.colorScheme.surfaceContainer,
            contentColor = MiuixTheme.colorScheme.onSurfaceContainer,
        ),
    ) {
        Column(Modifier.padding(horizontal = 16.dp)) {
            section.books.take(10).forEachIndexed { index, book ->
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clickable { onOpenBook(book.id) }
                        .padding(vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "${index + 1}",
                        style = MiuixTheme.textStyles.body1,
                        color = MiuixTheme.colorScheme.primary,
                        modifier = Modifier.width(28.dp),
                    )
                    Text(
                        text = book.name,
                        style = MiuixTheme.textStyles.body1,
                        color = MiuixTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

// ------------------------------------------------------------------ //
// 标签页签
// ------------------------------------------------------------------ //

@Composable
internal fun MiuixTagsBody(
    ui: ExploreUiState,
    onOpenBook: (Int) -> Unit,
    onOpenTag: (String) -> Unit,
    onLoadTagPreview: (String) -> Unit,
    onRetryTagPreview: (String) -> Unit,
    onRetryTags: () -> Unit,
) {
    when {
        ui.tagsLoading && ui.tags.isEmpty() -> MiuixTagsSkeleton()

        ui.tagsError != null -> MiuixEmptyState(
            title = ui.tagsError.asString(LocalContext.current),
            error = true,
            icon = Icons.Filled.Refresh,
            actionText = stringResource(R.string.action_retry),
            onAction = onRetryTags,
            modifier = Modifier.fillMaxSize(),
        )

        ui.tags.isEmpty() -> MiuixEmptyState(
            title = stringResource(R.string.explore_tags_empty),
            icon = Icons.AutoMirrored.Filled.MenuBook,
            modifier = Modifier.fillMaxSize(),
        )

        else -> {
            val listState = rememberLazyListState()
            Box(Modifier.fillMaxSize()) {
                SkeletonHost(enabled = ui.loadingTags.isNotEmpty()) {
                    LazyColumn(Modifier.fillMaxSize(), state = listState) {
                        items(ui.tags, key = { "tag_$it" }) { tag ->
                            MiuixTagRow(
                                tag = tag,
                                books = ui.tagBooks[tag].orEmpty(),
                                loading = tag in ui.loadingTags,
                                failed = tag in ui.tagPreviewErrors,
                                generation = ui.tagsGeneration,
                                onLoadTagPreview = onLoadTagPreview,
                                onRetryPreview = { onRetryTagPreview(tag) },
                                onOpenBook = onOpenBook,
                                onOpenTag = onOpenTag,
                            )
                        }
                        item(key = "tail") {
                            Spacer(Modifier.height(24.dp + LocalFloatingBarInset.current))
                        }
                    }
                }
                VerticalScrollBar(
                    adapter = rememberScrollBarAdapter(listState),
                    modifier = Modifier.align(Alignment.CenterEnd),
                )
            }
        }
    }
}

@Composable
internal fun MiuixTagRow(
    tag: String,
    books: List<com.hoshino.wenku8reader.data.HomeBook>,
    loading: Boolean,
    failed: Boolean,
    generation: Int,
    onLoadTagPreview: (String) -> Unit,
    onRetryPreview: () -> Unit,
    onOpenBook: (Int) -> Unit,
    onOpenTag: (String) -> Unit,
) {
    // 行进入组合 = 滚动到可见区域：这时才发起该标签的预览请求（与 Material 版同策略）
    LaunchedEffect(tag, generation) { onLoadTagPreview(tag) }

    Column(Modifier.fillMaxWidth()) {
        Row(
            Modifier
                .fillMaxWidth()
                .clickable { onOpenTag(tag) }
                .padding(horizontal = 16.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = tag,
                style = MiuixTheme.textStyles.title4,
                color = MiuixTheme.colorScheme.onBackground,
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = stringResource(R.string.explore_tag_all),
                style = MiuixTheme.textStyles.footnote1,
                color = MiuixTheme.colorScheme.primary,
            )
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = MiuixTheme.colorScheme.primary,
            )
        }
        when {
            books.isNotEmpty() -> LazyRow(
                Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 16.dp),
            ) {
                items(books, key = { it.id }) { book ->
                    MiuixCoverCard(book, onOpenBook)
                }
            }

            loading -> MiuixCoverPlaceholderRow()

            // 加载失败：给一条明确的可点重试（以前与"没有书"长得一样，只能干等）
            failed -> Text(
                text = stringResource(R.string.explore_tag_preview_failed),
                style = MiuixTheme.textStyles.footnote1,
                color = MiuixTheme.colorScheme.error,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onRetryPreview)
                    .padding(start = 16.dp, top = 2.dp, bottom = 10.dp),
            )

            // 已加载但没有书：只保留可点击的分类标题（可进入"查看全部"）
            else -> Unit
        }
    }
}

/** 预览加载中的占位：尺寸与 [MiuixCoverCard] 一致（封面 + 两行书名），占位块带闪光动效。 */
@Composable
internal fun MiuixCoverPlaceholderRow() {
    val count = if (isPadWidth()) 8 else 6
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
    ) {
        repeat(count) { MiuixCoverPlaceholder() }
    }
}

/** 单张封面卡片占位（封面 + 两行书名），[MiuixHomeSkeleton] 与标签预览行共用。 */
@Composable
private fun MiuixCoverPlaceholder() {
    val pad = isPadWidth()
    Column(
        Modifier.width(if (pad) PadCoverCardWidth else 112.dp).padding(4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        SkeletonBlock(
            height = if (pad) PadCoverHeight else 146.dp,
            width = if (pad) PadCoverWidth else 104.dp,
            shape = RoundedCornerShape(12.dp),
        )
        Spacer(Modifier.height(8.dp))
        SkeletonBlock(height = 11.dp, width = 84.dp)
        Spacer(Modifier.height(5.dp))
        SkeletonBlock(height = 11.dp, width = 58.dp)
    }
}

/** 推荐页首屏骨架：与真实布局同构（「今日书库」标题 + 分类标题 + 横向封面行）。 */
@Composable
private fun MiuixHomeSkeleton() {
    val count = if (isPadWidth()) 8 else 6
    SkeletonHost {
        Column(Modifier.fillMaxSize()) {
            SkeletonBlock(
                height = 22.dp,
                width = 96.dp,
                modifier = Modifier.padding(start = 16.dp, top = 10.dp, bottom = 6.dp),
            )
            repeat(3) {
                Column(Modifier.fillMaxWidth()) {
                    SkeletonBlock(
                        height = 18.dp,
                        width = 60.dp,
                        modifier = Modifier.padding(start = 16.dp, top = 14.dp, bottom = 6.dp),
                    )
                    Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
                        // Pad 宽屏封面更大、一行铺更多占位；超出的部分由屏幕边界裁掉
                        repeat(count) { MiuixCoverPlaceholder() }
                    }
                }
            }
        }
    }
}

/** 标签清单加载中的骨架：分类标题 + 一排封面占位，重复若干行铺满首屏。 */
@Composable
private fun MiuixTagsSkeleton() {
    SkeletonHost {
        Column(Modifier.fillMaxSize()) {
            repeat(3) {
                SkeletonBlock(
                    height = 18.dp,
                    width = 64.dp,
                    modifier = Modifier.padding(start = 16.dp, top = 12.dp, bottom = 6.dp),
                )
                MiuixCoverPlaceholderRow()
            }
        }
    }
}


// ------------------------------------------------------------------ //
// 搜索结果页正文
// ------------------------------------------------------------------ //

@Composable
internal fun MiuixSearchBody(ui: ExploreUiState, onOpenBook: (Int) -> Unit) {
    val pad = isPadWidth()
    when {
        // 搜索中：铺「书籍卡片」骨架，结果回来后逐张落位
        ui.searching -> if (pad) {
            MiuixBookListGridSkeleton(Modifier.fillMaxSize())
        } else {
            MiuixBookListSkeleton(Modifier.fillMaxSize(), count = 4)
        }

        ui.searchError != null -> Text(
            text = ui.searchError.asString(LocalContext.current),
            style = MiuixTheme.textStyles.body1,
            color = MiuixTheme.colorScheme.error,
            modifier = Modifier.padding(16.dp),
        )

        ui.results.isNotEmpty() -> if (pad) {
            // Pad 宽屏：双列网格（与书架/标签书单一致）
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 380.dp),
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                gridItems(ui.results, key = { it.id }) { result ->
                    MiuixBookListCard(
                        book = result,
                        onClick = { onOpenBook(result.id) },
                    )
                }
                item(key = "tail", span = { GridItemSpan(maxLineSpan) }) {
                    Spacer(Modifier.height(24.dp + LocalFloatingBarInset.current))
                }
            }
        } else {
            LazyColumn(
                Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp),
            ) {
                items(ui.results, key = { it.id }) { result ->
                    MiuixBookListCard(
                        book = result,
                        onClick = { onOpenBook(result.id) },
                    )
                }
                item(key = "tail") { Spacer(Modifier.height(24.dp + LocalFloatingBarInset.current)) }
            }
        }

        else -> MiuixEmptyState(
            title = stringResource(R.string.search_press_to_search),
            icon = Icons.Filled.Search,
            modifier = Modifier.fillMaxSize(),
        )
    }
}

// ------------------------------------------------------------------ //
// 共用小件
// ------------------------------------------------------------------ //

/** 封面卡片：104×146 封面 + 两行书名（HyperOS 书城的卡片形态）；Pad 宽屏放大到 132×184。 */
@Composable
internal fun MiuixCoverCard(
    book: com.hoshino.wenku8reader.data.HomeBook,
    onOpenBook: (Int) -> Unit,
) {
    val pad = isPadWidth()
    Column(
        Modifier
            .width(if (pad) PadCoverCardWidth else 112.dp)
            .padding(4.dp)
            .clickable { onOpenBook(book.id) },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        CoverImage(
            url = book.coverUrl,
            width = if (pad) PadCoverWidth else 104.dp,
            height = if (pad) PadCoverHeight else 146.dp,
            contentDescription = book.name,
            cornerRadius = 12.dp,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = book.name,
            style = MiuixTheme.textStyles.footnote2,
            color = MiuixTheme.colorScheme.onSurface,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
        )
    }
}
