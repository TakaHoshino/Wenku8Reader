package com.hoshino.wenku8reader.ui.explore

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.hoshino.wenku8reader.R
import com.hoshino.wenku8reader.ui.AppViewModelProvider
import com.hoshino.wenku8reader.ui.components.BookListCard
import com.hoshino.wenku8reader.ui.components.BookListGridSkeleton
import com.hoshino.wenku8reader.ui.components.BookListSkeleton
import com.hoshino.wenku8reader.ui.components.ExpressiveEmptyState
import com.hoshino.wenku8reader.ui.components.ExpressiveLargeTopAppBar
import com.hoshino.wenku8reader.ui.components.ExpressiveLoadingIndicator
import com.hoshino.wenku8reader.ui.components.ExpressiveScaffold
import com.hoshino.wenku8reader.ui.components.rememberExpressiveScrollBehavior
import com.hoshino.wenku8reader.ui.navigation.PadListContentWidth
import com.hoshino.wenku8reader.ui.navigation.isPadWidth

/** 标签书单页：Expressive Flexible 大顶栏（返回）+ 统一书籍卡片 + 分页加载全部。 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TagBooksScreen(
    onBack: () -> Unit,
    onOpenBook: (Int) -> Unit,
    vm: TagBooksViewModel = viewModel(factory = AppViewModelProvider.Factory),
) {
    val ui by vm.ui.collectAsStateWithLifecycle()
    val scrollBehavior = rememberExpressiveScrollBehavior()

    ExpressiveScaffold(
        topBar = {
            ExpressiveLargeTopAppBar(
                title = vm.tag,
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.action_back),
                        )
                    }
                },
                windowInsets = WindowInsets.safeDrawing.only(
                    WindowInsetsSides.Top + WindowInsetsSides.Horizontal,
                ),
                scrollBehavior = scrollBehavior,
            )
        },
        contentWindowInsets = WindowInsets.safeDrawing.only(
            WindowInsetsSides.Top + WindowInsetsSides.Horizontal,
        ),
        contentMaxWidth = PadListContentWidth,
    ) { inner ->
        val pad = isPadWidth()
        when {
            ui.loading -> if (pad) {
                BookListGridSkeleton(
                    Modifier
                        .fillMaxSize()
                        .padding(inner),
                )
            } else {
                BookListSkeleton(
                    Modifier
                        .fillMaxSize()
                        .padding(inner),
                )
            }

            ui.error != null && ui.books.isEmpty() -> ExpressiveEmptyState(
                title = ui.error?.asString(LocalContext.current) ?: "",
                icon = Icons.AutoMirrored.Filled.MenuBook,
                shape = MaterialShapes.SoftBurst,
                error = true,
                actionLabel = stringResource(R.string.action_retry),
                onAction = { vm.load() },
                modifier = Modifier
                    .fillMaxSize()
                    .padding(inner),
            )

            ui.books.isEmpty() -> ExpressiveEmptyState(
                title = stringResource(R.string.home_empty),
                icon = Icons.AutoMirrored.Filled.MenuBook,
                shape = MaterialShapes.SoftBurst,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(inner),
            )

            else -> {
                // 「加载更多」按钮在单列 / 双列两个分支里复用同一份 composable
                val loadMore: (@Composable () -> Unit)? = if (ui.hasMore) ({
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (ui.loadingMore) {
                            ExpressiveLoadingIndicator(size = 32.dp)
                        } else {
                            Text(
                                stringResource(R.string.tag_books_load_more, ui.books.size),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable(enabled = !ui.loading) { vm.loadMore() }
                                    .padding(horizontal = 16.dp, vertical = 8.dp),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }
                }) else null

                if (pad) {
                    // Pad 宽屏：与书架一致的双列网格，「加载更多」跨整行
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(minSize = 380.dp),
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(inner)
                            .nestedScroll(scrollBehavior.nestedScrollConnection),
                        contentPadding = PaddingValues(horizontal = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        gridItems(ui.books, key = { it.id }) { book ->
                            BookListCard(
                                book = book,
                                onClick = { onOpenBook(book.id) },
                                outerHorizontalPadding = 8.dp,
                            )
                        }
                        if (loadMore != null) {
                            item(key = "load_more", span = { GridItemSpan(maxLineSpan) }) { loadMore() }
                        }
                        item(key = "tail", span = { GridItemSpan(maxLineSpan) }) { Spacer(Modifier.height(24.dp)) }
                    }
                } else {
                    LazyColumn(
                        Modifier
                            .fillMaxSize()
                            .padding(inner)
                            .nestedScroll(scrollBehavior.nestedScrollConnection),
                    ) {
                        items(ui.books, key = { it.id }) { book ->
                            BookListCard(
                                book = book,
                                onClick = { onOpenBook(book.id) },
                            )
                        }
                        if (loadMore != null) {
                            item(key = "load_more") { loadMore() }
                        }
                        item(key = "tail") { Spacer(Modifier.height(24.dp)) }
                    }
                }
            }
        }
    }
}
