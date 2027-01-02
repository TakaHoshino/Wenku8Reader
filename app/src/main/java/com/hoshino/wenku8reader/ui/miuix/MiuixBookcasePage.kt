package com.hoshino.wenku8reader.ui.miuix

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.ListPopupColumn
import top.yukonga.miuix.kmp.basic.ListPopupDefaults
import top.yukonga.miuix.kmp.basic.PopupPositionProvider
import top.yukonga.miuix.kmp.overlay.OverlayListPopup
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.filled.LibraryBooks
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.hoshino.wenku8reader.R
import com.hoshino.wenku8reader.data.local.WENKU8_SHELF
import com.hoshino.wenku8reader.ui.AppViewModelProvider
import com.hoshino.wenku8reader.ui.bookcase.BookcaseEntry
import com.hoshino.wenku8reader.ui.bookcase.BookcaseSortType
import com.hoshino.wenku8reader.ui.bookcase.BookcaseViewModel
import com.hoshino.wenku8reader.ui.common.readTextFromUri
import com.hoshino.wenku8reader.ui.common.saveTextToUri
import com.hoshino.wenku8reader.ui.navigation.isPadWidth
import com.hoshino.wenku8reader.data.BookListInfo
import top.yukonga.miuix.kmp.basic.LinearProgressIndicator
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.window.WindowDialog
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.launch

/**
 * MIUIX 书架页（主 Tab）——与 Material 版（`ui/bookcase/BookcaseScreen.kt`）完全独立。
 *
 * 形态照 HyperOS 的列表页：大标题 + 顶栏图标按钮，列表是"每本书一张卡片"，
 * 卡片内用 miuix 的排版与进度条；排序用 miuix 下拉/开关行（放在列表顶部）。
 * 逻辑仍复用 [BookcaseViewModel]（加载、排序、进度），不共用任何 Material 组件。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MiuixBookcasePage(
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

    var movingEntry by remember { mutableStateOf<BookcaseEntry?>(null) }
    // 长按站方条目 → 从网站书架移出（与本地归属是两套独立状态）
    var removingSiteEntry by remember { mutableStateOf<BookcaseEntry?>(null) }

    MiuixPage(
        title = stringResource(R.string.bookcase_title),
        actions = {
            // 顶栏留高频项：刷新 / 统计 / ⋮（HyperOS 顶栏一般不超过 2~3 个图标）
            MiuixIconButton(
                icon = Icons.Filled.Refresh,
                contentDescription = stringResource(R.string.action_refresh),
                onClick = { vm.load() },
            )
            MiuixIconButton(
                icon = Icons.Filled.BarChart,
                contentDescription = stringResource(R.string.action_stats),
                onClick = onOpenStats,
            )
            var showMoreMenu by remember { mutableStateOf(false) }
            Box {
                MiuixIconButton(
                    icon = Icons.Filled.MoreVert,
                    contentDescription = stringResource(R.string.action_more),
                    onClick = { showMoreMenu = true },
                )
                OverlayListPopup(
                    show = showMoreMenu,
                    popupPositionProvider = ListPopupDefaults.dropdownPositionProvider(),
                    alignment = PopupPositionProvider.Align.TopEnd,
                    onDismissRequest = { showMoreMenu = false },
                ) {
                    ListPopupColumn {
                        BasicComponent(
                            title = stringResource(R.string.bookcase_backup_shelves),
                            onClick = {
                                showMoreMenu = false
                                showBackupDialog = true
                            },
                        )
                        if (ui.multiShelfEnabled) {
                            BasicComponent(
                                title = stringResource(R.string.bookcase_manage_shelves),
                                onClick = {
                                    showMoreMenu = false
                                    onOpenShelfManage()
                                },
                            )
                        }
                        BasicComponent(
                            title = stringResource(R.string.action_downloads),
                            onClick = {
                                showMoreMenu = false
                                onOpenDownloads()
                            },
                        )
                    }
                }
            }
        },
    ) { inner ->
        when {
            ui.isLoading && ui.entries.isEmpty() -> if (isPadWidth()) {
                MiuixBookListGridSkeleton(
                    Modifier
                        .fillMaxSize()
                        .padding(inner),
                )
            } else {
                MiuixBookListSkeleton(
                    Modifier
                        .fillMaxSize()
                        .padding(inner),
                )
            }

            ui.error != null && ui.entries.isEmpty() -> MiuixEmptyState(
                title = ui.error?.asString(androidx.compose.ui.platform.LocalContext.current) ?: "",
                error = true,
                icon = Icons.AutoMirrored.Filled.MenuBook,
                actionText = stringResource(R.string.action_retry),
                onAction = { vm.load() },
                modifier = Modifier
                    .fillMaxSize()
                    .padding(inner),
            )

            // 只有**关闭**多书架且整库为空时才用整屏空态（与上线前一致）。
            // 开启时整屏空态会连同顶部的书架切换条一起盖掉，用户新建空书架后就切不回去了。
            ui.entries.isEmpty() && !ui.multiShelfEnabled -> MiuixEmptyState(
                title = stringResource(R.string.bookcase_empty_local),
                icon = Icons.AutoMirrored.Filled.MenuBook,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(inner),
            )

            // Pad 宽屏：双列卡片网格（列宽自适应），避免单行卡片被拉成通栏长条；
            // 排序区收窄成独立控制卡，不再横跨整屏。
            else -> if (isPadWidth()) {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 380.dp),
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(inner),
                    contentPadding = PaddingValues(
                        start = 16.dp,
                        end = 16.dp,
                        top = 4.dp,
                        bottom = 24.dp + LocalFloatingBarInset.current,
                    ),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    if (ui.multiShelfEnabled) {
                        item(key = "shelf_switch", span = { GridItemSpan(maxLineSpan) }) {
                            MiuixShelfSwitcherRow(
                                shelves = ui.shelves,
                                selected = ui.selectedShelf,
                                onSelect = { vm.selectShelf(it) },
                                modifier = Modifier.padding(
                                    start = 4.dp,
                                    end = 4.dp,
                                    bottom = 8.dp,
                                ),
                            )
                        }
                    }
                    item(key = "sort", span = { GridItemSpan(maxLineSpan) }) {
                        MiuixSection(
                            title = stringResource(R.string.bookcase_sort),
                            modifier = Modifier.widthIn(max = 480.dp),
                        ) {
                            MiuixDropdownRow(
                                title = stringResource(R.string.bookcase_sort),
                                icon = Icons.AutoMirrored.Filled.Sort,
                                items = BookcaseSortType.entries.map { stringResource(it.labelRes) },
                                selectedIndex = BookcaseSortType.entries
                                    .indexOf(ui.sortType).coerceAtLeast(0),
                                onSelected = { index ->
                                    vm.setSortType(BookcaseSortType.entries[index])
                                },
                            )
                            MiuixRowDivider()
                            MiuixSwitchRow(
                                title = stringResource(R.string.bookcase_sort_reverse),
                                icon = Icons.Filled.SwapVert,
                                checked = ui.sortReversed,
                                enabled = ui.sortType != BookcaseSortType.DEFAULT,
                                onCheckedChange = { vm.setSortReversed(it) },
                            )
                        }
                    }
                    if (ui.entries.isEmpty()) {
                        item(key = "shelf_empty", span = { GridItemSpan(maxLineSpan) }) {
                            MiuixEmptyState(
                                title = stringResource(
                                    if (ui.siteShelf) R.string.wenku8_shelf_empty
                                    else R.string.bookcase_shelf_empty,
                                ),
                                icon = Icons.AutoMirrored.Filled.MenuBook,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(320.dp),
                            )
                        }
                    } else {
                        gridItems(ui.entries, key = { it.bookId }) { entry ->
                            MiuixBookCard(
                                entry = entry,
                                onOpenBook = onOpenBook,
                                onLongPress = {
                                    if (ui.siteShelf) removingSiteEntry = entry
                                    else if (ui.multiShelfEnabled) movingEntry = entry
                                },
                            )
                        }
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(inner),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(
                        start = 16.dp,
                        end = 16.dp,
                        top = 4.dp,
                        bottom = 24.dp + LocalFloatingBarInset.current,
                    ),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    if (ui.multiShelfEnabled) {
                        item(key = "shelf_switch") {
                            MiuixShelfSwitcherRow(
                                shelves = ui.shelves,
                                selected = ui.selectedShelf,
                                onSelect = { vm.selectShelf(it) },
                                modifier = Modifier.padding(
                                    start = 16.dp,
                                    end = 16.dp,
                                    bottom = 8.dp,
                                ),
                            )
                        }
                    }
                    item(key = "sort") {
                        MiuixSection(title = stringResource(R.string.bookcase_sort)) {
                            MiuixDropdownRow(
                                title = stringResource(R.string.bookcase_sort),
                                icon = Icons.AutoMirrored.Filled.Sort,
                                items = BookcaseSortType.entries.map { stringResource(it.labelRes) },
                                selectedIndex = BookcaseSortType.entries
                                    .indexOf(ui.sortType).coerceAtLeast(0),
                                onSelected = { index ->
                                    vm.setSortType(BookcaseSortType.entries[index])
                                },
                            )
                            MiuixRowDivider()
                            MiuixSwitchRow(
                                title = stringResource(R.string.bookcase_sort_reverse),
                                icon = Icons.Filled.SwapVert,
                                checked = ui.sortReversed,
                                enabled = ui.sortType != BookcaseSortType.DEFAULT,
                                onCheckedChange = { vm.setSortReversed(it) },
                            )
                        }
                    }
                    if (ui.entries.isEmpty()) {
                        // 当前书架为空：空态作为列表的一项，切换条与排序条依然可见可用。
                        // 固定高度是必要的——LazyColumn 的项在主轴上没有上界，fillMaxSize 无从生效。
                        item(key = "shelf_empty") {
                            MiuixEmptyState(
                                title = stringResource(
                                    if (ui.siteShelf) R.string.wenku8_shelf_empty
                                    else R.string.bookcase_shelf_empty,
                                ),
                                icon = Icons.AutoMirrored.Filled.MenuBook,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(320.dp),
                            )
                        }
                    } else {
                        items(ui.entries, key = { it.bookId }) { entry ->
                            MiuixBookCard(
                                entry = entry,
                                onOpenBook = onOpenBook,
                                onLongPress = {
                                    // 站方书架：移出网站书架；本地书架：编辑所属书架
                                    if (ui.siteShelf) removingSiteEntry = entry
                                    else if (ui.multiShelfEnabled) movingEntry = entry
                                },
                            )
                        }
                    }
                }
            }
        }
    }

    movingEntry?.let { entry ->
        val inSiteShelf = entry.bookId in ui.siteBookIds
        MiuixShelfPicker(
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

    // 书架备份选择：导出 / 导入（合并后的单入口）
    if (showBackupDialog) {
        WindowDialog(
            show = true,
            title = stringResource(R.string.bookcase_backup_title),
            onDismissRequest = { showBackupDialog = false },
        ) {
            Column {
                BackupOptionRow(stringResource(R.string.bookcase_backup_export)) {
                    showBackupDialog = false
                    val stamp = LocalDateTime.now()
                        .format(DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss"))
                    exportLauncher.launch("wenku8-shelf-$stamp.json")
                }
                MiuixRowDivider()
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
        }
    }

    pendingImportText?.let { text ->
        WindowDialog(
            show = true,
            title = stringResource(R.string.bookcase_import_confirm_title),
            summary = stringResource(R.string.bookcase_import_confirm_message),
            onDismissRequest = { pendingImportText = null },
        ) {
            MiuixDialogButtons(
                confirmText = stringResource(R.string.action_confirm),
                dismissText = stringResource(R.string.action_cancel),
                onConfirm = {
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
                onDismiss = { pendingImportText = null },
            )
        }
    }

    removingSiteEntry?.let { entry ->
        WindowDialog(
            show = true,
            title = stringResource(R.string.wenku8_shelf_remove),
            summary = stringResource(R.string.wenku8_shelf_remove_message, entry.title),
            onDismissRequest = { removingSiteEntry = null },
        ) {
            MiuixDialogButtons(
                confirmText = stringResource(R.string.wenku8_shelf_remove),
                dismissText = stringResource(R.string.action_cancel),
                onConfirm = {
                    removingSiteEntry = null
                    vm.removeFromSiteShelf(entry.bookId)
                },
                onDismiss = { removingSiteEntry = null },
            )
        }
    }
}

/**
 * 书架切换条（MIUIX 版）。
 *
 * miuiX 没有 chip/FilterChip：沿用 `MiuixExplorePage` 里"主题色胶囊文字表达选中态"的既有做法，
 * 横向可滚动以容纳任意数量的书架（`TabRow` 条目一多就会被挤成不可读的窄条）。
 */
@Composable
private fun MiuixShelfSwitcherRow(
    shelves: List<String>,
    selected: String,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        shelves.forEach { name ->
            val active = name == selected
            Text(
                text = name,
                style = MiuixTheme.textStyles.footnote1,
                color = if (active) {
                    MiuixTheme.colorScheme.primary
                } else {
                    MiuixTheme.colorScheme.onSurfaceSecondary
                },
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(
                        if (active) MiuixTheme.colorScheme.primary.copy(alpha = 0.12f)
                        else Color.Transparent,
                    )
                    .clickable { onSelect(name) }
                    .padding(horizontal = 12.dp, vertical = 6.dp),
            )
        }
    }
}

/** 备份对话框里的一行选项（导出 / 导入）。 */
@Composable
private fun BackupOptionRow(label: String, onClick: () -> Unit) {
    Text(
        text = label,
        style = MiuixTheme.textStyles.footnote1,
        color = MiuixTheme.colorScheme.onSurface,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
    )
}

@Composable
private fun MiuixBookCard(
    entry: BookcaseEntry,
    onOpenBook: (Int) -> Unit,
    onLongPress: () -> Unit,
    modifier: Modifier = Modifier,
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
    MiuixBookListCard(
        book = book,
        onClick = { onOpenBook(entry.bookId) },
        onLongClick = onLongPress,
        modifier = modifier,
        footer = if (entry.progressTotal > 0) {
            {
                LinearProgressIndicator(
                    progress = entry.progress,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    text = stringResource(
                        R.string.bookcase_read_chapters,
                        entry.readCount,
                        entry.progressTotal,
                    ),
                    style = MiuixTheme.textStyles.footnote2,
                    color = MiuixTheme.colorScheme.onSurfaceSecondary,
                )
            }
        } else {
            null
        },
    )
}

