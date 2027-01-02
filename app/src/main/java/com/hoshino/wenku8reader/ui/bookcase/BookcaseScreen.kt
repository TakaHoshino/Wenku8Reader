package com.hoshino.wenku8reader.ui.bookcase

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.automirrored.filled.LibraryBooks
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Download
import com.hoshino.wenku8reader.ui.components.rememberExpressiveScrollBehavior
import com.hoshino.wenku8reader.ui.components.ExpressiveLargeTopAppBar
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.IosShare
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Checkbox
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.RadioButton
import androidx.compose.material3.SplitButtonDefaults
import androidx.compose.material3.SplitButtonLayout
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.hoshino.wenku8reader.R
import com.hoshino.wenku8reader.data.BookListInfo
import com.hoshino.wenku8reader.data.local.WENKU8_SHELF
import com.hoshino.wenku8reader.ui.AppViewModelProvider
import com.hoshino.wenku8reader.ui.common.readTextFromUri
import com.hoshino.wenku8reader.ui.common.saveTextToUri
import com.hoshino.wenku8reader.ui.components.BookListCard
import com.hoshino.wenku8reader.ui.components.BookListGridSkeleton
import com.hoshino.wenku8reader.ui.components.ExpressiveEmptyState
import com.hoshino.wenku8reader.ui.components.BookListSkeleton
import com.hoshino.wenku8reader.ui.navigation.isPadWidth
import com.hoshino.wenku8reader.ui.components.ExpressiveScaffold
import com.hoshino.wenku8reader.ui.components.ExpressiveTopAppBar
import com.hoshino.wenku8reader.ui.miuix.LocalFloatingBarInset
import com.hoshino.wenku8reader.ui.shelf.ShelfPickerDialog
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.launch

/**
 * 书架页（主 Tab）。参考 SukiSU-Ultra：折叠大顶栏 + surfaceBright 卡片列表，
 * 排序 / 刷新收纳进顶栏操作区。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BookcasePage(
    onOpenBook: (Int) -> Unit,
    onOpenDownloads: () -> Unit,
    onOpenStats: () -> Unit,
    onOpenShelfManage: () -> Unit,
    vm: BookcaseViewModel = viewModel(factory = AppViewModelProvider.Factory),
) {
    val ui by vm.ui.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var pendingImportText by remember { mutableStateOf<String?>(null) }
    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json"),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val saved = saveTextToUri(context, vm.exportShelfConfig(), uri)
            Toast.makeText(
                context,
                context.getString(
                    if (saved) R.string.bookcase_export_success
                    else R.string.bookcase_export_failed,
                ),
                Toast.LENGTH_SHORT,
            ).show()
        }
    }
    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        val text = readTextFromUri(context, uri)
        if (text == null) {
            Toast.makeText(
                context,
                context.getString(R.string.bookcase_import_read_failed),
                Toast.LENGTH_SHORT,
            ).show()
        } else {
            pendingImportText = text
        }
    }
    // 导出/导入合并为一个"书架备份"入口：点开先选动作
    var showBackupDialog by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) { vm.load() }

    // 长按卡片 → 选择目标书架（多书架开启时才有入口）
    var movingEntry by remember { mutableStateOf<BookcaseEntry?>(null) }
    // 长按站方条目 → 从网站书架移出（与本地归属是两套独立状态）
    var removingSiteEntry by remember { mutableStateOf<BookcaseEntry?>(null) }

    // 静态顶栏（64dp）：去掉折叠顶栏的逐帧布局级联，滚动更顺滑
    val bookcaseScrollBehavior = rememberExpressiveScrollBehavior()
    ExpressiveScaffold(
        topBar = {
            ExpressiveLargeTopAppBar(
                title = stringResource(R.string.bookcase_title),
                scrollBehavior = bookcaseScrollBehavior,
                actions = {
                    // 顶栏同步收纳：高频「刷新」+「阅读统计」独立入口，其余进 ⋮ 菜单
                    IconButton(onClick = { vm.load() }) {
                        Icon(Icons.Filled.Refresh, contentDescription = stringResource(R.string.action_refresh))
                    }
                    IconButton(onClick = onOpenStats) {
                        Icon(Icons.Filled.BarChart, contentDescription = stringResource(R.string.action_stats))
                    }
                    var moreMenu by remember { mutableStateOf(false) }
                    Box {
                        IconButton(onClick = { moreMenu = true }) {
                            Icon(Icons.Filled.MoreVert, contentDescription = stringResource(R.string.action_more))
                        }
                        DropdownMenu(expanded = moreMenu, onDismissRequest = { moreMenu = false }) {
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.bookcase_backup_shelves)) },
                                onClick = {
                                    moreMenu = false
                                    showBackupDialog = true
                                },
                            )
                            if (ui.multiShelfEnabled) {
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.bookcase_manage_shelves)) },
                                    onClick = {
                                        moreMenu = false
                                        onOpenShelfManage()
                                    },
                                )
                            }
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.action_downloads)) },
                                onClick = {
                                    moreMenu = false
                                    onOpenDownloads()
                                },
                            )
                        }
                    }
                },
                windowInsets = WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal),
            )
        },
        contentWindowInsets = WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal),
    ) { inner ->
        when {
            ui.isLoading && ui.entries.isEmpty() -> if (isPadWidth()) {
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

            ui.error != null && ui.entries.isEmpty() -> ExpressiveEmptyState(
                title = ui.error?.asString(LocalContext.current) ?: "",
                icon = Icons.Filled.Warning,
                shape = MaterialShapes.Boom,
                error = true,
                actionLabel = stringResource(R.string.action_retry),
                onAction = { vm.load() },
                modifier = Modifier
                    .fillMaxSize()
                    .padding(inner),
            )

            // 只有**关闭**多书架且整库为空时才用整屏空态（与上线前一致）。
            // 开启时不能这么做：整屏空态会把顶部的书架切换条一起盖掉，
            // 用户新建一个空书架后就再也切不回去，等于被困住。
            ui.entries.isEmpty() && !ui.multiShelfEnabled -> ExpressiveEmptyState(
                title = stringResource(R.string.bookcase_empty_local),
                icon = Icons.AutoMirrored.Filled.MenuBook,
                shape = MaterialShapes.Cookie9Sided,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(inner),
            )

            // Pad 宽屏：双列卡片网格（列宽自适应，≥3 列时自动增多），避免单行卡片被拉成通栏长条
            else -> if (isPadWidth()) {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 380.dp),
                    modifier = Modifier.nestedScroll(bookcaseScrollBehavior.nestedScrollConnection)
                        .fillMaxSize()
                        .padding(inner),
                    contentPadding = PaddingValues(horizontal = 8.dp),
                ) {
                    if (ui.multiShelfEnabled) {
                        item(key = "shelf_switch", span = { GridItemSpan(maxLineSpan) }) {
                            ShelfSwitcherRow(
                                shelves = ui.shelves,
                                selected = ui.selectedShelf,
                                onSelect = { vm.selectShelf(it) },
                                modifier = Modifier.padding(
                                    start = 8.dp,
                                    end = 8.dp,
                                    top = 4.dp,
                                ),
                            )
                        }
                    }
                    item(key = "sort_bar", span = { GridItemSpan(maxLineSpan) }) {
                        BookcaseSortBar(
                            ui = ui,
                            onSelect = { vm.setSortType(it) },
                            onToggleReverse = { vm.setSortReversed(!ui.sortReversed) },
                            modifier = Modifier.padding(
                                start = 8.dp,
                                end = 8.dp,
                                top = 4.dp,
                                bottom = 8.dp,
                            ),
                        )
                    }
                    if (ui.entries.isEmpty()) {
                        item(key = "shelf_empty", span = { GridItemSpan(maxLineSpan) }) {
                            ExpressiveEmptyState(
                                title = stringResource(
                                    if (ui.siteShelf) R.string.wenku8_shelf_empty
                                    else R.string.bookcase_shelf_empty,
                                ),
                                icon = Icons.AutoMirrored.Filled.MenuBook,
                                shape = MaterialShapes.Cookie9Sided,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(320.dp),
                            )
                        }
                    } else {
                        gridItems(ui.entries, key = { it.bookId }) { entry ->
                            BookcaseCard(
                                entry = entry,
                                onOpenBook = onOpenBook,
                                onLongPress = {
                                    if (ui.siteShelf) removingSiteEntry = entry
                                    else if (ui.multiShelfEnabled) movingEntry = entry
                                },
                                modifier = Modifier.animateItem(),
                                outerHorizontalPadding = 8.dp,
                            )
                        }
                    }
                    item(key = "tail", span = { GridItemSpan(maxLineSpan) }) {
                        Spacer(Modifier.height(24.dp + LocalFloatingBarInset.current))
                    }
                }
            } else {
                LazyColumn(
                    Modifier.nestedScroll(bookcaseScrollBehavior.nestedScrollConnection)
                        .fillMaxSize()
                        .padding(inner),
                ) {
                    if (ui.multiShelfEnabled) {
                        item(key = "shelf_switch") {
                            ShelfSwitcherRow(
                                shelves = ui.shelves,
                                selected = ui.selectedShelf,
                                onSelect = { vm.selectShelf(it) },
                                modifier = Modifier.padding(
                                    start = 16.dp,
                                    end = 16.dp,
                                    top = 4.dp,
                                ),
                            )
                        }
                    }
                    item(key = "sort_bar") {
                        // 排序：M3 Expressive SplitButton —— 主按钮选排序方式，尾随按钮切换正/倒序
                        BookcaseSortBar(
                            ui = ui,
                            onSelect = { vm.setSortType(it) },
                            onToggleReverse = { vm.setSortReversed(!ui.sortReversed) },
                            modifier = Modifier.padding(
                                start = 16.dp,
                                end = 16.dp,
                                top = 4.dp,
                                bottom = 8.dp,
                            ),
                        )
                    }
                    if (ui.entries.isEmpty()) {
                        // 当前书架为空：空态作为**列表的一项**，切换条与排序条仍然可见可用。
                        // 固定高度是必要的——LazyColumn 的项在主轴上没有上界，fillMaxSize 无从生效。
                        item(key = "shelf_empty") {
                            ExpressiveEmptyState(
                                title = stringResource(
                                    if (ui.siteShelf) R.string.wenku8_shelf_empty
                                    else R.string.bookcase_shelf_empty,
                                ),
                                icon = Icons.AutoMirrored.Filled.MenuBook,
                                shape = MaterialShapes.Cookie9Sided,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(320.dp),
                            )
                        }
                    } else {
                        items(ui.entries, key = { it.bookId }) { entry ->
                            BookcaseCard(
                                entry = entry,
                                onOpenBook = onOpenBook,
                                onLongPress = {
                                    // 站方书架：移出网站书架；本地书架：编辑所属书架
                                    if (ui.siteShelf) removingSiteEntry = entry
                                    else if (ui.multiShelfEnabled) movingEntry = entry
                                },
                                modifier = Modifier.animateItem(),
                            )
                        }
                    }
                    item { Spacer(Modifier.height(24.dp + LocalFloatingBarInset.current)) }
                }
            }
        }
    }

    // 书架备份选择：导出 / 导入（合并后的单入口）
    if (showBackupDialog) {
        AlertDialog(
            onDismissRequest = { showBackupDialog = false },
            title = { Text(stringResource(R.string.bookcase_backup_title)) },
            text = {
                Column {
                    BackupOptionRow(stringResource(R.string.bookcase_backup_export)) {
                        showBackupDialog = false
                        val stamp = LocalDateTime.now()
                            .format(DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss"))
                        exportLauncher.launch("wenku8-shelf-$stamp.json")
                    }
                    BackupOptionRow(stringResource(R.string.bookcase_backup_import)) {
                        showBackupDialog = false
                        // */* 兜底：部分文件管理器（HyperOS/模拟器）不给 .json 标 MIME，
                        // 只留 json/text/八进制过滤时导出的文件会灰掉选不中
                        importLauncher.launch(
                            arrayOf(
                                "application/json",
                                "text/plain",
                                "application/octet-stream",
                                "*/*",
                            ),
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showBackupDialog = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
        )
    }

    pendingImportText?.let { text ->
        AlertDialog(
            onDismissRequest = { pendingImportText = null },
            title = { Text(stringResource(R.string.bookcase_import_confirm_title)) },
            text = { Text(stringResource(R.string.bookcase_import_confirm_message)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        pendingImportText = null
                        scope.launch {
                            val result = vm.importShelfConfig(text)
                            Toast.makeText(
                                context,
                                if (result == null) {
                                    context.getString(R.string.bookcase_import_invalid)
                                } else {
                                    context.getString(
                                        R.string.bookcase_import_success,
                                        result.shelvesAdded,
                                        result.booksAdded,
                                        result.booksMerged,
                                    )
                                },
                                Toast.LENGTH_LONG,
                            ).show()
                        }
                    },
                ) { Text(stringResource(R.string.action_confirm)) }
            },
            dismissButton = {
                TextButton(onClick = { pendingImportText = null }) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
        )
    }

    movingEntry?.let { entry ->
        val inSiteShelf = entry.bookId in ui.siteBookIds
        ShelfPickerDialog(
            title = stringResource(R.string.shelf_picker_membership_title),
            // 本地书架写归属；站方书架作为额外一项，勾它会走站点的加入/移出请求
            shelves = ui.localShelves,
            initial = entry.shelves,
            confirmLabel = stringResource(R.string.action_confirm),
            siteShelfName = if (ui.siteShelfAvailable) WENKU8_SHELF else null,
            siteShelfInitial = inSiteShelf,
            onDismiss = { movingEntry = null },
            onConfirm = { result ->
                movingEntry = null
                // 勾选没变就不写库
                if (result.shelves != entry.shelves) vm.setShelves(entry.bookId, result.shelves)
                // 站方那一项真的变了才发请求：勾选没变时点确定不该产生任何网络请求
                if (ui.siteShelfAvailable && result.siteShelf != inSiteShelf) {
                    vm.setSiteShelf(entry.bookId, result.siteShelf)
                }
            },
        )
    }

    removingSiteEntry?.let { entry ->
        AlertDialog(
            onDismissRequest = { removingSiteEntry = null },
            title = { Text(stringResource(R.string.wenku8_shelf_remove)) },
            text = { Text(stringResource(R.string.wenku8_shelf_remove_message, entry.title)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        removingSiteEntry = null
                        vm.removeFromSiteShelf(entry.bookId)
                    },
                ) { Text(stringResource(R.string.wenku8_shelf_remove)) }
            },
            dismissButton = {
                TextButton(onClick = { removingSiteEntry = null }) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
        )
    }
}

/**
 * 书架切换条（Material 版）：FilterChip 横向滚动。
 *
 * 用 FilterChip 而不是 SegmentedButton：书架数量不固定且可能很多，
 * 分段控件在条目变多后会挤成不可读的窄条。
 */
@Composable
private fun ShelfSwitcherRow(
    shelves: List<String>,
    selected: String,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        shelves.forEach { name ->
            FilterChip(
                selected = name == selected,
                onClick = { onSelect(name) },
                label = { Text(name) },
            )
        }
    }
}

@Composable
private fun BookcaseSortBar(
    ui: BookcaseUiState,
    onSelect: (BookcaseSortType) -> Unit,
    onToggleReverse: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var expanded by remember { mutableStateOf(false) }
    Box(modifier) {
        SplitButtonLayout(
            leadingButton = {
                SplitButtonDefaults.TonalLeadingButton(onClick = { expanded = true }) {
                    Icon(
                        Icons.AutoMirrored.Filled.Sort,
                        contentDescription = null,
                        modifier = Modifier.size(SplitButtonDefaults.LeadingIconSize),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(ui.sortType.labelRes), maxLines = 1)
                }
            },
            trailingButton = {
                // 倒序开关：tonal 尾随按钮本身就是 toggle 形态（checked 态由排序状态决定）
                SplitButtonDefaults.TonalTrailingButton(
                    checked = ui.sortReversed && ui.sortType != BookcaseSortType.DEFAULT,
                    enabled = ui.sortType != BookcaseSortType.DEFAULT,
                    onCheckedChange = { onToggleReverse() },
                ) {
                    Icon(
                        Icons.Filled.SwapVert,
                        contentDescription = stringResource(R.string.bookcase_sort_reverse),
                        modifier = Modifier.size(SplitButtonDefaults.TrailingIconSize),
                    )
                }
            },
        )
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            Text(
                stringResource(R.string.bookcase_sort),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .padding(horizontal = 12.dp)
                    .padding(top = 12.dp, bottom = 6.dp),
            )
            BookcaseSortType.entries.forEach { type ->
                DropdownMenuItem(
                    text = {
                        Text(stringResource(type.labelRes), style = MaterialTheme.typography.bodyLarge)
                    },
                    leadingIcon = {
                        RadioButton(
                            selected = ui.sortType == type,
                            onClick = null,
                        )
                    },
                    onClick = {
                        expanded = false
                        onSelect(type)
                    },
                )
            }
            val nonDefault = ui.sortType != BookcaseSortType.DEFAULT
            DropdownMenuItem(
                enabled = nonDefault,
                text = {
                    Text(stringResource(R.string.bookcase_sort_reverse), style = MaterialTheme.typography.bodyLarge)
                },
                leadingIcon = {
                    Checkbox(
                        checked = nonDefault && ui.sortReversed,
                        enabled = nonDefault,
                        onCheckedChange = null,
                    )
                },
                onClick = {
                    if (nonDefault) onToggleReverse()
                },
            )
        }
    }
}

@Composable
private fun BookcaseCard(
    entry: BookcaseEntry,
    onOpenBook: (Int) -> Unit,
    onLongPress: () -> Unit,
    modifier: Modifier = Modifier,
    outerHorizontalPadding: Dp = 16.dp,
) {
    val book = BookListInfo(
        id = entry.bookId,
        name = entry.title,
        coverUrl = entry.coverUrl,
        author = entry.author,
        status = entry.status,
        lastUpdate = entry.lastUpdate,
        wordCount = entry.wordCountText.ifBlank {
            if (entry.wordCount > 0) entry.wordCount.toString() else ""
        },
        description = entry.description,
    )
    BookListCard(
        book = book,
        onClick = { onOpenBook(entry.bookId) },
        onLongClick = onLongPress,
        modifier = modifier,
        outerHorizontalPadding = outerHorizontalPadding,
        footer = if (entry.progressTotal > 0) {
            {
                LinearProgressIndicator(
                    progress = { entry.progress },
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    stringResource(
                        R.string.bookcase_read_chapters,
                        entry.readCount,
                        entry.progressTotal,
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else {
            null
        },
    )
}

/** 备份对话框里的一行选项（导出 / 导入）。 */
@Composable
private fun BackupOptionRow(label: String, onClick: () -> Unit) {
    Text(
        text = label,
        style = MaterialTheme.typography.bodyLarge,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 14.dp),
    )
}
