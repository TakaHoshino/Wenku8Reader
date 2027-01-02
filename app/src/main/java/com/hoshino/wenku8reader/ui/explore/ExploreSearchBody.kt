package com.hoshino.wenku8reader.ui.explore

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.hoshino.wenku8reader.R
import com.hoshino.wenku8reader.ui.components.BookListCard
import com.hoshino.wenku8reader.ui.components.BookListGridSkeleton
import com.hoshino.wenku8reader.ui.components.BookListSkeleton
import com.hoshino.wenku8reader.ui.components.ExpressiveEmptyState
import com.hoshino.wenku8reader.ui.navigation.isPadWidth

/** 独立搜索页正文：结果统一使用纵向书籍大卡片；Pad 宽屏双列网格。 */
@Composable
internal fun SearchBody(
    ui: ExploreUiState,
    onOpenBook: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val pad = isPadWidth()
    when {
        // 搜索中：直接铺「书籍卡片」骨架（而不是转圈），结果回来后一张张落位
        ui.searching -> if (pad) {
            BookListGridSkeleton(modifier.fillMaxSize())
        } else {
            BookListSkeleton(modifier.fillMaxSize(), count = 4)
        }

        ui.searchError != null -> Text(
            ui.searchError.asString(context),
            modifier = modifier.padding(16.dp),
            color = MaterialTheme.colorScheme.error,
        )

        ui.results.isNotEmpty() -> if (pad) {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 380.dp),
                modifier = modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                gridItems(ui.results, key = { it.id }) { result ->
                    BookListCard(
                        book = result,
                        onClick = { onOpenBook(result.id) },
                        outerHorizontalPadding = 8.dp,
                    )
                }
                item(key = "tail", span = { GridItemSpan(maxLineSpan) }) { Spacer(Modifier.height(24.dp)) }
            }
        } else {
            LazyColumn(modifier.fillMaxSize()) {
                items(ui.results, key = { it.id }) { result ->
                    BookListCard(
                        book = result,
                        onClick = { onOpenBook(result.id) },
                    )
                }
                item(key = "tail") { Spacer(Modifier.height(24.dp)) }
            }
        }

        else -> ExpressiveEmptyState(
            title = stringResource(R.string.search_press_to_search),
            icon = Icons.Filled.Search,
            shape = MaterialShapes.PuffyDiamond,
            modifier = modifier.fillMaxSize(),
        )
    }
}
