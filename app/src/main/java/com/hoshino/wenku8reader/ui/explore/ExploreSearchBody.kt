package com.hoshino.wenku8reader.ui.explore

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.hoshino.wenku8reader.R
import com.hoshino.wenku8reader.ui.components.BookListCard
import com.hoshino.wenku8reader.ui.components.ExpressiveEmptyState
import com.hoshino.wenku8reader.ui.components.ExpressiveLoadingIndicator

/** 独立搜索页正文：结果统一使用纵向书籍大卡片。 */
@Composable
internal fun SearchBody(
    ui: ExploreUiState,
    onOpenBook: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    when {
        ui.searching -> Box(
            modifier.fillMaxSize(),
            contentAlignment = Alignment.Center,
        ) { ExpressiveLoadingIndicator() }

        ui.searchError != null -> Text(
            ui.searchError.asString(context),
            modifier = modifier.padding(16.dp),
            color = MaterialTheme.colorScheme.error,
        )

        ui.results.isNotEmpty() -> LazyColumn(modifier.fillMaxSize()) {
            items(ui.results, key = { it.id }) { result ->
                BookListCard(
                    book = result,
                    onClick = { onOpenBook(result.id) },
                )
            }
            item(key = "tail") { Spacer(Modifier.height(24.dp)) }
        }

        else -> ExpressiveEmptyState(
            title = stringResource(R.string.search_press_to_search),
            icon = Icons.Filled.Search,
            shape = MaterialShapes.PuffyDiamond,
            modifier = modifier.fillMaxSize(),
        )
    }
}
