package com.hoshino.wenku8reader.ui.explore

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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.hoshino.wenku8reader.R
import com.hoshino.wenku8reader.data.HomeBook
import com.hoshino.wenku8reader.ui.components.BookListCard
import com.hoshino.wenku8reader.ui.components.BookListCardPlaceholder
import com.hoshino.wenku8reader.ui.components.ExpressiveEmptyState
import com.hoshino.wenku8reader.ui.components.ExpressiveLoadingIndicator

/**
 * 探索页「标签」页签正文。
 *
 * 标签预览仍在该行进入可见区域时才请求；每类书的预览改为与全应用一致的纵向大卡片。
 */
@Composable
internal fun TagsBody(
    ui: ExploreUiState,
    onOpenBook: (Int) -> Unit,
    onOpenTag: (String) -> Unit,
    onLoadTagPreview: (String) -> Unit,
    onRetryTagPreview: (String) -> Unit,
    onRetryTags: () -> Unit,
) {
    when {
        ui.tagsLoading && ui.tags.isEmpty() -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            ExpressiveLoadingIndicator()
        }

        ui.tagsError != null -> ExpressiveEmptyState(
            title = ui.tagsError.asString(LocalContext.current),
            shape = MaterialShapes.Boom,
            error = true,
            actionLabel = stringResource(R.string.action_retry),
            onAction = onRetryTags,
            modifier = Modifier.fillMaxSize(),
        )

        ui.tags.isEmpty() -> ExpressiveEmptyState(
            title = stringResource(R.string.explore_tags_empty),
            shape = MaterialShapes.SoftBurst,
            modifier = Modifier.fillMaxSize(),
        )

        else -> LazyColumn(Modifier.fillMaxSize()) {
            items(ui.tags, key = { "tag_$it" }) { tag ->
                TagRow(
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
            item(key = "tail") { Spacer(Modifier.height(24.dp)) }
        }
    }
}

@Composable
private fun TagRow(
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
    // 行进入组合 = 滚动到可见区域：这时才发起该标签的预览请求
    LaunchedEffect(tag, generation) { onLoadTagPreview(tag) }

    Column(Modifier.fillMaxWidth()) {
        Row(
            Modifier
                .fillMaxWidth()
                .clickable { onOpenTag(tag) }
                .padding(horizontal = 20.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                tag,
                style = MaterialTheme.typography.titleSmall,
                modifier = Modifier.weight(1f),
            )
            Text(
                stringResource(R.string.explore_tag_all),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
            )
            Icon(
                Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
            )
        }
        when {
            books.isNotEmpty() -> Column(Modifier.fillMaxWidth()) {
                books.forEach { book ->
                    BookListCard(
                        book = book,
                        onClick = { onOpenBook(book.id) },
                    )
                }
            }

            loading -> BookListCardPlaceholder()

            failed -> Text(
                text = stringResource(R.string.explore_tag_preview_failed),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onRetryPreview)
                    .padding(start = 20.dp, top = 2.dp, bottom = 10.dp),
            )

            else -> Unit
        }
    }
}
