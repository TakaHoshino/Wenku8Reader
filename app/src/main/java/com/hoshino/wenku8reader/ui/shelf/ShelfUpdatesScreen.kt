package com.hoshino.wenku8reader.ui.shelf

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.NewReleases
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.hoshino.wenku8reader.R
import com.hoshino.wenku8reader.ui.components.BookListCard
import com.hoshino.wenku8reader.ui.components.BookListGridSkeleton
import com.hoshino.wenku8reader.ui.components.BookListSkeleton
import com.hoshino.wenku8reader.ui.components.ExpressiveEmptyState
import com.hoshino.wenku8reader.ui.components.ExpressiveScaffold
import com.hoshino.wenku8reader.ui.components.ExpressiveTopAppBar
import com.hoshino.wenku8reader.ui.miuix.MiuixBookListCard
import com.hoshino.wenku8reader.ui.miuix.MiuixBookListGridSkeleton
import com.hoshino.wenku8reader.ui.miuix.MiuixBookListSkeleton
import com.hoshino.wenku8reader.ui.miuix.MiuixEmptyState
import com.hoshino.wenku8reader.ui.miuix.MiuixIconButton
import com.hoshino.wenku8reader.ui.miuix.MiuixSubPage
import com.hoshino.wenku8reader.ui.navigation.isPadWidth
import com.hoshino.wenku8reader.ui.theme.isMiuixStyle
import top.yukonga.miuix.kmp.basic.Text as MiuixText
import top.yukonga.miuix.kmp.theme.MiuixTheme
import com.hoshino.wenku8reader.ui.navigation.PadListContentWidth

/** 红点数字上限：超过显示 99+，可读性优先。 */
private const val BADGE_MAX = 99

/** 红点底色：HyperOS 通知角标红。 */
private val BadgeRed = Color(0xFFE53935)

/**
 * 顶栏通知按钮：未读数 > 0 时显示带数字的红点。两种风格共用入口，
 * 放在探索页右上角（下载按钮右侧）。
 */
@Composable
fun ShelfUpdateButton(
    unreadCount: Int,
    contentDescription: String,
    onClick: () -> Unit,
) {
    if (isMiuixStyle()) {
        Box(modifier = Modifier.size(48.dp), contentAlignment = Alignment.Center) {
            MiuixIconButton(
                icon = Icons.Filled.Notifications,
                contentDescription = contentDescription,
                onClick = onClick,
            )
            if (unreadCount > 0) {
                UpdateBadge(
                    count = unreadCount,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .offset(x = (-4).dp, y = 4.dp),
                )
            }
        }
    } else {
        IconButton(onClick = onClick) {
            BadgedBox(
                badge = {
                    if (unreadCount > 0) {
                        Badge { Text(badgeLabel(unreadCount)) }
                    }
                },
            ) {
                Icon(
                    Icons.Filled.Notifications,
                    contentDescription = contentDescription,
                )
            }
        }
    }
}

private fun badgeLabel(count: Int): String =
    if (count > BADGE_MAX) "$BADGE_MAX+" else count.toString()

/** 红点（MIUIX）：miuix 没有现成 Badge，用角标红 + 小号白字自绘。 */
@Composable
private fun UpdateBadge(count: Int, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .background(BadgeRed, RoundedCornerShape(9.dp))
            .padding(horizontal = 4.dp, vertical = 1.dp),
        contentAlignment = Alignment.Center,
    ) {
        MiuixText(
            text = badgeLabel(count),
            style = MiuixTheme.textStyles.footnote1,
            color = Color.White,
        )
    }
}

/**
 * 书架更新通知页。入口是探索页右上角的通知按钮：
 * 展示书架内最近更新的小说（多书架开启时即全部书架），进入即把红点清零。
 */
@Composable
fun ShelfUpdatesScreen(
    onBack: () -> Unit,
    onOpenBook: (Int) -> Unit,
    vm: ShelfUpdatesViewModel,
) {
    val ui by vm.ui.collectAsStateWithLifecycle()
    // 进入页面即视为"已读"：红点清零，但列表仍然保留（最近更新不消失）
    LaunchedEffect(ui.unreadCount) {
        if (ui.unreadCount > 0) vm.markSeen()
    }
    if (isMiuixStyle()) {
        MiuixShelfUpdatesContent(ui, onBack, vm::refresh, onOpenBook)
    } else {
        MaterialShelfUpdatesContent(ui, onBack, vm::refresh, onOpenBook)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MaterialShelfUpdatesContent(
    ui: ShelfUpdatesViewModel.UiState,
    onBack: () -> Unit,
    onRefresh: () -> Unit,
    onOpenBook: (Int) -> Unit,
) {
    val updatesScrollBehavior = com.hoshino.wenku8reader.ui.components.rememberExpressiveScrollBehavior()
    ExpressiveScaffold(
        topBar = {
            com.hoshino.wenku8reader.ui.components.ExpressiveLargeTopAppBar(
                title = stringResource(R.string.shelf_updates_title),
                scrollBehavior = updatesScrollBehavior,
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.action_back),
                        )
                    }
                },
                actions = {
                    IconButton(onClick = onRefresh, enabled = !ui.checking) {
                        Icon(
                            Icons.Filled.Refresh,
                            contentDescription = stringResource(R.string.action_refresh),
                        )
                    }
                },
                windowInsets = WindowInsets.safeDrawing.only(
                    WindowInsetsSides.Top + WindowInsetsSides.Horizontal,
                ),
            )
        },
        contentWindowInsets = WindowInsets.safeDrawing.only(
            WindowInsetsSides.Top + WindowInsetsSides.Horizontal,
        ),
        contentMaxWidth = PadListContentWidth,
    ) { inner ->
        UpdatesList(
            ui = ui,
            modifier = Modifier
                .fillMaxSize()
                .padding(inner)
                .nestedScroll(updatesScrollBehavior.nestedScrollConnection),
            onOpenBook = onOpenBook,
        )
    }
}

@Composable
private fun MiuixShelfUpdatesContent(
    ui: ShelfUpdatesViewModel.UiState,
    onBack: () -> Unit,
    onRefresh: () -> Unit,
    onOpenBook: (Int) -> Unit,
) {
    MiuixSubPage(
        title = stringResource(R.string.shelf_updates_title),
        onBack = onBack,
        actions = {
            MiuixIconButton(
                icon = Icons.Filled.Refresh,
                contentDescription = stringResource(R.string.action_refresh),
                onClick = onRefresh,
            )
        },
    ) { inner ->
        UpdatesList(
            ui = ui,
            modifier = Modifier.fillMaxSize().padding(inner),
            onOpenBook = onOpenBook,
        )
    }
}

/** 两种风格共用的正文状态机：加载中 / 空态 / 检查进度 / 列表，卡片按风格各自实现。 */
@Composable
private fun UpdatesList(
    ui: ShelfUpdatesViewModel.UiState,
    modifier: Modifier = Modifier,
    onOpenBook: (Int) -> Unit,
) {
    val emptyIcon = Icons.AutoMirrored.Filled.MenuBook
    val pad = isPadWidth()
    when {
        ui.checking && ui.entries.isEmpty() -> when {
            pad && isMiuixStyle() -> MiuixBookListGridSkeleton(modifier)
            pad -> BookListGridSkeleton(modifier)
            isMiuixStyle() -> MiuixBookListSkeleton(modifier, count = 3)
            else -> BookListSkeleton(modifier, count = 3)
        }

        ui.bookCount == 0 -> UpdatesEmpty(
            title = stringResource(R.string.shelf_updates_empty_shelf),
            icon = emptyIcon,
            modifier = modifier,
        )

        ui.entries.isEmpty() -> Column(modifier) {
            CheckingHint(ui)
            UpdatesEmpty(
                title = stringResource(R.string.shelf_updates_empty),
                icon = emptyIcon,
                modifier = Modifier.fillMaxSize(),
            )
        }

        else -> if (pad) {
            // Pad 宽屏：双列网格，检查进度提示与尾部留白跨整行
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 380.dp),
                modifier = modifier,
                contentPadding = PaddingValues(horizontal = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                gridItems(ui.entries, key = { it.book.id }) { entry ->
                    val footer: (@Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit)? =
                        entry.latestTitle.takeIf { it.isNotBlank() }?.let { title ->
                            {
                                UpdateChapterFooter(title)
                            }
                        }
                    if (isMiuixStyle()) {
                        MiuixBookListCard(
                            book = entry.book,
                            onClick = { onOpenBook(entry.book.id) },
                            footer = footer,
                            modifier = Modifier.padding(horizontal = 8.dp),
                        )
                    } else {
                        BookListCard(
                            book = entry.book,
                            onClick = { onOpenBook(entry.book.id) },
                            footer = footer,
                            outerHorizontalPadding = 8.dp,
                        )
                    }
                }
                item(key = "hint", span = { GridItemSpan(maxLineSpan) }) { CheckingHint(ui, padded = true) }
                item(key = "tail", span = { GridItemSpan(maxLineSpan) }) { Spacer(Modifier.height(24.dp)) }
            }
        } else {
            LazyColumn(modifier = modifier) {
                items(ui.entries, key = { it.book.id }) { entry ->
                    val footer: (@Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit)? =
                        entry.latestTitle.takeIf { it.isNotBlank() }?.let { title ->
                            {
                                UpdateChapterFooter(title)
                            }
                        }
                    if (isMiuixStyle()) {
                        MiuixBookListCard(
                            book = entry.book,
                            onClick = { onOpenBook(entry.book.id) },
                            footer = footer,
                            // 卡片自身不带横向外边距，这里补齐 16dp（与 Material 版卡片对齐）
                            modifier = Modifier.padding(horizontal = 16.dp),
                        )
                    } else {
                        BookListCard(
                            book = entry.book,
                            onClick = { onOpenBook(entry.book.id) },
                            footer = footer,
                        )
                    }
                }
                item(key = "hint") { CheckingHint(ui, padded = true) }
                item(key = "tail") { Spacer(Modifier.height(24.dp)) }
            }
        }
    }
}

/** 卡片底部的强调行：主题色 + 加粗，突出这次更新到的章节标题。 */
@Composable
private fun UpdateChapterFooter(title: String) {
    val label = stringResource(R.string.shelf_updates_new_chapter, title)
    if (isMiuixStyle()) {
        androidx.compose.foundation.layout.Row(
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                Icons.Filled.NewReleases,
                contentDescription = null,
                tint = MiuixTheme.colorScheme.primary,
                modifier = Modifier.size(16.dp),
            )
            Spacer(Modifier.width(5.dp))
            MiuixText(
                text = label,
                style = MiuixTheme.textStyles.footnote1,
                color = MiuixTheme.colorScheme.primary,
            )
        }
    } else {
        androidx.compose.foundation.layout.Row(
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                Icons.Filled.NewReleases,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(16.dp),
            )
            Spacer(Modifier.width(5.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary,
            )
        }
    }
}

/** 检查进行中 / 失败的弱提示（列表底部或空态上方）。 */
@Composable
private fun CheckingHint(ui: ShelfUpdatesViewModel.UiState, padded: Boolean = false) {
    val label = when {
        ui.checking && ui.totalCount > 0 ->
            stringResource(R.string.shelf_updates_checking, ui.checkedCount, ui.totalCount)

        ui.failed -> stringResource(R.string.shelf_updates_check_failed)
        else -> return
    }
    val base = Modifier.fillMaxWidth()
    val modifier = if (padded) base.padding(vertical = 8.dp) else base
    if (isMiuixStyle()) {
        MiuixText(
            text = label,
            style = MiuixTheme.textStyles.footnote1,
            color = MiuixTheme.colorScheme.onSurfaceSecondary,
            modifier = modifier,
            textAlign = TextAlign.Center,
        )
    } else {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = modifier,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun UpdatesEmpty(
    title: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
) {
    if (isMiuixStyle()) {
        MiuixEmptyState(title = title, icon = icon, modifier = modifier)
    } else {
        ExpressiveEmptyState(title = title, icon = icon, modifier = modifier)
    }
}
