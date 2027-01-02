package com.hoshino.wenku8reader.ui.explore

import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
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
import com.hoshino.wenku8reader.ui.components.ExpressiveEmptyState
import com.hoshino.wenku8reader.ui.components.SkeletonBlock
import com.hoshino.wenku8reader.ui.components.SkeletonHost
import com.hoshino.wenku8reader.ui.miuix.LocalFloatingBarInset
import com.hoshino.wenku8reader.ui.navigation.PadCoverCardWidth
import com.hoshino.wenku8reader.ui.navigation.PadCoverHeight
import com.hoshino.wenku8reader.ui.navigation.PadCoverWidth
import com.hoshino.wenku8reader.ui.navigation.isPadWidth

/**
 * 探索页「标签」页签正文。
 *
 * 加载策略（2026-09 调整）：标签清单来自内置常量（秒回），**每个标签的书籍预览在
 * 该行进入可见区域时才请求**（[LaunchedEffect] + LazyColumn 的按需组合）。
 * 原实现一进标签页就把 50 个标签全部抓一遍：请求量是用户实际浏览量的十几倍，
 * 且全部要过站点约 600ms/次的全局节流，首屏常常等十几秒。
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
        ui.tagsLoading && ui.tags.isEmpty() -> TagsSkeleton()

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

        else -> SkeletonHost(enabled = ui.loadingTags.isNotEmpty()) {
            LazyColumn(Modifier.fillMaxSize()) {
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
                item { Spacer(Modifier.height(24.dp + LocalFloatingBarInset.current)) }
            }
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
                // 同屏最多几行可见：用普通 clickable（波纹由全局 LocalIndication 提供）
                .clickable { onOpenTag(tag) }
                .padding(horizontal = 20.dp, vertical = 4.dp),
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
            books.isNotEmpty() -> LazyRow(
                Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 16.dp),
            ) {
                items(books, key = { it.id }) { b ->
                    HomeCoverCard(b, onOpenBook)
                }
            }

            loading -> CoverPlaceholderRow()

            // 加载失败：明确提示 + 点击重试（以前与"没有书"无法区分，且不会重试）
            failed -> Text(
                text = stringResource(R.string.explore_tag_preview_failed),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onRetryPreview)
                    .padding(start = 20.dp, top = 2.dp, bottom = 10.dp),
            )

            // 已加载但没有书：只保留可点击的分类标题（可进入"查看全部"）
            else -> Unit
        }
    }
}

/** 预览加载中的占位：尺寸与 [HomeCoverCard] 一致（封面 + 两行书名），闪光扫过、加载完成后布局不跳动。 */
@Composable
private fun CoverPlaceholderRow() {
    val pad = isPadWidth()
    val cardWidth = if (pad) PadCoverCardWidth else 112.dp
    val coverWidth = if (pad) PadCoverWidth else 104.dp
    val coverHeight = if (pad) PadCoverHeight else 146.dp
    val count = if (pad) 8 else 6
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
    ) {
        repeat(count) {
            Column(
                Modifier.width(cardWidth).padding(4.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                SkeletonBlock(height = coverHeight, width = coverWidth, shape = RoundedCornerShape(12.dp))
                Spacer(Modifier.height(8.dp))
                SkeletonBlock(height = 11.dp, width = 84.dp)
                Spacer(Modifier.height(5.dp))
                SkeletonBlock(height = 11.dp, width = 58.dp)
            }
        }
    }
}

/** 标签清单加载中的骨架：分类标题 + 一排封面占位，重复若干行铺满首屏。 */
@Composable
private fun TagsSkeleton() {
    SkeletonHost {
        Column(Modifier.fillMaxSize()) {
            repeat(3) {
                SkeletonBlock(
                    height = 16.dp,
                    width = 64.dp,
                    modifier = Modifier.padding(start = 20.dp, top = 12.dp, bottom = 6.dp),
                )
                CoverPlaceholderRow()
            }
        }
    }
}
