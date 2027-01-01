package com.hoshino.wenku8reader.ui.explore

import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.Text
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
import com.hoshino.wenku8reader.ui.common.coverImageRequest
import com.hoshino.wenku8reader.ui.components.BookListCard
import com.hoshino.wenku8reader.ui.components.ExpressiveEmptyState
import com.hoshino.wenku8reader.ui.components.ExpressiveLoadingIndicator

/**
 * 探索页「推荐」页签正文：区块标题 + 纵向大卡片列表，并保留封面预取。
 * 每个区块最多展示 10 本；卡片直接作为 LazyColumn 项，避免嵌套无界纵向列表。
 */
@Composable
internal fun HomeBody(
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
            var index = 1 // 0 是「今日书库」标题行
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
                                        )
                                    )
                                }
                            }
                        }
                    }
                }
            }
    }

    when {
        ui.homeLoading && ui.sections.isEmpty() ->
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                ExpressiveLoadingIndicator()
            }

        ui.homeError != null && ui.sections.isEmpty() -> ExpressiveEmptyState(
            title = stringResource(
                R.string.home_error,
                ui.homeError.asString(LocalContext.current),
            ),
            icon = Icons.Filled.Refresh,
            shape = MaterialShapes.Boom,
            error = true,
            actionLabel = stringResource(R.string.action_retry),
            onAction = onRefresh,
            modifier = Modifier.fillMaxSize(),
        )

        ui.sections.isEmpty() -> ExpressiveEmptyState(
            title = stringResource(R.string.home_empty),
            shape = MaterialShapes.Cookie9Sided,
            modifier = Modifier.fillMaxSize(),
        )

        else -> LazyColumn(
            Modifier.fillMaxSize(),
            state = listState,
        ) {
            item(key = "subtitle") {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(start = 20.dp, end = 8.dp, top = 4.dp, bottom = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        stringResource(R.string.home_subtitle),
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.titleLarge,
                    )
                    IconButton(onClick = onRefresh) {
                        Icon(Icons.Filled.Refresh, contentDescription = stringResource(R.string.action_refresh))
                    }
                }
            }
            ui.sections.forEachIndexed { sectionIndex, section ->
                item(
                    key = "section_${sectionIndex}_${section.title}",
                    contentType = "section_header",
                ) {
                    Text(
                        section.title,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(start = 20.dp, top = 14.dp, bottom = 4.dp),
                    )
                }
                val books = section.books.take(10)
                items(
                    items = books,
                    key = { "book_${sectionIndex}_${it.id}" },
                    contentType = { "book_card" },
                ) { book ->
                    BookListCard(
                        book = book,
                        onClick = { onOpenBook(book.id) },
                    )
                }
            }
            item(key = "tail") { Spacer(Modifier.height(24.dp)) }
        }
    }
}
