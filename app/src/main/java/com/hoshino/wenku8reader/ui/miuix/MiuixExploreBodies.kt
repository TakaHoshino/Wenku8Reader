package com.hoshino.wenku8reader.ui.miuix

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.Coil
import com.hoshino.wenku8reader.R
import com.hoshino.wenku8reader.data.HomeBook
import com.hoshino.wenku8reader.data.HomeSection
import com.hoshino.wenku8reader.ui.common.coverImageRequest
import com.hoshino.wenku8reader.ui.explore.ExploreUiState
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
    val context = LocalContext.current
    val density = LocalDensity.current
    val imageLoader = remember { Coil.imageLoader(context) }
    val sectionStarts = remember(ui.sections) {
        buildList {
            var index = 1
            ui.sections.forEach { section ->
                add(index)
                index += 1 + section.books.take(10).size
            }
        }
    }
    LaunchedEffect(ui.sections, sectionStarts) {
        snapshotFlow { listState.firstVisibleItemIndex }
            .collect { index ->
                val sectionIndex = sectionStarts.indexOfLast { it <= index }
                if (sectionIndex >= 0) {
                    ui.sections.drop(sectionIndex + 1).take(2).forEach { section ->
                        section.books.forEach { book ->
                            book.coverUrl?.let { url ->
                                runCatching {
                                    imageLoader.enqueue(
                                        coverImageRequest(
                                            context = context,
                                            url = url,
                                            widthPx = with(density) { 96.dp.roundToPx() },
                                            heightPx = with(density) { 144.dp.roundToPx() },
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
        ui.homeLoading && ui.sections.isEmpty() -> MiuixLoading(Modifier.fillMaxSize())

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
                ui.sections.forEachIndexed { sectionIndex, section ->
                    item(
                        key = "section_${sectionIndex}_${section.title}",
                        contentType = "section_header",
                    ) {
                        MiuixHomeSectionHeader(section)
                    }
                    val books = section.books.take(10)
                    items(
                        items = books,
                        key = { "book_${sectionIndex}_${it.id}" },
                        contentType = { "book_card" },
                    ) { book ->
                        MiuixBookListCard(
                            book = book,
                            onClick = { onOpenBook(book.id) },
                        )
                    }
                }
                item(key = "tail") { Spacer(Modifier.height(24.dp + LocalFloatingBarInset.current)) }
            }
            VerticalScrollBar(
                adapter = rememberScrollBarAdapter(listState),
                modifier = Modifier.align(Alignment.CenterEnd),
            )
        }
    }
}

@Composable
internal fun MiuixHomeSectionHeader(section: HomeSection) {
    Text(
        text = section.title,
        style = MiuixTheme.textStyles.title4,
        color = MiuixTheme.colorScheme.onBackground,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.padding(start = 16.dp, top = 14.dp, bottom = 6.dp),
    )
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
        ui.tagsLoading && ui.tags.isEmpty() -> MiuixLoading(Modifier.fillMaxSize())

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
    books: List<HomeBook>,
    loading: Boolean,
    failed: Boolean,
    generation: Int,
    onLoadTagPreview: (String) -> Unit,
    onRetryPreview: () -> Unit,
    onOpenBook: (Int) -> Unit,
    onOpenTag: (String) -> Unit,
) {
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
            books.isNotEmpty() -> Column(Modifier.fillMaxWidth()) {
                books.forEach { book ->
                    MiuixBookListCard(
                        book = book,
                        onClick = { onOpenBook(book.id) },
                    )
                }
            }

            loading -> MiuixBookListCardPlaceholder()

            failed -> Text(
                text = stringResource(R.string.explore_tag_preview_failed),
                style = MiuixTheme.textStyles.footnote1,
                color = MiuixTheme.colorScheme.error,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onRetryPreview)
                    .padding(start = 16.dp, top = 2.dp, bottom = 10.dp),
            )

            else -> Unit
        }
    }
}

// ------------------------------------------------------------------ //
// 搜索结果页正文
// ------------------------------------------------------------------ //

@Composable
internal fun MiuixSearchBody(ui: ExploreUiState, onOpenBook: (Int) -> Unit) {
    when {
        ui.searching -> MiuixLoading(Modifier.fillMaxSize())

        ui.searchError != null -> Text(
            text = ui.searchError.asString(LocalContext.current),
            style = MiuixTheme.textStyles.body1,
            color = MiuixTheme.colorScheme.error,
            modifier = Modifier.padding(16.dp),
        )

        ui.results.isNotEmpty() -> LazyColumn(Modifier.fillMaxSize()) {
            items(ui.results, key = { it.id }) { result ->
                MiuixBookListCard(
                    book = result,
                    onClick = { onOpenBook(result.id) },
                )
            }
            item(key = "tail") { Spacer(Modifier.height(24.dp + LocalFloatingBarInset.current)) }
        }

        else -> MiuixEmptyState(
            title = stringResource(R.string.search_press_to_search),
            icon = Icons.Filled.Search,
            modifier = Modifier.fillMaxSize(),
        )
    }
}
