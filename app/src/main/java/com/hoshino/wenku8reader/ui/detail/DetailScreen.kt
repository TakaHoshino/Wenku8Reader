package com.hoshino.wenku8reader.ui.detail

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.hoshino.wenku8reader.R
import com.hoshino.wenku8reader.data.BookInfo
import com.hoshino.wenku8reader.data.DownloadJob
import com.hoshino.wenku8reader.data.local.DEFAULT_SHELF
import com.hoshino.wenku8reader.data.local.WENKU8_SHELF
import com.hoshino.wenku8reader.data.JobStatus
import com.hoshino.wenku8reader.ui.AppViewModelProvider
import com.hoshino.wenku8reader.ui.common.CoverImage
import com.hoshino.wenku8reader.ui.components.ActiveProgressBar
import com.hoshino.wenku8reader.ui.components.ExpressiveLargeTopAppBar
import com.hoshino.wenku8reader.ui.components.ExpressiveScaffold
import com.hoshino.wenku8reader.ui.components.SkeletonBlock
import com.hoshino.wenku8reader.ui.components.SkeletonHost
import com.hoshino.wenku8reader.ui.components.StatusTag
import com.hoshino.wenku8reader.ui.components.TonalCard
import com.hoshino.wenku8reader.ui.components.rememberExpressiveScrollBehavior
import com.hoshino.wenku8reader.ui.shelf.ShelfPickerDialog

private val DetailWideBreakpoint = 840.dp

/**
 * 书籍详情页（子页）。参考 SukiSU-Ultra：折叠大顶栏 + 封面信息卡片 +
 * 离线下载卡片 + 简介卡片，全部 surfaceBright 圆角卡片。
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun DetailScreen(
    onBack: () -> Unit,
    onRead: (Int) -> Unit,
    onOpenAuthor: (String) -> Unit,
    onOpenTag: (String) -> Unit,
    onOpenToc: (Int) -> Unit,
    vm: DetailViewModel = viewModel(factory = AppViewModelProvider.Factory),
) {
    val ui by vm.ui.collectAsStateWithLifecycle()
    val jobs by vm.downloadJobs.collectAsStateWithLifecycle()
    val job = jobs[vm.bookId]

    val info = ui.book
    val busy = job != null &&
        (job.status == JobStatus.RUNNING || job.status == JobStatus.PENDING)

    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current

    // 多书架：收藏前选择目标书架；取消收藏前也要确认（并指出它当前在哪个书架）。
    // pickingForRemoval 区分这两件事——两者共用同一个弹窗（需求要求复用同一样式）。
    var showShelfPicker by remember { mutableStateOf(false) }
    var pickingForRemoval by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        vm.favoriteMessages.collect { msg ->
            snackbarHostState.showSnackbar(msg.asString(context))
        }
    }

    val scrollBehavior = rememberExpressiveScrollBehavior()

    // 大顶栏副标题：作者（无作者时不显示，避免出现空行）
    val authorSubtitle: String? = info?.author?.takeIf { it.isNotBlank() }

    ExpressiveScaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            ExpressiveLargeTopAppBar(
                title = info?.title ?: stringResource(R.string.detail_title_default),
                subtitle = authorSubtitle,
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.action_back))
                    }
                },
                actions = {
                    IconButton(
                        // 多书架开启 → 弹窗里勾选书架（站方书架可用时它就是其中一个复选框）；
                        // 关闭开关时走原来的"点一下即刻收藏/移出"，与本功能上线前一致
                        onClick = {
                            if (ui.multiShelfEnabled) {
                                pickingForRemoval = ui.favoriteActive
                                showShelfPicker = true
                            } else {
                                vm.toggleLocalFavorite()
                            }
                        },
                        enabled = info != null,
                    ) {
                        // 收藏：五角星（已收藏——本地或网站书架——为实心 + 主题色，未收藏为空心星）
                        Icon(
                            if (ui.favoriteActive) Icons.Filled.Star
                            else Icons.Filled.StarBorder,
                            contentDescription = stringResource(R.string.detail_favorite),
                            tint = if (ui.favoriteActive) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                        )
                    }
                },
                windowInsets = WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal),
                scrollBehavior = scrollBehavior,
            )
        },
        contentWindowInsets = WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal),
    ) { inner ->
        when {
            ui.loading && info == null -> DetailSkeleton(
                Modifier
                    .fillMaxSize()
                    .padding(inner),
            )

            info == null -> Box(
                Modifier
                    .fillMaxSize()
                    .padding(inner),
                contentAlignment = Alignment.Center,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        ui.error?.asString(LocalContext.current) ?: stringResource(R.string.error_book_info),
                        color = MaterialTheme.colorScheme.error,
                    )
                    Spacer(Modifier.height(8.dp))
                    Button(onClick = { vm.load() }) { Text(stringResource(R.string.action_retry)) }
                }
            }

            else -> {
                val entered = remember {
                    MutableTransitionState(false).apply { targetState = true }
                }
                AnimatedVisibility(
                    visibleState = entered,
                    enter = fadeIn(MaterialTheme.motionScheme.defaultEffectsSpec()) +
                        slideInVertically(MaterialTheme.motionScheme.defaultSpatialSpec()) { it / 16 },
                ) {
                    Column(
                        Modifier
                            .fillMaxSize()
                            .padding(inner)
                            .nestedScroll(scrollBehavior.nestedScrollConnection)
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 16.dp),
                    ) {
                        BoxWithConstraints(Modifier.fillMaxWidth()) {
                            if (maxWidth >= DetailWideBreakpoint) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                                    verticalAlignment = Alignment.Top,
                                ) {
                                    DetailMainColumn(
                                        info = info,
                                        hasProgress = ui.hasProgress,
                                        onRead = { onRead(vm.bookId) },
                                        onOpenToc = { onOpenToc(vm.bookId) },
                                        onOpenAuthor = onOpenAuthor,
                                        onOpenTag = onOpenTag,
                                        modifier = Modifier.weight(1.15f),
                                    )
                                    Column(
                                        modifier = Modifier.weight(0.85f),
                                        verticalArrangement = Arrangement.spacedBy(13.dp),
                                    ) {
                                        DetailDescriptionCard(
                                            info = info,
                                            modifier = Modifier.fillMaxWidth(),
                                        )
                                        DetailDownloadCard(
                                            busy = busy,
                                            job = job,
                                            onDownload = vm::download,
                                        )
                                    }
                                }
                                Spacer(Modifier.height(24.dp))
                            } else {
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalArrangement = Arrangement.spacedBy(13.dp),
                                ) {
                                    Spacer(Modifier.height(2.dp))

                        // 封面 + 基本信息
                        TonalCard {
                            Row(
                                Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                            ) {
                                CoverImage(
                                    url = info.coverUrl,
                                    width = 120.dp,
                                    height = 170.dp,
                                    contentDescription = stringResource(R.string.detail_cover),
                                    cornerRadius = 12.dp,
                                    crossfade = true,
                                )
                                Spacer(Modifier.width(16.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(info.title, style = MaterialTheme.typography.titleLarge)
                                    Spacer(Modifier.height(6.dp))
                                    // 作者：强调色 + 可点击（跳转作者书籍列表）
                                    AuthorLine(
                                        author = info.author.ifEmpty { "-" },
                                        enabled = info.author.isNotBlank(),
                                        onClick = { onOpenAuthor(info.author) },
                                    )
                                    InfoLine(stringResource(R.string.detail_category, info.category.ifEmpty { "-" }))
                                    InfoLine(stringResource(R.string.detail_status, info.status.ifEmpty { "-" }))
                                    InfoLine(stringResource(R.string.detail_word_count, info.wordCount.ifEmpty { "-" }))
                                }
                            }
                            if (info.tags.isNotEmpty()) {
                                FlowRow(
                                    modifier = Modifier.padding(start = 14.dp, end = 14.dp, bottom = 12.dp),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    info.tags.forEach { tag ->
                                        StatusTag(
                                            label = tag,
                                            backgroundColor = MaterialTheme.colorScheme.secondaryContainer,
                                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                                            onClick = { onOpenTag(tag) },
                                        )
                                    }
                                }
                            }
                        }

                        // 阅读按钮：Expressive 高强调主操作（56dp 高度 + 大圆角）
                        Button(
                            onClick = { onRead(vm.bookId) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(56.dp),
                        ) {
                            Icon(Icons.AutoMirrored.Filled.MenuBook, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                stringResource(
                                    if (ui.hasProgress) R.string.detail_continue_reading
                                    else R.string.detail_start_reading,
                                ),
                                style = MaterialTheme.typography.titleSmall,
                            )
                        }

                        // 目录按钮（进入独立目录页）：次级操作 → tonal 按钮（中等强调）
                        FilledTonalButton(
                            onClick = { onOpenToc(vm.bookId) },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Icon(Icons.AutoMirrored.Filled.List, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text(stringResource(R.string.detail_toc))
                        }

                        // 离线下载
                        TonalCard {
                            Column(Modifier.padding(14.dp)) {
                                Text(
                                    stringResource(R.string.detail_offline_download),
                                    style = MaterialTheme.typography.titleSmall,
                                )
                                Spacer(Modifier.height(8.dp))
                                Row(
                                    Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    FilledTonalButton(
                                        onClick = { vm.download("txt") },
                                        enabled = !busy,
                                        modifier = Modifier.weight(1f),
                                    ) { Text(stringResource(R.string.detail_format_txt)) }
                                    FilledTonalButton(
                                        onClick = { vm.download("epub") },
                                        enabled = !busy,
                                        modifier = Modifier.weight(1f),
                                    ) { Text(stringResource(R.string.detail_format_epub)) }
                                }

                                AnimatedVisibility(
                                    visible = job != null,
                                    enter = fadeIn(MaterialTheme.motionScheme.defaultEffectsSpec()) +
                                        expandVertically(MaterialTheme.motionScheme.defaultSpatialSpec()),
                                    exit = fadeOut(MaterialTheme.motionScheme.fastEffectsSpec()) +
                                        shrinkVertically(MaterialTheme.motionScheme.fastSpatialSpec()),
                                ) {
                                    val j = job
                                    Spacer(Modifier.height(12.dp))
                                    when (j?.status) {
                                        // 进入分支后 j 已被智能转换为非空，分支内不再写 `?.`
                                        JobStatus.RUNNING -> {
                                            ActiveProgressBar(
                                                progress = { j.progress },
                                                modifier = Modifier.fillMaxWidth(),
                                            )
                                            Spacer(Modifier.height(4.dp))
                                            Text(
                                                stringResource(
                                                    R.string.detail_downloading,
                                                    (j.progress * 100).toInt(),
                                                ),
                                                style = MaterialTheme.typography.bodySmall,
                                            )
                                        }
                                        JobStatus.PENDING -> Text(stringResource(R.string.detail_queued),
                                            style = MaterialTheme.typography.bodySmall)
                                        JobStatus.DONE -> AssistChip(
                                            onClick = {},
                                            label = {
                                                Text(
                                                    stringResource(
                                                        R.string.detail_saved,
                                                        j.filePath ?: "完成",
                                                    ),
                                                )
                                            },
                                        )
                                        JobStatus.FAILED -> Text(stringResource(R.string.detail_failed, j.error ?: "-"),
                                            color = MaterialTheme.colorScheme.error,
                                            style = MaterialTheme.typography.bodySmall)
                                        JobStatus.CANCELLED -> Text(stringResource(R.string.detail_cancelled),
                                            color = MaterialTheme.colorScheme.error,
                                            style = MaterialTheme.typography.bodySmall)
                                        null -> {}
                                    }
                                }
                            }
                        }

                        // 内容简介
                        TonalCard {
                            Column(Modifier.padding(14.dp)) {
                                Text(
                                    stringResource(R.string.detail_description),
                                    style = MaterialTheme.typography.titleMedium,
                                )
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    info.description.ifEmpty { stringResource(R.string.detail_no_description) },
                                    style = MaterialTheme.typography.bodyMedium,
                                )
                            }
                        }

                        Spacer(Modifier.height(24.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showShelfPicker) {
        ShelfPickerDialog(
            title = stringResource(
                if (pickingForRemoval) R.string.shelf_picker_remove_title
                else R.string.shelf_picker_add_title,
            ),
            shelves = ui.shelves,
            // 收藏默认预勾选默认书架（不挑就直接进默认，沿用旧习惯）；
            // 但"只在网站书架里"的书不能预勾默认，否则点确定会顺手多出一个本地收藏
            initial = when {
                ui.inLocalLibrary -> ui.currentShelves
                ui.inSiteShelf -> emptySet()
                else -> setOf(DEFAULT_SHELF)
            },
            confirmLabel = stringResource(R.string.action_confirm),
            // 取消收藏：全部取消勾选 = 完全取消收藏，此时确认按钮改叫"取消收藏"
            emptyConfirmLabel = if (pickingForRemoval) {
                stringResource(R.string.shelf_picker_remove_title)
            } else {
                null
            },
            message = if (pickingForRemoval) stringResource(R.string.shelf_picker_remove_message) else null,
            // 站方书架就是这个弹窗里的一个复选框：没有第二个收藏按钮，但勾选/取消会发真实的网络请求
            siteShelfName = if (ui.siteShelfAvailable) WENKU8_SHELF else null,
            siteShelfInitial = ui.inSiteShelf,
            onDismiss = { showShelfPicker = false },
            onConfirm = { result ->
                showShelfPicker = false
                vm.applyFavorite(result.shelves, result.siteShelf)
            },
        )
    }
}

/**
 * 详情页骨架：封面信息卡 + 主/次按钮 + 简介卡 + 下载卡，宽屏按详情页同样的 1.15 : 0.85 双列排布。
 * 尺寸与真实详情页一致（封面 120×170、主按钮 56dp 等），加载完成后内容在原位出现、不跳动。
 */
@Composable
private fun DetailSkeleton(modifier: Modifier = Modifier) {
    SkeletonHost {
        BoxWithConstraints(
            modifier = modifier
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
        ) {
            if (maxWidth >= DetailWideBreakpoint) {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.Top,
                ) {
                    Column(
                        Modifier.weight(1.15f),
                        verticalArrangement = Arrangement.spacedBy(13.dp),
                    ) {
                        DetailInfoCardSkeleton()
                        DetailActionButtonsSkeleton()
                    }
                    Column(
                        Modifier.weight(0.85f),
                        verticalArrangement = Arrangement.spacedBy(13.dp),
                    ) {
                        DetailDescriptionSkeleton()
                        DetailDownloadCardSkeleton()
                    }
                }
            } else {
                Column(
                    Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(13.dp),
                ) {
                    DetailInfoCardSkeleton()
                    DetailActionButtonsSkeleton()
                    DetailDownloadCardSkeleton()
                    DetailDescriptionSkeleton()
                }
            }
        }
    }
}

/** 骨架公共件：信息卡（封面 + 书名 / 作者 / 三行信息 + 标签）。 */
@Composable
private fun DetailInfoCardSkeleton() {
    TonalCard {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(14.dp),
        ) {
            SkeletonBlock(height = 170.dp, width = 120.dp, shape = RoundedCornerShape(12.dp))
            Spacer(Modifier.width(16.dp))
            Column(Modifier.weight(1f)) {
                SkeletonBlock(height = 22.dp, modifier = Modifier.fillMaxWidth(0.75f))
                Spacer(Modifier.height(10.dp))
                SkeletonBlock(height = 14.dp, modifier = Modifier.fillMaxWidth(0.45f))
                Spacer(Modifier.height(10.dp))
                SkeletonBlock(height = 13.dp, width = 110.dp)
                Spacer(Modifier.height(8.dp))
                SkeletonBlock(height = 13.dp, width = 90.dp)
                Spacer(Modifier.height(8.dp))
                SkeletonBlock(height = 13.dp, width = 100.dp)
            }
        }
        Row(
            Modifier.padding(start = 14.dp, end = 14.dp, bottom = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            repeat(4) { SkeletonBlock(height = 24.dp, width = 48.dp) }
        }
    }
}

/** 骨架公共件：主按钮（56dp 胶囊）+ 次按钮。 */
@Composable
private fun DetailActionButtonsSkeleton() {
    Column(verticalArrangement = Arrangement.spacedBy(13.dp)) {
        SkeletonBlock(
            height = 56.dp,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(percent = 50),
        )
        SkeletonBlock(
            height = 40.dp,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(percent = 50),
        )
    }
}

/** 骨架公共件：简介卡（标题 + 多行文本）。 */
@Composable
private fun DetailDescriptionSkeleton() {
    TonalCard {
        Column(Modifier.padding(14.dp)) {
            SkeletonBlock(height = 16.dp, width = 64.dp)
            Spacer(Modifier.height(12.dp))
            repeat(4) { i ->
                SkeletonBlock(
                    height = 13.dp,
                    modifier = Modifier.fillMaxWidth(if (i == 3) 0.55f else 1f),
                )
                if (i < 3) Spacer(Modifier.height(8.dp))
            }
        }
    }
}

/** 骨架公共件：离线下载卡（标题 + 两个并排按钮）。 */
@Composable
private fun DetailDownloadCardSkeleton() {
    TonalCard {
        Column(Modifier.padding(14.dp)) {
            SkeletonBlock(height = 16.dp, width = 88.dp)
            Spacer(Modifier.height(12.dp))
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                repeat(2) {
                    SkeletonBlock(
                        height = 40.dp,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(percent = 50),
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DetailMainColumn(
    info: BookInfo,
    hasProgress: Boolean,
    onRead: () -> Unit,
    onOpenToc: () -> Unit,
    onOpenAuthor: (String) -> Unit,
    onOpenTag: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(13.dp),
    ) {
        TonalCard {
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
            ) {
                CoverImage(
                    url = info.coverUrl,
                    width = 120.dp,
                    height = 170.dp,
                    contentDescription = stringResource(R.string.detail_cover),
                    cornerRadius = 12.dp,
                    crossfade = true,
                )
                Spacer(Modifier.width(16.dp))
                Column(Modifier.weight(1f)) {
                    Text(info.title, style = MaterialTheme.typography.titleLarge)
                    Spacer(Modifier.height(6.dp))
                    AuthorLine(
                        author = info.author.ifEmpty { "-" },
                        enabled = info.author.isNotBlank(),
                        onClick = { onOpenAuthor(info.author) },
                    )
                    InfoLine(stringResource(R.string.detail_category, info.category.ifEmpty { "-" }))
                    InfoLine(stringResource(R.string.detail_status, info.status.ifEmpty { "-" }))
                    InfoLine(stringResource(R.string.detail_word_count, info.wordCount.ifEmpty { "-" }))
                }
            }
            if (info.tags.isNotEmpty()) {
                FlowRow(
                    modifier = Modifier.padding(start = 14.dp, end = 14.dp, bottom = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    info.tags.forEach { tag ->
                        StatusTag(
                            label = tag,
                            backgroundColor = MaterialTheme.colorScheme.secondaryContainer,
                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                            onClick = { onOpenTag(tag) },
                        )
                    }
                }
            }
        }

        Button(
            onClick = onRead,
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp),
        ) {
            Icon(Icons.AutoMirrored.Filled.MenuBook, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text(
                stringResource(
                    if (hasProgress) R.string.detail_continue_reading
                    else R.string.detail_start_reading,
                ),
                style = MaterialTheme.typography.titleSmall,
            )
        }

        FilledTonalButton(
            onClick = onOpenToc,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Icon(Icons.AutoMirrored.Filled.List, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text(stringResource(R.string.detail_toc))
        }

    }
}

@Composable
private fun DetailDownloadCard(
    busy: Boolean,
    job: DownloadJob?,
    onDownload: (String) -> Unit,
) {
    TonalCard {
        Column(Modifier.padding(14.dp)) {
            Text(
                stringResource(R.string.detail_offline_download),
                style = MaterialTheme.typography.titleSmall,
            )
            Spacer(Modifier.height(8.dp))
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                FilledTonalButton(
                    onClick = { onDownload("txt") },
                    enabled = !busy,
                    modifier = Modifier.weight(1f),
                ) { Text(stringResource(R.string.detail_format_txt)) }
                FilledTonalButton(
                    onClick = { onDownload("epub") },
                    enabled = !busy,
                    modifier = Modifier.weight(1f),
                ) { Text(stringResource(R.string.detail_format_epub)) }
            }

            AnimatedVisibility(
                visible = job != null,
                enter = fadeIn(MaterialTheme.motionScheme.defaultEffectsSpec()) +
                    expandVertically(MaterialTheme.motionScheme.defaultSpatialSpec()),
                exit = fadeOut(MaterialTheme.motionScheme.fastEffectsSpec()) +
                    shrinkVertically(MaterialTheme.motionScheme.fastSpatialSpec()),
            ) {
                val currentJob = job
                Spacer(Modifier.height(12.dp))
                when (currentJob?.status) {
                    JobStatus.RUNNING -> {
                        ActiveProgressBar(
                            progress = { currentJob.progress },
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            stringResource(
                                R.string.detail_downloading,
                                (currentJob.progress * 100).toInt(),
                            ),
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                    JobStatus.PENDING -> Text(
                        stringResource(R.string.detail_queued),
                        style = MaterialTheme.typography.bodySmall,
                    )
                    JobStatus.DONE -> AssistChip(
                        onClick = {},
                        label = {
                            Text(
                                stringResource(
                                    R.string.detail_saved,
                                    currentJob.filePath ?: "完成",
                                ),
                            )
                        },
                    )
                    JobStatus.FAILED -> Text(
                        stringResource(R.string.detail_failed, currentJob.error ?: "-"),
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall,
                    )
                    JobStatus.CANCELLED -> Text(
                        stringResource(R.string.detail_cancelled),
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall,
                    )
                    null -> {}
                }
            }
        }
    }
}

@Composable
private fun DetailDescriptionCard(info: BookInfo, modifier: Modifier = Modifier) {
    TonalCard(modifier = modifier) {
        Column(Modifier.padding(16.dp)) {
            Text(
                stringResource(R.string.detail_description),
                style = MaterialTheme.typography.titleMedium,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                info.description.ifEmpty { stringResource(R.string.detail_no_description) },
                style = MaterialTheme.typography.bodyMedium,
            )
        }
    }
}

@Composable
private fun InfoLine(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
    )
}

/** 作者行：强调色显示，可点击跳转作者书籍列表。 */
@Composable
private fun AuthorLine(author: String, enabled: Boolean, onClick: () -> Unit) {
    Text(
        text = stringResource(R.string.detail_author, author),
        style = MaterialTheme.typography.bodyMedium,
        color = if (enabled) MaterialTheme.colorScheme.primary
        else MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier
            .let { if (enabled) it.clickable(onClick = onClick) else it }
            .padding(vertical = 2.dp),
    )
}
