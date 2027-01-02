package com.hoshino.wenku8reader.ui.author

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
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

/** 作者书籍列表页：展示该作者全部作品，统一使用纵向书籍卡片。 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AuthorBooksScreen(
    authorName: String,
    onBack: () -> Unit,
    onOpenBook: (Int) -> Unit,
    vm: AuthorBooksViewModel = viewModel(factory = AppViewModelProvider.Factory),
) {
    val ui by vm.ui.collectAsStateWithLifecycle()
    val scrollBehavior = rememberExpressiveScrollBehavior()

    ExpressiveScaffold(
        topBar = {
            ExpressiveLargeTopAppBar(
                title = stringResource(R.string.author_books_title, authorName),
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.action_back))
                    }
                },
                windowInsets = WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal),
                scrollBehavior = scrollBehavior,
            )
        },
        contentWindowInsets = WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal),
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

            ui.books.isEmpty() -> ExpressiveEmptyState(
                title = ui.error?.asString(LocalContext.current)
                    ?: stringResource(R.string.author_books_empty),
                error = ui.error != null,
                shape = MaterialShapes.SoftBurst,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(inner),
            )

            else -> if (pad) {
                // Pad 宽屏：双列网格，「共 N 本」标题与尾部留白跨整行
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 380.dp),
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(inner)
                        .nestedScroll(scrollBehavior.nestedScrollConnection),
                    contentPadding = PaddingValues(horizontal = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    item(key = "header", span = { GridItemSpan(maxLineSpan) }) {
                        Text(
                            text = stringResource(R.string.author_books_count, ui.books.size),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(start = 20.dp, top = 8.dp, bottom = 4.dp),
                        )
                    }
                    gridItems(ui.books, key = { it.id }) { book ->
                        BookListCard(
                            book = book,
                            onClick = { onOpenBook(book.id) },
                            outerHorizontalPadding = 8.dp,
                        )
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
                    item(key = "header") {
                        Text(
                            text = stringResource(R.string.author_books_count, ui.books.size),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(start = 20.dp, top = 8.dp, bottom = 4.dp),
                        )
                    }
                    items(ui.books, key = { it.id }) { book ->
                        BookListCard(
                            book = book,
                            onClick = { onOpenBook(book.id) },
                        )
                    }
                    item(key = "tail") { Spacer(Modifier.height(24.dp)) }
                }
            }
        }
    }
}
