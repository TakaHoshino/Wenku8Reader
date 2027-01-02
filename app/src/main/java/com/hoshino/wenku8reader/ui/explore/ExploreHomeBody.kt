package com.hoshino.wenku8reader.ui.explore

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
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
import com.hoshino.wenku8reader.data.HomeSection
import com.hoshino.wenku8reader.ui.common.coverImageRequest
import com.hoshino.wenku8reader.ui.components.ExpressiveEmptyState
import com.hoshino.wenku8reader.ui.components.SkeletonBlock
import com.hoshino.wenku8reader.ui.components.SkeletonHost
import com.hoshino.wenku8reader.ui.components.TonalCard
import com.hoshino.wenku8reader.ui.miuix.LocalFloatingBarInset
import com.hoshino.wenku8reader.ui.navigation.PadCoverCardWidth
import com.hoshino.wenku8reader.ui.navigation.PadCoverHeight
import com.hoshino.wenku8reader.ui.navigation.PadCoverWidth
import com.hoshino.wenku8reader.ui.navigation.isPadWidth

/**
 * 探索页「推荐」页签正文（从 `ExploreScreen.kt` 拆出，见评估报告 2.5-3）。
 * 含区块列表 + 封面预取逻辑；`ExploreScreen.kt` 只保留页面入口与组合。
 */
@Composable
internal fun HomeBody(
    ui: ExploreUiState,
    onOpenBook: (Int) -> Unit,
    onRefresh: () -> Unit,
) {
    val listState = rememberLazyListState()
    // 参考 LightNovelReader：滚动时预取下一个区块的封面，进入视口时图片已就绪，
    // 避免「区块组合 + 图片解码」在同一帧爆发导致的卡顿。
    val context = LocalContext.current
    val density = LocalDensity.current
    val imageLoader = remember { Coil.imageLoader(context) }
    val prefetchWidth = if (isPadWidth()) PadCoverWidth else 104.dp
    val prefetchHeight = if (isPadWidth()) PadCoverHeight else 146.dp
    LaunchedEffect(ui.sections) {
        snapshotFlow { listState.firstVisibleItemIndex }
            .collect { idx ->
                // 首项是「今日书库」标题行（index 0），其后为区块
                val sectionIdx = idx - 1
                if (sectionIdx in 0 until ui.sections.lastIndex) {
                    ui.sections.drop(sectionIdx + 1).take(2).forEach { section ->
                        section.books.forEach { b ->
                            b.coverUrl?.let { url ->
                                runCatching {
                                    imageLoader.enqueue(
                                        // 与 [rememberCoverRequest] 共用同一构建器：
                                        // 防盗链 Referer 只出自 Wenku8Hosts.IMAGE_REFERER 一处
                                        coverImageRequest(
                                            context = context,
                                            url = url,
                                            widthPx = with(density) { prefetchWidth.roundToPx() },
                                            heightPx = with(density) { prefetchHeight.roundToPx() },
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
        ui.homeLoading && ui.sections.isEmpty() -> HomeSkeleton()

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
            item {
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
            items(ui.sections, key = { it.title }, contentType = { "section" }) { section ->
                HomeSectionBlock(section, onOpenBook)
            }
            item { Spacer(Modifier.height(24.dp + LocalFloatingBarInset.current)) }
        }
    }
}

/**
 * 推荐页首屏骨架屏：与真实布局同构（「今日书库」标题 + 3 个「分类标题 + 4 张封面卡」区块），
 * 加载完成后内容落位不发生跳动；内部所有占位块共用一条闪光动效。
 */
@Composable
private fun HomeSkeleton() {
    // 与真实卡片同构：Pad 宽屏卡片更大、一行铺更多占位（超出屏幕的部分由屏幕边界裁掉）
    val pad = isPadWidth()
    val cardWidth = if (pad) PadCoverCardWidth else 112.dp
    val coverWidth = if (pad) PadCoverWidth else 104.dp
    val coverHeight = if (pad) PadCoverHeight else 146.dp
    val count = if (pad) 8 else 6
    SkeletonHost {
        Column(Modifier.fillMaxSize()) {
            SkeletonBlock(
                height = 22.dp,
                width = 96.dp,
                modifier = Modifier.padding(start = 20.dp, top = 10.dp, bottom = 6.dp),
            )
            repeat(3) {
                Column(Modifier.fillMaxWidth()) {
                    SkeletonBlock(
                        height = 16.dp,
                        width = 56.dp,
                        modifier = Modifier.padding(start = 20.dp, top = 14.dp, bottom = 6.dp),
                    )
                    Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
                        repeat(count) {
                            Column(
                                Modifier.width(cardWidth).padding(4.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                SkeletonBlock(
                                    height = coverHeight,
                                    width = coverWidth,
                                    shape = RoundedCornerShape(12.dp),
                                )
                                Spacer(Modifier.height(8.dp))
                                SkeletonBlock(height = 11.dp, width = 84.dp)
                                Spacer(Modifier.height(5.dp))
                                SkeletonBlock(height = 11.dp, width = 58.dp)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeSectionBlock(section: HomeSection, onOpenBook: (Int) -> Unit) {
    Column(Modifier.fillMaxWidth()) {
        Text(
            section.title,
            style = MaterialTheme.typography.titleMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(start = 20.dp, top = 12.dp, bottom = 4.dp),
        )
        if (section.books.any { it.coverUrl != null }) {
            // 每个栏目最多 10 本；LazyRow 仍只组合视口附近的封面。
            LazyRow(
                Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 16.dp),
            ) {
                items(section.books.take(10), key = { it.id }) { b ->
                    HomeCoverCard(b, onOpenBook)
                }
            }
        } else {
            // 纯文字榜单：surfaceBright 卡片
            TonalCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
            ) {
                Column(Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) {
                    section.books.take(10).forEachIndexed { i, b ->
                        Row(
                            Modifier
                                .fillMaxWidth()
                                // 榜单每行一条、同屏最多 10 条：用普通 clickable 替代
                                // pressClickable，避免为每行常驻 pressed 状态与动画
                                .clickable { onOpenBook(b.id) }
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                "${i + 1}",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.width(28.dp),
                            )
                            Text(
                                b.name,
                                style = MaterialTheme.typography.bodyMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            }
        }
    }
}
